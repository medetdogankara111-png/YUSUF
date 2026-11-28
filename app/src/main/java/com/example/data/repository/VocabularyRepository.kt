package com.example.data.repository

import com.example.data.local.DailyActivityEntity
import com.example.data.local.DifficultyLevel
import com.example.data.local.LearningStatus
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.Word
import com.example.data.local.WordDao
import com.example.data.local.WordNoteDao
import com.example.domain.BulkImportParser
import com.example.domain.SpacedRepetitionEngine
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyActivityPoint(
    val dateKey: String,
    val dayLabel: String,
    val reviewedCount: Int,
    val correctCount: Int
)

data class VocabularyStats(
    val totalWords: Int = 0,
    val learnedWords: Int = 0,
    val unlearnedWords: Int = 0,
    val wordsRequiringRevision: Int = 0,
    val totalQuizAttempts: Int = 0,
    val totalCorrectAnswers: Int = 0,
    val totalIncorrectAnswers: Int = 0,
    val overallSuccessPercentage: Int = 0,
    val todayReviewedCount: Int = 0
)

class VocabularyRepository(
    private val wordDao: WordDao,
    private val activityDao: WordNoteDao
) {

    val allWords: Flow<List<Word>> = wordDao.observeAllWords()
    val quizAttempts: Flow<List<QuizAttemptEntity>> = activityDao.observeQuizAttempts()
    val dailyActivities: Flow<List<DailyActivityEntity>> = activityDao.observeDailyActivities()

    fun observeWordsByStatus(status: LearningStatus): Flow<List<Word>> =
        wordDao.observeWordsByStatus(status)

    fun observeWordsByDifficulty(level: DifficultyLevel): Flow<List<Word>> =
        wordDao.observeWordsByDifficulty(level)

    suspend fun getAllWordsOnce(): List<Word> = wordDao.getAllWordsOnce()

    suspend fun addWord(
        english: String,
        turkish: String,
        exampleSentence: String,
        category: String,
        noteColorIndex: Int,
        isLearned: Boolean = false,
        isDifficult: Boolean = false
    ): Result<Long> {
        val cleanEng = english.trim()
        val cleanTr = turkish.trim()
        if (cleanEng.isEmpty() || cleanTr.isEmpty()) {
            return Result.failure(IllegalArgumentException("İngilizce kelime ve Türkçe anlam zorunludur."))
        }
        val normalized = cleanEng.lowercase()
        if (wordDao.getWordByNormalizedEnglish(normalized) != null) {
            return Result.failure(IllegalStateException("\"$cleanEng\" kelimesi zaten listenizde mevcut."))
        }
        val cleanExample = exampleSentence.trim()
        val id = wordDao.insertWord(
            Word(
                english = cleanEng,
                englishNormalized = normalized,
                turkish = cleanTr,
                exampleSentence = cleanExample,
                exampleSentences = if (cleanExample.isNotEmpty()) listOf(cleanExample) else emptyList(),
                category = category.trim().ifEmpty { "Genel" },
                status = if (isLearned) LearningStatus.LEARNED else LearningStatus.NEW,
                difficultyLevel = if (isDifficult) DifficultyLevel.HARD else DifficultyLevel.MEDIUM,
                noteColorIndex = noteColorIndex.coerceIn(0, 4)
            )
        )
        return Result.success(id)
    }

    suspend fun updateWord(word: Word): Result<Unit> {
        val cleanEng = word.english.trim()
        val cleanTr = word.turkish.trim()
        if (cleanEng.isEmpty() || cleanTr.isEmpty()) {
            return Result.failure(IllegalArgumentException("İngilizce kelime ve Türkçe anlam zorunludur."))
        }
        val normalized = cleanEng.lowercase()
        val existing = wordDao.getWordByNormalizedEnglish(normalized)
        if (existing != null && existing.id != word.id) {
            return Result.failure(IllegalStateException("\"$cleanEng\" adlı başka bir kelime zaten mevcut."))
        }
        val cleanExample = word.exampleSentence.trim()
        val mergedSentences = cleanExample.lines().map { it.trim() }.filter { it.isNotEmpty() }
        wordDao.updateWord(
            word.copy(
                english = cleanEng,
                englishNormalized = normalized,
                turkish = cleanTr,
                exampleSentence = cleanExample,
                exampleSentences = mergedSentences,
                category = word.category.trim().ifEmpty { "Genel" }
            )
        )
        return Result.success(Unit)
    }

    suspend fun toggleLearned(word: Word) {
        val nextStatus = if (word.isLearned) {
            if (word.reviewCount > 0) LearningStatus.REVIEWING else LearningStatus.NEW
        } else {
            LearningStatus.LEARNED
        }
        wordDao.updateWord(word.copy(status = nextStatus))
    }

    suspend fun toggleDifficult(word: Word) {
        val nextDifficulty = if (word.isDifficult) DifficultyLevel.MEDIUM else DifficultyLevel.HARD
        wordDao.updateWord(word.copy(difficultyLevel = nextDifficulty))
    }

    suspend fun appendExampleToWord(wordId: Long, newExample: String): Boolean {
        val current = wordDao.getWordById(wordId) ?: return false
        val trimmed = newExample.trim()
        if (trimmed.isEmpty()) return false
        val updatedExample = if (current.exampleSentence.isBlank()) {
            trimmed
        } else if (current.exampleSentence.contains(trimmed, ignoreCase = true)) {
            current.exampleSentence
        } else {
            "${current.exampleSentence}\n$trimmed"
        }
        val updatedList = (current.allExampleSentences + trimmed).distinct()
        wordDao.updateWord(
            current.copy(
                exampleSentence = updatedExample,
                exampleSentences = updatedList
            )
        )
        return true
    }

    suspend fun deleteWord(wordId: Long) {
        wordDao.deleteWordById(wordId)
    }

    suspend fun bulkInsertWords(items: List<Word>): Int {
        if (items.isEmpty()) return 0
        val inserted = wordDao.insertWordsIgnoreDuplicates(items)
        return inserted.count { it != -1L }
    }

    suspend fun recordAnswer(word: Word, isCorrect: Boolean) {
        val now = System.currentTimeMillis()
        val updated = SpacedRepetitionEngine.applyReview(word, isCorrect, now)
        wordDao.updateWord(updated)

        val todayKey = todayDateKey(now)
        val currentDaily = activityDao.getDailyActivity(todayKey) ?: DailyActivityEntity(dateKey = todayKey)
        activityDao.upsertDailyActivity(
            currentDaily.copy(
                wordsReviewed = currentDaily.wordsReviewed + 1,
                correctAnswers = currentDaily.correctAnswers + if (isCorrect) 1 else 0,
                incorrectAnswers = currentDaily.incorrectAnswers + if (!isCorrect) 1 else 0
            )
        )
    }

    suspend fun recordQuizAttempt(
        totalQuestions: Int,
        correctCount: Int,
        incorrectCount: Int,
        direction: String,
        mode: String
    ) {
        activityDao.insertQuizAttempt(
            QuizAttemptEntity(
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                incorrectCount = incorrectCount,
                direction = direction,
                mode = mode
            )
        )
    }

    suspend fun resetAllStatistics() {
        wordDao.resetWordProgress()
        activityDao.deleteAllQuizAttempts()
        activityDao.deleteAllDailyActivities()
    }

    suspend fun deleteAllVocabulary() {
        wordDao.deleteAllWords()
        activityDao.deleteAllQuizAttempts()
        activityDao.deleteAllDailyActivities()
    }

    suspend fun insertStarterPack(): Int {
        val baseTime = System.currentTimeMillis()
        val starter = listOf(
            Word(english = "Resilient", turkish = "Dayanıklı, çabuk toparlanan", exampleSentence = "She remained resilient despite all difficulties.", category = "Akademik", noteColorIndex = 0, createdAt = baseTime - 11000),
            Word(english = "Achieve", turkish = "Başarmak, elde etmek", exampleSentence = "You can achieve your goals with daily practice.", category = "Fiiller", noteColorIndex = 1, createdAt = baseTime - 10000),
            Word(english = "Accurate", turkish = "Doğru, kesin", exampleSentence = "Please make sure the translation is accurate.", category = "Genel", noteColorIndex = 2, createdAt = baseTime - 9000),
            Word(english = "Collaborate", turkish = "İş birliği yapmak", exampleSentence = "Our team will collaborate on the new project.", category = "İş", noteColorIndex = 3, createdAt = baseTime - 8000),
            Word(english = "Abandon", turkish = "Terk etmek, vazgeçmek", exampleSentence = "Never abandon your curiosity when learning.", category = "Fiiller", noteColorIndex = 4, createdAt = baseTime - 7000),
            Word(english = "Itinerary", turkish = "Seyahat planı, güzergah", exampleSentence = "We reviewed our travel itinerary before boarding.", category = "Seyahat", noteColorIndex = 0, createdAt = baseTime - 6000),
            Word(english = "Eloquent", turkish = "Güzel ve etkili konuşan", exampleSentence = "He gave an eloquent speech at the conference.", category = "Akademik", noteColorIndex = 1, createdAt = baseTime - 5000),
            Word(english = "Feasible", turkish = "Uygulanabilir, mümkün", exampleSentence = "Is this timeline feasible for the launch?", category = "İş", noteColorIndex = 2, createdAt = baseTime - 4000),
            Word(english = "Grateful", turkish = "Minnettar", exampleSentence = "I am grateful for your thoughtful feedback.", category = "Günlük", noteColorIndex = 3, createdAt = baseTime - 3000),
            Word(english = "Persist", turkish = "Israr etmek, devam etmek", exampleSentence = "If you persist, you will master these words.", category = "Fiiller", noteColorIndex = 4, createdAt = baseTime - 2000),
            Word(english = "Curious", turkish = "Meraklı", exampleSentence = "Curious learners ask better questions.", category = "Günlük", noteColorIndex = 0, createdAt = baseTime - 1000),
            Word(english = "Diligent", turkish = "Çalışkan, özenli", exampleSentence = "Diligent study habits lead to lasting fluency.", category = "Akademik", noteColorIndex = 1, createdAt = baseTime)
        )
        return bulkInsertWords(starter)
    }

    fun exportToJson(words: List<Word>): String {
        val root = JSONObject()
        root.put("app", "WORDNOTE")
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())
        val arr = JSONArray()
        for (w in words) {
            val obj = JSONObject()
            obj.put("english", w.english)
            obj.put("turkish", w.turkish)
            obj.put("exampleSentence", w.exampleSentence)
            obj.put("exampleSentences", JSONArray(w.allExampleSentences))
            obj.put("category", w.category)
            obj.put("status", w.status.name)
            obj.put("difficultyLevel", w.difficultyLevel.name)
            obj.put("noteColorIndex", w.noteColorIndex)
            obj.put("isLearned", w.isLearned)
            obj.put("isDifficult", w.isDifficult)
            obj.put("correctCount", w.correctCount)
            obj.put("incorrectCount", w.incorrectCount)
            obj.put("reviewCount", w.reviewCount)
            obj.put("streak", w.streak)
            obj.put("intervalDays", w.intervalDays)
            if (w.lastReviewDate != null) obj.put("lastReviewDate", w.lastReviewDate)
            if (w.nextReviewDate != null) obj.put("nextReviewDate", w.nextReviewDate)
            obj.put("createdAt", w.createdAt)
            arr.put(obj)
        }
        root.put("words", arr)
        return root.toString(2)
    }

    suspend fun importFromJson(jsonText: String): Result<Int> {
        return try {
            val trimmed = jsonText.trim()
            val array = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                JSONObject(trimmed).getJSONArray("words")
            }
            val parsed = mutableListOf<Word>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val eng = obj.optString("english", "").trim()
                val tr = obj.optString("turkish", "").trim()
                if (eng.isEmpty() || tr.isEmpty()) continue

                val status = obj.optString("status", "").let { raw ->
                    LearningStatus.entries.firstOrNull { it.name == raw }
                } ?: if (obj.optBoolean("isLearned", false)) LearningStatus.LEARNED else LearningStatus.NEW

                val difficulty = obj.optString("difficultyLevel", "").let { raw ->
                    DifficultyLevel.entries.firstOrNull { it.name == raw }
                } ?: if (obj.optBoolean("isDifficult", false)) DifficultyLevel.HARD else DifficultyLevel.MEDIUM

                val exampleStr = obj.optString("exampleSentence", "")
                val exampleArr = obj.optJSONArray("exampleSentences")
                val exampleList = if (exampleArr != null) {
                    List(exampleArr.length()) { idx -> exampleArr.optString(idx) }.filter { it.isNotBlank() }
                } else {
                    exampleStr.lines().map { it.trim() }.filter { it.isNotEmpty() }
                }

                parsed.add(
                    Word(
                        english = eng,
                        englishNormalized = eng.lowercase(),
                        turkish = tr,
                        exampleSentence = exampleStr.ifBlank { exampleList.joinToString("\n") },
                        exampleSentences = exampleList,
                        category = obj.optString("category", "Genel").ifBlank { "Genel" },
                        status = status,
                        difficultyLevel = difficulty,
                        noteColorIndex = obj.optInt("noteColorIndex", i % 5).coerceIn(0, 4),
                        correctCount = obj.optInt("correctCount", 0),
                        incorrectCount = obj.optInt("incorrectCount", 0),
                        reviewCount = obj.optInt("reviewCount", 0),
                        streak = obj.optInt("streak", 0),
                        intervalDays = obj.optInt("intervalDays", 0),
                        lastReviewDate = if (obj.has("lastReviewDate")) obj.optLong("lastReviewDate") else null,
                        nextReviewDate = if (obj.has("nextReviewDate")) obj.optLong("nextReviewDate") else null,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis() + i)
                    )
                )
            }
            val count = bulkInsertWords(parsed)
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Geçersiz JSON dosyası: ${e.localizedMessage}"))
        }
    }

    fun exportToCsv(words: List<Word>): String {
        val sb = StringBuilder()
        sb.appendLine("english,turkish,exampleSentence,category,status,difficultyLevel,reviewCount,lastReviewDate")
        for (w in words) {
            sb.append(csvEscape(w.english)).append(',')
            sb.append(csvEscape(w.turkish)).append(',')
            sb.append(csvEscape(w.exampleSentence)).append(',')
            sb.append(csvEscape(w.category)).append(',')
            sb.append(w.status.name).append(',')
            sb.append(w.difficultyLevel.name).append(',')
            sb.append(w.reviewCount).append(',')
            sb.append(w.lastReviewDate?.toString().orEmpty()).append('\n')
        }
        return sb.toString()
    }

    suspend fun importFromCsv(csvText: String): Result<Int> {
        return try {
            val lines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val parsed = mutableListOf<Word>()
            for ((idx, line) in lines.withIndex()) {
                if (idx == 0 && line.lowercase().startsWith("english,")) continue
                val cols = BulkImportParser.parseCsvRow(line)
                if (cols.size < 2) continue
                val eng = cols[0].trim()
                val tr = cols[1].trim()
                if (eng.isEmpty() || tr.isEmpty()) continue
                val example = cols.getOrNull(2)?.trim().orEmpty()
                val col4 = cols.getOrNull(4)?.trim().orEmpty()
                val col5 = cols.getOrNull(5)?.trim().orEmpty()

                val status = LearningStatus.entries.firstOrNull { it.name.equals(col4, ignoreCase = true) }
                    ?: if (col4.equals("true", ignoreCase = true)) LearningStatus.LEARNED else LearningStatus.NEW
                val difficulty = DifficultyLevel.entries.firstOrNull { it.name.equals(col5, ignoreCase = true) }
                    ?: if (col5.equals("true", ignoreCase = true)) DifficultyLevel.HARD else DifficultyLevel.MEDIUM

                parsed.add(
                    Word(
                        english = eng,
                        englishNormalized = eng.lowercase(),
                        turkish = tr,
                        exampleSentence = example,
                        exampleSentences = if (example.isNotEmpty()) listOf(example) else emptyList(),
                        category = cols.getOrNull(3)?.trim()?.ifEmpty { "Genel" } ?: "Genel",
                        status = status,
                        difficultyLevel = difficulty,
                        reviewCount = cols.getOrNull(6)?.trim()?.toIntOrNull() ?: 0,
                        lastReviewDate = cols.getOrNull(7)?.trim()?.toLongOrNull(),
                        noteColorIndex = idx % 5
                    )
                )
            }
            val count = bulkInsertWords(parsed)
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("CSV dosyası okunamadı: ${e.localizedMessage}"))
        }
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    fun computeStats(
        words: List<Word>,
        attempts: List<QuizAttemptEntity>,
        activities: List<DailyActivityEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): VocabularyStats {
        val total = words.size
        val learned = words.count { it.isLearned }
        val unlearned = total - learned
        val revision = words.count { SpacedRepetitionEngine.requiresRevision(it, nowMillis) }

        val quizCorrect = attempts.sumOf { it.correctCount }
        val quizIncorrect = attempts.sumOf { it.incorrectCount }
        val wordCorrect = words.sumOf { it.correctCount }
        val wordIncorrect = words.sumOf { it.incorrectCount }

        val totalCorrect = maxOf(quizCorrect, wordCorrect)
        val totalIncorrect = maxOf(quizIncorrect, wordIncorrect)
        val totalAnswers = totalCorrect + totalIncorrect
        val successPct = if (totalAnswers > 0) ((totalCorrect * 100.0) / totalAnswers).toInt() else 0

        val todayKey = todayDateKey(nowMillis)
        val todayReviewed = activities.firstOrNull { it.dateKey == todayKey }?.wordsReviewed ?: 0

        return VocabularyStats(
            totalWords = total,
            learnedWords = learned,
            unlearnedWords = unlearned,
            wordsRequiringRevision = revision,
            totalQuizAttempts = attempts.size,
            totalCorrectAnswers = totalCorrect,
            totalIncorrectAnswers = totalIncorrect,
            overallSuccessPercentage = successPct,
            todayReviewedCount = todayReviewed
        )
    }

    fun buildLast7DaysActivity(
        activities: List<DailyActivityEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DailyActivityPoint> {
        val byKey = activities.associateBy { it.dateKey }
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("EEE", Locale("tr", "TR"))
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }

        val points = mutableListOf<DailyActivityPoint>()
        for (offset in -6..0) {
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val date = Date(c.timeInMillis)
            val key = keyFmt.format(date)
            val label = dayFmt.format(date).replace(".", "").take(3).replaceFirstChar { it.uppercase() }
            val entity = byKey[key]
            points.add(
                DailyActivityPoint(
                    dateKey = key,
                    dayLabel = label,
                    reviewedCount = entity?.wordsReviewed ?: 0,
                    correctCount = entity?.correctAnswers ?: 0
                )
            )
        }
        return points
    }

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
    }
}
