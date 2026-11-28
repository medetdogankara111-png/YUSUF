package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.preferences.QuizDirection
import com.example.data.preferences.UserSettings
import com.example.domain.QuizEngine
import com.example.domain.QuizMode
import com.example.ui.theme.LocalStickyNotePalette
import com.example.ui.theme.PatrickHandFamily
import com.example.ui.viewmodel.QuizSessionState

@Composable
fun QuizScreen(
    quizState: QuizSessionState,
    totalWordCount: Int,
    settings: UserSettings,
    onStartQuiz: (QuizDirection, QuizMode, Int) -> Unit,
    onSelectOption: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onExitQuiz: () -> Unit,
    onGoToVocabulary: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (quizState.isActive && !quizState.isCompleted) {
        BackHandler { onExitQuiz() }
        ActiveQuizView(
            state = quizState,
            onSelectOption = onSelectOption,
            onNextQuestion = onNextQuestion,
            onExitQuiz = onExitQuiz,
            modifier = modifier
        )
    } else if (quizState.isCompleted) {
        BackHandler { onExitQuiz() }
        QuizResultView(
            state = quizState,
            onRestart = {
                onStartQuiz(quizState.direction, quizState.mode, quizState.questions.size)
            },
            onBackToSetup = onExitQuiz,
            modifier = modifier
        )
    } else {
        QuizSetupView(
            totalWordCount = totalWordCount,
            defaultDirection = settings.defaultQuizDirection,
            defaultCount = settings.defaultQuizCount,
            validationError = quizState.validationError,
            onStartQuiz = onStartQuiz,
            onGoToVocabulary = onGoToVocabulary,
            onClearError = onClearError,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuizSetupView(
    totalWordCount: Int,
    defaultDirection: QuizDirection,
    defaultCount: Int,
    validationError: String?,
    onStartQuiz: (QuizDirection, QuizMode, Int) -> Unit,
    onGoToVocabulary: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDirection by remember(defaultDirection) { mutableStateOf(defaultDirection) }
    var selectedCount by remember(defaultCount) { mutableIntStateOf(defaultCount) }
    var selectedMode by remember { mutableStateOf(QuizMode.SPACED_REPETITION) }

    val countOptions = listOf(5 to "5 Soru", 10 to "10 Soru", 20 to "20 Soru", -1 to "Tümü")

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Çoktan Seçmeli Test",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        if (validationError != null || totalWordCount < QuizEngine.MINIMUM_WORDS_REQUIRED) {
            val msg = validationError
                ?: "Test oluşturmak için en az ${QuizEngine.MINIMUM_WORDS_REQUIRED} kelime gereklidir. Şu an $totalWordCount kelimeniz var."
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null)
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    OutlinedButton(onClick = onGoToVocabulary) {
                        Text("Kelime Ekle / İçe Aktar")
                    }
                }
            }
        }

        // Direction Selection
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Test Yönü", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuizDirection.entries.forEach { dir ->
                        FilterChip(
                            selected = selectedDirection == dir,
                            onClick = {
                                selectedDirection = dir
                                onClearError()
                            },
                            label = { Text(dir.label) },
                            modifier = Modifier.testTag("quiz_dir_${dir.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Question Count Selection
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Soru Sayısı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    countOptions.forEach { (count, label) ->
                        FilterChip(
                            selected = selectedCount == count,
                            onClick = {
                                selectedCount = count
                                onClearError()
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Quiz Mode Selection
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Çalışma Modu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                QuizMode.entries.forEach { mode ->
                    Surface(
                        color = if (selectedMode == mode) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            selectedMode = mode
                            onClearError()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = mode.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = { onStartQuiz(selectedDirection, selectedMode, selectedCount) },
            enabled = totalWordCount >= QuizEngine.MINIMUM_WORDS_REQUIRED,
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quiz_start_button")
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Teste Başla", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun ActiveQuizView(
    state: QuizSessionState,
    onSelectOption: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onExitQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val question = state.currentQuestion ?: return
    val stickyPalette = LocalStickyNotePalette.current
    val answered = state.selectedOptionIndex != null
    val isCorrectAnswer = state.selectedOptionIndex == question.correctIndex
    val progress = (state.currentIndex + 1).toFloat() / state.questions.size.coerceAtLeast(1).toFloat()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Soru ${state.currentIndex + 1} / ${state.questions.size}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = onExitQuiz) {
                Text("Testten Çık")
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
        )

        // Question Sticky Card
        Surface(
            color = stickyPalette.colorFor(question.word.noteColorIndex),
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = stickyPalette.inkColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "${question.direction.label} • ${question.word.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = stickyPalette.inkColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = question.promptText,
                    fontFamily = PatrickHandFamily,
                    style = MaterialTheme.typography.displaySmall,
                    color = stickyPalette.inkColor,
                    textAlign = TextAlign.Center
                )
            }
        }

        // 4 Options
        question.options.forEachIndexed { index, optionText ->
            val isSelected = state.selectedOptionIndex == index
            val isCorrectOption = index == question.correctIndex

            val containerColor = when {
                !answered -> MaterialTheme.colorScheme.surface
                isCorrectOption -> MaterialTheme.colorScheme.tertiaryContainer
                isSelected -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
            }

            val borderColor = when {
                !answered -> MaterialTheme.colorScheme.outline
                isCorrectOption -> MaterialTheme.colorScheme.tertiary
                isSelected -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            }

            Surface(
                color = containerColor,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(if (answered && (isCorrectOption || isSelected)) 2.dp else 1.dp, borderColor),
                onClick = { if (!answered) onSelectOption(index) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_option_$index")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${'A' + index})  $optionText",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    if (answered && isCorrectOption) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Doğru cevap", tint = MaterialTheme.colorScheme.tertiary)
                    } else if (answered && isSelected) {
                        Icon(Icons.Filled.Close, contentDescription = "Yanlış seçim", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (answered) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isCorrectAnswer) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                    }
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isCorrectAnswer) "Doğru Cevap!" else "Yanlış Cevap",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = QuizEngine.buildIncorrectFeedback(question),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Button(
                onClick = onNextQuestion,
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_next_button")
            ) {
                Text(
                    text = if (state.currentIndex + 1 >= state.questions.size) "Sonuçları Gör" else "Sonraki Soru",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun QuizResultView(
    state: QuizSessionState,
    onRestart: () -> Unit,
    onBackToSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = state.questions.size.coerceAtLeast(1)
    val pct = ((state.correctCount * 100.0) / total).toInt()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.EmojiEvents,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp)
        )

        Text(
            text = "Test Tamamlandı!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "%$pct Başarı",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${state.correctCount} Doğru • ${state.incorrectCount} Yanlış (Toplam ${state.questions.size} soru)",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "Aralıklı tekrar aralıkları cevaplarınıza göre güncellendi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (state.missedWords.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tekrar Edilecek Kelimeler (${state.missedWords.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    state.missedWords.distinctBy { it.id }.forEach { w ->
                        Text("• ${w.english} — ${w.turkish}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onBackToSetup,
                modifier = Modifier.weight(1f)
            ) {
                Text("Ayarlara Dön")
            }
            Button(
                onClick = onRestart,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quiz_restart_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tekrarla")
            }
        }
    }
}
