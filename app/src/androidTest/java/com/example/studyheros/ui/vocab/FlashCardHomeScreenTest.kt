package com.example.studyheros.ui.vocab

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.VocabProgressEntity
import com.example.studyheros.data.repository.VocabRepository
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.domain.XpStreak
import com.example.studyheros.ui.theme.StudyHerosTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Việc 106: bấm một cột của biểu đồ "Mức ghi nhớ" thì thấy các từ đang ở mức đó. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class FlashCardHomeScreenTest {
    @get:Rule val rule = createComposeRule()
    private val restoration by lazy { StateRestorationTester(rule) }
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dao by lazy { AppDatabase.get(context).user() }
    private val today = LocalDate.now(XpStreak.VN)
    private lateinit var words: List<VocabEntry>

    // chỉ chạy với khách: tài khoản đăng nhập sẽ đồng bộ dữ liệu test lên máy chủ
    @Before fun open() {
        runBlocking {
            assumeTrue(AccountStorage.owner(context) == AccountScope.GUEST_SUFFIX)
            dao.clearVocabProgress(AccountScope.GUEST_SUFFIX)
            words = VocabRepository.all(context).take(4)
            save(words[0], 0, today.plusDays(1))
            save(words[1], 0, today)
            save(words[2], 1, today.minusDays(2))
            save(words[3], 3, today.minusDays(10), mastered = true)
        }
        restoration.setContent { StudyHerosTheme { FlashCardHomeScreen(emptyList(), onBack = {}) } }
        rule.waitUntilAtLeastOneExists(hasText("Bấm vào cột để xem từ"))
    }

    @After fun cleanUp() = runBlocking<Unit> {
        if (AccountStorage.owner(context) == AccountScope.GUEST_SUFFIX) dao.clearVocabProgress(AccountScope.GUEST_SUFFIX)
    }

    private suspend fun save(w: VocabEntry, level: Int, next: LocalDate, mastered: Boolean = false) =
        dao.upsertVocabProgress(listOf(VocabProgressEntity(AccountScope.GUEST_SUFFIX, w.id, level, next.toString(), mastered, 1)))

    private fun column(name: String) = rule.onNode(hasClickAction() and hasText(name))
    private fun topOf(text: String) = rule.onNodeWithText(text).fetchSemanticsNode().positionInRoot.y

    @Test fun tappingAColumnListsOnlyItsWordsDueFirst() {
        column("LV1").performClick()
        rule.waitUntilAtLeastOneExists(hasText("LV1 · 2 từ"))
        for (w in words.take(2)) {
            rule.onNodeWithText(w.word).assertIsDisplayed()
            rule.onNodeWithText(w.meaning).assertIsDisplayed()
        }
        rule.onNodeWithText("Đến hạn hôm nay").assertIsDisplayed()
        rule.onNodeWithText("Ôn sau 1 ngày").assertIsDisplayed()
        assert(topOf(words[1].word) < topOf(words[0].word))
        rule.onNodeWithText(words[2].word).assertDoesNotExist()
        rule.onNodeWithText(words[3].word).assertDoesNotExist()
    }

    @Test fun backClosesTheListThenAnotherColumnOpens() {
        column("LV2").performClick()
        rule.waitUntilAtLeastOneExists(hasText("LV2 · 1 từ"))
        rule.onNodeWithText("Trễ 2 ngày").assertIsDisplayed()
        Espresso.pressBack()
        rule.waitUntilDoesNotExist(hasText("LV2 · 1 từ"))
        column("Nhớ sâu").performClick()
        rule.waitUntilAtLeastOneExists(hasText("Nhớ sâu · 1 từ"))
        rule.onNodeWithText("Ôn sau 50 ngày").assertIsDisplayed()
    }

    @Test fun rotatingKeepsTheListOpen() {
        column("LV1").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitUntilAtLeastOneExists(hasText("LV1 · 2 từ"))
        restoration.emulateSavedInstanceStateRestore()
        rule.waitUntilAtLeastOneExists(hasText("LV1 · 2 từ"))
    }

    @Test fun emptyColumnCannotBeTapped() {
        column("LV3").assertIsNotEnabled()
        column("LV4").assertIsNotEnabled()
    }
}
