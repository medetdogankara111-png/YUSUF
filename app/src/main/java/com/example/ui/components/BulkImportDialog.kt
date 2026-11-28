package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.BulkPreviewItem
import com.example.domain.ParsedLineStatus

@Composable
fun BulkImportDialog(
    onPreviewParse: (rawText: String, defaultCategory: String) -> List<BulkPreviewItem>,
    onConfirmImport: (List<BulkPreviewItem>) -> Unit,
    onDismiss: () -> Unit
) {
    var rawText by remember { mutableStateOf("") }
    var defaultCategory by remember { mutableStateOf("Genel") }
    var previewItems by remember { mutableStateOf<List<BulkPreviewItem>>(emptyList()) }
    var showPreview by remember { mutableStateOf(false) }

    val validCount = remember(previewItems) {
        previewItems.count { it.status == ParsedLineStatus.Valid }
    }
    val duplicateCount = remember(previewItems) {
        previewItems.count {
            it.status == ParsedLineStatus.DuplicateInDatabase || it.status == ParsedLineStatus.DuplicateInBatch
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Toplu Kelime İçe Aktar",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Her satıra bir kelime yazın veya yapıştırın. Desteklenen biçimler: 'Kelime - Anlam', 'Kelime: Anlam' veya CSV.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = defaultCategory,
                    onValueChange = {
                        defaultCategory = it
                        if (showPreview) {
                            previewItems = onPreviewParse(rawText, it.ifBlank { "Genel" })
                        }
                    },
                    label = { Text("Varsayılan Kategori") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = rawText,
                    onValueChange = {
                        rawText = it
                        showPreview = true
                        previewItems = onPreviewParse(it, defaultCategory.ifBlank { "Genel" })
                    },
                    label = { Text("Kelime Listesi") },
                    placeholder = {
                        Text("Abandon - Terk etmek\nAchieve - Başarmak\nAccurate - Doğru, kesin")
                    },
                    minLines = 5,
                    maxLines = 7,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulk_import_input")
                )

                if (showPreview && previewItems.isNotEmpty()) {
                    Text(
                        text = "Önizleme: $validCount geçerli • $duplicateCount mükerrer",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(previewItems) { item ->
                            PreviewRow(item = item)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmImport(previewItems) },
                enabled = validCount > 0,
                modifier = Modifier.testTag("bulk_import_confirm")
            ) {
                Text(if (validCount > 0) "$validCount Kelimeyi Aktar" else "İçe Aktar")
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

@Composable
private fun PreviewRow(item: BulkPreviewItem) {
    val (bg, icon, statusText) = when (item.status) {
        ParsedLineStatus.Valid -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
            Icons.Filled.CheckCircle,
            "Hazır"
        )
        ParsedLineStatus.DuplicateInDatabase -> Triple(
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            Icons.Filled.WarningAmber,
            "Zaten kayıtlı"
        )
        ParsedLineStatus.DuplicateInBatch -> Triple(
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            Icons.Filled.WarningAmber,
            "Listede tekrar"
        )
        is ParsedLineStatus.Invalid -> Triple(
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
            Icons.Filled.ErrorOutline,
            item.status.reason
        )
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = statusText,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (item.english.isNotBlank()) "${item.english} — ${item.turkish}" else item.rawLine,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
