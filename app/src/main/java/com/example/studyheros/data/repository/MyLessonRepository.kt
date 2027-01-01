package com.example.studyheros.data.repository

import android.content.Context
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.WaitingLessons
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.remote.Cloud
import com.example.studyheros.data.remote.MyLessonDocs
import com.example.studyheros.data.remote.await
import com.example.studyheros.data.sync.UserSync
import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.MyLessons
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.VocabEntry
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Bài học tự tạo ("Bài học của bạn") của tài khoản hiện tại.
 *
 * Đã đăng nhập: bài nằm ở Firestore `users/{uid}/lessons` ([CloudLessons]), nên đổi máy chỉ cần đăng nhập. Mất mạng thì đọc và ghi qua
 * bộ nhớ đệm trên máy của Firestore, có mạng lại thì Firestore tự gửi. Bài của bản cũ chưa kịp lên máy chủ vẫn hiện
 * ([WaitingLessons]), UserSync sẽ gửi; bài bị máy chủ từ chối cũng giữ ở đó.
 * Khách: bài chỉ ở trong bộ nhớ ([MemoryLessons]), mất khi app khởi động lại.
 */
// AI GỌI: FlashCardViewModel, MyLessonEditViewModel, FullPracticeViewModel, LessonViewModel, HomeViewModel, VocabRepository
// ĐỌC/GHI: Firestore users/{uid}/lessons; bảng meta (bài chờ); bảng vocab_picks (bỏ từ không còn trong bài)
// LUẬT DÙNG (domain): MyLessons (gộp, xếp thứ tự, điền câu), MyLessonForm (nơi gọi kiểm tra và làm sạch trước khi lưu)
class MyLessonRepository(context: Context) {
    private val room = AppDatabase.get(context)
    private val owner = AccountStorage.owner(context)
    private val shelf: LessonShelf = AuthRepository.account.uid?.let { uid ->
        Cloud.firestore(context)?.let { CloudLessons(it.collection("users").document(uid).collection(MyLessonDocs.COLLECTION), ::report) }
    } ?: guest

    /** Mọi bài, bài vừa tạo hoặc vừa sửa xếp trước; phát lại khi bài đổi, kể cả do máy khác sửa. null = chưa biết có bài hay không. */
    fun observe(): Flow<List<MyLesson>?> {
        val stored: Flow<List<MyLesson>?> = shelf.observe()
        // bài chờ phải hiện ngay, không đợi Firestore trả lời
        return combine(stored.onStart { emit(null) }, WaitingLessons.observe(room, owner)) { server, waiting ->
            if (server == null && waiting.isEmpty()) null else MyLessons.merge(server.orEmpty(), waiting)
        }.distinctUntilChanged()
    }

    /** Như [observe] nhưng đọc một lần. Máy đã có bài thì không chờ mạng; chưa có bài nào thì chờ máy chủ trả lời hoặc báo mất mạng. */
    suspend fun all(): List<MyLesson> {
        val waiting = WaitingLessons.all(room, owner)
        return MyLessons.merge(shelf.local(), waiting).ifEmpty { MyLessons.merge(shelf.observe().first(), waiting) }
    }

    /** Từ của mọi bài. */
    suspend fun words(): List<VocabEntry> = MyLessons.words(all())

    suspend fun get(id: String): MyLesson? = all().firstOrNull { it.id == id }

    /** Lưu bài với lúc ghi là bây giờ; không chờ máy chủ. Từ không còn trong bài thì bỏ khỏi danh sách tự chọn để ôn. */
    suspend fun save(l: MyLesson): Unit = writes.withLock {
        val lesson = l.copy(updatedAt = System.currentTimeMillis())
        val waiting = WaitingLessons.all(room, owner)
        val before = MyLessons.merge(shelf.local(), waiting).firstOrNull { it.id == l.id }
        shelf.put(lesson)
        // bản sửa chưa gửi xong mà bị từ chối thì dòng chờ cũ không được hiện lại thay nó
        if (waiting.any { it.id == l.id }) WaitingLessons.add(room, owner, listOf(lesson))
        unpick(MyLessons.dropped(before, lesson))
    }

    /** Ghi câu Gemini vừa viết, khoá là id từ ([com.example.studyheros.domain.MyLessons.withExamples]). */
    suspend fun addExamples(found: Map<Int, Phrase>): Unit = writes.withLock {
        val stored = shelf.local()
        val waiting = WaitingLessons.all(room, owner)
        val storedIds = stored.mapTo(HashSet()) { it.id }
        val waitingIds = waiting.mapTo(HashSet()) { it.id }
        MyLessons.withExamples(MyLessons.merge(stored, waiting), found).forEach { l ->
            if (l.id in storedIds) shelf.putWords(l) else shelf.put(l)
            if (l.id in waitingIds) WaitingLessons.add(room, owner, listOf(l))
        }
    }

    /** Xoá bài, không chờ máy chủ. */
    suspend fun delete(id: String): Unit = writes.withLock {
        val before = MyLessons.merge(shelf.local(), WaitingLessons.all(room, owner)).firstOrNull { it.id == id }
        WaitingLessons.remove(room, owner, id)
        shelf.remove(id)
        unpick(MyLessons.dropped(before, null))
    }

    private suspend fun unpick(ids: List<Int>) {
        if (ids.isNotEmpty()) room.user().deleteVocabPicks(owner, ids)
    }

    private fun report(e: Throwable, rejected: MyLesson?) {
        UserSync.report(e)
        if (rejected != null) AppScope.launch { WaitingLessons.add(room, owner, listOf(rejected)) }
    }

    companion object {
        /** Giữ khi đọc rồi ghi lại bài, kể cả lúc UserSync gửi bài chờ, để bản cũ không đè bản vừa sửa hay dựng lại bài vừa xoá. */
        internal val writes = Mutex()

        /** Một chỗ chung cho mọi nơi dùng, vì mỗi màn tạo repository riêng. */
        private val guest = MemoryLessons()
    }
}

/** Nơi cất bài của một người. Các hàm ghi trả về ngay, lần đọc sau đó đã thấy thay đổi. */
internal interface LessonShelf {
    /** Phát danh sách ngay khi biết chắc (kể cả rỗng), rồi phát lại mỗi khi đổi. */
    fun observe(): Flow<List<MyLesson>>

    /** Các bài đang có trên máy, không chờ mạng. */
    suspend fun local(): List<MyLesson>

    /** Thêm bài, hoặc thay cả bài cùng id. */
    fun put(l: MyLesson)

    /** Chỉ ghi lại các từ của bài đang có; bài đã bị xoá ở máy khác thì thôi, không tạo lại. */
    fun putWords(l: MyLesson)

    fun remove(id: String)
}

/** Bài của khách, sống cùng tiến trình app. */
internal class MemoryLessons : LessonShelf {
    private val lessons = MutableStateFlow<List<MyLesson>>(emptyList())

    override fun observe(): Flow<List<MyLesson>> = lessons
    override suspend fun local(): List<MyLesson> = lessons.value
    override fun put(l: MyLesson): Unit = lessons.update { all -> all.filterNot { it.id == l.id } + l }
    override fun putWords(l: MyLesson): Unit = lessons.update { all -> all.map { if (it.id == l.id) it.copy(words = l.words) else it } }
    override fun remove(id: String): Unit = lessons.update { all -> all.filterNot { it.id == id } }
}

/**
 * Bài trên Firestore trong [ref] (`users/{uid}/lessons`). Lệnh ghi không chờ: Task của Firestore chỉ xong khi máy chủ xác nhận, mất mạng
 * thì chờ mãi, còn bộ nhớ đệm thì đổi ngay.
 *
 * Máy chủ từ chối đọc hoặc ghi thì gọi [onError], kèm bài nếu là lệnh [put]: Firestore sẽ bỏ bài đó khỏi bộ nhớ đệm nên nơi gọi phải giữ
 * lại. Đọc lỗi thì luồng [observe] phát danh sách rỗng (nếu chưa phát gì) rồi dừng, không ném lỗi, để màn hình đang gộp nhiều luồng vẫn
 * chạy.
 */
internal class CloudLessons(private val ref: CollectionReference, private val onError: (Throwable, MyLesson?) -> Unit) : LessonShelf {
    override fun observe(): Flow<List<MyLesson>> = callbackFlow {
        var sent = false
        val registration = ref.addSnapshotListener { snap, e ->
            if (e != null) {
                onError(e, null)
                if (!sent) trySend(emptyList())
                close()
            } else if (snap != null) {
                sent = true
                trySend(snap.documents)
            }
        }
        awaitClose { registration.remove() }
    }.conflate().map(::lessons).flowOn(Dispatchers.Default)

    override suspend fun local(): List<MyLesson> = try {
        lessons(ref.get(Source.CACHE).await().documents)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        emptyList()
    }

    override fun put(l: MyLesson) {
        ref.document(l.id).set(MyLessonDocs.toMap(l)).addOnFailureListener { onError(it, l) }
    }

    override fun putWords(l: MyLesson) {
        ref.document(l.id).update(MyLessonDocs.WORDS, MyLessonDocs.words(l)).addOnFailureListener {
            // bài đã bị xoá ở máy khác
            if ((it as? FirebaseFirestoreException)?.code != FirebaseFirestoreException.Code.NOT_FOUND) onError(it, null)
        }
    }

    override fun remove(id: String) {
        ref.document(id).delete().addOnFailureListener { onError(it, null) }
    }

    private fun lessons(docs: List<DocumentSnapshot>) = docs.mapNotNull { MyLessonDocs.lesson(it.id, it.data.orEmpty()) }
}
