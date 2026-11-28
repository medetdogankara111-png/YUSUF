package com.example

import com.example.data.local.WordEntity
import com.example.data.preferences.QuizDirection
import com.example.domain.BulkImportParser
import com.example.domain.ParsedLineStatus
import com.example.domain.QuizEngine
import com.example.domain.QuizGenerationResult
import com.example.domain.QuizMode
import com.example.domain.SpacedRepetitionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WordNoteDomainTest {

    @Test
    fun bulkImportParser_parsesFormatsAndDetectsDuplicates() {
        val raw = """
            Abandon - Terk etmek
            Achieve : Başarmak
            abandon - Yeniden
            Resilient - Dayanıklı
            InvalidLineWithoutSeparator
        """.trimIndent()

        val results = BulkImportParser.parse(
            rawText = raw,
            existingEnglishNormalized = setOf("resilient")
        )

        assertEquals(5, results.size)
        assertEquals(ParsedLineStatus.Valid, results[0].status)
        assertEquals("Abandon", results[0].english)
        assertEquals("Terk etmek", results[0].turkish)

        assertEquals(ParsedLineStatus.Valid, results[1].status)
        assertEquals(ParsedLineStatus.DuplicateInBatch, results[2].status)
        assertEquals(ParsedLineStatus.DuplicateInDatabase, results[3].status)
        assertTrue(results[4].status is ParsedLineStatus.Invalid)
    }

    @Test
    fun spacedRepetition_intervalsFollow1_3_7_14_30AndResetOnWrong() {
        var word = com.example.data.local.Word(id = 1L, english = "Persist", turkish = "Israr etmek")
        val t0 = 1_000_000L

        assertEquals(com.example.data.local.LearningStatus.NEW, word.status)
        assertEquals(com.example.data.local.DifficultyLevel.MEDIUM, word.difficultyLevel)

        word = SpacedRepetitionEngine.applyReview(word, isCorrect = true, nowMillis = t0)
        assertEquals(1, word.intervalDays)
        assertEquals(1, word.streak)
        assertEquals(1, word.reviewCount)
        assertEquals(t0, word.lastReviewDate)
        assertEquals(com.example.data.local.LearningStatus.LEARNING, word.status)

        word = SpacedRepetitionEngine.applyReview(word, isCorrect = true, nowMillis = t0 + 100)
        assertEquals(3, word.intervalDays)
        assertEquals(2, word.streak)
        assertEquals(com.example.data.local.LearningStatus.REVIEWING, word.status)

        word = SpacedRepetitionEngine.applyReview(word, isCorrect = true, nowMillis = t0 + 200)
        assertEquals(7, word.intervalDays)
        assertEquals(3, word.streak)
        assertEquals(com.example.data.local.LearningStatus.LEARNED, word.status)
        assertTrue(word.isLearned)

        word = SpacedRepetitionEngine.applyReview(word, isCorrect = true, nowMillis = t0 + 300)
        assertEquals(14, word.intervalDays)

        word = SpacedRepetitionEngine.applyReview(word, isCorrect = true, nowMillis = t0 + 400)
        assertEquals(30, word.intervalDays)

        // Incorrect resets interval & learned status
        word = SpacedRepetitionEngine.applyReview(word, isCorrect = false, nowMillis = t0 + 500)
        assertEquals(1, word.intervalDays)
        assertEquals(0, word.streak)
        assertEquals(6, word.reviewCount)
        assertEquals(t0 + 500, word.lastReviewDate)
        assertEquals(com.example.data.local.LearningStatus.REVIEWING, word.status)
        assertFalse(word.isLearned)
    }

    @Test
    fun quizEngine_guardsMinimumWordsAndGeneratesBothDirections() {
        val threeWords = listOf(
            WordEntity(id = 1, english = "One", turkish = "Bir"),
            WordEntity(id = 2, english = "Two", turkish = "İki"),
            WordEntity(id = 3, english = "Three", turkish = "Üç")
        )
        val tooSmall = QuizEngine.generateQuiz(threeWords, QuizDirection.EN_TO_TR, QuizMode.RANDOM, 5)
        assertTrue(tooSmall is QuizGenerationResult.InsufficientVocabulary)

        val fourWords = threeWords + WordEntity(id = 4, english = "Four", turkish = "Dört")
        val enToTr = QuizEngine.generateQuiz(fourWords, QuizDirection.EN_TO_TR, QuizMode.RANDOM, 4)
        assertTrue(enToTr is QuizGenerationResult.Success)
        val questionsEn = (enToTr as QuizGenerationResult.Success).questions
        assertEquals(4, questionsEn.size)
        questionsEn.forEach { q ->
            assertEquals(4, q.options.distinct().size)
            assertEquals(q.correctAnswerText, q.options[q.correctIndex])
        }

        val trToEn = QuizEngine.generateQuiz(fourWords, QuizDirection.TR_TO_EN, QuizMode.RANDOM, 4)
        assertTrue(trToEn is QuizGenerationResult.Success)
        val questionsTr = (trToEn as QuizGenerationResult.Success).questions
        assertEquals(4, questionsTr.size)
        questionsTr.forEach { q ->
            assertEquals(4, q.options.distinct().size)
            assertEquals(q.word.turkish, q.promptText)
            assertEquals(q.word.english, q.options[q.correctIndex])
        }
    }
}
