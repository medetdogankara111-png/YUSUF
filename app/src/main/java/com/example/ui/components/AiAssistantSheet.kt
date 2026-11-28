package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.AiWordExplanation
import com.example.data.local.WordEntity
import com.example.data.repository.VocabularyStats
import com.example.ui.viewmodel.AiTab
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.AiViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantSheet(
    aiViewModel: AiViewModel,
    activeTab: AiTab,
    chatMessages: List<com.example.data.ai.AiChatMessage>,
    isChatLoading: Boolean,
    selectedWordForExplain: WordEntity?,
    explainState: AiTaskState<AiWordExplanation>,
    compareState: AiTaskState<com.example.data.ai.AiComparisonResult>,
    teacherState: AiTaskState<com.example.data.ai.AiTeacherReport>,
    exerciseState: AiTaskState<com.example.data.ai.AiExerciseQuestion>,
    planState: AiTaskState<com.example.data.ai.AiDailyPlan>,
    words: List<WordEntity>,
    stats: VocabularyStats,
    dailyGoal: Int,
    onSaveExampleToWord: (wordId: Long, example: String) -> Unit,
    onCopiedNotice: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "WordNote AI",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Kişisel İngilizce Kelime Eğitmeni",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("ai_sheet_close")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Kapat")
                }
            }

            if (aiViewModel.requiresFirebaseSetup) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.ai_firebase_notice),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Horizontal Tab Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { aiViewModel.selectTab(tab) },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("ai_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (activeTab) {
                    AiTab.CHAT -> AiChatTab(
                        messages = chatMessages,
                        isLoading = isChatLoading,
                        onSend = { aiViewModel.sendChatMessage(it, words, stats) },
                        onClear = { aiViewModel.clearChat() },
                        onCopiedNotice = onCopiedNotice
                    )
                    AiTab.EXPLAIN -> AiExplainTab(
                        selectedWord = selectedWordForExplain,
                        state = explainState,
                        onExplain = { eng -> aiViewModel.explainWord(eng, null) },
                        onSaveExample = onSaveExampleToWord
                    )
                    AiTab.COMPARE -> AiCompareTab(
                        state = compareState,
                        onCompare = { a, b -> aiViewModel.compareWords(a, b) }
                    )
                    AiTab.TEACHER -> AiTeacherTab(
                        state = teacherState,
                        onAnalyze = { aiViewModel.analyzePerformance(words, stats) }
                    )
                    AiTab.EXERCISE -> AiExerciseTab(
                        state = exerciseState,
                        hasWords = words.isNotEmpty(),
                        onGenerate = { type, useUserVocab ->
                            aiViewModel.generateExercise(type, words, useUserVocab)
                        }
                    )
                    AiTab.PLAN -> AiDailyPlanTab(
                        state = planState,
                        dailyGoal = dailyGoal,
                        onGenerate = { aiViewModel.generateDailyPlan(words, stats, dailyGoal) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AiChatTab(
    messages: List<com.example.data.ai.AiChatMessage>,
    isLoading: Boolean,
    onSend: (String) -> Unit,
    onClear: () -> Unit,
    onCopiedNotice: (String) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val suggestedPrompts = listOf(
        "Bu kelimeyi açıkla.",
        "Örnek cümleler ver.",
        "Bu iki kelimeyi karşılaştır.",
        "Zor kelimelerden test yap.",
        "Kısa bir kelime alıştırması oluştur."
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Önerilen Sorular",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (messages.isNotEmpty()) {
                FilledTonalButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("ai_clear_chat")
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Temizle", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestedPrompts.forEach { prompt ->
                AssistChip(
                    onClick = { onSend(prompt) },
                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Merhaba! Ben WordNote AI. İngilizce kelimeler, eşanlamlılar, dil bilgisi veya örnek cümleler hakkında Türkçe soru sorabilirsiniz.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (msg.isUser) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.isUser) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (!msg.isUser) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(msg.text))
                                            onCopiedNotice("Yanıt panoya kopyalandı.")
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Yanıtı kopyala",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("WordNote AI yanıt hazırlıyor...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("İngilizce kelime veya soru yazın...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_input")
            )
            Button(
                onClick = {
                    val toSend = inputText
                    inputText = ""
                    onSend(toSend)
                },
                enabled = inputText.isNotBlank() && !isLoading,
                modifier = Modifier.testTag("ai_chat_send")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gönder")
            }
        }
    }
}

@Composable
private fun AiExplainTab(
    selectedWord: WordEntity?,
    state: AiTaskState<AiWordExplanation>,
    onExplain: (String) -> Unit,
    onSaveExample: (wordId: Long, example: String) -> Unit
) {
    var wordInput by remember(selectedWord) { mutableStateOf(selectedWord?.english ?: "") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = wordInput,
                onValueChange = { wordInput = it },
                label = { Text("İngilizce Kelime") },
                placeholder = { Text("Örn: Resilient") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { onExplain(wordInput) },
                enabled = wordInput.isNotBlank()
            ) {
                Text("Açıkla")
            }
        }

        when (state) {
            AiTaskState.Idle -> Text(
                text = "Bir İngilizce kelime yazın veya herhangi bir yapışkan notun arkasından 'WordNote AI'a Sor' butonuna basın.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AiTaskState.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is AiTaskState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is AiTaskState.Success -> {
                val exp = state.data
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(exp.word, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Türkçe Anlam: ${exp.turkishMeaning}", style = MaterialTheme.typography.titleMedium)
                        Text("Telaffuz: ${exp.pronunciation}", style = MaterialTheme.typography.bodySmall)
                        Text("Sözcük Türü: ${exp.partOfSpeech}", style = MaterialTheme.typography.bodySmall)
                        Text("İngilizce Tanım: ${exp.englishDefinition}", style = MaterialTheme.typography.bodyMedium)

                        Text("Örnek Cümleler:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        exp.examples.forEach { (en, tr) ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(en, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(tr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (selectedWord != null && selectedWord.english.equals(exp.word, ignoreCase = true)) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        FilledTonalButton(
                                            onClick = { onSaveExample(selectedWord.id, en) }
                                        ) {
                                            Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Örneği Kelimeye Kaydet", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }

                        Text("Eşanlamlılar: ${exp.synonyms.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        Text("Zıt Anlamlılar: ${exp.antonyms.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        Text("Yaygın Hatalar: ${exp.commonMistakes}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun AiCompareTab(
    state: AiTaskState<com.example.data.ai.AiComparisonResult>,
    onCompare: (String, String) -> Unit
) {
    var wordA by remember { mutableStateOf("Affect") }
    var wordB by remember { mutableStateOf("Effect") }

    val presets = listOf("Affect" to "Effect", "Borrow" to "Lend", "Say" to "Tell")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { (a, b) ->
                AssistChip(
                    onClick = {
                        wordA = a
                        wordB = b
                        onCompare(a, b)
                    },
                    label = { Text("$a vs $b") }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = wordA,
                onValueChange = { wordA = it },
                label = { Text("1. Kelime") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = wordB,
                onValueChange = { wordB = it },
                label = { Text("2. Kelime") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Button(
            onClick = { onCompare(wordA, wordB) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Farkları Açıkla")
        }

        when (state) {
            AiTaskState.Idle -> Unit
            AiTaskState.Loading -> Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is AiTaskState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is AiTaskState.Success -> {
                val res = state.data
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${res.wordA} vs ${res.wordB}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(res.summaryTurkish, style = MaterialTheme.typography.bodyMedium)
                        res.keyDifferences.forEach { diff ->
                            Text("• $diff", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Örnek 1: ${res.exampleA}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Text("Örnek 2: ${res.exampleB}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
