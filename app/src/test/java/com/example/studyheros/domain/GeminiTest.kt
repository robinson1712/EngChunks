package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/** Mã AC trong file này là của việc 93. */
class GeminiTest {
    private fun assertReads(expected: GeminiReply, vararg messages: String?) {
        for (message in messages) {
            assertEquals("'$message'", expected, GeminiReply.ofServerError(message))
        }
    }

    // AC-21
    @Test fun enforcedAppCheckIsNotVerified() = assertReads(
        GeminiReply.NotVerified,
        "PERMISSION_DENIED: To access this model, you must enforce Firebase App Check. Learn more: https://firebase.google.com/docs/ai-logic/app-check",
    )

    // AC-21
    @Test fun invalidAppCheckTokenIsNotVerified() = assertReads(
        GeminiReply.NotVerified,
        "Firebase App Check token is invalid.",
    )

    // AC-21
    @Test fun appCheckIsRecognisedInAnyLetterCase() = assertReads(
        GeminiReply.NotVerified,
        "app check token is invalid",
        "APP CHECK TOKEN IS INVALID",
        "App check failed",
    )

    // AC-22
    @Test fun exceededQuotaIsNoQuota() = assertReads(
        GeminiReply.NoQuota,
        "You exceeded your current quota, please check your plan and billing details",
    )

    // AC-22
    @Test fun exhaustedResourceIsNoQuota() = assertReads(
        GeminiReply.NoQuota,
        "Resource exhausted, please try again later.",
    )

    // AC-22
    @Test fun quotaAndExhaustedAreRecognisedInAnyLetterCase() = assertReads(
        GeminiReply.NoQuota,
        "QUOTA EXCEEDED",
        "Quota limit reached",
        "RESOURCE_EXHAUSTED",
        "Exhausted",
    )

    // AC-22: AI Logic chưa bật
    @Test fun missingAiLogicConfigIsFailed() = assertReads(
        GeminiReply.Failed,
        "Firebase AI Logic genai config not found",
    )

    // AC-21: từ chối mà không nhắc App Check thì dùng câu chung
    @Test fun otherRefusalsAreFailed() = assertReads(
        GeminiReply.Failed,
        "PERMISSION_DENIED: The caller does not have permission.",
        "Requests to this API firebasevertexai.googleapis.com are blocked.",
    )

    // AC-22
    @Test fun missingOrUnknownMessageIsFailed() = assertReads(
        GeminiReply.Failed,
        null,
        "",
        "   ",
        "Something went wrong",
    )
}
