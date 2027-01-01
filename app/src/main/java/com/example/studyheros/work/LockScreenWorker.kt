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
import androidx.core.net.toUri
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
import com.example.studyheros.domain.LockSpot
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.ShownWord
import com.example.studyheros.domain.SpacedRepetition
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
// ĐỌC/GHI: qua LockScreenNotifier.rotate (ghi từ đang hiện của từng chỗ vào SettingsStore)
class LockScreenWorker(private val context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // lỗi một lần cũng phải hẹn tiếp, không thì từ ngừng đổi hẳn
        try { LockScreenNotifier.rotate(context) }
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
        val spot = LockSpot.of(intent.getStringExtra(LockScreenNotifier.EXTRA_SPOT))
        val pending = goAsync() // đọc bộ từ trong database ở luồng nền
        AppScope.launch {
            try {
                // nút còn sót từ bản cũ không ghi chỗ nào: không đoán, chỉ vẽ lại để có nút mới
                if (spot == null) LockScreenNotifier.sync(app) else when (intent.action) {
                    LockScreenNotifier.ACTION_REVEAL -> LockScreenNotifier.reveal(app, spot, id)
                    LockScreenNotifier.ACTION_KNOWN -> LockScreenNotifier.answer(app, spot, id, true)
                    LockScreenNotifier.ACTION_FORGOT -> LockScreenNotifier.answer(app, spot, id, false)
                    else -> LockScreenNotifier.showNext(app, spot)
                }
            } finally { pending.finish() }
        }
    }
}

/** Từ đang hiện ở một chỗ. [note] = nguồn từ và mức nhớ ước lượng. */
class LockWord(val entry: VocabEntry, val revealed: Boolean, val note: String)

/**
 * Học từ vựng ngoài app, qua thông báo công khai, widget ([VocabWidget]) và trang toàn màn hình ([LockPageService]);
 * mỗi chỗ ([LockSpot]) giữ một từ riêng, tránh từ chỗ khác đang hiện.
 * Từ đã học thì hỏi trước, bấm "Hiện nghĩa" rồi tự chấm; từ mới thì hiện nghĩa luôn. Kết quả ghi vào lịch ôn như trong app.
 * Từ lấy theo nguồn người dùng chọn: app gợi ý ([ReviewMode.SMART]) hoặc từ tự chọn ([ReviewMode.PICKED]).
 */
// AI GỌI: LockScreenWorker, LockScreenReceiver, VocabWidget, LockScreenVocabViewModel, ProfileViewModel,
//         BootReceiver; LockPageService mượn openApp
// ĐỌC/GHI: SettingsStore (cài đặt, từ đang hiện của từng chỗ); đọc VocabRepository, ScheduleStore, VocabPickStore;
//          chấm thì ghi qua ReviewRepository (vocab_progress, progress, day_xp)
// LUẬT DÙNG (domain): LockScreenVocab (chọn từ, đổi cùng lượt, chu kỳ), WordTrail (vuốt lui, tới), ForgettingCurve (mức nhớ)
//
// NÚT TRONG THÔNG BÁO       | ACTION         | CHẠY GÌ (qua LockScreenReceiver, chỉ đổi chỗ được bấm)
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
    const val EXTRA_SPOT = "spot"

    private val _word = MutableStateFlow<LockWord?>(null)
    /** Từ đang hiện trên trang toàn màn hình. */
    val word: StateFlow<LockWord?> = _word.asStateFlow()

    /** Các chỗ đang bật. */
    private fun enabled(context: Context, s: Settings): List<LockSpot> = LockSpot.entries.filter {
        when (it) {
            LockSpot.NOTICE -> s.lockVocabEnabled
            LockSpot.WIDGET -> VocabWidget.placed(context)
            LockSpot.PAGE -> s.lockPageEnabled
        }
    }

    /** Các từ trang toàn màn hình đã hiện, chỉ đọc/ghi trong [locked]. Giữ trong bộ nhớ: tiến trình khởi động lại thì vuốt lui ra từ mới. */
    private val trail = WordTrail()

    // bấm nút liên tiếp thì xử lý lần lượt; Mutex không lồng được nên hàm private bên dưới không gọi lại locked
    private val mutex = Mutex()

    /** Đọc bộ từ là thao tác database chặn luồng nên luôn chạy ở luồng nền, dù gọi từ màn Hồ sơ. */
    private suspend fun locked(block: suspend () -> Unit) = withContext(Dispatchers.IO) { mutex.withLock { block() } }

    /** Chạy [block] khi [spot] còn bật: nút còn sót của chỗ đã tắt thì bỏ qua. */
    private suspend fun lockedAt(context: Context, spot: LockSpot, block: suspend () -> Unit) = locked {
        if (spot in enabled(context, SettingsStore(context).current())) block()
    }

    /** Vừa đổi chu kỳ hoặc nguồn từ: tính lại lịch từ lúc này và đổi từ ở mọi chỗ đang bật. */
    suspend fun apply(context: Context) {
        scheduleNext(context)
        rotate(context)
    }

    /**
     * Khớp các chỗ hiện từ với cài đặt (bật/tắt, cấp quyền, đặt/gỡ widget): chỗ đã tắt thì bỏ từ, chỗ đang bật giữ nguyên từ
     * đang có, chỗ chưa có từ thì chọn. Lịch đổi từ đang chạy không bị dời.
     */
    suspend fun sync(context: Context) {
        LockPageService.sync(context)
        locked {
            val store = SettingsStore(context)
            val settings = store.current()
            if (!settings.lockVocabEnabled) context.getSystemService(NotificationManager::class.java).cancel(ID)
            val spots = enabled(context, settings)
            LockSpot.entries.filter { it !in spots }.forEach { store.setShownWord(it, null) }
            if (LockSpot.PAGE !in spots) _word.value = null
            spots.forEach { keepOrPick(context, it) }
        }
        scheduleNext(context, ExistingWorkPolicy.KEEP)
    }

    /**
     * Hẹn lần đổi từ kế tiếp, tính đủ chu kỳ từ lúc này; không còn chỗ nào hiện từ thì huỷ.
     * Mỗi lần chỉ hẹn một việc chạy một lần, vì việc định kỳ của WorkManager không chạy dày hơn 15 phút.
     * Trong worker phải gọi sau cùng: REPLACE huỷ luôn worker đang chạy. Không nối tiếp bằng APPEND_OR_REPLACE như [ReminderWorker],
     * vì với chu kỳ 1 phút thì việc đã xong dồn lại hàng nghìn dòng trong database của WorkManager.
     */
    suspend fun scheduleNext(context: Context, policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE) {
        val wm = WorkManager.getInstance(context)
        val settings = SettingsStore(context).current()
        if (enabled(context, settings).isEmpty()) { wm.cancelUniqueWork(WORK); return }
        val minutes = LockScreenVocab.normalize(settings.lockVocabMinutes).toLong()
        wm.enqueueUniqueWork(WORK, policy, OneTimeWorkRequestBuilder<LockScreenWorker>().setInitialDelay(minutes, TimeUnit.MINUTES).build())
    }

    /** Đổi từ ở mọi chỗ đang bật trong cùng một lượt (hết chu kỳ, vừa đổi cài đặt). */
    suspend fun rotate(context: Context) = locked {
        val settings = SettingsStore(context).current()
        val spots = enabled(context, settings)
        if (spots.isEmpty()) return@locked
        val shown = settings.shownWords.filterKeys { it in spots }.mapValues { it.value.id }
        val pick = picker(context, settings.lockVocabSource, VocabRepository.all(context), ScheduleStore(context).all())
        val next = LockScreenVocab.rotate(spots, shown, pick)
        val oldPage = shown[LockSpot.PAGE]
        if (oldPage != null && next[LockSpot.PAGE] != null) {
            // để vuốt lui trên trang còn gặp lại từ vừa bị đổi
            trail.forgetAhead()
            if (next[LockSpot.PAGE] != oldPage) trail.turn(oldPage, forward = true)
        }
        next.forEach { (spot, id) -> show(context, spot, id) }
    }

    /** "Từ khác" trên thông báo và widget: đổi từ ở riêng [spot], không chấm. */
    suspend fun showNext(context: Context, spot: LockSpot) = lockedAt(context, spot) {
        if (spot == LockSpot.PAGE) trail.forgetAhead()
        move(context, spot)
    }

    /** Sang từ kế bên khi vuốt trên trang toàn màn hình: từ đã hiện ở phía đó, chưa có thì chọn từ mới. */
    suspend fun turn(context: Context, forward: Boolean) = lockedAt(context, LockSpot.PAGE) { move(context, LockSpot.PAGE, forward) }

    /** Vẽ lại từ đang hiện ở [spot] (widget vừa được thêm, trang được mở lại); chưa có từ hoặc từ đã bị xoá thì chọn từ mới. */
    suspend fun refresh(context: Context, spot: LockSpot) = lockedAt(context, spot) {
        val word = current(context, spot)
        if (word == null) pickNext(context, spot) else render(context, spot, word)
    }

    /** Hiện nghĩa của từ [id] ở [spot]; bỏ qua nếu chỗ đó đã đổi sang từ khác. */
    suspend fun reveal(context: Context, spot: LockSpot, id: Int) = lockedAt(context, spot) {
        val store = SettingsStore(context)
        if (store.current().shownWords[spot]?.id == id) store.setShownWord(spot, ShownWord(id, revealed = true))
        val word = current(context, spot)
        if (word == null) pickNext(context, spot) else render(context, spot, word)
    }

    /** Chấm từ [id] ở [spot] rồi sang từ tiếp theo. Bấm hai lần liền thì lần sau không tính vì từ đã đổi hoặc nghĩa đã ẩn lại. */
    suspend fun answer(context: Context, spot: LockSpot, id: Int, remembered: Boolean) = lockedAt(context, spot) {
        val word = current(context, spot)
        when {
            word == null -> pickNext(context, spot) // từ đã bị xoá
            word.entry.id != id || !word.revealed -> render(context, spot, word)
            else -> {
                ReviewRepository(context).answer(ReviewItem(word.entry, ScheduleStore(context).all()[id]), remembered, today())
                move(context, spot)
            }
        }
    }

    private fun today() = LocalDate.now(XpStreak.VN)

    /** Các từ đang hiện ở những chỗ đang bật khác [spot]. */
    private fun held(context: Context, s: Settings, spot: LockSpot): Set<Int> =
        enabled(context, s).filter { it != spot }.mapNotNull { s.shownWords[it]?.id }.toSet()

    /** Đổi từ ở [spot]. Chỉ trang toàn màn hình đi theo danh sách từ đã xem; [forward] = false là vuốt lui. */
    private suspend fun move(context: Context, spot: LockSpot, forward: Boolean = true) {
        if (spot != LockSpot.PAGE) return pickNext(context, spot)
        val settings = SettingsStore(context).current()
        val old = settings.shownWords[spot]?.id
        val held = held(context, settings, spot)
        // từ trong bài học tự tạo có thể đã bị xoá sau khi hiện
        val exists = VocabRepository.all(context).mapTo(HashSet()) { it.id }
        val seen = trail.turn(old, forward) { it != old && it !in held && it in exists }
        if (seen == null) pickNext(context, spot) else show(context, spot, seen)
    }

    private suspend fun pickNext(context: Context, spot: LockSpot) {
        val settings = SettingsStore(context).current()
        val pick = picker(context, settings.lockVocabSource, VocabRepository.all(context), ScheduleStore(context).all())
        val id = pick(settings.shownWords[spot]?.id, held(context, settings, spot)) ?: return
        show(context, spot, id)
    }

    /** Vẽ lại y nguyên từ đang có; chỉ chọn từ khác khi chưa có từ, hoặc từ đó trùng chỗ khác mà vẫn còn từ trống. */
    private suspend fun keepOrPick(context: Context, spot: LockSpot) {
        val word = current(context, spot) ?: return pickNext(context, spot)
        val settings = SettingsStore(context).current()
        val held = held(context, settings, spot)
        if (word.entry.id in held) {
            val pick = picker(context, settings.lockVocabSource, VocabRepository.all(context), ScheduleStore(context).all())
            val id = pick(word.entry.id, held)
            if (id != null && id !in held) return show(context, spot, id)
        }
        render(context, spot, word)
    }

    /** Hàm chọn từ theo nguồn đang dùng: (từ vừa hiện, từ chỗ khác đang giữ) -> id từ mới. */
    private suspend fun picker(
        context: Context, source: ReviewMode, all: List<VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>,
    ): (Int?, Set<Int>) -> Int? {
        val picks = picks(context, source, all)
        val today = today()
        return { last, taken ->
            val word = if (picks != null) LockScreenVocab.nextPicked(picks, progress, today, last, taken)
            else LockScreenVocab.next(all, progress, today, last, taken)
            word?.id
        }
    }

    /** Hiện từ [id] ở [spot]; từ chưa học thì hiện nghĩa luôn. */
    private suspend fun show(context: Context, spot: LockSpot, id: Int) {
        SettingsStore(context).setShownWord(spot, ShownWord(id, revealed = id !in ScheduleStore(context).all()))
        current(context, spot)?.let { render(context, spot, it) }
    }

    /** Các từ tự chọn khi nguồn là "từ mình chọn"; null = dùng từ app gợi ý (kể cả khi chưa chọn từ nào). */
    private suspend fun picks(context: Context, source: ReviewMode, all: List<VocabEntry>): List<VocabEntry>? {
        if (source != ReviewMode.PICKED) return null
        val ids = VocabPickStore(context).all().toSet()
        return all.filter { it.id in ids }.ifEmpty { null }
    }

    private suspend fun current(context: Context, spot: LockSpot): LockWord? {
        val settings = SettingsStore(context).current()
        val shown = settings.shownWords[spot] ?: return null
        val entry = VocabRepository.all(context).firstOrNull { it.id == shown.id } ?: return null
        val schedule = ScheduleStore(context).all()[entry.id]
        val picked = settings.lockVocabSource == ReviewMode.PICKED && entry.id in VocabPickStore(context).all()
        val source = if (picked) "Từ bạn chọn" else "App gợi ý"
        val memory = schedule?.let { "nhớ ~${ForgettingCurve.percent(it, today())}%" } ?: "từ mới"
        return LockWord(entry, shown.revealed, "$source · $memory")
    }

    private fun render(context: Context, spot: LockSpot, word: LockWord) {
        when (spot) {
            LockSpot.NOTICE -> if (NotificationPermission.granted(context)) notify(context, word)
            LockSpot.WIDGET -> VocabWidget.update(context, word)
            LockSpot.PAGE -> _word.value = word
        }
    }

    fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 10, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /**
     * Hành động của một nút ở [spot], gắn với từ đang hiện (mã yêu cầu = id từ, để nút của từ cũ không thành nút của từ mới).
     * Extra không phân biệt được hai PendingIntent nên chỗ và từ còn nằm trong data: hai chỗ trùng từ không đè nút của nhau.
     */
    fun action(context: Context, spot: LockSpot, action: String, wordId: Int): PendingIntent = PendingIntent.getBroadcast(
        context, wordId,
        Intent(context, LockScreenReceiver::class.java).setAction(action).setData("studyheros://lock/${spot.name}/$wordId".toUri())
            .putExtra(EXTRA_WORD, wordId).putExtra(EXTRA_SPOT, spot.name),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun notify(context: Context, word: LockWord) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Từ vựng trên thanh thông báo", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Hiện một từ vựng trên thanh thông báo, đổi từ định kỳ"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        val id = word.entry.id
        fun click(action: String) = action(context, LockSpot.NOTICE, action, id)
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
            b.addAction(0, "Chưa nhớ", click(ACTION_FORGOT)).addAction(0, "Đã nhớ", click(ACTION_KNOWN))
        // [Nút "Hiện nghĩa"] -> reveal; hiện khi chưa mở nghĩa
        } else b.addAction(0, "Hiện nghĩa", click(ACTION_REVEAL))
        // [Nút "Từ khác"] -> showNext
        nm.notify(ID, b.addAction(0, "Từ khác", click(ACTION_NEXT)).build())
    }
}
