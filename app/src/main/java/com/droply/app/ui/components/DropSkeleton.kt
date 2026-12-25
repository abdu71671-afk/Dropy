package com.droply.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyThemeDefaults

/**
 * Warm Tactile Vault skeleton shimmer card (#EFE8DD light / #2A2520 dark).
 */
@Composable
fun DropSkeletonCard(
    modifier: Modifier = Modifier,
    darkTheme: Boolean = isSystemInDarkTheme()
) {
    val baseColor = if (darkTheme) Color(0xFF2A2520) else Color(0xFFEFE8DD)
    val highlightColor = if (darkTheme) Color(0xFF3A332C) else Color(0xFFF7F2EA)

    val transition = rememberInfiniteTransition(label = "droply_skeleton")
    val shimmerX by transition.animateFloat(
        initialValue = -200f,
        targetValue = 700f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val brush = Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(shimmerX, 0f),
        end = Offset(shimmerX + 260f, 180f)
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DroplyRadii.Card),
        color = DroplyThemeDefaults.colors.surface1,
        border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border)
    ) {
        Column(
            modifier = Modifier.padding(DroplySpacing.Md),
            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(DroplyRadii.Sm))
                    .background(brush)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)) {
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(DroplyRadii.Pill))
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(DroplyRadii.Pill))
                        .background(brush)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(DroplyRadii.Pill))
                    .background(brush)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(DroplyRadii.Pill))
                    .background(brush)
            )
        }
    }
}
