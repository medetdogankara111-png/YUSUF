package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WordEntity
import com.example.ui.theme.LocalStickyNotePalette
import com.example.ui.theme.PatrickHandFamily

@Composable
fun StickyNoteCard(
    word: WordEntity,
    onToggleLearned: () -> Unit,
    onToggleDifficult: () -> Unit,
    onAskAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFlipped by rememberSaveable(word.id) { mutableStateOf(false) }

    val rotationY by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sticky_flip"
    )

    val paperTilt = remember(word.id) {
        val tilts = listOf(-1.8f, 1.3f, -0.9f, 1.7f, -1.2f, 0.8f)
        tilts[(word.id % tilts.size).toInt().coerceAtLeast(0)]
    }

    val stickyPalette = LocalStickyNotePalette.current
    val noteColor = stickyPalette.colorFor(word.noteColorIndex)
    val density = LocalDensity.current.density
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .graphicsLayer {
                rotationZ = if (isFlipped) 0f else paperTilt
                this.rotationY = rotationY
                cameraDistance = 14f * density
            }
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color.Black.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = 0.14f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(noteColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = { isFlipped = !isFlipped }
            )
            .testTag("sticky_note_card_${word.id}")
    ) {
        // Subtle folded paper corner decoration
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fold = 22.dp.toPx()
            val path = Path().apply {
                moveTo(size.width - fold, size.height)
                lineTo(size.width, size.height - fold)
                lineTo(size.width - fold, size.height - fold)
                close()
            }
            drawPath(path = path, color = Color.Black.copy(alpha = 0.08f))
            // Adhesive tape strip hint at top
            drawRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(size.width * 0.3f, 0f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.4f, 6.dp.toPx())
            )
        }

        if (rotationY <= 90f) {
            StickyNoteFront(
                word = word,
                inkColor = stickyPalette.inkColor,
                subtleInk = stickyPalette.subtleInkColor,
                successColor = stickyPalette.successColor,
                warningColor = stickyPalette.warningColor
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.rotationY = 180f }
            ) {
                StickyNoteBack(
                    word = word,
                    inkColor = stickyPalette.inkColor,
                    subtleInk = stickyPalette.subtleInkColor,
                    successColor = stickyPalette.successColor,
                    warningColor = stickyPalette.warningColor,
                    onToggleLearned = onToggleLearned,
                    onToggleDifficult = onToggleDifficult,
                    onAskAi = onAskAi
                )
            }
        }
    }
}

@Composable
private fun StickyNoteFront(
    word: WordEntity,
    inkColor: Color,
    subtleInk: Color,
    successColor: Color,
    warningColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = inkColor.copy(alpha = 0.09f),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = word.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = inkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (word.isDifficult) {
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = "Zor kelime",
                        tint = warningColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (word.isLearned) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Öğrenildi",
                        tint = successColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = word.english,
                fontFamily = PatrickHandFamily,
                fontSize = 26.sp,
                lineHeight = 30.sp,
                color = inkColor,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (word.reviewCount > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${word.correctCount}D / ${word.incorrectCount}Y",
                    style = MaterialTheme.typography.labelSmall,
                    color = subtleInk
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Flip,
                contentDescription = null,
                tint = subtleInk,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Çevirmek için dokun",
                style = MaterialTheme.typography.labelSmall,
                color = subtleInk
            )
        }
    }
}

@Composable
private fun StickyNoteBack(
    word: WordEntity,
    inkColor: Color,
    subtleInk: Color,
    successColor: Color,
    warningColor: Color,
    onToggleLearned: () -> Unit,
    onToggleDifficult: () -> Unit,
    onAskAi: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = word.english,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = subtleInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row {
                IconButton(
                    onClick = onToggleDifficult,
                    modifier = Modifier
                        .size(32.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("sticky_toggle_difficult_${word.id}")
                ) {
                    Icon(
                        imageVector = if (word.isDifficult) Icons.Filled.Flag else Icons.Outlined.Flag,
                        contentDescription = "Zor olarak işaretle",
                        tint = if (word.isDifficult) warningColor else subtleInk,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onToggleLearned,
                    modifier = Modifier
                        .size(32.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("sticky_toggle_learned_${word.id}")
                ) {
                    Icon(
                        imageVector = if (word.isLearned) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                        contentDescription = "Öğrenildi olarak işaretle",
                        tint = if (word.isLearned) successColor else subtleInk,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = word.turkish,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = inkColor
            )
            if (word.exampleSentence.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "\"${word.exampleSentence}\"",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = subtleInk,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        FilledTonalButton(
            onClick = onAskAi,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = inkColor.copy(alpha = 0.12f),
                contentColor = inkColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .testTag("sticky_ask_ai_${word.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "WordNote AI'a Sor",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
