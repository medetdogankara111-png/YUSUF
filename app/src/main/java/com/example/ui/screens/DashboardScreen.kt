package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.WordEntity
import com.example.data.repository.DailyActivityPoint
import com.example.data.repository.VocabularyStats
import com.example.ui.components.WeeklyActivityChart
import com.example.ui.theme.LocalStickyNotePalette

@Composable
fun DashboardScreen(
    stats: VocabularyStats,
    weeklyActivity: List<DailyActivityPoint>,
    recentWords: List<WordEntity>,
    dailyGoal: Int,
    onStartQuizClick: () -> Unit,
    onStickyNotesClick: () -> Unit,
    onAiTutorClick: () -> Unit,
    onAddWordClick: () -> Unit,
    onLoadStarterPack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stickyPalette = LocalStickyNotePalette.current
    val dailyProgress by animateFloatAsState(
        targetValue = if (dailyGoal > 0) (stats.todayReviewedCount.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f) else 0f,
        label = "daily_goal_progress"
    )
    val learnedProgress by animateFloatAsState(
        targetValue = if (stats.totalWords > 0) (stats.learnedWords.toFloat() / stats.totalWords.toFloat()).coerceIn(0f, 1f) else 0f,
        label = "learned_progress"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_notes_1795809785755),
                            contentDescription = "WORDNOTE yapışkan not çalışma masası",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        )
                    }
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "WORDNOTE Çalışma Panosu",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Yapışkan notlar, akıllı aralıklı tekrar ve yapay zeka desteği ile İngilizce kelime hazinenizi geliştirin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onStartQuizClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_quick_quiz")
                            ) {
                                Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test Çöz", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = onStickyNotesClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_quick_notes")
                            ) {
                                Icon(Icons.Filled.StickyNote2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Notlar", maxLines = 1)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = onAiTutorClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_quick_ai")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("WordNote AI Eğitmenini Aç")
                        }
                    }
                }
            }
        }

        // Daily Goal & Learning Progress Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Günlük Öğrenme Hedefi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${stats.todayReviewedCount} / $dailyGoal kelime",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { dailyProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Genel Öğrenme İlerlemesi",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${stats.learnedWords} / ${stats.totalWords}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { learnedProgress },
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }

        // 8 Real Statistics Cards (4 rows x 2 columns)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Öğrenme İstatistikleri",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = "Toplam Kelime",
                        value = "${stats.totalWords}",
                        icon = Icons.Filled.LibraryBooks,
                        tint = stickyPalette.colorFor(0),
                        ink = stickyPalette.inkColor,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Öğrenilen",
                        value = "${stats.learnedWords}",
                        icon = Icons.Filled.CheckCircle,
                        tint = stickyPalette.colorFor(4),
                        ink = stickyPalette.inkColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = "Öğrenilmemiş",
                        value = "${stats.unlearnedWords}",
                        icon = Icons.Filled.Schedule,
                        tint = stickyPalette.colorFor(1),
                        ink = stickyPalette.inkColor,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Tekrar Gereken",
                        value = "${stats.wordsRequiringRevision}",
                        icon = Icons.Filled.Refresh,
                        tint = stickyPalette.colorFor(2),
                        ink = stickyPalette.inkColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = "Test Denemesi",
                        value = "${stats.totalQuizAttempts}",
                        icon = Icons.Filled.Quiz,
                        tint = stickyPalette.colorFor(3),
                        ink = stickyPalette.inkColor,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Genel Başarı",
                        value = "%${stats.overallSuccessPercentage}",
                        icon = Icons.Filled.Percent,
                        tint = MaterialTheme.colorScheme.primaryContainer,
                        ink = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = "Doğru Cevaplar",
                        value = "${stats.totalCorrectAnswers}",
                        icon = Icons.Filled.CheckCircle,
                        tint = MaterialTheme.colorScheme.tertiaryContainer,
                        ink = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Yanlış Cevaplar",
                        value = "${stats.totalIncorrectAnswers}",
                        icon = Icons.Filled.Close,
                        tint = MaterialTheme.colorScheme.secondaryContainer,
                        ink = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Weekly Learning Activity Chart
        item {
            WeeklyActivityChart(points = weeklyActivity)
        }

        // Recent Vocabulary
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Son Eklenen Kelimeler",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        FilledTonalButton(onClick = onAddWordClick) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ekle", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (recentWords.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Henüz kelime eklenmedi. Hemen yeni bir kelime ekleyin veya 12 kelimelik başlangıç paketini yükleyin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onLoadStarterPack,
                                modifier = Modifier.testTag("dashboard_load_starter")
                            ) {
                                Text("Başlangıç Kelime Seti Yükle (12 Kelime)")
                            }
                        }
                    } else {
                        recentWords.take(5).forEach { word ->
                            Surface(
                                color = stickyPalette.colorFor(word.noteColorIndex).copy(alpha = 0.45f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = word.english,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = word.turkish,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = word.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    ink: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = tint,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = ink.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ink.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = ink
            )
        }
    }
}
