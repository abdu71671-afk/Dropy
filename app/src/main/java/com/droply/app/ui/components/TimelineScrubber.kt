package com.droply.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.droply.app.domain.model.DropItem
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplyThemeDefaults
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Tactile vertical edge scrubber for jumping across large Droply libraries (1000+ items)
 * with a floating Month/Year pill and subtle haptic tick feedback.
 */
@Composable
fun TimelineScrubber(
    items: List<DropItem>,
    languageCode: String,
    onJumpToIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.size < 8) return

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var lastSnappedIndex by remember { mutableIntStateOf(-1) }

    val locale = remember(languageCode) {
        if (languageCode.startsWith("en", ignoreCase = true)) Locale.US else Locale("ar", "EG")
    }
    val formatter = remember(locale) {
        SimpleDateFormat("MMMM yyyy", locale)
    }

    val currentIndex = ((items.size - 1) * dragFraction).roundToInt().coerceIn(0, items.lastIndex)
    val currentLabel = remember(currentIndex, items, formatter) {
        formatter.format(Date(items[currentIndex].createdAt))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.TopEnd
    ) {
        val trackHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val thumbHeightDp = 44.dp
        val thumbHeightPx = with(density) { thumbHeightDp.toPx() }
        val maxOffsetPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
        val thumbOffsetY = (dragFraction * maxOffsetPx).roundToInt()

        Row(
            modifier = Modifier
                .offset { IntOffset(0, thumbOffsetY) }
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = isDragging,
                enter = fadeIn(spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)),
                exit = fadeOut(spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium))
            ) {
                Surface(
                    shape = RoundedCornerShape(DroplyRadii.Pill),
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = currentLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(if (isDragging) 14.dp else 8.dp)
                    .height(thumbHeightDp)
                    .clip(RoundedCornerShape(DroplyRadii.Pill))
                    .background(
                        if (isDragging) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
                        }
                    )
                    .pointerInput(items.size) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                isDragging = true
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDragEnd = { isDragging = false },
                            onDragCancel = { isDragging = false },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                val next = (dragFraction + (dragAmount / maxOffsetPx)).coerceIn(0f, 1f)
                                dragFraction = next
                                val idx = ((items.size - 1) * next).roundToInt().coerceIn(0, items.lastIndex)
                                if (idx != lastSnappedIndex) {
                                    lastSnappedIndex = idx
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onJumpToIndex(idx)
                                }
                            }
                        )
                    }
            )
        }
    }
}
