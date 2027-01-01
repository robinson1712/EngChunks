package com.example.studyheros.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

/** Việc 107, AC-14. */
class TopicColumnsTest {
    // AC-14
    @Test fun phoneWidthsUseTwoColumns() {
        for (width in listOf(320, 360, 411)) assertEquals("$width", 2, topicColumns(width))
    }

    // AC-14
    @Test fun oneBelowTheLimitStillUsesTwoColumns() {
        assertEquals(2, topicColumns(599))
    }

    // AC-14
    @Test fun exactlySixHundredUsesFourColumns() {
        assertEquals(4, topicColumns(600))
    }

    // AC-14
    @Test fun widerScreensUseFourColumns() {
        for (width in listOf(601, 840, 1280)) assertEquals("$width", 4, topicColumns(width))
    }
}
