package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiChatMessage
import com.example.data.ai.AiComparisonResult
import com.example.data.ai.AiDailyPlan
import com.example.data.ai.AiExerciseQuestion
import com.example.data.ai.AiExerciseType
import com.example.data.ai.AiRepository
import com.example.data.ai.AiTeacherReport
import com.example.data.ai.AiWordExplanation
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.WordEntity
import com.example.data.repository.VocabularyStats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class AiTab(val label: String) {
    CHAT("Sohbet"),
    EXPLAIN("Kelime Açıkla"),
    COMPARE("Karşılaştır"),
    TEACHER("Öğretmen"),
    EXERCISE("Alıştırma"),
    PLAN("Günlük Plan")
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

class AiViewModel(
    private val aiRepository: AiRepository = PlaceholderAiRepository()
) : ViewModel() {

    val requiresFirebaseSetup: Boolean = aiRepository.requiresFirebaseSetup

    private val _isSheetOpen = MutableStateFlow(false)
    val isSheetOpen: StateFlow<Boolean> = _isSheetOpen.asStateFlow()

    private val _activeTab = MutableStateFlow(AiTab.CHAT)
    val activeTab: StateFlow<AiTab> = _activeTab.asStateFlow()

    // Chat state
    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    // Word Explorer state
    private val _selectedWordForExplain = MutableStateFlow<WordEntity?>(null)
    val selectedWordForExplain: StateFlow<WordEntity?> = _selectedWordForExplain.asStateFlow()

    private val _explainState = MutableStateFlow<AiTaskState<AiWordExplanation>>(AiTaskState.Idle)
    val explainState: StateFlow<AiTaskState<AiWordExplanation>> = _explainState.asStateFlow()

    // Word Comparison state
    private val _compareState = MutableStateFlow<AiTaskState<AiComparisonResult>>(AiTaskState.Idle)
    val compareState: StateFlow<AiTaskState<AiComparisonResult>> = _compareState.asStateFlow()

    // Teacher Analysis state
    private val _teacherState = MutableStateFlow<AiTaskState<AiTeacherReport>>(AiTaskState.Idle)
    val teacherState: StateFlow<AiTaskState<AiTeacherReport>> = _teacherState.asStateFlow()

    // Exercise Generator state
    private val _exerciseState = MutableStateFlow<AiTaskState<AiExerciseQuestion>>(AiTaskState.Idle)
    val exerciseState: StateFlow<AiTaskState<AiExerciseQuestion>> = _exerciseState.asStateFlow()

    // Daily Plan state
    private val _planState = MutableStateFlow<AiTaskState<AiDailyPlan>>(AiTaskState.Idle)
    val planState: StateFlow<AiTaskState<AiDailyPlan>> = _planState.asStateFlow()

    fun openSheet(tab: AiTab = AiTab.CHAT) {
        _activeTab.value = tab
        _isSheetOpen.value = true
    }

    fun closeSheet() {
        _isSheetOpen.value = false
    }

    fun selectTab(tab: AiTab) {
        _activeTab.value = tab
    }

    fun openWordExplorer(word: WordEntity) {
        _selectedWordForExplain.value = word
        _activeTab.value = AiTab.EXPLAIN
        _isSheetOpen.value = true
        explainWord(word.english, word.turkish)
    }

    fun sendChatMessage(text: String, words: List<WordEntity>, stats: VocabularyStats) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isChatLoading.value) return

        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed,
            isPlaceholder = false
        )
        _chatMessages.update { it + userMsg }

        viewModelScope.launch {
            _isChatLoading.value = true
            try {
                val reply = aiRepository.chat(trimmed, _chatMessages.value, words, stats)
                _chatMessages.update { it + reply }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _chatMessages.update {
                    it + AiChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = "Hata: ${e.localizedMessage ?: "Yanıt alınamadı."}",
                        isPlaceholder = true
                    )
                }
            } finally {
                _isChatLoading.value = false
            }
        }
    }

    fun clearChat() {
        _chatMessages.value = emptyList()
    }

    fun explainWord(englishWord: String, existingTurkish: String? = null) {
        val clean = englishWord.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _explainState.value = AiTaskState.Loading
            try {
                val res = aiRepository.explainWord(clean, existingTurkish)
                _explainState.value = AiTaskState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _explainState.value = AiTaskState.Error(e.localizedMessage ?: "Açıklama alınamadı.")
            }
        }
    }

    fun compareWords(wordA: String, wordB: String) {
        if (wordA.isBlank() || wordB.isBlank()) {
            _compareState.value = AiTaskState.Error("Lütfen karşılaştırmak için iki kelime girin.")
            return
        }
        viewModelScope.launch {
            _compareState.value = AiTaskState.Loading
            try {
                val res = aiRepository.compareWords(wordA, wordB)
                _compareState.value = AiTaskState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _compareState.value = AiTaskState.Error(e.localizedMessage ?: "Karşılaştırma alınamadı.")
            }
        }
    }

    fun analyzePerformance(words: List<WordEntity>, stats: VocabularyStats) {
        viewModelScope.launch {
            _teacherState.value = AiTaskState.Loading
            try {
                val res = aiRepository.analyzePerformance(words, stats)
                _teacherState.value = AiTaskState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _teacherState.value = AiTaskState.Error(e.localizedMessage ?: "Analiz oluşturulamadı.")
            }
        }
    }

    fun generateExercise(type: AiExerciseType, words: List<WordEntity>, useUserVocabulary: Boolean) {
        viewModelScope.launch {
            _exerciseState.value = AiTaskState.Loading
            try {
                val res = aiRepository.generateExercise(type, words, useUserVocabulary)
                _exerciseState.value = AiTaskState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _exerciseState.value = AiTaskState.Error(e.localizedMessage ?: "Alıştırma oluşturulamadı.")
            }
        }
    }

    fun generateDailyPlan(words: List<WordEntity>, stats: VocabularyStats, dailyGoal: Int) {
        viewModelScope.launch {
            _planState.value = AiTaskState.Loading
            try {
                val res = aiRepository.generateDailyPlan(words, stats, dailyGoal)
                _planState.value = AiTaskState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _planState.value = AiTaskState.Error(e.localizedMessage ?: "Günlük plan oluşturulamadı.")
            }
        }
    }
}
