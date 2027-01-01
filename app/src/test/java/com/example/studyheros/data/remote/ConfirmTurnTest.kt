package com.example.studyheros.data.remote

import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mã AC trong file này là của việc 103. */
@OptIn(ExperimentalCoroutinesApi::class)
class ConfirmTurnTest {
    private var runs = 0

    /** Chạy confirmTurn và trả về lỗi nó ném ra (null nếu không ném). */
    private suspend fun failureOf(attempt: suspend () -> Boolean): Throwable? =
        runCatching { confirmTurn(attempt) }.exceptionOrNull()

    private fun assertIOException(e: Throwable?) = assertTrue("ném $e", e is IOException)

    // AC-1
    @Test fun trueIsReturnedAfterOneRun() = runTest {
        assertEquals(true, confirmTurn { runs++; true })
        assertEquals(1, runs)
    }

    // AC-3: hết lượt không phải là bị từ chối, không thử lại
    @Test fun falseIsReturnedAfterOneRun() = runTest {
        assertEquals(false, confirmTurn { runs++; false })
        assertEquals(1, runs)
    }

    // AC-6
    @Test fun oneDenialIsRetried() = runTest {
        assertEquals(true, confirmTurn { if (++runs == 1) throw TurnDenied(); true })
        assertEquals(2, runs)
    }

    // AC-6: lần thứ ba là lần cuối được phép
    @Test fun twoDenialsThenSuccessOnTheThirdRun() = runTest {
        assertEquals(true, confirmTurn { if (++runs <= 2) throw TurnDenied(); true })
        assertEquals(3, runs)
    }

    // AC-5, AC-6: thua lượt 30 thì đọc lại và thấy hết lượt
    @Test fun falseAfterADenialIsReturned() = runTest {
        assertEquals(false, confirmTurn { if (++runs == 1) throw TurnDenied(); false })
        assertEquals(2, runs)
    }

    // AC-6, AC-12
    @Test fun threeDenialsFailWithIOExceptionAfterExactlyThreeRuns() = runTest {
        assertIOException(failureOf { runs++; throw TurnDenied() })
        assertEquals(3, runs)
    }

    // AC-12
    @Test fun ioErrorFailsAtOnceWithoutRetry() = runTest {
        assertIOException(failureOf { runs++; throw IOException("mất mạng") })
        assertEquals(1, runs)
    }

    // AC-12: lỗi khác không được lọt ra ngoài làm app văng
    @Test fun otherErrorBecomesIOExceptionWithoutRetry() = runTest {
        assertIOException(failureOf { runs++; throw IllegalStateException("lỗi khác") })
        assertEquals(1, runs)
    }

    // AC-12
    @Test fun otherErrorAfterADenialStopsRetrying() = runTest {
        assertIOException(failureOf {
            if (++runs == 1) throw TurnDenied()
            throw IllegalStateException("lỗi khác")
        })
        assertEquals(2, runs)
    }

    // AC-12
    @Test fun hangingAttemptFailsAfterExactlyTenSeconds() = runTest {
        assertIOException(failureOf { runs++; awaitCancellation() })
        assertEquals(10_000L, currentTime)
        assertEquals(1, runs)
    }

    // AC-12: 10 giây tính cả các lần thử lại (4 + 4 + phần dở của lần ba)
    @Test fun retriesShareTheSameTenSeconds() = runTest {
        assertIOException(failureOf { runs++; delay(4_000); throw TurnDenied() })
        assertEquals(10_000L, currentTime)
        assertEquals(3, runs)
    }

    // AC-12: lần thử lại treo thì chỉ được phần thời gian còn lại
    @Test fun hangingRetryGetsOnlyTheRemainingTime() = runTest {
        assertIOException(failureOf {
            if (++runs == 1) {
                delay(7_000)
                throw TurnDenied()
            }
            awaitCancellation()
        })
        assertEquals(10_000L, currentTime)
        assertEquals(2, runs)
    }

    // AC-12
    @Test fun answerJustBeforeTenSecondsIsAccepted() = runTest {
        assertEquals(true, confirmTurn { delay(9_999); true })
        assertEquals(9_999L, currentTime)
    }

    // AC-12
    @Test fun retryThatFinishesJustBeforeTenSecondsIsAccepted() = runTest {
        val result = confirmTurn {
            if (++runs == 1) {
                delay(5_000)
                throw TurnDenied()
            }
            delay(4_999)
            true
        }
        assertEquals(true, result)
        assertEquals(2, runs)
    }

    // AC-12: quá giới hạn 1 ms
    @Test fun answerJustAfterTenSecondsIsRejected() = runTest {
        assertIOException(failureOf { delay(10_001); true })
    }

    // AC-13
    @Test fun cancellingWhileWaitingStaysACancellation() = runTest {
        val turn = async { confirmTurn { runs++; awaitCancellation() } }
        runCurrent()
        assertEquals(1, runs)
        turn.cancel()
        advanceUntilIdle()
        assertTrue(turn.isCancelled)
        val e = runCatching { turn.await() }.exceptionOrNull()
        assertTrue("ném $e", e is kotlin.coroutines.cancellation.CancellationException)
        assertEquals(1, runs)
    }

    // AC-13: huỷ thì không có kết quả nào (không true, không IOException) để mà gửi hay báo lỗi
    @Test fun cancelledTurnNeitherReturnsNorFailsWithIOException() = runTest {
        var returned = false
        var failedWithIo = false
        val job = launch {
            try {
                confirmTurn { runs++; awaitCancellation() }
                returned = true
            } catch (e: IOException) {
                failedWithIo = true
            }
        }
        advanceTimeBy(3_000)
        runCurrent()
        job.cancel()
        advanceUntilIdle()
        assertFalse(returned)
        assertFalse(failedWithIo)
        assertEquals(1, runs)
    }

    // AC-13: huỷ ở lần thử lại cũng không chạy thêm lần nào
    @Test fun cancellingDuringARetryStopsRetrying() = runTest {
        val secondStarted = CompletableDeferred<Unit>()
        var failedWithIo = false
        val job = launch {
            try {
                confirmTurn {
                    if (++runs == 1) throw TurnDenied()
                    secondStarted.complete(Unit)
                    awaitCancellation()
                }
            } catch (e: IOException) {
                failedWithIo = true
            }
        }
        secondStarted.await()
        job.cancel()
        advanceUntilIdle()
        assertTrue(job.isCancelled)
        assertFalse(failedWithIo)
        assertEquals(2, runs)
    }
}
