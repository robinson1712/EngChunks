package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.ContentSnapshot
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.model.Topic
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonSuggestTest {
    private class Lesson(
        val id: String,
        val topicId: String,
        val title: String,
        val phrases: List<String>,
        val status: LessonStatus,
    )

    private fun lesson(
        id: String,
        vararg phrases: String,
        topicId: String = "t1",
        title: String = "Title of $id.",
        status: LessonStatus = LessonStatus.PUBLISHED,
    ) = Lesson(id, topicId, title, phrases.toList(), status)

    private fun content(vararg lessons: Lesson) = ContentSnapshot(
        listOf(Topic("t1", "Work", "w", 1), Topic("t2", "Travel", "t", 2)),
        lessons.mapIndexed { i, l -> Question(l.id, l.topicId, l.title, l.phrases.indices.map { "${l.id}-$it" }, l.status, i) },
        lessons.flatMap { l -> l.phrases.mapIndexed { i, p -> Chunk("${l.id}-$i", l.topicId, p, "nghĩa", "") } },
    )

    private fun draft(vararg chunks: ChunkDraft, title: String = "", topicId: String = "t1") =
        QuestionDraft("q1", topicId, title, chunks = chunks.toList())

    private fun typed(id: String, text: String = "phrase $id") = ChunkDraft(id, text, "nghĩa $id")

    private fun typedList(count: Int) = List(count) { typed("c$it") }.toTypedArray()

    private fun blank(id: String) = ChunkDraft(id)

    private fun plain(text: String) = Phrase(text, "nghĩa của $text")

    private fun withExample(text: String) = Phrase(text, "nghĩa của $text", "We $text here.", "Câu dịch.")

    private fun filled(id: String, p: Phrase) = ChunkDraft(id, p.text, p.meaning, p.example, p.exampleVi)

    private fun fill(d: QuestionDraft, vararg phrases: Phrase, title: String = "", taken: Collection<String> = emptyList()): QuestionDraft {
        var n = 0
        return LessonSuggest.fill(d, LessonIdea(title, phrases.toList()), taken) { "n${++n}" }
    }

    private fun texts(d: QuestionDraft) = d.chunks.map { it.text }

    private fun query(d: QuestionDraft, content: ContentSnapshot = content()) = LessonSuggest.query(d, content)!!

    // ---- room ----

    // AC-1, AC-3
    @Test fun aDraftWithoutChunksHasTenFreePlaces() {
        assertEquals(10, LessonSuggest.room(draft()))
    }

    // AC-3
    @Test fun blankChunksDoNotTakeAPlace() {
        assertEquals(10, LessonSuggest.room(draft(*Array(10) { blank("b$it") })))
    }

    // AC-3
    @Test fun whitespaceOnlyChunksAreBlank() {
        assertEquals(10, LessonSuggest.room(draft(ChunkDraft("c", " ", "  ", " ", " ", " "))))
    }

    // AC-3
    @Test fun aChunkWithOnlyAMeaningTakesAPlace() {
        assertEquals(9, LessonSuggest.room(draft(ChunkDraft("c", meaning = "nghĩa"))))
    }

    // AC-3
    @Test fun aChunkWithOnlyVariantsTakesAPlace() {
        assertEquals(9, LessonSuggest.room(draft(ChunkDraft("c", variants = "stayed"))))
    }

    // AC-3
    @Test fun aChunkWithOnlyASentenceTakesAPlace() {
        assertEquals(9, LessonSuggest.room(draft(ChunkDraft("c", example = "I am here."))))
    }

    // AC-3
    @Test fun aChunkWithOnlyASentenceMeaningTakesAPlace() {
        assertEquals(9, LessonSuggest.room(draft(ChunkDraft("c", exampleVi = "Câu dịch."))))
    }

    // AC-1
    @Test fun tenTypedChunksLeaveNoPlace() {
        assertEquals(0, LessonSuggest.room(draft(*typedList(10))))
    }

    // AC-1
    @Test fun aBlankChunkAmongTenLeavesOnePlace() {
        assertEquals(1, LessonSuggest.room(draft(*typedList(9), blank("b"))))
    }

    // ---- query ----

    // AC-1
    @Test fun noQuestionWithoutAChosenTopic() {
        assertNull(LessonSuggest.query(draft(topicId = ""), content()))
    }

    // AC-1
    @Test fun noQuestionForATopicThatDoesNotExist() {
        assertNull(LessonSuggest.query(draft(topicId = "gone"), content()))
    }

    // AC-1
    @Test fun noQuestionWhenTheLessonIsFull() {
        assertNull(LessonSuggest.query(draft(*typedList(10)), content()))
    }

    // AC-1
    @Test fun noQuestionWithElevenTypedChunks() {
        assertNull(LessonSuggest.query(draft(*typedList(11)), content()))
    }

    // AC-1
    @Test fun asksWhenOnePlaceIsLeft() {
        assertNotNull(LessonSuggest.query(draft(*typedList(9), blank("b")), content()))
    }

    // AC-1
    @Test fun asksForATitleOfExactlyTwoHundredCharacters() {
        assertEquals("a".repeat(200), query(draft(title = "a".repeat(200))).title)
    }

    // AC-1
    @Test fun noQuestionForATitleOfTwoHundredAndOneCharacters() {
        assertNull(LessonSuggest.query(draft(title = "a".repeat(201)), content()))
    }

    // AC-1: chỉ có giới hạn trên, tên ngắn hơn 5 ký tự vẫn hỏi được
    @Test fun asksForATitleOfFourCharacters() {
        assertEquals("abcd", query(draft(title = "abcd")).title)
    }

    // AC-2
    @Test fun aWhitespaceTitleIsSentAsEmpty() {
        assertEquals("", query(draft(title = "    ")).title)
    }

    // AC-2
    @Test fun sendsTheTopicNameAndTheCleanedTitle() {
        val q = query(draft(title = "  I can   cope. "))
        assertEquals("Work", q.topic)
        assertEquals("I can cope.", q.title)
    }

    // AC-2
    @Test fun sendsTheTitlesOfTheOtherLessonsOfTheTopicInEveryStatus() {
        val content = content(
            lesson("q1", title = "My own saved title."),
            lesson("q2", title = "Published one."),
            lesson("q3", title = "Draft one.", status = LessonStatus.DRAFT),
            lesson("q4", title = "Hidden one.", status = LessonStatus.HIDDEN),
            lesson("q5", title = "Other topic.", topicId = "t2"),
        )
        assertEquals(listOf("Draft one.", "Hidden one.", "Published one."), query(draft(), content).titles.sorted())
    }

    // AC-2
    @Test fun avoidsTheDraftPhrasesFirstThenTheOtherLessonsOfTheTopic() {
        val content = content(lesson("q2", "meet a deadline"))
        val d = draft(typed("a", "work overtime"), typed("b", "take a break"))
        assertEquals(listOf("work overtime", "take a break", "meet a deadline"), query(d, content).avoid)
    }

    // AC-2
    @Test fun avoidsCleanedDraftPhrases() {
        assertEquals(listOf("work overtime"), query(draft(typed("a", "  work   overtime "))).avoid)
    }

    // AC-2
    @Test fun blankPhraseTextIsNotInTheAvoidList() {
        val d = draft(blank("b"), ChunkDraft("m", meaning = "nghĩa"), typed("a", "work overtime"))
        assertEquals(listOf("work overtime"), query(d).avoid)
    }

    // AC-2
    @Test fun avoidsPhrasesOfDraftAndHiddenLessonsOfTheTopic() {
        val content = content(
            lesson("q2", "meet a deadline", status = LessonStatus.DRAFT),
            lesson("q3", "call it a day", status = LessonStatus.HIDDEN),
        )
        assertEquals(listOf("call it a day", "meet a deadline"), query(draft(), content).avoid.sorted())
    }

    // AC-2
    @Test fun doesNotSendPhrasesOfOtherTopics() {
        val content = content(lesson("q2", "book a flight", topicId = "t2"))
        assertEquals(emptyList<String>(), query(draft(), content).avoid)
    }

    // AC-2
    @Test fun doesNotSendSavedPhrasesRemovedFromThisDraft() {
        val content = content(lesson("q1", "old saved phrase"))
        assertEquals(emptyList<String>(), query(draft(), content).avoid)
    }

    // AC-2
    @Test fun listsARepeatedPhraseOnce() {
        val content = content(lesson("q2", "work overtime", "meet a deadline"), lesson("q3", "meet a deadline"))
        val d = draft(typed("a", "work overtime"))
        assertEquals(listOf("work overtime", "meet a deadline"), query(d, content).avoid)
    }

    private fun avoidWithOthers(count: Int): List<String> {
        val content = content(lesson("q2", *Array(count) { "other phrase $it" }))
        return query(draft(typed("a", "draft one"), typed("b", "draft two")), content).avoid
    }

    // AC-2
    @Test fun sendsExactlyTwoHundredPhrases() {
        assertEquals(200, avoidWithOthers(198).size)
    }

    // AC-2
    @Test fun cutsTheTwoHundredAndFirstPhrase() {
        assertEquals(200, avoidWithOthers(199).size)
    }

    // AC-2
    @Test fun keepsTheDraftPhrasesWhenCutting() {
        assertEquals(listOf("draft one", "draft two"), avoidWithOthers(300).take(2))
    }

    // ---- taken ----

    // AC-4
    @Test fun takenCoversOtherLessonsOfEveryTopicAndStatus() {
        val content = content(
            lesson("q2", "meet a deadline"),
            lesson("q3", "call it a day", status = LessonStatus.HIDDEN),
            lesson("q4", "book a flight", topicId = "t2", status = LessonStatus.DRAFT),
        )
        assertEquals(setOf("meet a deadline", "call it a day", "book a flight"), LessonSuggest.taken(draft(), content).toSet())
    }

    // AC-4
    @Test fun takenLeavesOutTheSavedVersionOfThisLesson() {
        val content = content(lesson("q1", "old saved phrase"), lesson("q2", "meet a deadline"))
        assertEquals(listOf("meet a deadline"), LessonSuggest.taken(draft(), content).toList())
    }

    // ---- prompt ----

    private fun sent(q: LessonQuery) = JSONObject(LessonSuggest.prompt(q).substringAfter("<<<").substringBeforeLast(">>>"))

    private fun strings(a: JSONArray) = List(a.length()) { a.getString(it) }

    // AC-2
    @Test fun promptCarriesTheWholeQuestionAsJson() {
        val json = sent(LessonQuery("Work", "I can \"cope\".", listOf("One.", "Two."), listOf("work overtime", "take a break")))
        assertEquals("Work", json.getString("topic"))
        assertEquals("I can \"cope\".", json.getString("title"))
        assertEquals(listOf("One.", "Two."), strings(json.getJSONArray("otherTitles")))
        assertEquals(listOf("work overtime", "take a break"), strings(json.getJSONArray("avoid")))
    }

    // AC-2
    @Test fun promptKeepsEmptyTitleAndEmptyLists() {
        val json = sent(LessonQuery("Work", "", emptyList(), emptyList()))
        assertEquals("", json.getString("title"))
        assertEquals(0, json.getJSONArray("otherTitles").length())
        assertEquals(0, json.getJSONArray("avoid").length())
    }

    // ---- parse ----

    private fun item(phrase: String, meaning: String = "nghĩa", example: String = "", exampleVi: String = "") =
        JSONObject().put("phrase", phrase).put("meaning", meaning).put("example", example).put("exampleVi", exampleVi)

    private fun answer(vararg items: JSONObject, title: String = "") =
        JSONObject().put("title", title).put("phrases", JSONArray(items.toList())).toString()

    private fun phrases(vararg items: JSONObject) = LessonSuggest.parse(answer(*items))!!.phrases

    private fun title(title: String) = LessonSuggest.parse(answer(item("stay focused"), title = title))!!.title

    /** Câu chứa "stay focused", dài đúng [length] ký tự. */
    private fun sentence(length: Int) = "We stay focused " + "x".repeat(length - 17) + "."

    // AC-3, AC-6
    @Test fun readsTheTitleAndThePhrases() {
        val json = answer(
            item("stay focused", "tập trung", "I try to stay focused at work.", "Tôi cố tập trung khi làm việc."),
            title = "I can handle a tight deadline.",
        )
        val idea = LessonSuggest.parse(json)!!
        assertEquals("I can handle a tight deadline.", idea.title)
        assertEquals(
            listOf(Phrase("stay focused", "tập trung", "I try to stay focused at work.", "Tôi cố tập trung khi làm việc.")),
            idea.phrases,
        )
    }

    // AC-3
    @Test fun keepsAllFourteenPhrases() {
        assertEquals(14, phrases(*Array(14) { item("stay focused $it") }).size)
    }

    // AC-6
    @Test fun ignoresATitleOfFourCharacters() {
        assertEquals("", title("abcd"))
    }

    // AC-6
    @Test fun acceptsATitleOfFiveCharacters() {
        assertEquals("abcde", title("abcde"))
    }

    // AC-6
    @Test fun acceptsATitleOfTwoHundredCharacters() {
        assertEquals("a".repeat(200), title("a".repeat(200)))
    }

    // AC-6
    @Test fun ignoresATitleOfTwoHundredAndOneCharacters() {
        assertEquals("", title("a".repeat(201)))
    }

    // AC-6
    @Test fun ignoresAWhitespaceTitle() {
        assertEquals("", title("          "))
    }

    // AC-6
    @Test fun aNullTitleIsNoTitle() {
        val idea = LessonSuggest.parse("""{"title":null,"phrases":[{"phrase":"stay focused","meaning":"tập trung"}]}""")!!
        assertEquals("", idea.title)
        assertEquals(1, idea.phrases.size)
    }

    // AC-6
    @Test fun aMissingTitleIsNoTitle() {
        assertEquals("", LessonSuggest.parse("""{"phrases":[]}""")!!.title)
    }

    // AC-7
    @Test fun anEmptyPhraseListIsReadable() {
        assertEquals(emptyList<Phrase>(), LessonSuggest.parse("""{"title":"","phrases":[]}""")!!.phrases)
    }

    // AC-7
    @Test fun plainTextIsUnreadable() {
        assertNull(LessonSuggest.parse("xin lỗi"))
    }

    // AC-7
    @Test fun anEmptyAnswerIsUnreadable() {
        assertNull(LessonSuggest.parse(""))
    }

    // AC-7
    @Test fun truncatedJsonIsUnreadable() {
        assertNull(LessonSuggest.parse("""{"title":"Hello there.","phrases":[{"phrase":"stay foc"""))
    }

    // AC-7
    @Test fun anAnswerWithoutPhrasesIsUnreadable() {
        assertNull(LessonSuggest.parse("""{"title":"I can handle it."}"""))
    }

    // AC-7
    @Test fun phrasesThatAreNotAListAreUnreadable() {
        assertNull(LessonSuggest.parse("""{"title":"","phrases":"stay focused"}"""))
    }

    // AC-5
    @Test fun keepsPhrasesOfTwoToSixWords() {
        val found = phrases(item("focus"), item("stay focused"), item("one two three four five six"), item("one two three four five six seven"))
        assertEquals(listOf("stay focused", "one two three four five six"), found.map { it.text })
    }

    // AC-5
    @Test fun keepsAPhraseOfEightyCharacters() {
        val phrase = "a".repeat(40) + " " + "b".repeat(39)
        assertEquals(listOf(phrase), phrases(item(phrase)).map { it.text })
    }

    // AC-5
    @Test fun dropsAPhraseOfEightyOneCharacters() {
        assertEquals(emptyList<Phrase>(), phrases(item("a".repeat(40) + " " + "b".repeat(40))))
    }

    // AC-5
    @Test fun dropsAPhraseWithoutAMeaning() {
        assertEquals(emptyList<Phrase>(), phrases(item("stay focused", "  ")))
    }

    // AC-5
    @Test fun keepsAMeaningOfOneHundredAndTwentyCharacters() {
        assertEquals("a".repeat(120), phrases(item("stay focused", "a".repeat(120))).single().meaning)
    }

    // AC-5
    @Test fun dropsAPhraseWithAMeaningOfOneHundredAndTwentyOneCharacters() {
        assertEquals(emptyList<Phrase>(), phrases(item("stay focused", "a".repeat(121))))
    }

    // AC-5
    @Test fun aSentenceWithoutThePhraseIsLeftOutButThePhraseStays() {
        val found = phrases(item("stay focused", "tập trung", "I like tea.", "Tôi thích trà."))
        assertEquals(listOf(Phrase("stay focused", "tập trung")), found)
    }

    // AC-5
    @Test fun keepsASentenceOfTwoHundredCharacters() {
        val found = phrases(item("stay focused", "tập trung", sentence(200), "Câu dịch."))
        assertEquals(sentence(200), found.single().example)
    }

    // AC-5
    @Test fun leavesOutASentenceOfTwoHundredAndOneCharacters() {
        val found = phrases(item("stay focused", "tập trung", sentence(201), "Câu dịch."))
        assertEquals(listOf(Phrase("stay focused", "tập trung")), found)
    }

    // ---- fill ----

    // AC-3
    @Test fun addsNewChunksToAnEmptyDraft() {
        val a = withExample("stay focused")
        val b = withExample("take a break")
        assertEquals(listOf(filled("n1", a), filled("n2", b)), fill(draft(), a, b).chunks)
    }

    // AC-3
    @Test fun fillsBlankChunksInScreenOrderKeepingTheirIds() {
        val a = withExample("stay focused")
        val b = withExample("take a break")
        assertEquals(listOf(filled("b1", a), filled("b2", b)), fill(draft(blank("b1"), blank("b2")), a, b).chunks)
    }

    // AC-3
    @Test fun fillsBlanksBetweenTypedChunksThenAppends() {
        val a = withExample("stay focused")
        val b = withExample("take a break")
        val c = withExample("work overtime")
        val d = draft(blank("b1"), typed("k1"), blank("b2"), typed("k2"))
        assertEquals(
            listOf(filled("b1", a), typed("k1"), filled("b2", b), typed("k2"), filled("n1", c)),
            fill(d, a, b, c).chunks,
        )
    }

    // AC-3
    @Test fun leavesBlanksThatHaveNoSuggestion() {
        val a = withExample("stay focused")
        assertEquals(listOf(filled("b1", a), blank("b2")), fill(draft(blank("b1"), blank("b2")), a).chunks)
    }

    // AC-3
    @Test fun neverTouchesAPartlyTypedChunk() {
        val partly = listOf(
            ChunkDraft("m", meaning = "nghĩa"),
            ChunkDraft("v", variants = "stayed"),
            ChunkDraft("e", example = "My sentence."),
        )
        val a = withExample("stay focused")
        assertEquals(partly + filled("n1", a), fill(draft(*partly.toTypedArray()), a).chunks)
    }

    // AC-3
    @Test fun stopsAtTenChunks() {
        val d = fill(draft(), *Array(14) { withExample("stay focused $it") })
        assertEquals(List(10) { "stay focused $it" }, texts(d))
    }

    // AC-3
    @Test fun addsOnlyUpToTenTypedChunks() {
        val d = fill(draft(*typedList(8)), *Array(5) { withExample("stay focused $it") })
        assertEquals(10, d.chunks.size)
        assertEquals(listOf("stay focused 0", "stay focused 1"), texts(d).drop(8))
    }

    // AC-3: 10 cụm trên màn, 1 cụm trống
    @Test fun fillsOnlyTheSingleBlankAmongTen() {
        val a = withExample("stay focused")
        val d = draft(*typedList(4), blank("b"), *Array(5) { typed("k$it") })
        val result = fill(d, a, withExample("take a break"))
        assertEquals(10, result.chunks.size)
        assertEquals(filled("b", a), result.chunks[4])
    }

    // AC-4
    @Test fun skipsAPhraseAlreadyInTheDraftIgnoringCaseAndPunctuation() {
        val d = fill(draft(typed("a", "Stay focused!")), withExample("stay focused"), withExample("take a break"))
        assertEquals(listOf("Stay focused!", "take a break"), texts(d))
    }

    // AC-4
    @Test fun skipsATakenPhraseIgnoringCaseAndPunctuation() {
        val d = fill(draft(), withExample("stay focused"), withExample("take a break"), taken = listOf("Stay, Focused."))
        assertEquals(listOf("take a break"), texts(d))
    }

    // AC-4
    @Test fun skipsASuggestionRepeatingAnEarlierOne() {
        val d = fill(draft(), withExample("take a break"), withExample("Take a break."), withExample("stay focused"))
        assertEquals(listOf("take a break", "stay focused"), texts(d))
    }

    // AC-4
    @Test fun allowsAPhraseThatOnlyTheSavedVersionOfThisLessonHas() {
        val content = content(lesson("q1", "old saved phrase"), lesson("q2", "meet a deadline", topicId = "t2"))
        val d = draft()
        val result = fill(
            d, withExample("old saved phrase"), withExample("meet a deadline"),
            taken = LessonSuggest.taken(d, content),
        )
        assertEquals(listOf("old saved phrase"), texts(result))
    }

    // AC-5
    @Test fun fillsPhrasesWithASentenceBeforeThoseWithout() {
        val d = fill(
            draft(),
            plain("stay focused"), withExample("take a break"), plain("work overtime"), withExample("call it a day"),
        )
        assertEquals(listOf("take a break", "call it a day", "stay focused", "work overtime"), texts(d))
    }

    // AC-5
    @Test fun theLastPlaceGoesToThePhraseWithASentence() {
        val d = fill(draft(*typedList(9)), plain("stay focused"), withExample("take a break"))
        assertEquals("take a break", texts(d).last())
        assertEquals(10, d.chunks.size)
    }

    // AC-5
    @Test fun aPhraseWithoutASentenceLeavesBothSentenceFieldsEmpty() {
        assertEquals(listOf(ChunkDraft("n1", "stay focused", "nghĩa của stay focused")), fill(draft(), plain("stay focused")).chunks)
    }

    // AC-6
    @Test fun fillsAnEmptyTitle() {
        assertEquals("I can cope.", fill(draft(), plain("stay focused"), title = "I can cope.").text)
    }

    // AC-6
    @Test fun fillsAWhitespaceTitle() {
        assertEquals("I can cope.", fill(draft(title = "   "), plain("stay focused"), title = "I can cope.").text)
    }

    // AC-6
    @Test fun keepsATitleTheAdminTyped() {
        assertEquals("ab", fill(draft(title = "ab"), plain("stay focused"), title = "I can cope.").text)
    }

    // AC-6
    @Test fun leavesTheTitleEmptyWhenTheIdeaHasNone() {
        assertEquals("", fill(draft(), plain("stay focused")).text)
    }

    // AC-7
    @Test fun anIdeaWithoutPhrasesChangesNothingNotEvenTheTitle() {
        val d = draft(blank("b"))
        assertEquals(d, fill(d, title = "I can cope."))
    }

    // AC-7
    @Test fun onlyDuplicatesChangeNothingNotEvenTheTitle() {
        val d = draft(typed("a", "stay focused"), blank("b"))
        val result = fill(
            d, withExample("Stay focused"), withExample("take a break"),
            title = "I can cope.", taken = listOf("take a break"),
        )
        assertEquals(d, result)
    }

    // AC-3, AC-7
    @Test fun aFullDraftGetsNoMoreChunks() {
        val d = draft(*typedList(10))
        assertEquals(d.chunks, fill(d, withExample("stay focused")).chunks)
    }

    // AC-10
    @Test fun fillingKeepsTheStatusTopicAndOtherLessonFields() {
        val d = QuestionDraft("q1", "t2", "", "hint", "sample", LessonStatus.HIDDEN, 7, isNew = false)
        val result = fill(d, plain("stay focused"), title = "I can cope.")
        assertEquals(d, result.copy(text = "", chunks = emptyList()))
        assertTrue(result.chunks.isNotEmpty())
    }
}
