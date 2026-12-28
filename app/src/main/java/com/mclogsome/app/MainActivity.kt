package com.mclogsome.app

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Size
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.mclogsome.app.editor.GradeRenderer
import com.mclogsome.app.editor.GradeState
import com.mclogsome.app.editor.LutData
import com.mclogsome.app.editor.buildCurveTextureBytes
import com.mclogsome.app.editor.defaultCurvePoints
import com.mclogsome.app.editor.defaultCurves
import com.mclogsome.app.editor.evalCurve
import com.mclogsome.app.editor.parseCubeLutDetailed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext

private val InkBackground = Color(0xFF0B0D10)
private val InkSurface = Color(0xFF14181D)
private val InkSurfaceVariant = Color(0xFF1C2128)
private val Accent = Color(0xFF38E1FF)

private val McLogsomeColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF00313A),
    background = InkBackground,
    onBackground = Color(0xFFE8ECF1),
    surface = InkSurface,
    onSurface = Color(0xFFE8ECF1),
    surfaceVariant = InkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB7BFC9),
    secondary = Color(0xFF9ADBE8),
    outline = Color(0xFF46505C)
)

@Composable
private fun McLogsomeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = McLogsomeColors,
        typography = Typography(),
        content = content
    )
}

private data class VideoItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val durationMs: Long,
    val width: Int,
    val height: Int
)

private data class EditorTarget(
    val uri: Uri,
    val name: String,
    val width: Int,
    val height: Int
)

private fun loadVideos(context: Context): List<VideoItem> {
    val videos = mutableListOf<VideoItem>()
    val projection = arrayOf(
        MediaStore.Video.Media._ID,
        MediaStore.Video.Media.DISPLAY_NAME,
        MediaStore.Video.Media.DURATION,
        MediaStore.Video.Media.WIDTH,
        MediaStore.Video.Media.HEIGHT
    )
    val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
    context.contentResolver.query(
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        projection,
        null,
        null,
        sortOrder
    )?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
        val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
        val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
        val widthColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
        val heightColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idColumn)
            videos += VideoItem(
                id = id,
                uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                name = cursor.getString(nameColumn) ?: "Video",
                durationMs = cursor.getLong(durationColumn),
                width = cursor.getInt(widthColumn),
                height = cursor.getInt(heightColumn)
            )
        }
    }
    return videos
}

private fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

private fun loadRotation(context: Context, uri: Uri): Int {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
            ?.toIntOrNull() ?: 0
    } catch (e: Exception) {
        0
    } finally {
        retriever.release()
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
        }
    } catch (e: Exception) {
        null
    }
}

private fun videoPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_VIDEO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryScreen(
    granted: Boolean,
    deniedOnce: Boolean,
    loading: Boolean,
    videos: List<VideoItem>,
    onAllow: () -> Unit,
    onImport: () -> Unit,
    onOpen: (EditorTarget) -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "McLogsome",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onImport) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Import a video"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        when {
            !granted -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp)
                ) {
                    Text(
                        text = "Your videos",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "McLogsome needs access to the videos already on your phone so they can be listed here. Tap the pencil on a video to edit it. Nothing leaves your device.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    if (deniedOnce) {
                        Text(
                            text = "Access was denied. You can allow it below, or enable it later in system Settings → Apps → McLogsome → Permissions.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                    Button(
                        onClick = onAllow,
                        modifier = Modifier.padding(top = 24.dp)
                    ) {
                        Text("Allow access to videos")
                    }
                }
            }
            loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            videos.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No videos found on this phone yet. Record a clip, or import one with the + button.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(videos, key = { it.id }) { video ->
                        VideoCard(
                            video = video,
                            onOpen = {
                                onOpen(
                                    EditorTarget(
                                        uri = video.uri,
                                        name = video.name,
                                        width = video.width,
                                        height = video.height
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoCard(video: VideoItem, onOpen: () -> Unit) {
    val context = LocalContext.current
    val thumbnail by produceState<Bitmap?>(initialValue = null, video.uri) {
        value = try {
            withContext(Dispatchers.IO) {
                context.contentResolver.loadThumbnail(video.uri, Size(420, 420), null)
            }
        } catch (e: Exception) {
            null
        }
    }

    Surface(
        onClick = onOpen,
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                val bmp = thumbnail
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = video.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                IconButton(
                    onClick = onOpen,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit video",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    text = video.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = if (video.width > 0 && video.height > 0) {
                    "${formatDuration(video.durationMs)} • ${video.width}×${video.height}"
                } else {
                    formatDuration(video.durationMs)
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

private val ToolTabs = listOf("LUTs", "Light", "Color", "Curves", "Detail", "Effects")

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    resetValue: Float = 0f,
    format: (Float) -> String = { "%.0f".format(it) },
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(top = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = format(value),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        val currentOnValueChange by rememberUpdatedState(onValueChange)
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.pointerInput(resetValue) {
                // Intercept a second tap in the Initial pass and consume it,
                // so the slider's own tap-to-position handling never sees it.
                var lastTapMs = 0L
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitPointerEvent(PointerEventPass.Initial)
                            .changes.firstOrNull { it.changedToDown() } ?: continue
                        val now = down.uptimeMillis
                        if (now - lastTapMs < 300) {
                            lastTapMs = 0L
                            currentOnValueChange(resetValue)
                            down.consume()
                            while (true) {
                                val e = awaitPointerEvent(PointerEventPass.Initial)
                                val c = e.changes.firstOrNull { it.id == down.id }
                                if (c == null || !c.pressed) break
                                c.consume()
                            }
                        } else {
                            lastTapMs = now
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun CurveEditor(
    channel: String,
    points: List<Offset>,
    onPointsChange: (List<Offset>) -> Unit,
    onReset: () -> Unit,
    onDraggingChange: (Boolean) -> Unit = {}
) {
    var dragIndex by remember(channel) { mutableStateOf(-1) }
    var lastTapTimeMs by remember(channel) { mutableStateOf(0L) }
    var lastTapX by remember(channel) { mutableStateOf(0f) }
    var lastTapY by remember(channel) { mutableStateOf(0f) }
    // Latest values via updatedState so the gesture detector never restarts
    // mid-drag when points change (that restart was the stutter).
    val currentPoints by rememberUpdatedState(points)
    val currentOnPointsChange by rememberUpdatedState(onPointsChange)
    val currentOnReset by rememberUpdatedState(onReset)
    val currentOnDraggingChange by rememberUpdatedState(onDraggingChange)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val lineColor = MaterialTheme.colorScheme.primary
    val pointColor = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .pointerInput(channel) {
                val inset = minOf(size.width, size.height) * 0.09f
                fun toNormalized(o: Offset): Offset = Offset(
                    x = ((o.x - inset) / (size.width - 2 * inset)).coerceIn(0f, 1f),
                    y = (1f - (o.y - inset) / (size.height - 2 * inset)).coerceIn(0f, 1f)
                )
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitPointerEvent(PointerEventPass.Main)
                            .changes.firstOrNull { it.changedToDown() } ?: continue
                        val n = toNormalized(down.position)
                        val isDoubleTap = down.uptimeMillis - lastTapTimeMs < 300 &&
                            kotlin.math.abs(n.x - lastTapX) < 0.08f &&
                            kotlin.math.abs(n.y - lastTapY) < 0.08f
                        lastTapTimeMs = down.uptimeMillis
                        lastTapX = n.x
                        lastTapY = n.y
                        dragIndex = currentPoints.indices.minByOrNull { i ->
                            val p = currentPoints[i]
                            (p.x - n.x) * (p.x - n.x) + (p.y - n.y) * (p.y - n.y)
                        } ?: -1
                        down.consume()
                        if (isDoubleTap) {
                            currentOnReset()
                            while (true) {
                                val e = awaitPointerEvent(PointerEventPass.Main)
                                val c = e.changes.firstOrNull { it.id == down.id }
                                if (c == null || !c.pressed) break
                                c.consume()
                            }
                            continue
                        }
                        currentOnDraggingChange(true)
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val idx = dragIndex
                            val pts = currentPoints
                            if (idx in pts.indices) {
                                val nn = toNormalized(change.position)
                                val cur = pts[idx]
                                var nx = nn.x
                                if (idx == 0 || idx == pts.lastIndex) {
                                    nx = cur.x
                                } else {
                                    nx = nx.coerceIn(
                                        pts[idx - 1].x + 0.02f,
                                        pts[idx + 1].x - 0.02f
                                    )
                                }
                                val updated = pts.toMutableList()
                                updated[idx] = Offset(nx, nn.y)
                                currentOnPointsChange(updated)
                            }
                            change.consume()
                            if (!change.pressed) break
                        }
                        dragIndex = -1
                        currentOnDraggingChange(false)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = size.minDimension * 0.09f
            fun px(p: Offset): Offset = Offset(
                x = inset + p.x * (size.width - 2 * inset),
                y = size.height - inset - p.y * (size.height - 2 * inset)
            )
            // Grid
            for (step in 1..3) {
                val fx = step / 4f
                val x = inset + fx * (size.width - 2 * inset)
                drawLine(
                    color = gridColor,
                    start = Offset(x, inset),
                    end = Offset(x, size.height - inset),
                    strokeWidth = 1f
                )
                val y = size.height - inset - fx * (size.height - 2 * inset)
                drawLine(
                    color = gridColor,
                    start = Offset(inset, y),
                    end = Offset(size.width - inset, y),
                    strokeWidth = 1f
                )
            }
            // Diagonal reference
            drawLine(
                color = gridColor,
                start = px(Offset(0f, 0f)),
                end = px(Offset(1f, 1f)),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
            )
            // Curve path (sampled)
            val path = Path()
            val steps = 64
            for (i in 0..steps) {
                val x = i / steps.toFloat()
                val y = evalCurve(points, x)
                val p = px(Offset(x, y))
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Points
            points.forEach { point ->
                val c = px(point)
                drawCircle(color = lineColor, radius = 7.dp.toPx(), center = c)
                drawCircle(color = pointColor, radius = 3.dp.toPx(), center = c)
            }
        }
    }
}

@Composable
private fun PlaybackControls(player: ExoPlayer) {
    var isPlaying by remember(player) { mutableStateOf(false) }
    var positionMs by remember(player) { mutableStateOf(0L) }
    var durationMs by remember(player) { mutableStateOf(0L) }
    var scrubPos by remember(player) { mutableStateOf<Float?>(null) }
    var fps by remember(player) { mutableStateOf(0f) }

    LaunchedEffect(player) {
        while (true) {
            positionMs = player.currentPosition
            val d = player.duration
            if (d > 0) durationMs = d
            isPlaying = player.isPlaying
            val fr = player.videoFormat?.frameRate ?: 0f
            if (fr > 0f) fps = fr
            delay(50)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = {
                if (player.isPlaying) player.pause() else player.play()
            }
        ) {
            if (isPlaying) {
                Icon(
                    painter = painterResource(R.drawable.ic_pause),
                    contentDescription = "Pause",
                    tint = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        Slider(
            value = scrubPos ?: positionMs.toFloat(),
            onValueChange = { scrubPos = it },
            onValueChangeFinished = {
                scrubPos?.let { player.seekTo(it.toLong()) }
                scrubPos = null
            },
            valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
            enabled = durationMs > 0,
            modifier = Modifier.weight(1f)
        )
        val shownMs = scrubPos?.toLong() ?: positionMs
        val frameIndex = if (fps > 0f) ((shownMs / 1000f) * fps).toLong() else 0L
        val totalFrames = if (fps > 0f && durationMs > 0) ((durationMs / 1000f) * fps).toLong() else 0L
        Text(
            text = "${formatDuration(shownMs)} • F$frameIndex/$totalFrames",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun LutPanel(
    gradeState: MutableState<GradeState>,
    lutData: LutData?,
    lutName: String?,
    lutError: String?,
    onImport: () -> Unit,
    onRemove: () -> Unit
) {
    val grade = gradeState.value
    if (lutData == null) {
        Text(
            text = "No LUT loaded. Import a .cube file — conversion LUTs (Samsung Log, Apple Log) go right after exposure/WB, before the Light controls.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    } else {
        Text(
            text = lutName ?: "Loaded LUT",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 8.dp)
        )
        SliderRow(
            label = "Intensity",
            value = grade.lutIntensity,
            valueRange = 0f..100f,
            onValueChange = { gradeState.value = grade.copy(lutIntensity = it) }
        )
        TextButton(
            onClick = onRemove,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text("Remove LUT")
        }
    }
    if (lutError != null) {
        Text(
            text = lutError,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
    Button(
        onClick = onImport,
        modifier = Modifier.padding(top = 16.dp)
    ) {
        Text("Import .cube LUT")
    }
}

@Composable
private fun LightPanel(gradeState: MutableState<GradeState>) {
    val grade = gradeState.value
    SliderRow(
        label = "Exposure",
        value = grade.exposure,
        valueRange = -100f..100f,
        onValueChange = { gradeState.value = grade.copy(exposure = it) },
        format = { "%.2f EV".format(it / 50f) }
    )
    SliderRow("Contrast", grade.contrast, -100f..100f) { gradeState.value = grade.copy(contrast = it) }
    SliderRow("Highlights", grade.highlights, -100f..100f) { gradeState.value = grade.copy(highlights = it) }
    SliderRow("Shadows", grade.shadows, -100f..100f) { gradeState.value = grade.copy(shadows = it) }
    SliderRow("Whites", grade.whites, -100f..100f) { gradeState.value = grade.copy(whites = it) }
    SliderRow("Blacks", grade.blacks, -100f..100f) { gradeState.value = grade.copy(blacks = it) }
    SliderRow("Temperature", grade.temperature, -100f..100f) { gradeState.value = grade.copy(temperature = it) }
    SliderRow("Tint", grade.tint, -100f..100f) { gradeState.value = grade.copy(tint = it) }
}

@Composable
private fun ColorPanel(gradeState: MutableState<GradeState>) {
    val grade = gradeState.value
    SliderRow("Saturation", grade.saturation, -100f..100f) { gradeState.value = grade.copy(saturation = it) }
    SliderRow("Vibrance", grade.vibrance, -100f..100f) { gradeState.value = grade.copy(vibrance = it) }
    SliderRow("Hue shift", grade.hueShift, -100f..100f) { gradeState.value = grade.copy(hueShift = it) }
}

@Composable
private fun DetailPanel(gradeState: MutableState<GradeState>) {
    val grade = gradeState.value
    SliderRow("Denoise", grade.denoise, 0f..100f) { gradeState.value = grade.copy(denoise = it) }
    SliderRow("Color denoise", grade.colorDenoise, 0f..100f) { gradeState.value = grade.copy(colorDenoise = it) }
    SliderRow("Sharpness", grade.sharpness, -100f..100f) { gradeState.value = grade.copy(sharpness = it) }
    SliderRow("Clarity", grade.clarity, -100f..100f) { gradeState.value = grade.copy(clarity = it) }
    SliderRow("Texture", grade.texture, -100f..100f) { gradeState.value = grade.copy(texture = it) }
    SliderRow("Dehaze", grade.dehaze, -100f..100f) { gradeState.value = grade.copy(dehaze = it) }
}

@Composable
private fun EffectsPanel(gradeState: MutableState<GradeState>) {
    val grade = gradeState.value
    SliderRow("Vignette", grade.vignette, -100f..100f) { gradeState.value = grade.copy(vignette = it) }
    SliderRow("Fade", grade.fade, 0f..100f) { gradeState.value = grade.copy(fade = it) }
    SliderRow("Grain", grade.grain, 0f..100f) { gradeState.value = grade.copy(grain = it) }
    SliderRow("Glow", grade.glow, 0f..100f) { gradeState.value = grade.copy(glow = it) }
    SliderRow("Chromatic aberration", grade.chroma, 0f..100f) { gradeState.value = grade.copy(chroma = it) }
    SliderRow("Blur", grade.blurFx, 0f..100f) { gradeState.value = grade.copy(blurFx = it) }
}

@Composable
private fun CurvesPanel(
    curvesState: MutableState<Map<String, List<Offset>>>,
    onDraggingChange: (Boolean) -> Unit
) {
    val curves = curvesState.value
    Box(modifier = Modifier.padding(top = 12.dp)) {
        CurveEditor(
            channel = "Master",
            points = curves["Master"] ?: defaultCurvePoints(),
            onPointsChange = { updated ->
                curvesState.value = curvesState.value + ("Master" to updated)
            },
            onReset = {
                curvesState.value = curvesState.value + ("Master" to defaultCurvePoints())
            },
            onDraggingChange = onDraggingChange
        )
    }
    Text(
        text = "Tone curve (luma) — drag points. Double-tap to reset.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorScreen(target: EditorTarget, onBack: () -> Unit) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(ToolTabs[0]) }
    var controlsExpanded by remember { mutableStateOf(false) }
    var curveDragging by remember { mutableStateOf(false) }
    // State holders are passed down and read only inside leaf panels, so a
    // slider/curve drag recomposes just that panel — not the whole editor.
    val gradeState = remember { mutableStateOf(GradeState()) }
    val curvesState = remember { mutableStateOf(defaultCurves()) }
    var lutUri by remember { mutableStateOf<Uri?>(null) }
    var lutName by remember { mutableStateOf<String?>(null) }
    var lutData by remember { mutableStateOf<LutData?>(null) }
    var lutError by remember { mutableStateOf<String?>(null) }

    // Playback position state lives inside PlaybackControls.

    var openAutoplay by remember { mutableStateOf(false) }
    val player = remember(target.uri, context) {
        ExoPlayer.Builder(context).build()
    }
    val renderer = remember(player) {
        GradeRenderer(onSurfaceReady = { surface ->
            player.setVideoSurface(surface)
            if (player.playbackState == Player.STATE_IDLE) {
                player.setMediaItem(MediaItem.fromUri(target.uri))
                player.prepare()
                openAutoplay = true
                player.play()
            }
        })
    }
    val glViewHolder = remember { arrayOfNulls<GLSurfaceView>(1) }

    DisposableEffect(player) {
        onDispose { player.release() }
    }
    DisposableEffect(renderer) {
        onDispose { renderer.release() }
    }
    DisposableEffect(player, renderer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                renderer.frameWidth = videoSize.width
                renderer.frameHeight = videoSize.height
            }

            override fun onRenderedFirstFrame() {
                if (openAutoplay) {
                    openAutoplay = false
                    player.pause()
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    // Playback polling lives in PlaybackControls.

    // First-frame handling lives in the player listener above: the clip
    // auto-plays on open and pauses itself on the first rendered frame.

    // MotionCam open-gate clips are stored landscape with a 90/270 display
    // rotation (phone held portrait), so the canvas ratio must swap axes.
    val rotation by produceState(initialValue = 0, target.uri) {
        value = withContext(Dispatchers.IO) { loadRotation(context, target.uri) }
    }
    LaunchedEffect(rotation) {
        renderer.rotationDegrees = rotation
        glViewHolder[0]?.requestRender()
    }

    // snapshotFlow reads state outside composition, so grade/curve changes
    // never recompose this screen — they just upload to the GPU (conflated
    // so a fast drag can't queue up stale uploads).
    LaunchedEffect(renderer) {
        snapshotFlow { gradeState.value }
            .conflate()
            .collect { g ->
                renderer.uniforms = g.toUniforms()
                glViewHolder[0]?.requestRender()
            }
    }
    LaunchedEffect(renderer) {
        snapshotFlow { curvesState.value }
            .conflate()
            .collect { c ->
                renderer.setCurves(buildCurveTextureBytes(c))
                glViewHolder[0]?.requestRender()
            }
    }
    LaunchedEffect(lutData) {
        renderer.setLut(lutData)
        glViewHolder[0]?.requestRender()
    }
    LaunchedEffect(lutUri) {
        val uri = lutUri
        if (uri == null) {
            lutData = null
            lutName = null
            lutError = null
        } else {
            lutName = withContext(Dispatchers.IO) { queryDisplayName(context, uri) }
            val result = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { parseCubeLutDetailed(it) }
                } catch (e: Exception) {
                    null to "Could not open that file (${e.message ?: "unknown error"})."
                }
            }
            val parsed = result?.first
            if (parsed == null) {
                lutData = null
                lutError = result?.second ?: "Could not read that file as a .cube LUT."
            } else {
                lutData = parsed
                lutError = null
            }
        }
    }

    val lutPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                // Session grant still applies right now.
            }
            lutUri = uri
        }
    }

    val storedRatio = if (target.width > 0 && target.height > 0) {
        target.width.toFloat() / target.height.toFloat()
    } else {
        4f / 3f
    }
    val ratio = if (rotation == 90 || rotation == 270) {
        1f / storedRatio
    } else {
        storedRatio
    }

    // Collapsed: video takes most of the screen. Expanded: the panel owns
    // the bottom and grows (video shrinks) the further it is scrolled.
    val panelScroll = rememberScrollState()
    LaunchedEffect(selectedTab) { panelScroll.scrollTo(0) }
    val scrollFraction = (panelScroll.value / 600f).coerceIn(0f, 1f)
    val videoWeight = if (controlsExpanded) {
        1.35f + (0.5f - 1.35f) * scrollFraction
    } else {
        2.4f
    }
    LaunchedEffect(videoWeight) {
        glViewHolder[0]?.requestRender()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = target.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to videos"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(videoWeight),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints {
                    val videoWidth = minOf(maxWidth, maxHeight * ratio)
                    val videoHeight = videoWidth / ratio
                    Box(
                        modifier = Modifier
                            .size(videoWidth, videoHeight)
                            .background(Color.Black)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                GLSurfaceView(ctx).apply {
                                    setEGLContextClientVersion(3)
                                    setRenderer(renderer)
                                    renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
                                }.also { glView ->
                                    glViewHolder[0] = glView
                                    renderer.onFrameAvailable = { glView.requestRender() }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            PlaybackControls(player)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .horizontalScroll(rememberScrollState())
            ) {
                ToolTabs.forEach { tab ->
                    AssistChip(
                        onClick = {
                            if (tab == selectedTab) {
                                controlsExpanded = !controlsExpanded
                            } else {
                                selectedTab = tab
                                controlsExpanded = true
                            }
                        },
                        label = { Text(tab) },
                        colors = if (tab == selectedTab) {
                            AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                labelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            AssistChipDefaults.assistChipColors()
                        },
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }

            if (controlsExpanded) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Text(
                        text = selectedTab,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (selectedTab == "Curves") {
                        // The curve canvas lives outside any scrollable so
                        // dragging points can never be stolen by scrolling.
                        CurvesPanel(curvesState) { curveDragging = it }
                    } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(
                                panelScroll,
                                enabled = !curveDragging
                            )
                    ) {
                    when (selectedTab) {
                        "LUTs" -> {
                            LutPanel(
                                gradeState = gradeState,
                                lutData = lutData,
                                lutName = lutName,
                                lutError = lutError,
                                onImport = { lutPicker.launch(arrayOf("*/*")) },
                                onRemove = { lutUri = null }
                            )
                        }
                        "Light" -> {
                            LightPanel(gradeState)
                        }
                        "Color" -> {
                            ColorPanel(gradeState)
                        }
                        "Detail" -> {
                            DetailPanel(gradeState)
                        }
                        "Effects" -> {
                            EffectsPanel(gradeState)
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
private fun McLogsomeApp() {
    val context = LocalContext.current
    val permission = videoPermission()
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        )
    }
    var deniedOnce by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var editorTarget by remember { mutableStateOf<EditorTarget?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { result ->
        granted = result
        if (!result) deniedOnce = true
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                // Session grant still applies for playback right now.
            }
            editorTarget = EditorTarget(uri = uri, name = "Imported video", width = 0, height = 0)
        }
    }

    LaunchedEffect(granted) {
        if (granted) {
            loading = true
            videos = withContext(Dispatchers.IO) { loadVideos(context) }
            loading = false
        }
    }

    BackHandler(enabled = editorTarget != null) {
        editorTarget = null
    }

    val target = editorTarget
    if (target != null) {
        EditorScreen(target = target, onBack = { editorTarget = null })
    } else {
        LibraryScreen(
            granted = granted,
            deniedOnce = deniedOnce,
            loading = loading,
            videos = videos,
            onAllow = { permissionLauncher.launch(permission) },
            onImport = { importLauncher.launch(arrayOf("video/*")) },
            onOpen = { editorTarget = it }
        )
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            McLogsomeTheme {
                McLogsomeApp()
            }
        }
    }
}
