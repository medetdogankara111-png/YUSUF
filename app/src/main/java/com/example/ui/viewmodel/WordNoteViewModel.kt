package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.WordEntity
import com.example.data.local.WordNoteDatabase
import com.example.data.preferences.QuizDirection
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserSettings
import com.example.data.repository.DailyActivityPoint
import com.example.data.repository.VocabularyRepository
import com.example.data.repository.VocabularyStats
import com.example.domain.BulkImportParser
import com.example.domain.BulkPreviewItem
import com.example.domain.ParsedLineStatus
import com.example.domain.QuizEngine
import com.example.domain.QuizGenerationResult
import com.example.domain.QuizMode
import com.example.domain.QuizQuestion
import com.example.domain.SpacedRepetitionEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class VocabStatusFilter(val label: String) {
    ALL("Tümü"),
    LEARNED("Öğrenilen"),
    UNLEARNED("Öğrenilmemiş"),
    DIFFICULT("Zor"),
    REVISION("Tekrar Gereken")
}

enum class VocabSortOption(val label: String) {
    NEWEST("En Yeni"),
    ALPHA_ASC("A → Z"),
    ALPHA_DESC("Z → A"),
    DIFFICULTY("Zorluk Öncelikli")
}

enum class StickyFilterMode(val label: String) {
    ALL("Tümü"),
    LEARNED("Öğrenilen"),
    DIFFICULT("Zorlar"),
    UNLEARNED("Öğrenilmemiş")
}

data class QuizSessionState(
    val isActive: Boolean = false,
    val isCompleted: Boolean = false,
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val missedWords: List<WordEntity> = emptyList(),
    val direction: QuizDirection = QuizDirection.EN_TO_TR,
    val mode: QuizMode = QuizMode.RANDOM,
    val validationError: String? = null
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentIndex)
}

class WordNoteViewModel(application: Application) : AndroidViewModel(application) {
    private val database = WordNoteDatabase.getInstance(application)
    val repository = VocabularyRepository(database.wordDao(), database.wordNoteDao())
    private val settingsRepository = SettingsRepository(application)

    val allWords: StateFlow<List<WordEntity>> = repository.allWords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    val stats: StateFlow<VocabularyStats> = combine(
        repository.allWords,
        repository.quizAttempts,
        repository.dailyActivities
    ) { words, attempts, activities ->
        repository.computeStats(words, attempts, activities)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VocabularyStats())

    val weeklyActivity: StateFlow<List<DailyActivityPoint>> = repository.dailyActivities
        .combine(repository.allWords) { activities, _ ->
            repository.buildLast7DaysActivity(activities)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Vocabulary screen filters
    private val _vocabSearch = MutableStateFlow("")
    val vocabSearch: StateFlow<String> = _vocabSearch.asStateFlow()

    private val _vocabStatusFilter = MutableStateFlow(VocabStatusFilter.ALL)
    val vocabStatusFilter: StateFlow<VocabStatusFilter> = _vocabStatusFilter.asStateFlow()

    private val _vocabSort = MutableStateFlow(VocabSortOption.NEWEST)
    val vocabSort: StateFlow<VocabSortOption> = _vocabSort.asStateFlow()

    val filteredVocabulary: StateFlow<List<WordEntity>> = combine(
        allWords,
        _vocabSearch,
        _vocabStatusFilter,
        _vocabSort
    ) { words, query, filter, sort ->
        val q = query.trim().lowercase()
        val filtered = words.filter { w ->
            val matchesQuery = q.isEmpty() ||
                w.english.lowercase().contains(q) ||
                w.turkish.lowercase().contains(q) ||
                w.category.lowercase().contains(q)
            val matchesStatus = when (filter) {
                VocabStatusFilter.ALL -> true
                VocabStatusFilter.LEARNED -> w.isLearned
                VocabStatusFilter.UNLEARNED -> !w.isLearned
                VocabStatusFilter.DIFFICULT -> w.isDifficult
                VocabStatusFilter.REVISION -> SpacedRepetitionEngine.requiresRevision(w)
            }
            matchesQuery && matchesStatus
        }
        when (sort) {
            VocabSortOption.NEWEST -> filtered.sortedByDescending { it.createdAt }
            VocabSortOption.ALPHA_ASC -> filtered.sortedBy { it.english.lowercase() }
            VocabSortOption.ALPHA_DESC -> filtered.sortedByDescending { it.english.lowercase() }
            VocabSortOption.DIFFICULTY -> SpacedRepetitionEngine.sortByRevisionPriority(filtered)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Sticky notes filters & random seed
    private val _stickySearch = MutableStateFlow("")
    val stickySearch: StateFlow<String> = _stickySearch.asStateFlow()

    private val _stickyCategory = MutableStateFlow("Tümü")
    val stickyCategory: StateFlow<String> = _stickyCategory.asStateFlow()

    private val _stickyFilterMode = MutableStateFlow(StickyFilterMode.ALL)
    val stickyFilterMode: StateFlow<StickyFilterMode> = _stickyFilterMode.asStateFlow()

    private val _stickyShuffleOrder = MutableStateFlow<List<Long>>(emptyList())

    val availableCategories: StateFlow<List<String>> = allWords
        .combine(_stickyCategory) { words, _ ->
            listOf("Tümü") + words.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf("Tümü"))

    val filteredStickyNotes: StateFlow<List<WordEntity>> = combine(
        allWords,
        _stickySearch,
        _stickyCategory,
        _stickyFilterMode,
        _stickyShuffleOrder
    ) { words, query, cat, mode, shuffleOrder ->
        val q = query.trim().lowercase()
        val filtered = words.filter { w ->
            val matchesQuery = q.isEmpty() ||
                w.english.lowercase().contains(q) ||
                w.turkish.lowercase().contains(q)
            val matchesCat = cat == "Tümü" || w.category.equals(cat, ignoreCase = true)
            val matchesMode = when (mode) {
                StickyFilterMode.ALL -> true
                StickyFilterMode.LEARNED -> w.isLearned
                StickyFilterMode.DIFFICULT -> w.isDifficult
                StickyFilterMode.UNLEARNED -> !w.isLearned
            }
            matchesQuery && matchesCat && matchesMode
        }
        if (shuffleOrder.isEmpty()) {
            filtered
        } else {
            val rank = shuffleOrder.withIndex().associate { it.value to it.index }
            filtered.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Quiz state
    private val _quizState = MutableStateFlow(QuizSessionState())
    val quizState: StateFlow<QuizSessionState> = _quizState.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>()
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    private fun emitMessage(message: String) {
        viewModelScope.launch { _snackbarMessages.emit(message) }
    }

    fun setVocabSearch(query: String) { _vocabSearch.value = query }
    fun setVocabStatusFilter(filter: VocabStatusFilter) { _vocabStatusFilter.value = filter }
    fun setVocabSort(sort: VocabSortOption) { _vocabSort.value = sort }

    fun setStickySearch(query: String) { _stickySearch.value = query }
    fun setStickyCategory(category: String) { _stickyCategory.value = category }
    fun setStickyFilterMode(mode: StickyFilterMode) { _stickyFilterMode.value = mode }

    fun shuffleStickyNotes() {
        _stickyShuffleOrder.value = allWords.value.map { it.id }.shuffled()
        emitMessage("Yapışkan notlar rastgele karıştırıldı.")
    }

    fun clearStickyShuffle() {
        _stickyShuffleOrder.value = emptyList()
    }

    fun addWord(
        english: String,
        turkish: String,
        exampleSentence: String,
        category: String,
        noteColorIndex: Int,
        isLearned: Boolean,
        isDifficult: Boolean,
        onResult: (Result<Long>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.addWord(
                english = english,
                turkish = turkish,
                exampleSentence = exampleSentence,
                category = category,
                noteColorIndex = noteColorIndex,
                isLearned = isLearned,
                isDifficult = isDifficult
            )
            result.onSuccess {
                emitMessage("\"${english.trim()}\" kelimesi eklendi.")
            }.onFailure { err ->
                emitMessage(err.message ?: "Kelime eklenemedi.")
            }
            onResult(result)
        }
    }

    fun updateWord(word: WordEntity, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.updateWord(word)
            result.onSuccess {
                emitMessage("\"${word.english.trim()}\" güncellendi.")
            }.onFailure { err ->
                emitMessage(err.message ?: "Güncelleme başarısız.")
            }
            onResult(result)
        }
    }

    fun deleteWord(word: WordEntity) {
        viewModelScope.launch {
            repository.deleteWord(word.id)
            emitMessage("\"${word.english}\" silindi.")
        }
    }

    fun toggleLearned(word: WordEntity) {
        viewModelScope.launch { repository.toggleLearned(word) }
    }

    fun toggleDifficult(word: WordEntity) {
        viewModelScope.launch { repository.toggleDifficult(word) }
    }

    fun saveAiExampleToWord(wordId: Long, example: String) {
        viewModelScope.launch {
            val ok = repository.appendExampleToWord(wordId, example)
            if (ok) {
                emitMessage("AI örnek cümlesi kelime kartına kaydedildi.")
            } else {
                emitMessage("Örnek cümle kaydedilemedi.")
            }
        }
    }

    fun loadStarterPack() {
        viewModelScope.launch {
            val added = repository.insertStarterPack()
            if (added > 0) {
                emitMessage("$added başlangıç kelimesi eklendi.")
            } else {
                emitMessage("Başlangıç kelimeleri zaten listenizde mevcut.")
            }
        }
    }

    fun previewBulkImport(rawText: String, defaultCategory: String = "Genel"): List<BulkPreviewItem> {
        val existing = allWords.value.map { it.englishNormalized }.toSet()
        return BulkImportParser.parse(rawText, existing, defaultCategory)
    }

    fun commitBulkImport(items: List<BulkPreviewItem>, onDone: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val valid = items.filter { it.status == ParsedLineStatus.Valid }
            val entities = valid.mapIndexed { idx, item ->
                WordEntity(
                    english = item.english,
                    englishNormalized = item.english.lowercase(),
                    turkish = item.turkish,
                    exampleSentence = item.exampleSentence,
                    category = item.category,
                    noteColorIndex = idx % 5
                )
            }
            val insertedCount = repository.bulkInsertWords(entities)
            emitMessage("$insertedCount yeni kelime toplu olarak eklendi.")
            onDone(insertedCount)
        }
    }

    fun buildExportJson(): String = repository.exportToJson(allWords.value)
    fun buildExportCsv(): String = repository.exportToCsv(allWords.value)

    fun downloadJsonToDevice(onRequireSafPicker: (String) -> Unit = {}) {
        val currentWords = allWords.value
        if (currentWords.isEmpty()) {
            emitMessage("İndirilecek kelime bulunamadı. Önce kelime ekleyin.")
            return
        }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val json = repository.exportToJson(currentWords)
            val outcome = com.example.util.DeviceDownloadHelper.saveJsonToDownloads(
                context = getApplication(),
                jsonContent = json
            )
            when (outcome) {
                is com.example.util.DeviceDownloadOutcome.SavedToDownloads -> {
                    emitMessage("${outcome.fileName} cihazınızın İndirilenler klasörüne indirildi.")
                }
                is com.example.util.DeviceDownloadOutcome.RequiresSafPicker -> {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        onRequireSafPicker(outcome.suggestedFileName)
                    }
                }
                is com.example.util.DeviceDownloadOutcome.Error -> {
                    emitMessage(outcome.message)
                }
            }
        }
    }

    fun importJson(jsonText: String) {
        viewModelScope.launch {
            repository.importFromJson(jsonText)
                .onSuccess { count -> emitMessage("JSON içe aktarıldı: $count yeni kelime eklendi.") }
                .onFailure { err -> emitMessage(err.message ?: "JSON içe aktarma hatası.") }
        }
    }

    fun importCsv(csvText: String) {
        viewModelScope.launch {
            repository.importFromCsv(csvText)
                .onSuccess { count -> emitMessage("CSV içe aktarıldı: $count yeni kelime eklendi.") }
                .onFailure { err -> emitMessage(err.message ?: "CSV içe aktarma hatası.") }
        }
    }

    // Quiz actions
    fun startQuiz(direction: QuizDirection, mode: QuizMode, count: Int) {
        val result = QuizEngine.generateQuiz(
            allWords = allWords.value,
            direction = direction,
            mode = mode,
            requestedCount = count
        )
        when (result) {
            is QuizGenerationResult.InsufficientVocabulary -> {
                _quizState.value = QuizSessionState(
                    isActive = false,
                    validationError = result.message,
                    direction = direction,
                    mode = mode
                )
            }
            is QuizGenerationResult.Success -> {
                _quizState.value = QuizSessionState(
                    isActive = true,
                    isCompleted = false,
                    questions = result.questions,
                    currentIndex = 0,
                    selectedOptionIndex = null,
                    correctCount = 0,
                    incorrectCount = 0,
                    missedWords = emptyList(),
                    direction = direction,
                    mode = mode,
                    validationError = null
                )
            }
        }
    }

    fun clearQuizError() {
        _quizState.update { it.copy(validationError = null) }
    }

    fun selectQuizOption(optionIndex: Int) {
        val state = _quizState.value
        val question = state.currentQuestion ?: return
        if (state.selectedOptionIndex != null) return // already answered

        val isCorrect = optionIndex == question.correctIndex
        _quizState.update {
            it.copy(
                selectedOptionIndex = optionIndex,
                correctCount = it.correctCount + if (isCorrect) 1 else 0,
                incorrectCount = it.incorrectCount + if (!isCorrect) 1 else 0,
                missedWords = if (isCorrect) it.missedWords else it.missedWords + question.word
            )
        }

        viewModelScope.launch {
            repository.recordAnswer(question.word, isCorrect)
        }
    }

    fun nextQuizQuestion() {
        val state = _quizState.value
        if (state.currentIndex + 1 >= state.questions.size) {
            _quizState.update { it.copy(isCompleted = true) }
            viewModelScope.launch {
                repository.recordQuizAttempt(
                    totalQuestions = state.questions.size,
                    correctCount = state.correctCount,
                    incorrectCount = state.incorrectCount,
                    direction = state.direction.name,
                    mode = state.mode.name
                )
            }
        } else {
            _quizState.update {
                it.copy(
                    currentIndex = it.currentIndex + 1,
                    selectedOptionIndex = null
                )
            }
        }
    }

    fun exitQuiz() {
        _quizState.value = QuizSessionState()
    }

    // Settings actions
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setDailyGoal(goal: Int) {
        viewModelScope.launch {
            settingsRepository.setDailyGoal(goal)
            emitMessage("Günlük hedef $goal kelime olarak güncellendi.")
        }
    }

    fun setDefaultQuizDirection(direction: QuizDirection) {
        viewModelScope.launch { settingsRepository.setDefaultQuizDirection(direction) }
    }

    fun setDefaultQuizCount(count: Int) {
        viewModelScope.launch { settingsRepository.setDefaultQuizCount(count) }
    }

    fun resetLearningStatistics() {
        viewModelScope.launch {
            repository.resetAllStatistics()
            emitMessage("Tüm öğrenme istatistikleri sıfırlandı.")
        }
    }

    fun deleteAllVocabulary() {
        viewModelScope.launch {
            repository.deleteAllVocabulary()
            _quizState.value = QuizSessionState()
            emitMessage("Tüm kelime veritabanı temizlendi.")
        }
    }
}
