package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.data.local.StickyNoteColor
import com.example.data.local.WordEntity
import com.example.ui.theme.LocalStickyNotePalette

private val DEFAULT_CATEGORIES = listOf("Genel", "Günlük", "İş", "Akademik", "Seyahat", "Fiiller")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordEditorDialog(
    initialWord: WordEntity?,
    onDismiss: () -> Unit,
    onSave: (
        english: String,
        turkish: String,
        example: String,
        category: String,
        colorIndex: Int,
        isLearned: Boolean,
        isDifficult: Boolean
    ) -> Unit
) {
    var english by remember(initialWord) { mutableStateOf(initialWord?.english ?: "") }
    var turkish by remember(initialWord) { mutableStateOf(initialWord?.turkish ?: "") }
    var example by remember(initialWord) { mutableStateOf(initialWord?.exampleSentence ?: "") }
    var category by remember(initialWord) { mutableStateOf(initialWord?.category ?: "Genel") }
    var colorIndex by remember(initialWord) { mutableIntStateOf(initialWord?.noteColorIndex ?: 0) }
    var isLearned by remember(initialWord) { mutableStateOf(initialWord?.isLearned ?: false) }
    var isDifficult by remember(initialWord) { mutableStateOf(initialWord?.isDifficult ?: false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val stickyPalette = LocalStickyNotePalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialWord == null) "Yeni Kelime Ekle" else "Kelimeyi Düzenle",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = english,
                    onValueChange = {
                        english = it
                        validationError = null
                    },
                    label = { Text("İngilizce Kelime *") },
                    placeholder = { Text("Örn: Resilient") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("word_input_english")
                )

                OutlinedTextField(
                    value = turkish,
                    onValueChange = {
                        turkish = it
                        validationError = null
                    },
                    label = { Text("Türkçe Anlam *") },
                    placeholder = { Text("Örn: Dayanıklı, çabuk toparlanan") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("word_input_turkish")
                )

                OutlinedTextField(
                    value = example,
                    onValueChange = { example = it },
                    label = { Text("Örnek Cümle") },
                    placeholder = { Text("Örn: She stayed resilient under pressure.") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("word_input_example")
                )

                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelLarge
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DEFAULT_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category.equals(cat, ignoreCase = true),
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Özel Kategori Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Yapışkan Not Rengi",
                    style = MaterialTheme.typography.labelLarge
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StickyNoteColor.entries.forEach { colorEntry ->
                        val selected = colorIndex == colorEntry.index
                        val swatchColor = stickyPalette.colorFor(colorEntry.index)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { colorIndex = colorEntry.index },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = colorEntry.displayName,
                                    tint = stickyPalette.inkColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Öğrenildi olarak işaretle", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isLearned, onCheckedChange = { isLearned = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Zor kelime olarak işaretle", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isDifficult, onCheckedChange = { isDifficult = it })
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (english.isBlank() || turkish.isBlank()) {
                        validationError = "Lütfen hem İngilizce kelimeyi hem Türkçe anlamını girin."
                    } else {
                        onSave(english, turkish, example, category, colorIndex, isLearned, isDifficult)
                    }
                },
                modifier = Modifier.testTag("word_save_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}
