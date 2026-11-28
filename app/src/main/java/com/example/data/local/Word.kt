package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import org.json.JSONArray

enum class LearningStatus(val label: String) {
    NEW("Yeni"),
    LEARNING("Öğreniliyor"),
    REVIEWING("Tekrar Ediliyor"),
    LEARNED("Öğrenildi")
}

enum class DifficultyLevel(val label: String) {
    EASY("Kolay"),
    MEDIUM("Orta"),
    HARD("Zor")
}

class WordConverters {
    @TypeConverter
    fun fromLearningStatus(status: LearningStatus): String = status.name

    @TypeConverter
    fun toLearningStatus(value: String): LearningStatus =
        LearningStatus.entries.firstOrNull { it.name == value } ?: LearningStatus.NEW

    @TypeConverter
    fun fromDifficultyLevel(level: DifficultyLevel): String = level.name

    @TypeConverter
    fun toDifficultyLevel(value: String): DifficultyLevel =
        DifficultyLevel.entries.firstOrNull { it.name == value } ?: DifficultyLevel.MEDIUM

    @TypeConverter
    fun fromStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    @TypeConverter
    fun toStringList(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { idx -> arr.getString(idx) }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

@Entity(
    tableName = "words",
    indices = [
        Index(value = ["englishNormalized"], unique = true),
        Index(value = ["status"]),
        Index(value = ["difficultyLevel"]),
        Index(value = ["category"])
    ]
)
data class Word(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val english: String,
    val englishNormalized: String = english.trim().lowercase(),
    val turkish: String,
    val exampleSentence: String = "",
    val exampleSentences: List<String> = emptyList(),
    val category: String = "Genel",
    val status: LearningStatus = LearningStatus.NEW,
    val lastReviewDate: Long? = null,
    val reviewCount: Int = 0,
    val difficultyLevel: DifficultyLevel = DifficultyLevel.MEDIUM,
    val noteColorIndex: Int = 0,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val streak: Int = 0,
    val intervalDays: Int = 0,
    val nextReviewDate: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isLearned: Boolean
        get() = status == LearningStatus.LEARNED

    val isDifficult: Boolean
        get() = difficultyLevel == DifficultyLevel.HARD

    val allExampleSentences: List<String>
        get() = buildList {
            if (exampleSentence.isNotBlank()) {
                exampleSentence.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach(::add)
            }
            exampleSentences.map { it.trim() }.filter { it.isNotEmpty() && !contains(it) }.forEach(::add)
        }
}
