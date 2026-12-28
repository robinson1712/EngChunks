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
import com.example.studyheros.data.local.db.CardEntity
import com.example.studyheros.data.local.db.DayXpEntity
import com.example.studyheros.data.local.db.DeckEntity
import com.example.studyheros.data.local.db.SessionResultEntity
import com.example.studyheros.data.local.db.VocabProgressEntity
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.domain.Progress
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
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
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.data.remote.Cloud
import com.example.studyheros.data.repository.AuthRepository
import com.example.studyheros.data.repository.UserRepository

/**
 * Đồng bộ dữ liệu học tập của tài khoản đã đăng nhập với Firestore: sổ tay, bộ thẻ tự tạo, lịch sử lượt học, tiến độ từ vựng,
 * XP theo ngày, streak/XP (users/{uid}) và điểm tuần trên bảng xếp hạng (leaderboard/{tuần}/entries/{uid}).
 * Mỗi lần đồng bộ: đọc máy chủ → gộp theo [UserSyncMerge] → ghi phần mới vào Room → gửi phần máy chủ còn thiếu.
 * Chạy khi đăng nhập, khi có mạng lại, và vài giây sau mỗi lần dữ liệu trên máy đổi (theo dõi bảng Room).
 * Mất mạng thì dữ liệu vẫn lưu trên máy và được gửi ở lần sau.
 */
object UserSync {
    private const val TAG = "UserSync"
    private const val BATCH = 400
    private const val DEBOUNCE_MS = 8_000L
    private const val SYNC_TIMEOUT_MS = 30_000L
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
        AppDatabase.get(app).invalidationTracker.addObserver(object : InvalidationTracker.Observer(arrayOf("cards", "decks", "session_results", "vocab_progress", "progress", "day_xp")) {
            override fun onInvalidated(tables: Set<String>) {
                if (System.currentTimeMillis() > quietUntil) request(app)
            }
        })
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
            // hồ sơ phải có trước (rules chỉ cho tạo hồ sơ đủ trường)
            if (!UserRepository.profileSynced) UserRepository.ensureProfile(app, account).getOrThrow()
            val user = db.collection("users").document(uid)
            val snaps = listOf("cards", "results", "vocab", "days").associateWith { user.collection(it).get().await() }
            // đọc riêng: máy chủ chưa deploy rules cho `decks` thì chỉ tên bộ chờ lần sau, không làm hỏng cả lần đồng bộ
            val deckSnap = try {
                user.collection("decks").get().await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
                Log.w(TAG, "Máy chủ chưa cho phép đồng bộ bộ thẻ", e)
                null
            }
            val userSnap = user.get().await()
            val offline = userSnap.metadata.isFromCache || snaps.values.any { it.metadata.isFromCache } || deckSnap?.metadata?.isFromCache == true

            val owner = AccountScope.owner(account)
            val room = AppDatabase.get(app)
            val dao = room.user()
            val store = ProgressStore(app)

            val cards = UserSyncMerge.cards(dao.cardsWithDeleted(owner), snaps.getValue("cards").documents.mapNotNull { cardOf(owner, it) })
            // không đọc được thì không gửi: một lệnh ghi bị từ chối sẽ kéo hỏng cả batch chung
            val decks = deckSnap?.let { s -> UserSyncMerge.decks(dao.decksWithDeleted(owner), s.documents.mapNotNull { deckOf(owner, it) }) }
                ?: Diff(emptyList(), emptyList())
            val results = UserSyncMerge.results(dao.results(owner), snaps.getValue("results").documents.mapNotNull { resultOf(owner, it) })
            val vocab = UserSyncMerge.vocab(dao.vocabProgress(owner), snaps.getValue("vocab").documents.mapNotNull { vocabOf(owner, it) })
            val localProgress = store.progress()
            val days = UserSyncMerge.days(localProgress.dayXp, snaps.getValue("days").documents.mapNotNull(::dayOf).toMap())
            val remoteProgress = progressOf(userSnap)
            val merged = UserSyncMerge.progress(localProgress, remoteProgress).let { p -> p.copy(dayXp = p.dayXp + days.toLocal) }

            quietUntil = Long.MAX_VALUE
            room.withTransaction {
                dao.upsertCards(cards.toLocal)
                dao.upsertDecks(decks.toLocal)
                dao.insertResults(results.toLocal)
                dao.upsertVocabProgress(vocab.toLocal)
                dao.upsertDayXp(days.toLocal.map { (d, xp) -> DayXpEntity(owner, d.toString(), xp) })
                if (merged != localProgress) store.save(merged)
            }
            if (offline) error("offline")

            val now = System.currentTimeMillis()
            val ops = cards.toRemote.map { c -> { b: com.google.firebase.firestore.WriteBatch -> b.set(user.collection("cards").document(c.id), cardMap(c)); Unit } } +
                decks.toRemote.map { d -> { b: com.google.firebase.firestore.WriteBatch -> b.set(user.collection("decks").document(d.id), deckMap(d)); Unit } } +
                results.toRemote.map { r -> { b: com.google.firebase.firestore.WriteBatch -> b.set(user.collection("results").document(r.id), resultMap(r)); Unit } } +
                vocab.toRemote.map { v -> { b: com.google.firebase.firestore.WriteBatch -> b.set(user.collection("vocab").document(v.vocabId.toString()), vocabMap(v)); Unit } } +
                days.toRemote.map { (d, xp) -> { b: com.google.firebase.firestore.WriteBatch -> b.set(user.collection("days").document(d.toString()), mapOf("xp" to xp, "updatedAt" to now)); Unit } }
            ops.chunked(BATCH).forEach { part -> db.batch().also { b -> part.forEach { it(b) } }.commit().await() }

            pushProgress(user, remoteProgress, merged, now)
            pushLeaderboard(db, uid, account.displayName, account.photoUrl, merged, now)
            Log.i(TAG, "Đồng bộ xong: về máy ${cards.toLocal.size + decks.toLocal.size + results.toLocal.size + vocab.toLocal.size + days.toLocal.size}, lên máy chủ ${ops.size}")
            lastSyncedAt = now
            error = null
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

    private fun cardMap(c: CardEntity) = mapOf(
        "text" to c.text, "meaning" to c.meaning, "topicId" to c.topicId, "example" to c.example, "level" to c.level,
        "nextReview" to c.nextReview, "mastered" to c.mastered, "updatedAt" to c.updatedAt, "deleted" to c.deleted,
    )

    private fun cardOf(owner: String, d: DocumentSnapshot): CardEntity? = runCatching {
        CardEntity(
            owner, d.id, d.getString("text")!!, d.getString("meaning").orEmpty(), d.getString("topicId").orEmpty(), d.getString("example").orEmpty(),
            (d.getLong("level") ?: 0).toInt(), d.getString("nextReview")!!, d.getBoolean("mastered") == true, d.getLong("updatedAt") ?: 0, d.getBoolean("deleted") == true,
        )
    }.getOrNull()

    private fun deckMap(d: DeckEntity) = mapOf("name" to d.name, "updatedAt" to d.updatedAt, "deleted" to d.deleted)

    private fun deckOf(owner: String, d: DocumentSnapshot): DeckEntity? = runCatching {
        DeckEntity(owner, d.id, d.getString("name")!!, d.getLong("updatedAt") ?: 0, d.getBoolean("deleted") == true)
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
