package com.example.studyheros.data.remote

import com.example.studyheros.domain.AiUsage
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.time.LocalDate

/**
 * Đổi số lượt đã hỏi Gemini của tài khoản sang tài liệu Firestore `users/{uid}/usage/ai` và ngược lại. Tên trường khớp với
 * firebase/firestore.rules: `day` (chuỗi yyyy-MM-dd) và `used` (số nguyên).
 */
// AI GỌI: CloudAiUsage
object AiUsageDocs {
    /** Cả tài liệu của [u]. */
    fun toMap(u: AiUsage): Map<String, Any> = mapOf("day" to u.day.toString(), "used" to u.used.toLong())

    /** Số lượt trong tài liệu; null nếu chưa có tài liệu, thiếu trường, sai kiểu hoặc ngày không đọc được. Số từ Firestore về là Long. */
    fun usage(d: Map<String, Any?>?): AiUsage? {
        val day = (d?.get("day") as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
        val used = d["used"] as? Long ?: return null
        return AiUsage(day, used.toInt())
    }
}

/** Máy chủ từ chối một lần trừ lượt: máy khác vừa trừ trước, hoặc rules không cho. */
internal class TurnDenied(cause: Throwable? = null) : Exception(cause)

/**
 * Chạy [attempt] (một lần trừ lượt) và trả về kết quả của nó. [attempt] ném [TurnDenied] thì chạy lại, tối đa [CloudAiUsage.ATTEMPTS] lần
 * cả thảy; lỗi khác thì thôi ngay. Cả quá trình không quá [CloudAiUsage.TIMEOUT_MS]. Bị huỷ từ ngoài thì vẫn là huỷ, không đổi thành lỗi.
 * @throws IOException hết số lần thử, quá giờ hoặc [attempt] ném lỗi khác
 */
@Throws(IOException::class)
internal suspend fun confirmTurn(attempt: suspend () -> Boolean): Boolean =
    // withTimeoutOrNull chỉ trả null khi quá giờ của chính nó, huỷ từ ngoài (kể cả timeout của nơi gọi) vẫn đi tiếp
    withTimeoutOrNull(CloudAiUsage.TIMEOUT_MS) {
        var denied: TurnDenied? = null
        repeat(CloudAiUsage.ATTEMPTS) {
            try {
                return@withTimeoutOrNull attempt()
            } catch (e: TurnDenied) {
                denied = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw IOException("Không trừ được lượt", e)
            }
        }
        throw IOException("Máy chủ từ chối trừ lượt", denied)
    } ?: throw IOException("Trừ lượt quá giờ")

/**
 * Đếm lượt hỏi Gemini của một tài khoản trên Firestore, để mọi máy của tài khoản đó dùng chung [AiUsage.DAILY] lượt mỗi ngày (việc 103).
 * App tự kiểm tra và tự ghi; rules chỉ giữ cho con số không lùi lại và đúng ngày của máy chủ.
 */
// AI GỌI: PhraseRepository (người đã đăng nhập; khách thì dùng AiStore)
// ĐỌC/GHI: Firestore users/{uid}/usage/ai ở project chính
// LUẬT DÙNG (domain): AiUsage (đếm lượt trong ngày)
class CloudAiUsage(private val ref: DocumentReference) {
    /**
     * Trừ một lượt của ngày [today]; false (và không ghi gì) nếu đã hết lượt. Chỉ trả lời khi máy chủ đã xác nhận.
     * @throws IOException không trừ được: mất mạng, quá [TIMEOUT_MS], bị từ chối [ATTEMPTS] lần hoặc Firestore báo lỗi khác
     */
    @Throws(IOException::class)
    suspend fun takeTurn(today: LocalDate): Boolean = confirmTurn {
        try {
            // giao dịch luôn đọc và ghi trên máy chủ: mất mạng thì lỗi, không dùng bản đệm, không xếp hàng ghi sau
            ref.firestore.runTransaction { tx ->
                val next = (AiUsageDocs.usage(tx.get(ref).data) ?: AiUsage(today, 0)).take(today)
                if (next != null) tx.set(ref, AiUsageDocs.toMap(next))
                next != null
            }.await()
        } catch (e: FirebaseFirestoreException) {
            throw if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) TurnDenied(e) else e
        }
    }

    companion object {
        const val TIMEOUT_MS = 10_000L

        /** Số lần thử khi bị từ chối: hai máy trừ cùng lúc thì máy chậm hơn cũng bị rules từ chối, đọc lại rồi thử thì được. */
        const val ATTEMPTS = 3

        /** Bộ đếm của tài khoản [uid]. */
        fun of(db: FirebaseFirestore, uid: String): CloudAiUsage =
            CloudAiUsage(db.collection("users").document(uid).collection("usage").document("ai"))
    }
}
