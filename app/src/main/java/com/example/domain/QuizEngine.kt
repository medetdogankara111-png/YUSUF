package com.example.domain

import com.example.data.local.WordEntity
import com.example.data.preferences.QuizDirection

enum class QuizMode(val label: String, val description: String) {
    RANDOM("Rastgele", "Tüm kelimelerden karışık sorular"),
    SPACED_REPETITION("Akıllı Tekrar", "Zor ve tekrar zamanı gelmiş kelimelere öncelik verir"),
    DIFFICULT_ONLY("Sadece Zorlar", "Zor olarak işaretlenen kelimeler"),
    UNLEARNED_ONLY("Öğrenilmemişler", "Henüz öğrenilmemiş kelimeler")
}

data class QuizQuestion(
    val word: WordEntity,
    val promptText: String,
    val options: List<String>,
    val correctIndex: Int,
    val correctAnswerText: String,
    val direction: QuizDirection
)

sealed interface QuizGenerationResult {
    data class Success(val questions: List<QuizQuestion>) : QuizGenerationResult
    data class InsufficientVocabulary(val message: String) : QuizGenerationResult
}

object QuizEngine {
    const val MINIMUM_WORDS_REQUIRED = 4

    fun generateQuiz(
        allWords: List<WordEntity>,
        direction: QuizDirection,
        mode: QuizMode,
        requestedCount: Int // -1 means all available
    ): QuizGenerationResult {
        val validPool = allWords.filter {
            it.english.isNotBlank() && it.turkish.isNotBlank()
        }

        val distinctAnswerPool = validPool
            .map { answerFor(it, direction).trim().lowercase() }
            .distinct()

        if (validPool.size < MINIMUM_WORDS_REQUIRED || distinctAnswerPool.size < MINIMUM_WORDS_REQUIRED) {
            return QuizGenerationResult.InsufficientVocabulary(
                "4 seçenekli test oluşturabilmek için en az $MINIMUM_WORDS_REQUIRED farklı kelime ve anlam gereklidir. Şu an ${validPool.size} geçerli kelimeniz var."
            )
        }

        val targetWords = when (mode) {
            QuizMode.RANDOM -> validPool.shuffled()
            QuizMode.SPACED_REPETITION -> SpacedRepetitionEngine.sortByRevisionPriority(validPool)
            QuizMode.DIFFICULT_ONLY -> validPool.filter { it.isDifficult }.shuffled()
            QuizMode.UNLEARNED_ONLY -> validPool.filter { !it.isLearned }.shuffled()
        }

        if (targetWords.isEmpty()) {
            val reason = when (mode) {
                QuizMode.DIFFICULT_ONLY -> "Zor olarak işaretlenmiş hiç kelime bulunamadı."
                QuizMode.UNLEARNED_ONLY -> "Öğrenilmemiş hiç kelime kalmadı! Tebrikler."
                else -> "Bu mod için uygun kelime bulunamadı."
            }
            return QuizGenerationResult.InsufficientVocabulary(reason)
        }

        val selectedTargets = if (requestedCount <= 0) {
            targetWords
        } else {
            targetWords.take(requestedCount)
        }

        val questions = selectedTargets.map { target ->
            val correctText = answerFor(target, direction)
            val correctNorm = correctText.trim().lowercase()

            val distractors = validPool
                .asSequence()
                .filter { it.id != target.id }
                .map { answerFor(it, direction) }
                .filter { it.trim().lowercase() != correctNorm }
                .distinctBy { it.trim().lowercase() }
                .toList()
                .shuffled()
                .take(3)

            val allOptions = (distractors + correctText).shuffled()
            val correctIdx = allOptions.indexOf(correctText)

            QuizQuestion(
                word = target,
                promptText = promptFor(target, direction),
                options = allOptions,
                correctIndex = correctIdx,
                correctAnswerText = correctText,
                direction = direction
            )
        }

        return QuizGenerationResult.Success(questions)
    }

    fun buildIncorrectFeedback(question: QuizQuestion): String {
        val base = "\"${question.word.english}\" kelimesinin Türkçe anlamı \"${question.word.turkish}\" şeklindedir."
        return if (question.word.exampleSentence.isNotBlank()) {
            "$base Örnek: \"${question.word.exampleSentence}\""
        } else {
            base
        }
    }

    private fun promptFor(word: WordEntity, direction: QuizDirection): String =
        when (direction) {
            QuizDirection.EN_TO_TR -> word.english
            QuizDirection.TR_TO_EN -> word.turkish
        }

    private fun answerFor(word: WordEntity, direction: QuizDirection): String =
        when (direction) {
            QuizDirection.EN_TO_TR -> word.turkish
            QuizDirection.TR_TO_EN -> word.english
        }
}
