package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [Word::class, QuizAttemptEntity::class, DailyActivityEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(WordConverters::class)
abstract class WordNoteDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao
    abstract fun wordNoteDao(): WordNoteDao

    companion object {
        @Volatile
        private var INSTANCE: WordNoteDatabase? = null

        fun getInstance(context: Context): WordNoteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WordNoteDatabase::class.java,
                    "wordnote.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
