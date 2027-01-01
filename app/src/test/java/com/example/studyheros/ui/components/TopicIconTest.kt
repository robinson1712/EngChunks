package com.example.studyheros.ui.components

import com.example.studyheros.R
import com.example.studyheros.data.local.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Việc 107, AC-2. */
class TopicIconTest {
    private val table = listOf(
        "💼" to R.drawable.sym_work,
        "🏡" to R.drawable.sym_cottage,
        "🎧" to R.drawable.sym_headphones,
        "👨‍👩‍👧" to R.drawable.sym_family_restroom,
        "✈" to R.drawable.sym_flight,
        "🍜" to R.drawable.sym_restaurant,
        "💪" to R.drawable.sym_fitness_center,
        "📱" to R.drawable.sym_smartphone,
        "🛍" to R.drawable.sym_shopping_bag,
        "🌦" to R.drawable.sym_partly_cloudy_day,
        "📘" to R.drawable.sym_menu_book,
        "📝" to R.drawable.sym_edit_note,
    )

    // AC-2
    @Test fun everyListedEmojiMapsToItsIcon() {
        for ((emoji, icon) in table) assertEquals(emoji, icon, topicIcon(emoji))
    }

    // AC-2
    @Test fun sampleTopicsHaveTenDifferentIcons() {
        val icons = SeedData.topics.map { topicIcon(it.emoji) }
        assertEquals(10, icons.size)
        assertEquals(10, icons.filterNotNull().distinct().size)
    }

    // AC-2
    @Test fun variationSelectorDoesNotChangeTheIcon() {
        for ((emoji, icon) in table) assertEquals(emoji, icon, topicIcon(emoji + "\uFE0F"))
    }

    // AC-2
    @Test fun surroundingSpacesAreIgnored() {
        for ((emoji, icon) in table) {
            assertEquals(emoji, icon, topicIcon("  $emoji  "))
            assertEquals(emoji, icon, topicIcon(" $emoji\uFE0F "))
        }
    }

    // AC-2
    @Test fun emptyStringHasNoIcon() {
        assertNull(topicIcon(""))
        assertNull(topicIcon("   "))
        assertNull(topicIcon("\uFE0F"))
    }

    // AC-2
    @Test fun unknownTextHasNoIcon() {
        assertNull(topicIcon("🚀"))
        assertNull(topicIcon("A"))
        assertNull(topicIcon("12"))
    }

    // AC-2: chỉ một phần của emoji gia đình thì là emoji khác
    @Test fun partOfTheFamilyEmojiHasNoIcon() {
        assertNull(topicIcon("👨"))
    }

    // AC-2: hai emoji liền nhau không có trong bảng
    @Test fun twoListedEmojiTogetherHaveNoIcon() {
        assertNull(topicIcon("💼💼"))
    }
}
