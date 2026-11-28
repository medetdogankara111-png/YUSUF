package com.example.domain

import com.example.data.local.DifficultyLevel
import com.example.data.local.LearningStatus
import com.example.data.local.Word

object SpacedRepetitionEngine {
    private const val ONE_DAY_MS = 86_400_000L
    private val INTERVALS = listOf(1, 3, 7, 14, 30)

    fun intervalForStreak(streak: Int): Int {
        if (streak <= 0) return 1
        val index = (streak - 1).coerceAtMost(INTERVALS.lastIndex)
        return INTERVALS[index]
    }

    fun applyReview(word: Word, isCorrect: Boolean, nowMillis: Long = System.currentTimeMillis()): Word {
        return if (isCorrect) {
            val nextStreak = word.streak + 1
            val nextInterval = intervalForStreak(nextStreak)
            val newCorrect = word.correctCount + 1
            val nextStatus = when {
                word.status == LearningStatus.LEARNED -> LearningStatus.LEARNED
                nextStreak >= 3 && newCorrect >= word.incorrectCount -> LearningStatus.LEARNED
                nextStreak >= 2 -> LearningStatus.REVIEWING
                else -> LearningStatus.LEARNING
            }
            val nextDifficulty = when {
                word.difficultyLevel == DifficultyLevel.HARD && nextStreak >= 3 -> DifficultyLevel.MEDIUM
                word.difficultyLevel == DifficultyLevel.MEDIUM && nextStreak >= 5 && word.incorrectCount == 0 -> DifficultyLevel.EASY
                else -> word.difficultyLevel
            }
            word.copy(
                correctCount = newCorrect,
                reviewCount = word.reviewCount + 1,
                streak = nextStreak,
                intervalDays = nextInterval,
                lastReviewDate = nowMillis,
                nextReviewDate = nowMillis + nextInterval * ONE_DAY_MS,
                status = nextStatus,
                difficultyLevel = nextDifficulty
            )
        } else {
            val newIncorrect = word.incorrectCount + 1
            val nextDifficulty = if (newIncorrect >= 2 && newIncorrect >= word.correctCount) {
                DifficultyLevel.HARD
            } else {
                word.difficultyLevel
            }
            word.copy(
                incorrectCount = newIncorrect,
                reviewCount = word.reviewCount + 1,
                streak = 0,
                intervalDays = 1,
                lastReviewDate = nowMillis,
                nextReviewDate = nowMillis, // Immediate revision required
                status = LearningStatus.REVIEWING,
                difficultyLevel = nextDifficulty
            )
        }
    }

    fun requiresRevision(word: Word, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (word.isDifficult && !word.isLearned) return true
        if (word.incorrectCount > word.correctCount) return true
        val nextDue = word.nextReviewDate
        return nextDue != null && nextDue <= nowMillis && !word.isLearned
    }

    fun priorityScore(word: Word, nowMillis: Long = System.currentTimeMillis()): Double {
        var score = 0.0
        if (word.difficultyLevel == DifficultyLevel.HARD) score += 25.0
        if (word.difficultyLevel == DifficultyLevel.MEDIUM) score += 5.0
        if (!word.isLearned) score += 10.0
        score += (word.incorrectCount * 8.0) - (word.streak * 4.0)
        val nextDue = word.nextReviewDate
        if (nextDue == null) {
            score += 6.0
        } else {
            val overdueDays = ((nowMillis - nextDue).toDouble() / ONE_DAY_MS).coerceIn(-30.0, 30.0)
            score += overdueDays * 3.0
        }
        return score
    }

    fun sortByRevisionPriority(words: List<Word>, nowMillis: Long = System.currentTimeMillis()): List<Word> {
        return words.sortedWith(
            compareByDescending<Word> { priorityScore(it, nowMillis) }
                .thenBy { it.createdAt }
        )
    }
}
