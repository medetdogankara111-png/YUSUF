package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.AiDailyPlan
import com.example.data.ai.AiExerciseQuestion
import com.example.data.ai.AiExerciseType
import com.example.data.ai.AiTeacherReport
import com.example.ui.viewmodel.AiTaskState

@Composable
fun AiTeacherTab(
    state: AiTaskState<AiTeacherReport>,
    onAnalyze: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Kişisel Kelime Öğretmeni, gerçek kelime ve test geçmişinizi analiz ederek size özel öneriler sunar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(onClick = onAnalyze, modifier = Modifier.fillMaxWidth()) {
            Text("Performansımı Analiz Et")
        }

        when (state) {
            AiTaskState.Idle -> Unit
            AiTaskState.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is AiTaskState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is AiTaskState.Success -> {
                val report = state.data
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(report.summaryTurkish, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)

                        if (report.frequentMistakeWords.isNotEmpty()) {
                            Text("Sık Hata Yapılanlar:", style = MaterialTheme.typography.labelLarge)
                            Text(report.frequentMistakeWords.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                        }
                        if (report.difficultWords.isNotEmpty()) {
                            Text("Zor Kelimeler:", style = MaterialTheme.typography.labelLarge)
                            Text(report.difficultWords.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                        }
                        if (report.revisionNeededWords.isNotEmpty()) {
                            Text("Tekrar Gerektirenler:", style = MaterialTheme.typography.labelLarge)
                            Text(report.revisionNeededWords.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                        }
                        if (report.strongWords.isNotEmpty()) {
                            Text("Güçlü Olduğunuz Kelimeler:", style = MaterialTheme.typography.labelLarge)
                            Text(report.strongWords.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                        }

                        Text("Öneriler:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        report.recommendations.forEach { rec ->
                            Text("• $rec", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiExerciseTab(
    state: AiExerciseTaskStateAlias,
    hasWords: Boolean,
    onGenerate: (AiExerciseType, Boolean) -> Unit
) {
    var selectedType by remember { mutableStateOf(AiExerciseType.MULTIPLE_CHOICE) }
    var useUserVocab by remember { mutableStateOf(hasWords) }
    var selectedOption by remember(state) { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AiExerciseType.entries.forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    label = { Text(type.label) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Sadece kendi kelimelerimden üret", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = useUserVocab, onCheckedChange = { useUserVocab = it })
        }

        Button(
            onClick = {
                selectedOption = null
                onGenerate(selectedType, useUserVocab)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Alıştırma Oluştur")
        }

        when (state) {
            AiTaskState.Idle -> Unit
            AiTaskState.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is AiTaskState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is AiTaskState.Success -> {
                val q = state.data
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(q.prompt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                        q.options.forEach { option ->
                            val isSelected = selectedOption == option
                            val isCorrect = option == q.correctAnswer
                            OutlinedButton(
                                onClick = { if (selectedOption == null) selectedOption = option },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val prefix = when {
                                    selectedOption == null -> ""
                                    isCorrect -> "✓ "
                                    isSelected -> "✗ "
                                    else -> ""
                                }
                                Text("$prefix$option")
                            }
                        }

                        if (selectedOption != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (selectedOption == q.correctAnswer) {
                                    "Doğru! ${q.explanationTurkish}"
                                } else {
                                    "Yanlış. ${q.explanationTurkish}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedOption == q.correctAnswer) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

private typealias AiExerciseTaskStateAlias = AiTaskState<AiExerciseQuestion>

@Composable
fun AiDailyPlanTab(
    state: AiTaskState<AiDailyPlan>,
    dailyGoal: Int,
    onGenerate: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Günlük $dailyGoal kelime hedefinize ve mevcut tekrar ihtiyacınıza göre kısa bir çalışma oturumu önerir.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(onClick = onGenerate, modifier = Modifier.fillMaxWidth()) {
            Text("Bugünün Planını Oluştur")
        }

        when (state) {
            AiTaskState.Idle -> Unit
            AiTaskState.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is AiTaskState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is AiTaskState.Success -> {
                val plan = state.data
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${plan.title} (~${plan.estimatedMinutes} dk)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        plan.steps.forEach { step ->
                            Text(step, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (plan.targetWords.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Odak Kelimeler:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            plan.targetWords.forEach { item ->
                                Text("• $item", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
