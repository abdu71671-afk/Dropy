package com.droply.app.ui.screens.detail

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.speech.tts.TextToSpeech
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.droply.app.R
import com.droply.app.data.repository.DropRepository
import com.droply.app.domain.model.ContentType
import com.droply.app.ui.components.AddTagDialog
import com.droply.app.ui.components.DualSourceBadge
import com.droply.app.ui.components.MoveToFolderSheet
import com.droply.app.ui.components.formatFileSize
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyThemeDefaults
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemDetailScreen(
    itemId: String,
    repository: DropRepository,
    onBack: () -> Unit
) {
    val item by repository.observeDropById(itemId).collectAsState(initial = null)
    val collections by repository.observeCollections().collectAsState(initial = emptyList())
    val highlights by repository.observeHighlights(itemId).collectAsState(initial = emptyList())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var menuOpen by remember { mutableStateOf(false) }
    var showMoveSheet by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }

    val savedMsg = stringResource(R.string.snackbar_saved)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DroplySpacing.Sm, vertical = DroplySpacing.Sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.detail_back)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                item?.let { current ->
                    IconButton(onClick = { scope.launch { repository.toggleFavorite(current) } }) {
                        Icon(
                            imageVector = if (current.isFavorite) {
                                Icons.Rounded.Favorite
                            } else {
                                Icons.Rounded.FavoriteBorder
                            },
                            contentDescription = stringResource(R.string.menu_favorite),
                            tint = if (current.isFavorite) {
                                androidx.compose.ui.graphics.Color(0xFFD64545)
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            }
                        )
                    }
                    IconButton(
                        onClick = {
                            val shareText = current.url ?: current.textContent ?: current.title
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, current.title)
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, current.title))
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.detail_share))
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.card_more_options))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_move_folder)) },
                                leadingIcon = { Icon(Icons.Rounded.DriveFileMove, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    showMoveSheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_move_vault)) },
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    scope.launch {
                                        repository.moveDropToVault(current.id)
                                        onBack()
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.menu_delete),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    scope.launch {
                                        repository.softDeleteDrop(current.id)
                                        onBack()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val current = item
        if (current == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.detail_not_found),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        var editableTitle by remember(current.id, current.title) { mutableStateOf(current.title) }
        var editableNotes by remember(current.id, current.textContent) {
            mutableStateOf(current.textContent.orEmpty())
        }
        val folderName = collections.firstOrNull { it.id == current.collectionId }?.name.orEmpty()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(DroplySpacing.Lg),
            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Md)
        ) {
            // Dual Smart Badge + Folder mover chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DualSourceBadge(
                    platform = current.sourcePlatform,
                    contentType = current.contentType,
                    showLabels = true
                )

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(DroplyRadii.Pill))
                        .clickable { showMoveSheet = true },
                    shape = RoundedCornerShape(DroplyRadii.Pill),
                    color = DroplyThemeDefaults.colors.surface2,
                    border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = folderName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Built-in Media / Document / Article Viewer
            when {
                current.contentType == ContentType.PHOTO && !current.localFilePath.isNullOrBlank() -> {
                    ZoomableImageViewer(filePath = current.localFilePath)
                }

                current.contentType == ContentType.VIDEO && !current.localFilePath.isNullOrBlank() -> {
                    BuiltInVideoPlayer(filePath = current.localFilePath)
                }

                current.contentType == ContentType.PDF && !current.localFilePath.isNullOrBlank() -> {
                    BuiltInPdfViewer(filePath = current.localFilePath)
                }

                else -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(DroplyRadii.Card),
                        color = DroplyThemeDefaults.colors.surface1,
                        border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(DroplySpacing.Lg),
                            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
                        ) {
                            Text(
                                text = stringResource(R.string.detail_reader_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = current.archivedReadableText
                                    ?.takeIf { it.isNotBlank() }
                                    ?: current.textContent?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.detail_reader_pending),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (current.fileSizeBytes > 0L) {
                                Text(
                                    text = "${stringResource(R.string.preview_size_label)}: ${formatFileSize(current.fileSizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Prominent Open Link Button for URLs
            if (!current.url.isNullOrBlank()) {
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(current.url))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    shape = RoundedCornerShape(DroplyRadii.Pill),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.preview_open_external))
                }
            }

            // Inline Editable Title («سمّيه»)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
            ) {
                OutlinedTextField(
                    value = editableTitle,
                    onValueChange = { editableTitle = it },
                    label = { Text(stringResource(R.string.menu_rename)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        scope.launch {
                            repository.renameDrop(current.id, editableTitle)
                            snackbarHostState.showSnackbar(savedMsg)
                        }
                    },
                    enabled = editableTitle.isNotBlank() && editableTitle != current.title
                ) {
                    Text(stringResource(R.string.dialog_save))
                }
            }

            // Tags Section
            Column(verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)) {
                Text(
                    text = stringResource(R.string.preview_tags_label),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
                ) {
                    current.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(DroplyRadii.Pill),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable {
                                            scope.launch {
                                                repository.updateTagsForItem(
                                                    current.id,
                                                    current.tags.filterNot { it == tag }
                                                )
                                            }
                                        }
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(DroplyRadii.Pill))
                            .clickable { showTagDialog = true },
                        shape = RoundedCornerShape(DroplyRadii.Pill),
                        color = DroplyThemeDefaults.colors.surface2,
                        border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border)
                    ) {
                        Text(
                            text = stringResource(R.string.detail_add_tag),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Personal Notes
            Column(verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)) {
                Text(
                    text = stringResource(R.string.detail_notes_label),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedTextField(
                    value = editableNotes,
                    onValueChange = { editableNotes = it },
                    minLines = 3,
                    maxLines = 8,
                    placeholder = { Text(stringResource(R.string.detail_notes_hint)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            repository.updateNotes(current.id, editableNotes)
                            snackbarHostState.showSnackbar(savedMsg)
                        }
                    },
                    shape = RoundedCornerShape(DroplyRadii.Pill)
                ) {
                    Text(stringResource(R.string.detail_save_notes))
                }
            }

            // Inline Offline TTS Audio Bar (Arabic & English)
            val speechText = remember(current.archivedReadableText, current.textContent, current.title) {
                current.archivedReadableText?.takeIf { it.isNotBlank() }
                    ?: current.textContent?.takeIf { it.isNotBlank() }
                    ?: current.title
            }
            OfflineTtsAudioBar(textToRead = speechText)

            // Highlights Section (Warm Amber Styling)
            HighlightsSection(
                highlights = highlights,
                onAddHighlight = { quote, note ->
                    scope.launch {
                        repository.addHighlight(
                            dropItemId = current.id,
                            quoteText = quote,
                            noteText = note.ifBlank { null }
                        )
                        snackbarHostState.showSnackbar(savedMsg)
                    }
                },
                onDeleteHighlight = { highlightId ->
                    scope.launch { repository.deleteHighlight(highlightId) }
                }
            )
        }

        if (showMoveSheet) {
            MoveToFolderSheet(
                collections = collections,
                onDismiss = { showMoveSheet = false },
                onSelectCollection = { colId ->
                    scope.launch { repository.moveDropToCollection(current.id, colId) }
                    showMoveSheet = false
                },
                onCreateAndMove = { folderName ->
                    scope.launch {
                        repository.createCollection(folderName).onSuccess { created ->
                            repository.moveDropToCollection(current.id, created.id)
                        }
                    }
                    showMoveSheet = false
                }
            )
        }

        if (showTagDialog) {
            AddTagDialog(
                onDismiss = { showTagDialog = false },
                onConfirm = { newTag ->
                    scope.launch { repository.addTagToDrops(listOf(current.id), newTag) }
                    showTagDialog = false
                }
            )
        }
    }
}

@Composable
private fun ZoomableImageViewer(filePath: String) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = nextScale
        offset = if (nextScale > 1f) offset + panChange else Offset.Zero
    }

    Column(verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(DroplyRadii.Card))
                .background(DroplyThemeDefaults.colors.surface2)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.2f
                            }
                        }
                    )
                }
                .transformable(state = transformState),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = File(filePath),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
        }
        Text(
            text = stringResource(R.string.detail_zoom_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BuiltInVideoPlayer(filePath: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .clip(RoundedCornerShape(DroplyRadii.Card))
            .background(androidx.compose.ui.graphics.Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                VideoView(ctx).apply {
                    val controller = MediaController(ctx)
                    controller.setAnchorView(this)
                    setMediaController(controller)
                    setVideoURI(Uri.fromFile(File(filePath)))
                    seekTo(100)
                }
            }
        )
    }
}

@Composable
private fun BuiltInPdfViewer(filePath: String) {
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(filePath, pageIndex) {
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(filePath)
                if (!file.exists()) return@runCatching
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        pageCount = renderer.pageCount
                        if (pageCount > 0) {
                            val clamped = pageIndex.coerceIn(0, pageCount - 1)
                            renderer.openPage(clamped).use { page ->
                                val bmp = Bitmap.createBitmap(
                                    page.width.coerceAtLeast(1) * 2,
                                    page.height.coerceAtLeast(1) * 2,
                                    Bitmap.Config.ARGB_8888
                                )
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                pageBitmap = bmp
                            }
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp),
            shape = RoundedCornerShape(DroplyRadii.Card),
            color = androidx.compose.ui.graphics.Color.White,
            border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border)
        ) {
            val bmp = pageBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (pageCount > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { if (pageIndex > 0) pageIndex -= 1 },
                    enabled = pageIndex > 0
                ) {
                    Text(stringResource(R.string.detail_prev_page))
                }
                Text(
                    text = stringResource(R.string.detail_pdf_page, pageIndex + 1, pageCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { if (pageIndex < pageCount - 1) pageIndex += 1 },
                    enabled = pageIndex < pageCount - 1
                ) {
                    Text(stringResource(R.string.detail_next_page))
                }
            }
        }
    }
}


@Composable
private fun OfflineTtsAudioBar(textToRead: String) {
    val context = LocalContext.current
    var isReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1.0f) }

    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            isReady = (status == TextToSpeech.SUCCESS)
        }
        instance
    }

    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val speeds = listOf(1.0f, 1.25f, 1.5f)
    val speedLabel = when (speed) {
        1.25f -> "1.25x"
        1.5f -> "1.5x"
        else -> "1.0x"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DroplyRadii.Card),
        color = DroplyThemeDefaults.colors.surface1,
        border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DroplySpacing.Md, vertical = DroplySpacing.Sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
        ) {
            Icon(
                imageVector = Icons.Rounded.VolumeUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.tts_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (textToRead.isBlank()) {
                    Text(
                        text = stringResource(R.string.tts_no_text),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(DroplyRadii.Pill))
                    .clickable {
                        val nextIdx = (speeds.indexOf(speed) + 1) % speeds.size
                        speed = speeds[nextIdx]
                        tts.setSpeechRate(speed)
                    },
                shape = RoundedCornerShape(DroplyRadii.Pill),
                color = DroplyThemeDefaults.colors.surface2
            ) {
                Text(
                    text = stringResource(R.string.tts_speed_label, speedLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            IconButton(
                enabled = isReady && textToRead.isNotBlank(),
                onClick = {
                    if (isSpeaking) {
                        tts.stop()
                        isSpeaking = false
                    } else {
                        val hasArabic = textToRead.any { ch -> ch in '؀'..'ۿ' }
                        tts.language = if (hasArabic) Locale("ar", "EG") else Locale.US
                        tts.setSpeechRate(speed)
                        tts.speak(textToRead.take(3500), TextToSpeech.QUEUE_FLUSH, null, "droply_tts")
                        isSpeaking = true
                    }
                }
            ) {
                Icon(
                    imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (isSpeaking) R.string.tts_stop else R.string.tts_play
                    ),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun HighlightsSection(
    highlights: List<com.droply.app.domain.model.HighlightNote>,
    onAddHighlight: (String, String) -> Unit,
    onDeleteHighlight: (String) -> Unit
) {
    var quoteInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
        ) {
            Icon(
                imageVector = Icons.Rounded.FormatQuote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.highlights_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        OutlinedTextField(
            value = quoteInput,
            onValueChange = { quoteInput = it },
            placeholder = { Text(stringResource(R.string.highlights_add_hint)) },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = noteInput,
            onValueChange = { noteInput = it },
            placeholder = { Text(stringResource(R.string.highlights_note_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            enabled = quoteInput.isNotBlank(),
            onClick = {
                onAddHighlight(quoteInput.trim(), noteInput.trim())
                quoteInput = ""
                noteInput = ""
            },
            shape = RoundedCornerShape(DroplyRadii.Pill)
        ) {
            Text(stringResource(R.string.highlights_save))
        }

        if (highlights.isEmpty()) {
            Text(
                text = stringResource(R.string.highlights_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            highlights.forEach { hl ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(DroplyRadii.Card),
                    color = androidx.compose.ui.graphics.Color(0xFFF9E2D8),
                    border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFFC85A32).copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(DroplySpacing.Md),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = hl.quoteText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = androidx.compose.ui.graphics.Color(0xFF1F1B18)
                            )
                            if (!hl.noteText.isNullOrBlank()) {
                                Text(
                                    text = hl.noteText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = androidx.compose.ui.graphics.Color(0xFF6B625B)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onDeleteHighlight(hl.id) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.dialog_delete),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
