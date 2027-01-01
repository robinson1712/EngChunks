package com.example.studyheros.data.sync

import com.example.studyheros.data.remote.await
import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.room.InvalidationTracker
import androidx.room.withTransaction
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.MetaEntity
import com.example.studyheros.data.local.db.DayXpEntity
import com.example.studyheros.data.local.db.SessionResultEntity
import com.example.studyheros.data.local.db.VocabProgressEntity
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.domain.OldCard
import com.example.studyheros.domain.OldNotebook
import com.example.studyheros.domain.SavedSchedule
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.Progress
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.OldCardImport
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.data.remote.Cloud
import com.example.studyheros.data.repository.AuthRepository
import com.example.studyheros.data.repository.UserRepository
import com.example.studyheros.data.local.WaitingLessons
import com.example.studyheros.data.remote.MyLessonDocs
import com.example.studyheros.data.repository.MyLessonRepository
import com.example.studyheros.domain.MyLessons
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source

/**
 * Đồng bộ dữ liệu học tập của tài khoản đã đăng nhập với Firestore: lịch sử lượt học, tiến độ từ vựng,
 * XP theo ngày, streak/XP (users/{uid}) và điểm tuần trên bảng xếp hạng (leaderboard/{tuần}/entries/{uid}).
 * Mỗi lần đồng bộ: đọc máy chủ → gộp theo [UserSyncMerge] → ghi phần mới vào Room → gửi phần máy chủ còn thiếu.
 * Chạy khi đăng nhập, khi có mạng lại, và vài giây sau mỗi lần dữ liệu trên máy đổi (theo dõi bảng Room).
 * Mất mạng thì dữ liệu vẫn lưu trên máy và được gửi ở lần sau.
 * Lần đầu của một tài khoản trên máy còn đọc users/{uid}/cards của Sổ tay cũ để lấy lại lịch ôn ([OldCardImport]); không ghi vào đó.
 * Hồ sơ đã có cardsMoved thì không đọc thẻ nữa.
 * Cuối mỗi lần đồng bộ gửi các bài học tự tạo còn chờ trên máy ([WaitingLessons]); bài tạo mới thì MyLessonRepository tự ghi.
 */
// AI GỌI: AppStartup (watch), MainActivity (có mạng), UserRepository (đăng nhập xong), LeaderboardViewModel (trước khi tải bảng),
//         ProfileViewModel (nút "Đồng bộ"), MyLessonRepository (report)
// ĐỌC/GHI: Room session_results, vocab_progress, progress, day_xp, meta (kể cả bài chờ);
//          Firestore users/{uid} cùng results, vocab, days, lessons, cards (chỉ đọc); leaderboard/{tuần}/entries/{uid}
// LUẬT DÙNG: UserSyncMerge (gộp hai phía), MyLessons (chọn bài chờ cần gửi)
//
// LUỒNG STREAK ④ (①②③ ở ProgressStore, data/local/AccountStorage.kt). Streak không nghe realtime, chỉ lấy khi sync() chạy:
//   đăng nhập, mở app         -> ngay      (UserRepository.onAccountChanged)
//   có mạng (lại)             -> sau 1 giây (MainActivity)
//   dữ liệu học trên máy đổi  -> sau 8 giây (watch)
//   mở bảng xếp hạng tuần này -> ngay      (LeaderboardViewModel)
//   nút "Đồng bộ" ở Hồ sơ     -> ngay      (ProfileViewModel)
// Trong sync(): ④a đọc users/{uid} -> ④b gộp, ghi Room (màn hình đổi theo ③) -> ④c đẩy lên Firestore.
object UserSync {
    private const val TAG = "UserSync"
    private const val BATCH = 400
    private const val DEBOUNCE_MS = 8_000L
    private const val SYNC_TIMEOUT_MS = 30_000L
    /** Trường của hồ sơ: đã chuyển thẻ Sổ tay cũ và gửi hết bài, máy khác không đọc thẻ nữa. */
    private const val CARDS_MOVED = "cardsMoved"
    private const val OFFLINE = "Chưa kết nối được máy chủ, dữ liệu vẫn lưu trên máy."

    var syncing by mutableStateOf(false)
        private set
    var lastSyncedAt by mutableStateOf<Long?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private val mutex = Mutex()
    private var pending: Job? = null
    private var watching = false
    /** Bỏ qua thay đổi Room do chính lần đồng bộ ghi vào (tránh đồng bộ vòng lặp). */
    @Volatile private var quietUntil = 0L

    /** Theo dõi các bảng dữ liệu người học; đổi thì hẹn đồng bộ. Gọi một lần khi app mở. */
    @Synchronized
    fun watch(context: Context) {
        if (watching) return
        watching = true
        val app = context.applicationContext
        AppDatabase.get(app).invalidationTracker.addObserver(object : InvalidationTracker.Observer(arrayOf("session_results", "vocab_progress", "progress", "day_xp")) {
            override fun onInvalidated(tables: Set<String>) {
                if (System.currentTimeMillis() > quietUntil) request(app)
            }
        })
    }

    /** Lỗi đọc, ghi bài học tự tạo cũng hiện ở dòng "Đồng bộ dữ liệu". */
    fun report(e: Throwable) {
        Log.w(TAG, "Bài học tự tạo lỗi", e)
        error = UserRepository.message(e)
    }

    /** Hẹn đồng bộ sau [delayMs]; các yêu cầu dồn dập được gộp thành một lần. */
    fun request(context: Context, delayMs: Long = DEBOUNCE_MS) {
        val app = context.applicationContext
        if (AuthRepository.account.uid == null) return
        pending?.cancel()
        pending = AppScope.launch { delay(delayMs); sync(app) }
    }

    suspend fun sync(context: Context): Result<Unit> = mutex.withLock {
        val app = context.applicationContext
        val account = AuthRepository.account
        val uid = account.uid ?: return@withLock Result.success(Unit)
        val db = Cloud.firestore(app) ?: return@withLock Result.success(Unit)
        if (!Cloud.online(app)) { error = OFFLINE; return@withLock Result.failure(IllegalStateException(OFFLINE)) }
        syncing = true
        // mất mạng giữa chừng thì lệnh ghi Firestore chờ mãi: giới hạn thời gian để nhả khoá, phần đã ghi vẫn nằm
        // trong hàng đợi của Firestore và tự gửi khi có mạng
        runCatching { withTimeout(SYNC_TIMEOUT_MS) {
            // bước 1: đọc máy chủ
            // hồ sơ phải có trước (rules chỉ cho tạo hồ sơ đủ trường)
            if (!UserRepository.profileSynced) UserRepository.ensureProfile(app, account).getOrThrow()
            val user = db.collection("users").document(uid)
            val snaps = listOf("results", "vocab", "days").associateWith { user.collection(it).get().await() }
            val userSnap = user.get().await()
            val offline = userSnap.metadata.isFromCache || snaps.values.any { it.metadata.isFromCache }

            val owner = AccountScope.owner(account)
            val room = AppDatabase.get(app)
            val dao = room.user()
            val store = ProgressStore(app)
            val cardsKey = OldCardImport.metaKey(owner)
            // thẻ chỉ đọc một lần nên phải đợi bản từ máy chủ: bộ nhớ đệm có thể thiếu
            val cardsFlag = userSnap.get(CARDS_MOVED) == true
            var oldCards: QuerySnapshot? = null
            var serverWords = emptySet<Int>()
            var lessonsError: Exception? = null
            if (!cardsFlag && !offline && room.content().meta(cardsKey) != OldCardImport.DONE) {
                val cards = user.collection("cards").get().await()
                // bài học bị từ chối (rules chưa đưa lên) thì để thẻ lần sau, XP và lịch ôn vẫn đồng bộ
                val lessons = try {
                    user.collection(MyLessonDocs.COLLECTION).get().await()
                } catch (e: FirebaseFirestoreException) {
                    lessonsError = e
                    null
                }
                if (lessons != null && !cards.metadata.isFromCache && !lessons.metadata.isFromCache) {
                    oldCards = cards
                    serverWords = lessons.documents.mapNotNull(::lessonOf).flatMapTo(HashSet()) { l -> l.words.map { it.id } }
                }
            }

            val results = UserSyncMerge.results(dao.results(owner), snaps.getValue("results").documents.mapNotNull { resultOf(owner, it) })
            val remoteVocab = snaps.getValue("vocab").documents.mapNotNull { vocabOf(owner, it) }
            val vocab = UserSyncMerge.vocab(dao.vocabProgress(owner), remoteVocab)
            val localProgress = store.progress()
            val days = UserSyncMerge.days(localProgress.dayXp, snaps.getValue("days").documents.mapNotNull(::dayOf).toMap())
            // ④a streak, XP trên server (từ users/{uid} vừa đọc ở bước 1), rồi gộp với số trên máy
            val remoteProgress = progressOf(userSnap)
            val merged = UserSyncMerge.progress(localProgress, remoteProgress).let { p -> p.copy(dayXp = p.dayXp + days.toLocal) }

            // bước 2: gộp xong thì ghi vào Room; tạm tắt theo dõi để lần ghi này không hẹn đồng bộ nữa
            quietUntil = Long.MAX_VALUE
            room.withTransaction {
                dao.insertResults(results.toLocal)
                dao.upsertVocabProgress(vocab.toLocal)
                if (oldCards != null) {
                    OldCardImport.import(room, owner, cards = oldCards.documents.mapNotNull(::oldCardOf), serverWords = serverWords)
                    room.content().setMeta(MetaEntity(cardsKey, OldCardImport.DONE))
                }
                dao.upsertDayXp(days.toLocal.map { (d, xp) -> DayXpEntity(owner, d.toString(), xp) })
                // ④b số đã gộp khác số trên máy thì ghi Room, màn hình tự đổi (③)
                if (merged != localProgress) store.save(merged)
            }
            if (offline) error("offline")

            // bước 3: gửi phần máy chủ còn thiếu
            val now = System.currentTimeMillis()
            // tính lại sau khi ghi để gồm cả dòng vừa chuyển từ thẻ cũ
            val vocabToRemote = UserSyncMerge.vocab(dao.vocabProgress(owner), remoteVocab).toRemote
            val ops = results.toRemote.map { r -> { b: com.google.firebase.firestore.WriteBatch -> b.set(user.collection("results").document(r.id), resultMap(r)); Unit } } +
                vocabToRemote.map { v -> { b: com.google.firebase.firestore.WriteBatch -> b.set(user.collection("vocab").document(v.vocabId.toString()), vocabMap(v)); Unit } } +
                days.toRemote.map { (d, xp) -> { b: com.google.firebase.firestore.WriteBatch -> b.set(user.collection("days").document(d.toString()), mapOf("xp" to xp, "updatedAt" to now)); Unit } }
            ops.chunked(BATCH).forEach { part -> db.batch().also { b -> part.forEach { it(b) } }.commit().await() }

            // ④c gửi streak, XP đã gộp lên users/{uid}; giống server rồi thì không ghi
            pushProgress(user, remoteProgress, merged, now)
            pushLeaderboard(db, uid, account.displayName, account.photoUrl, merged, now)
            Log.i(TAG, "Đồng bộ xong: về máy ${results.toLocal.size + vocab.toLocal.size + days.toLocal.size}, lên máy chủ ${ops.size}")
            lastSyncedAt = now
            error = null

            // sau cùng để lỗi của phần bài học không chặn XP và lịch ôn ở trên
            lessonsError?.let(::report)
            sendWaitingLessons(room, user, owner, cardsFlag)
        } }.onFailure {
            when {
                it.message == "offline" || it is TimeoutCancellationException -> error = OFFLINE
                it is CancellationException -> {}
                else -> { Log.w(TAG, "Đồng bộ lỗi", it); error = UserRepository.message(it) }
            }
        }.also {
            syncing = false
            quietUntil = System.currentTimeMillis() + 2_000
            it.exceptionOrNull()?.let { e -> if (e is CancellationException && e !is TimeoutCancellationException) throw e }
        }
    }

    /**
     * Gửi bài chờ lên users/{uid}/lessons rồi xoá từng dòng khi máy chủ xác nhận. Gửi hết và máy đã chuyển thẻ cũ thì ghi
     * cardsMoved vào hồ sơ để máy khác không đọc thẻ nữa.
     */
    private suspend fun sendWaitingLessons(room: AppDatabase, user: DocumentReference, owner: String, cardsFlag: Boolean) {
        if (WaitingLessons.all(room, owner).isNotEmpty()) {
            val lessons = user.collection(MyLessonDocs.COLLECTION)
            val docs = lessons.get(Source.SERVER).await().documents
            // bản đọc từ máy chủ vẫn chồng lệnh ghi đang chờ: bài đó chưa chắc đã lên, giữ dòng chờ và không gửi lại
            val (pending, confirmed) = docs.partition { it.metadata.hasPendingWrites() }
            val pendingIds = pending.mapTo(HashSet()) { it.id }
            val sent = MyLessonRepository.writes.withLock {
                // đọc lại sau khi máy chủ trả lời: trong lúc chờ người học có thể đã sửa hay xoá bài
                val waiting = MyLessons.merge(emptyList(), WaitingLessons.all(room, owner)).filterNot { it.id in pendingIds }
                val send = MyLessons.toSend(waiting, confirmed.mapNotNull(::lessonOf))
                val sendIds = send.mapTo(HashSet()) { it.id }
                waiting.filterNot { it.id in sendIds }.forEach { WaitingLessons.remove(room, owner, it.id) }
                send.map { it.id to lessons.document(it.id).set(MyLessonDocs.toMap(it)) }
            }
            sent.forEach { (id, task) ->
                task.await()
                WaitingLessons.remove(room, owner, id)
            }
        }
        if (!cardsFlag && room.content().meta(OldCardImport.metaKey(owner)) == OldCardImport.DONE && WaitingLessons.all(room, owner).isEmpty())
            user.set(mapOf(CARDS_MOVED to true), SetOptions.merge()).await()
    }

    private fun lessonOf(d: DocumentSnapshot) = MyLessonDocs.lesson(d.id, d.data.orEmpty())

    /** Ghi streak/XP lên hồ sơ; XP tuần tăng từng bước ≤ 100 cho hợp Security Rules. */
    private suspend fun pushProgress(user: DocumentReference, remote: RemoteProgress?, p: Progress, now: Long) {
        val same = remote != null && remote.streak == p.streak && remote.bestStreak == p.bestStreak && remote.totalXp == p.totalXp &&
            remote.weeklyXp == p.weeklyXp && remote.weekId == p.weekId && remote.lastStudy == p.lastStudy
        if (same) return
        val from = if (remote != null && remote.weekId == p.weekId) remote.weeklyXp else 0
        val steps = UserSyncMerge.weeklySteps(from, p.weeklyXp).ifEmpty { listOf(p.weeklyXp) }
        for (w in steps) {
            user.set(
                mapOf(
                    "streak" to p.streak, "bestStreak" to p.bestStreak, "totalXp" to p.totalXp, "weeklyXp" to w,
                    "weekId" to p.weekId, "lastStudy" to p.lastStudy?.toString(), "updatedAt" to now,
                ),
                SetOptions.merge(),
            ).await()
        }
    }

    /** Điểm tuần trên bảng xếp hạng, cũng tăng từng bước ≤ 100. */
    private suspend fun pushLeaderboard(db: FirebaseFirestore, uid: String, name: String, photo: String?, p: Progress, now: Long) {
        val week = p.weekId ?: return
        if (p.weeklyXp <= 0) return
        val ref = db.collection("leaderboard").document(week).collection("entries").document(uid)
        val current = (ref.get().await().getLong("xp") ?: 0L).toInt()
        for (xp in UserSyncMerge.weeklySteps(current, p.weeklyXp)) {
            ref.set(mapOf("displayName" to name.take(60).ifEmpty { "Bạn" }, "photoUrl" to photo, "xp" to xp, "updatedAt" to now)).await()
        }
    }

    /** Thẻ trên máy chủ của Sổ tay cũ; null nếu đã xoá hoặc hỏng. */
    private fun oldCardOf(d: DocumentSnapshot): OldCard? = runCatching {
        if (d.getBoolean("deleted") == true) return null
        val next = d.getString("nextReview")!!
        val saved = if (next == OldNotebook.NEVER) null else runCatching {
            val schedule = SpacedRepetition.Schedule((d.getLong("level") ?: 0).toInt(), LocalDate.parse(next), d.getBoolean("mastered") == true)
            SavedSchedule(schedule, d.getLong("updatedAt") ?: 0)
        }.getOrNull()
        OldCard(d.id, d.getString("text")!!, d.getString("meaning").orEmpty(), d.getString("example").orEmpty(), saved)
    }.getOrNull()

    private fun resultMap(r: SessionResultEntity) = mapOf(
        "questionId" to r.questionId, "transcript" to r.transcript.take(5000), "usedChunkIds" to r.usedChunkIds,
        "gameResults" to r.gameResults.split(',').filter { it.isNotEmpty() }.map { it == "1" },
        "scores" to r.scores.split(',').filter { it.isNotEmpty() }.map { it.toInt().takeIf { s -> s >= 0 } },
        "xp" to r.xp.coerceIn(0, 200), "date" to r.date, "createdAt" to r.createdAt,
    )

    private fun resultOf(owner: String, d: DocumentSnapshot): SessionResultEntity? = runCatching {
        @Suppress("UNCHECKED_CAST")
        SessionResultEntity(
            d.id, owner, d.getString("questionId")!!, d.getString("transcript").orEmpty(),
            (d.get("usedChunkIds") as? List<String>).orEmpty(),
            (d.get("gameResults") as? List<*>).orEmpty().joinToString(",") { if (it == true) "1" else "0" },
            (d.getLong("xp") ?: 0).toInt(), d.getString("date")!!,
            (d.get("scores") as? List<*>).orEmpty().joinToString(",") { ((it as? Number)?.toInt() ?: -1).toString() },
            d.getLong("createdAt") ?: 0,
        )
    }.getOrNull()

    private fun vocabMap(v: VocabProgressEntity) = mapOf("level" to v.level, "nextReview" to v.nextReview, "mastered" to v.mastered, "updatedAt" to v.updatedAt)

    private fun vocabOf(owner: String, d: DocumentSnapshot): VocabProgressEntity? = runCatching {
        VocabProgressEntity(owner, d.id.toInt(), (d.getLong("level") ?: 0).toInt(), d.getString("nextReview")!!, d.getBoolean("mastered") == true, d.getLong("updatedAt") ?: 0)
    }.getOrNull()

    private fun dayOf(d: DocumentSnapshot): Pair<LocalDate, Int>? = runCatching { LocalDate.parse(d.id) to (d.getLong("xp") ?: 0).toInt() }.getOrNull()

    private fun progressOf(d: DocumentSnapshot): RemoteProgress? {
        if (!d.exists() || d.getLong("totalXp") == null) return null
        return RemoteProgress(
            (d.getLong("streak") ?: 0).toInt(), (d.getLong("bestStreak") ?: 0).toInt(), (d.getLong("totalXp") ?: 0).toInt(),
            (d.getLong("weeklyXp") ?: 0).toInt(), d.getString("weekId"), d.getString("lastStudy")?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        )
    }

}
