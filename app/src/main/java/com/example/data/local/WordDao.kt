package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {
    @Query("SELECT * FROM words ORDER BY createdAt DESC")
    fun observeAllWords(): Flow<List<Word>>

    @Query("SELECT * FROM words WHERE status = :status ORDER BY createdAt DESC")
    fun observeWordsByStatus(status: LearningStatus): Flow<List<Word>>

    @Query("SELECT * FROM words WHERE difficultyLevel = :difficultyLevel ORDER BY createdAt DESC")
    fun observeWordsByDifficulty(difficultyLevel: DifficultyLevel): Flow<List<Word>>

    @Query("SELECT * FROM words WHERE category = :category ORDER BY english ASC")
    fun observeWordsByCategory(category: String): Flow<List<Word>>

    @Query(
        """
        SELECT * FROM words
        WHERE status != 'LEARNED'
          AND (nextReviewDate IS NULL OR nextReviewDate <= :nowMillis OR difficultyLevel = 'HARD')
        ORDER BY CASE WHEN difficultyLevel = 'HARD' THEN 0 ELSE 1 END,
                 COALESCE(nextReviewDate, 0) ASC
        """
    )
    fun observeDueWordsForReview(nowMillis: Long): Flow<List<Word>>

    @Query(
        """
        SELECT * FROM words
        WHERE english LIKE '%' || :query || '%'
           OR turkish LIKE '%' || :query || '%'
           OR category LIKE '%' || :query || '%'
        ORDER BY createdAt DESC
        """
    )
    fun searchWords(query: String): Flow<List<Word>>

    @Query("SELECT * FROM words ORDER BY createdAt DESC")
    suspend fun getAllWordsOnce(): List<Word>

    @Query("SELECT * FROM words WHERE id = :id")
    suspend fun getWordById(id: Long): Word?

    @Query("SELECT * FROM words WHERE englishNormalized = :normalized LIMIT 1")
    suspend fun getWordByNormalizedEnglish(normalized: String): Word?

    @Query("SELECT COUNT(*) FROM words")
    fun observeTotalWordCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE status = :status")
    fun observeCountByStatus(status: LearningStatus): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWord(word: Word): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWordsIgnoreDuplicates(words: List<Word>): List<Long>

    @Update
    suspend fun updateWord(word: Word)

    @Query(
        """
        UPDATE words
        SET status = :status,
            lastReviewDate = :lastReviewDate,
            reviewCount = :reviewCount,
            difficultyLevel = :difficultyLevel
        WHERE id = :id
        """
    )
    suspend fun updateLearningProgress(
        id: Long,
        status: LearningStatus,
        lastReviewDate: Long,
        reviewCount: Int,
        difficultyLevel: DifficultyLevel
    )

    @Delete
    suspend fun deleteWord(word: Word)

    @Query("DELETE FROM words WHERE id = :id")
    suspend fun deleteWordById(id: Long)

    @Query("DELETE FROM words")
    suspend fun deleteAllWords()

    @Query(
        """
        UPDATE words SET
            status = 'NEW',
            difficultyLevel = 'MEDIUM',
            correctCount = 0,
            incorrectCount = 0,
            reviewCount = 0,
            streak = 0,
            intervalDays = 0,
            lastReviewDate = NULL,
            nextReviewDate = NULL
        """
    )
    suspend fun resetWordProgress()
}
