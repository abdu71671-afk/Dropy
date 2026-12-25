package com.droply.app.ui.screens.triage

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.droply.app.R
import com.droply.app.data.repository.DropRepository
import com.droply.app.domain.model.ContentType
import com.droply.app.domain.model.DropItem
import com.droply.app.ui.components.DualSourceBadge
import com.droply.app.ui.components.MoveToFolderSheet
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyThemeDefaults
import com.droply.app.ui.theme.MotionTokens
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun TriageScreen(
    repository: DropRepository,
    onOpenDetail: (String) -> Unit
) {
    val unsorted by repository.observeUnsortedDrops().collectAsState(initial = emptyList())
    val collections by repository.observeCollections().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var movePickerTarget by remember { mutableStateOf<DropItem?>(null) }

    val topCard = unsorted.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(DroplySpacing.Lg),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
        ) {
            Text(
                text = stringResource(R.string.triage_shell_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = if (unsorted.isNotEmpty()) {
                    stringResource(R.string.triage_pending_count, unsorted.size)
                } else {
                    stringResource(R.string.triage_shell_subtitle)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (topCard == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Inbox,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(modifier = Modifier.height(DroplySpacing.Md))
                Text(
                    text = stringResource(R.string.triage_shell_subtitle),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Spacer(modifier = Modifier.height(DroplySpacing.Lg))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .offset {
                            IntOffset(offset.value.x.roundToInt(), offset.value.y.roundToInt())
                        }
                        .rotate(offset.value.x / 40f)
                        .pointerInput(topCard.id) {
                            detectDragGestures(
                                onDragEnd = {
                                    val x = offset.value.x
                                    val y = offset.value.y
                                    scope.launch {
                                        when {
                                            x > 220f -> {
                                                offset.animateTo(Offset(900f, 0f), MotionTokens.tactileSpring())
                                                repository.setFavorite(topCard.id, true)
                                                repository.archiveDrop(topCard.id, true)
                                                offset.snapTo(Offset.Zero)
                                            }
                                            x < -220f -> {
                                                offset.animateTo(Offset.Zero, MotionTokens.tactileSpring())
                                                movePickerTarget = topCard
                                            }
                                            y > 220f && abs(x) < 200f -> {
                                                offset.animateTo(Offset(0f, 900f), MotionTokens.tactileSpring())
                                                repository.archiveDrop(topCard.id, true)
                                                offset.snapTo(Offset.Zero)
                                            }
                                            else -> {
                                                offset.animateTo(Offset.Zero, MotionTokens.tactileSpring())
                                            }
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        offset.animateTo(Offset.Zero, MotionTokens.tactileSpring())
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        offset.snapTo(offset.value + dragAmount)
                                    }
                                }
                            )
                        },
                    shape = RoundedCornerShape(DroplyRadii.Sheet),
                    color = DroplyThemeDefaults.colors.surface1,
                    border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border),
                    shadowElevation = 4.dp,
                    onClick = { onOpenDetail(topCard.id) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(DroplySpacing.Lg),
                        verticalArrangement = Arrangement.spacedBy(DroplySpacing.Md)
                    ) {
                        DualSourceBadge(
                            platform = topCard.sourcePlatform,
                            contentType = topCard.contentType,
                            showLabels = true
                        )

                        val imagePath = topCard.thumbnailPath ?: topCard.localFilePath?.takeIf {
                            topCard.contentType == ContentType.PHOTO
                        }
                        if (!imagePath.isNullOrBlank()) {
                            AsyncImage(
                                model = File(imagePath),
                                contentDescription = topCard.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(DroplyRadii.Card))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .clip(RoundedCornerShape(DroplyRadii.Card))
                                    .background(topCard.contentType.badgeColor.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = topCard.contentType.icon,
                                    contentDescription = null,
                                    tint = topCard.contentType.badgeColor,
                                    modifier = Modifier.size(56.dp)
                                )
                            }
                        }

                        Text(
                            text = topCard.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        val previewBody = topCard.url ?: topCard.textContent.orEmpty()
                        if (previewBody.isNotBlank()) {
                            Text(
                                text = previewBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.triage_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(DroplySpacing.Md))

            // Accessible explicit action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
            ) {
                OutlinedButton(
                    onClick = { movePickerTarget = topCard },
                    shape = RoundedCornerShape(DroplyRadii.Pill),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.triage_action_move), maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        scope.launch { repository.archiveDrop(topCard.id, true) }
                    },
                    shape = RoundedCornerShape(DroplyRadii.Pill),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.triage_action_archive), maxLines = 1)
                }

                Button(
                    onClick = {
                        scope.launch {
                            repository.setFavorite(topCard.id, true)
                            repository.archiveDrop(topCard.id, true)
                        }
                    },
                    shape = RoundedCornerShape(DroplyRadii.Pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.triage_action_favorite), maxLines = 1)
                }
            }
        }
    }

    movePickerTarget?.let { target ->
        MoveToFolderSheet(
            collections = collections,
            onDismiss = { movePickerTarget = null },
            onSelectCollection = { colId ->
                scope.launch {
                    repository.moveDropToCollection(target.id, colId)
                    repository.archiveDrop(target.id, true)
                }
                movePickerTarget = null
            },
            onCreateAndMove = { folderName ->
                scope.launch {
                    repository.createCollection(folderName).onSuccess { folder ->
                        repository.moveDropToCollection(target.id, folder.id)
                        repository.archiveDrop(target.id, true)
                    }
                }
                movePickerTarget = null
            }
        )
    }
}
