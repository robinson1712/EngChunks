package com.example.studyheros.data.local.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeckDatabaseTest {
    @get:Rule val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    private lateinit var db: AppDatabase

    @Before fun open() {
        db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, AppDatabase::class.java).build()
    }

    @After fun close() = db.close()

    private fun deck(owner: String, id: String, name: String = id) = DeckEntity(owner, id, name, 1)
    private fun card(owner: String, id: String, deckId: String, next: String = "2026-12-24", deleted: Boolean = false, at: Long = 1) =
        CardEntity(owner, id, id, "nghĩa", deckId, "", 0, next, false, at, deleted)

    // AC-35
    @Test fun migrateFrom4KeepsCardsAndPicksAndAddsEmptyDecks() {
        helper.createDatabase("migrate-test-4", 4).use { v4 ->
            v4.execSQL("INSERT INTO cards (owner, id, text, meaning, topicId, example, level, nextReview, mastered, updatedAt, deleted) VALUES ('u_a', 'c1', 'apple', 'táo', 'vocab', 'ex', 2, '2026-12-25', 0, 5, 0)")
            // tên cột thứ ba của vocab_picks không nằm trong chữ ký nên đọc từ schema
            val third = v4.query("PRAGMA table_info(vocab_picks)").use { c ->
                val names = mutableListOf<String>()
                while (c.moveToNext()) names += c.getString(1)
                names.single { it != "owner" && it != "vocabId" }
            }
            v4.execSQL("INSERT INTO vocab_picks (owner, vocabId, `$third`) VALUES ('u_a', 9, 1)")
        }
        val v5 = helper.runMigrationsAndValidate("migrate-test-4", 5, true)
        v5.query("SELECT text, meaning, example, level, nextReview, updatedAt FROM cards WHERE owner = 'u_a' AND id = 'c1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(listOf("apple", "táo", "ex", "2", "2026-12-25", "5"), (0..5).map { c.getString(it) })
        }
        v5.query("SELECT vocabId FROM vocab_picks WHERE owner = 'u_a'").use { c -> assertTrue(c.moveToFirst()); assertEquals(9, c.getInt(0)) }
        v5.query("SELECT COUNT(*) FROM decks").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
    }

    // AC-4, AC-39
    @Test fun deletingDeckAffectsOnlyThatDeckAndOwner() = runTest {
        val dao = db.user()
        dao.upsertDecks(listOf(deck("u_a", "deck-1"), deck("u_a", "deck-2"), deck("u_b", "deck-1")))
        dao.upsertCards(listOf(card("u_a", "c1", "deck-1"), card("u_a", "c2", "deck-1"), card("u_a", "c3", "deck-2"), card("u_b", "c4", "deck-1")))
        dao.markDeckDeleted("u_a", "deck-1", 9)
        dao.markDeckCardsDeleted("u_a", "deck-1", 9)
        assertEquals(listOf("deck-2"), dao.observeDecks("u_a").first().map { it.id })
        assertTrue(dao.cardsIn("u_a", "deck-1").isEmpty())
        assertTrue(dao.observeCardsIn("u_a", "deck-1").first().isEmpty())
        assertEquals(listOf("c3"), dao.cardsIn("u_a", "deck-2").map { it.id })
        assertEquals(listOf("c3"), dao.dueCards("u_a", "2026-12-28").map { it.id })
        assertEquals(listOf("deck-1"), dao.observeDecks("u_b").first().map { it.id })
        assertEquals(listOf("c4"), dao.cardsIn("u_b", "deck-1").map { it.id })
    }

    // AC-36
    @Test fun deletedDeckAndCardsAreKeptForSync() = runTest {
        val dao = db.user()
        dao.upsertDecks(listOf(deck("u_a", "deck-1")))
        dao.upsertCards(listOf(card("u_a", "c1", "deck-1")))
        dao.markDeckDeleted("u_a", "deck-1", 9)
        dao.markDeckCardsDeleted("u_a", "deck-1", 9)
        val d = dao.decksWithDeleted("u_a").single()
        assertTrue(d.deleted)
        assertEquals(9L, d.updatedAt)
        val c = dao.card("u_a", "c1")!!
        assertTrue(c.deleted)
        assertEquals(9L, c.updatedAt)
    }

    // AC-36
    @Test fun alreadyDeletedCardKeepsItsUpdatedAt() = runTest {
        val dao = db.user()
        dao.upsertCards(listOf(card("u_a", "c1", "deck-1", deleted = true, at = 3)))
        dao.markDeckCardsDeleted("u_a", "deck-1", 9)
        assertEquals(3L, dao.card("u_a", "c1")!!.updatedAt)
    }

    // AC-25, AC-30
    @Test fun newDeckCardsAreNotDue() = runTest {
        val dao = db.user()
        dao.upsertCards(listOf(card("u_a", "new", "deck-1", next = "9999-12-31"), card("u_a", "due", "deck-1")))
        assertEquals(listOf("due"), dao.dueCards("u_a", "2026-12-28").map { it.id })
    }

    // AC-4
    @Test fun observeDeckEmitsNullAfterDelete() = runTest {
        val dao = db.user()
        dao.upsertDecks(listOf(deck("u_a", "deck-1")))
        assertNotNull(dao.observeDeck("u_a", "deck-1").first())
        dao.markDeckDeleted("u_a", "deck-1", 9)
        assertNull(dao.observeDeck("u_a", "deck-1").first())
    }

    // AC-3
    @Test fun renameKeepsCardsAndSchedule() = runTest {
        val dao = db.user()
        val c = card("u_a", "c1", "deck-1")
        dao.upsertDecks(listOf(deck("u_a", "deck-1", "cũ")))
        dao.upsertCards(listOf(c))
        dao.renameDeck("u_a", "deck-1", "mới", 9)
        assertEquals(DeckEntity("u_a", "deck-1", "mới", 9), dao.observeDeck("u_a", "deck-1").first())
        assertEquals(listOf(c), dao.cardsIn("u_a", "deck-1"))
    }

    // AC-39
    @Test fun clearDecksRemovesOnlyOneOwner() = runTest {
        val dao = db.user()
        dao.upsertDecks(listOf(deck("guest", "deck-1"), deck("u_b", "deck-2")))
        dao.clearDecks("guest")
        assertTrue(dao.decksWithDeleted("guest").isEmpty())
        assertEquals(listOf("deck-2"), dao.decksWithDeleted("u_b").map { it.id })
    }
}
