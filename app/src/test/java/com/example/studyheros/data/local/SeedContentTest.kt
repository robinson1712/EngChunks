package com.example.studyheros.data.local

import com.example.studyheros.domain.FillBlankState
import com.example.studyheros.domain.FullPractice
import com.example.studyheros.domain.LessonValidator
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.VocabIds
import org.junit.Assert.assertEquals
import org.junit.Test

/** Dữ liệu mẫu của việc 89. Danh sách lỗi rỗng = đạt; khi đỏ thì thông báo ghi id cụm hoặc bài. */
class SeedContentTest {
    private val prefixes = listOf("w", "h", "f", "fa", "tr", "fo", "he", "te", "sh", "we")
    private val chunks = SeedData.chunks
    private val questions = SeedData.questions
    private val byId = chunks.associateBy { it.id }

    private fun ids(numbers: IntRange) = prefixes.flatMap { p -> numbers.map { "$p$it" } }.toSet()

    private fun none(bad: List<String>) = assertEquals(emptyList<String>(), bad)

    // AC-1
    @Test fun thereAreTenTopicsWithTheTenLessonsOfTheirPrefix() {
        assertEquals(10, SeedData.topics.size)
        assertEquals(10, SeedData.topics.map { it.id }.toSet().size)
        assertEquals(100, questions.size)
        assertEquals(prefixes.flatMap { p -> (1..10).map { "$p-$it" } }.toSet(), questions.map { it.id }.toSet())
        none(SeedData.topics.filter { t -> questions.count { it.topicId == t.id } != 10 }.map { "chủ đề ${it.id}" })
    }

    // AC-1
    @Test fun everyLessonHasExactlyTenDifferentChunks() {
        none(questions.filter { it.chunkIds.size != 10 || it.chunkIds.toSet().size != 10 }.map { "${it.id}: ${it.chunkIds}" })
    }

    // AC-1
    @Test fun thereAreAThousandChunksWithTheExpectedIds() {
        assertEquals(1000, chunks.size)
        none(chunks.groupBy { it.id }.filterValues { it.size > 1 }.keys.toList())
        assertEquals(ids(1..100), byId.keys)
    }

    // AC-1
    @Test fun noChunkIsInTwoLessonsAndNoneIsLeftOut() {
        val owners = questions.flatMap { q -> q.chunkIds.map { it to q.id } }.groupBy({ it.first }, { it.second })
        none(owners.filterValues { it.size > 1 }.map { "${it.key} nằm ở ${it.value}" })
        none((byId.keys - owners.keys).map { "$it không thuộc bài nào" })
        none((owners.keys - byId.keys).map { "$it không có trong danh sách cụm" })
    }

    // AC-1
    @Test fun everyChunkBelongsToTheTopicOfItsLesson() {
        none(questions.flatMap { q -> q.chunkIds.filter { byId[it]?.topicId != q.topicId }.map { "${q.id}: $it" } })
    }

    // AC-2: phần "giữ nguyên nội dung" kiểm tay, unit test không có bản cũ để so
    @Test fun theTwoHundredOldChunkIdsStillExist() {
        none((ids(1..20) - byId.keys).toList())
    }

    // AC-2
    @Test fun everyLessonHasTwoOldAndEightNewChunksOfItsPrefix() {
        val bad = questions.mapNotNull { q ->
            val prefix = q.id.substringBefore('-')
            val numbers = q.chunkIds.map { id -> id.takeIf { it.startsWith(prefix) }?.removePrefix(prefix)?.toIntOrNull() }
            val old = numbers.count { it != null && it in 1..20 }
            val new = numbers.count { it != null && it in 21..100 }
            if (old == 2 && new == 8) null else "${q.id}: $old cũ, $new mới, ${q.chunkIds}"
        }
        none(bad)
    }

    // AC-3
    @Test fun noTwoChunksHaveTheSameText() {
        none(chunks.groupBy { Vocab.normalize(it.text) }.filterValues { it.size > 1 }.map { e -> "'${e.key}': ${e.value.map { it.id }}" })
    }

    // AC-3
    @Test fun noLessonHasTwoChunksWithTheSameMeaning() {
        val bad = questions.flatMap { q ->
            q.chunkIds.mapNotNull { byId[it] }.groupBy { it.meaning.trim().lowercase() }
                .filterValues { it.size > 1 }.map { e -> "${q.id} '${e.key}': ${e.value.map { it.id }}" }
        }
        none(bad)
    }

    // AC-4
    @Test fun everyChunkHasTextMeaningExampleAndTranslation() {
        none(chunks.filter { it.text.isBlank() || it.meaning.isBlank() || it.example.isBlank() || it.exampleVi.isBlank() }.map { it.id })
    }

    // AC-4
    @Test fun blankingTheChunkLeavesExactlyOneGapAndOtherWords() {
        val bad = chunks.filterNot { c ->
            val parts = FillBlankState.blank(c).split("____")
            parts.size == 2 && parts.any { part -> part.any(Char::isLetterOrDigit) }
        }.map { "${it.id}: '${it.text}' -> '${FillBlankState.blank(it)}'" }
        none(bad)
    }

    // AC-4: còn nguyên cụm ngoài chỗ trống thì lộ đáp án
    @Test fun theChunkTextDoesNotStayVisibleBesideTheGap() {
        val bad = chunks.filter { c ->
            Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(c.text) + "(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
                .containsMatchIn(FillBlankState.blank(c))
        }.map { "${it.id}: '${FillBlankState.blank(it)}'" }
        none(bad)
    }

    // AC-4
    @Test fun everyChunkFitsFullPractice() {
        none(chunks.filterNot { FullPractice.fits(it) }.map { "${it.id}: '${it.text}' / '${it.example}'" })
    }

    // AC-4
    @Test fun everyChunkPassesTheValidator() {
        none(chunks.mapNotNull { c -> LessonValidator.chunk(c).takeIf { it.isNotEmpty() }?.let { "${c.id}: $it" } })
    }

    // AC-4
    @Test fun everyLessonPassesTheValidator() {
        none(questions.mapNotNull { q -> LessonValidator.question(q, byId).takeIf { it.isNotEmpty() }?.let { "${q.id}: $it" } })
    }

    // AC-4: đúng giới hạn thì được, quá 1 ký tự thì đỏ
    @Test fun everyChunkIsWithinTheLengthLimits() {
        // Giới hạn của cụm mẫu (ký tự): cụm, nghĩa, câu ví dụ và nghĩa câu ví dụ
        val maxChunk = 80
        val maxMeaning = 120
        val maxExample = 200
        val bad = chunks.filter {
            it.text.length > maxChunk || it.meaning.length > maxMeaning ||
                it.example.length > maxExample || it.exampleVi.length > maxExample
        }.map { it.id }
        none(bad)
    }

    // AC-5
    @Test fun theThousandChunksHaveDifferentVocabIds() {
        assertEquals(1000, chunks.size)
        none(chunks.groupBy { VocabIds.ofChunk(it.id) }.filterValues { it.size > 1 }.map { e -> "${e.key}: ${e.value.map { it.id }}" })
    }

    // AC-5
    @Test fun theVocabIdOfAnOldChunkIsUnchanged() {
        assertEquals(1350172148, VocabIds.ofChunk("w1"))
    }
}
