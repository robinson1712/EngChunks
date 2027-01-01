package com.example.studyheros.work

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.studyheros.MainActivity
import com.example.studyheros.R
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.Settings
import com.example.studyheros.data.local.SettingsStore
import com.example.studyheros.data.repository.ReviewRepository
import com.example.studyheros.data.repository.VocabPickStore
import com.example.studyheros.data.local.ScheduleStore
import com.example.studyheros.data.repository.VocabRepository
import com.example.studyheros.domain.ForgettingCurve
import com.example.studyheros.domain.LockScreenVocab
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.domain.WordTrail
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Đổi từ trên màn hình khoá theo chu kỳ người dùng chọn; xong thì tự hẹn lần sau. */
// AI GỌI: WorkManager, đến giờ mà LockScreenNotifier.scheduleNext đã hẹn
// ĐỌC/GHI: qua LockScreenNotifier.showNext (ghi từ đang hiện vào SettingsStore)
class LockScreenWorker(private val context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // lỗi một lần cũng phải hẹn tiếp, không thì từ ngừng đổi hẳn
        try { LockScreenNotifier.showNext(context) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { Log.w("LockScreenWorker", "Chưa đổi được từ", e) }
        LockScreenNotifier.scheduleNext(context)
        return Result.success()
    }
}

/** Các nút trên thông báo và widget: hiện nghĩa, đã nhớ/chưa nhớ, từ khác. Bấm được ngay trên màn hình khoá. */
// AI GỌI: hệ thống, khi chạm nút trên thông báo hoặc widget (PendingIntent tạo ở LockScreenNotifier.action)
// ĐỌC/GHI: qua LockScreenNotifier; "Đã nhớ", "Chưa nhớ" ghi lịch ôn và XP
class LockScreenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val id = intent.getIntExtra(LockScreenNotifier.EXTRA_WORD, -1)
        val pending = goAsync() // đọc bộ từ trong database ở luồng nền
        AppScope.launch {
            try {
                when (intent.action) {
                    LockScreenNotifier.ACTION_REVEAL -> LockScreenNotifier.reveal(app, id)
                    LockScreenNotifier.ACTION_KNOWN -> LockScreenNotifier.answer(app, id, true)
                    LockScreenNotifier.ACTION_FORGOT -> LockScreenNotifier.answer(app, id, false)
                    else -> LockScreenNotifier.showNext(app)
                }
            } finally { pending.finish() }
        }
    }
}

/** Từ đang hiện trên màn hình khoá. [note] = nguồn từ và mức nhớ ước lượng. */
class LockWord(val entry: VocabEntry, val revealed: Boolean, val note: String)

/**
 * Học từ vựng trên màn hình khoá, qua thông báo công khai, widget ([VocabWidget]) và trang toàn màn hình ([LockPageService]); tất cả cùng hiện một từ.
 * Từ đã học thì hỏi trước, bấm "Hiện nghĩa" rồi tự chấm; từ mới thì hiện nghĩa luôn. Kết quả ghi vào lịch ôn như trong app.
 * Từ lấy theo nguồn người dùng chọn: app gợi ý ([ReviewMode.SMART]) hoặc từ tự chọn ([ReviewMode.PICKED]).
 */
// AI GỌI: LockScreenWorker, LockScreenReceiver, VocabWidget, LockScreenVocabViewModel, ProfileViewModel;
//         LockPageService mượn openApp
// ĐỌC/GHI: SettingsStore (cài đặt, từ đang hiện); đọc VocabRepository, ScheduleStore, VocabPickStore;
//          chấm thì ghi qua ReviewRepository (vocab_progress, progress, day_xp)
// LUẬT DÙNG (domain): LockScreenVocab (chọn từ, chu kỳ), WordTrail (vuốt lui, tới), ForgettingCurve (mức nhớ)
//
// NÚT TRONG THÔNG BÁO       | ACTION         | CHẠY GÌ (qua LockScreenReceiver)
// "Hiện nghĩa"              | ACTION_REVEAL  | reveal
// "Chưa nhớ" / "Đã nhớ"     | ACTION_FORGOT, ACTION_KNOWN | answer
// "Từ khác"                 | ACTION_NEXT    | showNext
// Chạm thân thông báo       | openApp        | mở MainActivity
object LockScreenNotifier {
    private const val CHANNEL = "lock_vocab"
    private const val ID = 2
    private const val WORK = "lock_vocab"
    const val ACTION_NEXT = "com.example.studyheros.LOCK_VOCAB_NEXT"
    const val ACTION_REVEAL = "com.example.studyheros.LOCK_VOCAB_REVEAL"
    const val ACTION_KNOWN = "com.example.studyheros.LOCK_VOCAB_KNOWN"
    const val ACTION_FORGOT = "com.example.studyheros.LOCK_VOCAB_FORGOT"
    const val EXTRA_WORD = "word_id"

    private val _word = MutableStateFlow<LockWord?>(null)
    /** Từ đang hiện, cho trang toàn màn hình. */
    val word: StateFlow<LockWord?> = _word.asStateFlow()

    /** Còn chỗ nào đang hiện từ không. */
    private fun active(context: Context, s: Settings) = s.lockVocabEnabled || s.lockPageEnabled || VocabWidget.placed(context)

    /** Các từ đã hiện, chỉ đọc/ghi trong [locked]. Giữ trong bộ nhớ: tiến trình khởi động lại thì vuốt lui ra từ mới. */
    private val trail = WordTrail()

    // bấm nút liên tiếp thì xử lý lần lượt
    private val mutex = Mutex()

    /** Đọc bộ từ là thao tác database chặn luồng nên luôn chạy ở luồng nền, dù gọi từ màn Hồ sơ. */
    private suspend fun locked(block: suspend () -> Unit) = withContext(Dispatchers.IO) { mutex.withLock { block() } }

    /** Áp dụng cài đặt: có thông báo, trang toàn màn hình hoặc widget thì hiện từ ngay và hẹn lần đổi từ kế tiếp, không có gì thì dừng. */
    suspend fun apply(context: Context) {
        val settings = SettingsStore(context).current()
        if (!settings.lockVocabEnabled) context.getSystemService(NotificationManager::class.java).cancel(ID)
        LockPageService.sync(context)
        scheduleNext(context)
        showNext(context.applicationContext)
    }

    /**
     * Hẹn lần đổi từ kế tiếp, tính đủ chu kỳ từ lúc này; không còn chỗ nào hiện từ thì huỷ.
     * Mỗi lần chỉ hẹn một việc chạy một lần, vì việc định kỳ của WorkManager không chạy dày hơn 15 phút.
     * Trong worker phải gọi sau cùng: REPLACE huỷ luôn worker đang chạy. Không nối tiếp bằng APPEND_OR_REPLACE như [ReminderWorker],
     * vì với chu kỳ 1 phút thì việc đã xong dồn lại hàng nghìn dòng trong database của WorkManager.
     */
    suspend fun scheduleNext(context: Context) {
        val wm = WorkManager.getInstance(context)
        val settings = SettingsStore(context).current()
        if (!active(context, settings)) { wm.cancelUniqueWork(WORK); return }
        val minutes = LockScreenVocab.normalize(settings.lockVocabMinutes).toLong()
        wm.enqueueUniqueWork(
            WORK, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<LockScreenWorker>().setInitialDelay(minutes, TimeUnit.MINUTES).build(),
        )
    }

    /** Chọn và hiện một từ mới (đổi từ định kỳ, "Từ khác" trên thông báo và widget, vừa đổi nguồn từ). */
    suspend fun showNext(context: Context) = locked { trail.forgetAhead(); move(context, forward = true) }

    /** Sang từ kế bên khi vuốt trên trang toàn màn hình: từ đã hiện ở phía đó, chưa có thì chọn từ mới. */
    suspend fun turn(context: Context, forward: Boolean) = locked { move(context, forward) }

    /** Vẽ lại từ đang hiện (widget vừa được thêm, máy vừa khởi động lại); chưa có từ nào thì chọn từ mới. */
    suspend fun refresh(context: Context) = locked {
        val word = current(context)
        if (word == null) pickNext(context) else render(context, word)
    }

    /** Hiện nghĩa của từ [id]; bỏ qua nếu từ đã đổi sang từ khác. */
    suspend fun reveal(context: Context, id: Int) = locked {
        val store = SettingsStore(context)
        if (store.current().lockVocabLastId == id) store.setLockVocabWord(id, revealed = true)
        current(context)?.let { render(context, it) }
    }

    /** Chấm từ [id] rồi sang từ tiếp theo. Bấm hai lần liền thì lần sau không tính vì từ đã đổi. */
    suspend fun answer(context: Context, id: Int, remembered: Boolean) = locked {
        val word = current(context)
        if (word == null || word.entry.id != id || !word.revealed) return@locked
        ReviewRepository(context).answer(ReviewItem(word.entry, ScheduleStore(context).all()[id]), remembered, today())
        move(context, forward = true)
    }

    private fun today() = LocalDate.now(XpStreak.VN)

    private suspend fun move(context: Context, forward: Boolean) {
        val settings = SettingsStore(context).current()
        if (!active(context, settings)) return
        // từ trong bài học tự tạo có thể đã bị xoá sau khi hiện
        val seen = trail.turn(settings.lockVocabLastId.takeIf { it >= 0 }, forward)?.takeIf { id -> VocabRepository.all(context).any { it.id == id } }
        if (seen == null) pickNext(context) else show(context, seen, ScheduleStore(context).all().keys)
    }

    private suspend fun pickNext(context: Context) {
        val settings = SettingsStore(context).current()
        if (!active(context, settings)) return
        val all = VocabRepository.all(context)
        val progress = ScheduleStore(context).all()
        val last = settings.lockVocabLastId.takeIf { it >= 0 }
        val word = picks(context, settings.lockVocabSource, all)?.let { LockScreenVocab.nextPicked(it, progress, today(), last) }
            ?: LockScreenVocab.next(all, progress, today(), last)
            ?: return
        show(context, word.id, progress.keys)
    }

    /** Hiện từ [id]; từ chưa học ([learned] không có) thì hiện nghĩa luôn. */
    private suspend fun show(context: Context, id: Int, learned: Set<Int>) {
        SettingsStore(context).setLockVocabWord(id, revealed = id !in learned)
        current(context)?.let { render(context, it) }
    }

    /** Các từ tự chọn khi nguồn là "từ mình chọn"; null = dùng từ app gợi ý (kể cả khi chưa chọn từ nào). */
    private suspend fun picks(context: Context, source: ReviewMode, all: List<VocabEntry>): List<VocabEntry>? {
        if (source != ReviewMode.PICKED) return null
        val ids = VocabPickStore(context).all().toSet()
        return all.filter { it.id in ids }.ifEmpty { null }
    }

    private suspend fun current(context: Context): LockWord? {
        val settings = SettingsStore(context).current()
        val entry = VocabRepository.all(context).firstOrNull { it.id == settings.lockVocabLastId } ?: return null
        val schedule = ScheduleStore(context).all()[entry.id]
        val picked = settings.lockVocabSource == ReviewMode.PICKED && entry.id in VocabPickStore(context).all()
        val source = if (picked) "Từ bạn chọn" else "App gợi ý"
        val memory = schedule?.let { "nhớ ~${ForgettingCurve.percent(it, today())}%" } ?: "từ mới"
        return LockWord(entry, settings.lockVocabRevealed, "$source · $memory")
    }

    private suspend fun render(context: Context, word: LockWord) {
        _word.value = word
        VocabWidget.update(context, word)
        if (SettingsStore(context).current().lockVocabEnabled && NotificationPermission.granted(context)) notify(context, word)
    }

    fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 10, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Hành động của một nút, gắn với từ đang hiện (mã yêu cầu = id từ, để nút của từ cũ không thành nút của từ mới). */
    fun action(context: Context, action: String, wordId: Int): PendingIntent = PendingIntent.getBroadcast(
        context, wordId, Intent(context, LockScreenReceiver::class.java).setAction(action).putExtra(EXTRA_WORD, wordId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun notify(context: Context, word: LockWord) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Từ vựng trên màn hình khoá", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Hiện một từ vựng trên màn hình khoá, đổi từ định kỳ"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        val id = word.entry.id
        val title = word.entry.word
        val text = if (word.revealed) word.entry.meaning else "Bạn còn nhớ nghĩa của từ này không?"
        val b = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text).setBigContentTitle(title))
            .setSubText(word.note)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setGroup(CHANNEL) // không để hệ thống gộp với thông báo nhắc học (gộp thì mất các nút)
            .setShowWhen(false)
            // [Chạm thân thông báo] -> mở app
            .setContentIntent(openApp(context))
        if (word.revealed) {
            // [Nút "Chưa nhớ" / "Đã nhớ"] -> answer(false / true); hiện khi đã mở nghĩa
            b.addAction(0, "Chưa nhớ", action(context, ACTION_FORGOT, id)).addAction(0, "Đã nhớ", action(context, ACTION_KNOWN, id))
        // [Nút "Hiện nghĩa"] -> reveal; hiện khi chưa mở nghĩa
        } else b.addAction(0, "Hiện nghĩa", action(context, ACTION_REVEAL, id))
        // [Nút "Từ khác"] -> showNext
        nm.notify(ID, b.addAction(0, "Từ khác", action(context, ACTION_NEXT, id)).build())
    }
}
