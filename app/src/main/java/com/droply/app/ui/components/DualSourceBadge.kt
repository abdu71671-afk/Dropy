package com.droply.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.droply.app.domain.model.ContentType
import com.droply.app.domain.model.SourcePlatform
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplyThemeDefaults

/**
 * Paired Dual Smart Badge displaying the originating Platform icon badge
 * directly next to the Content-Type icon badge (e.g., Facebook + Video, Local + PDF).
 */
@Composable
fun DualSourceBadge(
    platform: SourcePlatform,
    contentType: ContentType,
    modifier: Modifier = Modifier,
    showLabels: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(DroplyRadii.Pill),
        color = DroplyThemeDefaults.colors.surface1.copy(alpha = 0.94f),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .border(
                    width = 0.5.dp,
                    color = DroplyThemeDefaults.colors.border,
                    shape = RoundedCornerShape(DroplyRadii.Pill)
                )
                .padding(horizontal = 5.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(platform.brandColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = platform.icon,
                    contentDescription = stringResource(platform.displayNameRes),
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }

            if (showLabels) {
                Text(
                    text = stringResource(platform.displayNameRes),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "+",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(contentType.badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = contentType.icon,
                    contentDescription = stringResource(contentType.displayNameRes),
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }

            if (showLabels) {
                Text(
                    text = stringResource(contentType.displayNameRes),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
        }
    }
}
