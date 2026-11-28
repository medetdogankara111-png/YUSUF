package com.example.data.ai

import com.example.data.local.WordEntity
import com.example.data.repository.VocabularyStats

enum class AiExerciseType(val label: String) {
    MULTIPLE_CHOICE("4 Seçenekli Soru"),
    FILL_IN_BLANK("Boşluk Doldurma"),
    SENTENCE_COMPLETION("Cümle Tamamlama"),
    TRANSLATION("Çeviri Alıştırması"),
    CONTEXT("Bağlam Alıştırması")
}

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isPlaceholder: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class AiWordExplanation(
    val word: String,
    val turkishMeaning: String,
    val englishDefinition: String,
    val pronunciation: String,
    val partOfSpeech: String,
    val examples: List<Pair<String, String>>, // English to Turkish
    val synonyms: List<String>,
    val antonyms: List<String>,
    val commonMistakes: String,
    val isPlaceholder: Boolean = true
)

data class AiComparisonResult(
    val wordA: String,
    val wordB: String,
    val summaryTurkish: String,
    val keyDifferences: List<String>,
    val exampleA: String,
    val exampleB: String,
    val isPlaceholder: Boolean = true
)

data class AiExerciseQuestion(
    val type: AiExerciseType,
    val prompt: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanationTurkish: String,
    val isPlaceholder: Boolean = true
)

data class AiTeacherReport(
    val summaryTurkish: String,
    val frequentMistakeWords: List<String>,
    val difficultWords: List<String>,
    val revisionNeededWords: List<String>,
    val strongWords: List<String>,
    val recommendations: List<String>,
    val isPlaceholder: Boolean = true
)

data class AiDailyPlan(
    val title: String,
    val estimatedMinutes: Int,
    val steps: List<String>,
    val targetWords: List<String>,
    val isPlaceholder: Boolean = true
)

interface AiRepository {
    val requiresFirebaseSetup: Boolean

    suspend fun chat(
        message: String,
        history: List<AiChatMessage>,
        words: List<WordEntity>,
        stats: VocabularyStats
    ): AiChatMessage

    suspend fun explainWord(
        englishWord: String,
        existingTurkishMeaning: String? = null
    ): AiWordExplanation

    suspend fun compareWords(
        wordA: String,
        wordB: String
    ): AiComparisonResult

    suspend fun analyzePerformance(
        words: List<WordEntity>,
        stats: VocabularyStats
    ): AiTeacherReport

    suspend fun generateExercise(
        type: AiExerciseType,
        words: List<WordEntity>,
        useUserVocabulary: Boolean
    ): AiExerciseQuestion

    suspend fun generateDailyPlan(
        words: List<WordEntity>,
        stats: VocabularyStats,
        dailyGoal: Int
    ): AiDailyPlan
}
