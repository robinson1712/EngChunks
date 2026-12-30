package com.example.studyheros.ui

import com.example.studyheros.domain.StudyMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeckRouteTest {
    private val none: (String) -> Boolean = { false }
    private val id = "deck-550e8400-e29b-41d4-a716-446655440000"
    private val screens = listOf(Screen.Decks, Screen.DeckDetail(id)) + StudyMode.entries.map { Screen.DeckStudy(id, it) }

    // AC-24
    @Test fun man_bo_the_giu_nguyen_qua_route() {
        screens.forEach { assertEquals(it, screenFromRoute(it.route(), none)) }
    }

    // AC-24
    @Test fun man_bo_the_khong_luu_nhu_bai_hoc() {
        screens.forEach { assertNull(it.encode()) }
    }
}
