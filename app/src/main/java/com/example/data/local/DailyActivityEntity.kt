package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey val dateKey: String, // Format: yyyy-MM-dd
    val wordsReviewed: Int = 0,
    val correctAnswers: Int = 0,
    val incorrectAnswers: Int = 0
)
