package com.mclogsome.app

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import android.widget.Toast
import android.util.Size
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyColumnItems
import androidx.compose.foundation.lazy.itemsIndexed as lazyColumnItemsIndexed
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import kotlin.coroutines.resume
import com.mclogsome.app.editor.ColorGradeState
import com.mclogsome.app.editor.ColorWheel
import com.mclogsome.app.editor.CropState
import com.mclogsome.app.editor.GradeExportSnapshot
import com.mclogsome.app.editor.GradeRenderer

import android.media.MediaFormat

import java.io.File
import com.mclogsome.app.editor.HslAdjustments
import com.mclogsome.app.editor.GradeState
import com.mclogsome.app.editor.LutData
import com.mclogsome.app.editor.buildCurveTextureBytes
import com.mclogsome.app.editor.defaultCurvePoints
import com.mclogsome.app.editor.defaultCurves
import com.mclogsome.app.editor.evalCurve
import com.mclogsome.app.editor.parseCubeLutDetailed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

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

private val accentColorState = mutableStateOf(Accent)
private val backgroundColorState = mutableStateOf(InkBackground)

@Composable
private fun McLogsomeTheme(
    accent: Color = Accent,
    background: Color = InkBackground,
    content: @Composable () -> Unit
) {
    val isAmoled = background == Color.Black
    val colors = darkColorScheme(
        primary = accent,
        onPrimary = Color(0xFF00313A),
        background = background,
        onBackground = Color(0xFFE8ECF1),
        surface = if (isAmoled) Color(0xFF0A0A0A) else InkSurface,
        onSurface = Color(0xFFE8ECF1),
        surfaceVariant = if (isAmoled) Color(0xFF141414) else InkSurfaceVariant,
        onSurfaceVariant = Color(0xFFB7BFC9),
        secondary = accent,
        outline = Color(0xFF46505C)
    )
    MaterialTheme(
        colorScheme = colors,
        typography = Typography(),
        content = content
    )
}

/** Tiny in-memory diagnostics log, shareable from Settings. */
internal object AppLog {
    private val lines = ArrayDeque<String>()

    @Synchronized
    fun add(message: String) {
        lines.addLast("${java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())}  $message")
        while (lines.size > 200) lines.removeFirst()
    }

    @Synchronized
    fun snapshot(): List<String> = lines.toList()

    @Synchronized
    fun clear() {
        lines.clear()
    }
}

internal fun appPrefs(context: Context): SharedPreferences =
    context.getSharedPreferences("mclogsome_prefs", Context.MODE_PRIVATE)

private fun sessionPrefs(context: Context): SharedPreferences =
    context.getSharedPreferences("edit_sessions", Context.MODE_PRIVATE)

private fun loadLutFolders(context: Context): List<Uri> =
    appPrefs(context).getStringSet("lut_folders", emptySet()).orEmpty()
        .mapNotNull { runCatching { Uri.parse(it) }.getOrNull() }

private fun saveLutFolders(context: Context, folders: List<Uri>) {
    appPrefs(context).edit()
        .putStringSet("lut_folders", folders.map { it.toString() }.toSet())
        .apply()
}

private fun loadTechLutFolders(context: Context): List<Uri> =
    appPrefs(context).getStringSet("tech_lut_folders", emptySet()).orEmpty()
        .mapNotNull { runCatching { Uri.parse(it) }.getOrNull() }

private fun saveTechLutFolders(context: Context, folders: List<Uri>) {
    appPrefs(context).edit()
        .putStringSet("tech_lut_folders", folders.map { it.toString() }.toSet())
        .apply()
}

private fun shaderCacheEnabled(context: Context): Boolean =
    appPrefs(context).getBoolean("shader_cache", true)

private fun setShaderCacheEnabled(context: Context, enabled: Boolean) {
    appPrefs(context).edit().putBoolean("shader_cache", enabled).apply()
}

// LOG videos repository: folders scanned for the home library. Entries are
// SAF tree-URI strings, plus a sentinel for the default MotionCam folder.
private const val DEFAULT_LOG_REPO = "default:DCIM/MotionCam"

private fun loadLogRepoFolders(context: Context): List<String> {
    val raw = appPrefs(context).getString("log_repo_folders", null)
        ?: return listOf(DEFAULT_LOG_REPO)
    return try {
        val arr = org.json.JSONArray(raw)
        (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
    } catch (e: Exception) {
        listOf(DEFAULT_LOG_REPO)
    }
}

private fun saveLogRepoFolders(context: Context, folders: List<String>) {
    appPrefs(context).edit()
        .putString("log_repo_folders", org.json.JSONArray(folders).toString())
        .apply()
}

private fun treeUriMediaStorePrefix(uriString: String): Pair<String, String>? =
    runCatching {
        val uri = Uri.parse(uriString)
        val docId = DocumentsContract.getTreeDocumentId(uri)
        val volume = docId.substringBefore(':')
        val path = docId.substringAfter(':', "").trimEnd('/')
        val volumeName = if (volume == "primary") "external_primary" else volume
        volumeName to "$path/"
    }.getOrNull()

/** (volumeName, relativePathPrefix) pairs the library is filtered to. */
private fun logLibraryPrefixes(context: Context): List<Pair<String, String>> {
    val prefixes = mutableListOf<Pair<String, String>>()
    loadLogRepoFolders(context).forEach { entry ->
        if (entry == DEFAULT_LOG_REPO) {
            prefixes.add("external_primary" to "DCIM/MotionCam/")
        } else {
            treeUriMediaStorePrefix(entry)?.let { prefixes.add(it) }
        }
    }
    // Edited exports always show up too.
    prefixes.add("external_primary" to "Movies/McLogsome/")
    loadExportFolderUri(context)?.let { treeUriMediaStorePrefix(it.toString()) }
        ?.let { prefixes.add(it) }
    return prefixes
}

private fun logRepoDisplayName(context: Context, entry: String): String =
    if (entry == DEFAULT_LOG_REPO) {
        "DCIM/MotionCam"
    } else {
        treeDisplayName(Uri.parse(entry))
    }

private fun loadFavorites(context: Context): Set<String> =
    appPrefs(context).getStringSet("lut_favorites", emptySet()).orEmpty()

private fun saveFavorites(context: Context, favorites: Set<String>) {
    appPrefs(context).edit().putStringSet("lut_favorites", favorites).apply()
}

internal data class EditSession(
    val grade: GradeState,
    val curves: Map<String, List<Offset>>,
    val lutUri: String?,
    val lutName: String?,
    val crop: CropState = CropState(),
    val hsl: HslAdjustments = HslAdjustments(),
    val colorGrade: ColorGradeState = ColorGradeState(),
    val techLutUri: String? = null,
    val techLutName: String? = null,
    val techIntensity: Float = 100f,
    val output: String = "BT.709 SDR",
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val speed: Float = 1f,
    val overlayText: String = "",
    val overlaySize: Float = 1.4f,
    val overlayPosition: Int = 1
)

private fun sessionKey(videoUri: String): String =
    URLEncoder.encode(videoUri, "UTF-8")

private fun hasSession(context: Context, videoUri: String): Boolean =
    sessionPrefs(context).contains(sessionKey(videoUri))

private fun clearSession(context: Context, videoUri: String) {
    sessionPrefs(context).edit().remove(sessionKey(videoUri)).apply()
}

internal fun loadSession(context: Context, videoUri: String): EditSession? {
    val raw = sessionPrefs(context).getString(sessionKey(videoUri), null) ?: return null
    return try {
        val o = JSONObject(raw)
        fun f(name: String, default: Float = 0f): Float {
            val v = o.optDouble(name, default.toDouble())
            return v.toFloat()
        }
        val flareValue = o.optDouble("flare", o.optDouble("streaks", 0.0)).toFloat()
        val grade = GradeState(
            exposure = f("exposure"),
            contrast = f("contrast"),
            midtones = f("midtones"),
            pivot = f("pivot"),
            highlights = f("highlights"),
            hlCompression = f("hlCompression"),
            shadows = f("shadows"),
            whites = f("whites"),
            blacks = f("blacks"),
            temperature = f("temperature"),
            tint = f("tint"),
            saturation = f("saturation"),
            vibrance = f("vibrance"),
            hueShift = f("hueShift"),
            denoise = f("denoise"),
            colorDenoise = f("colorDenoise"),
            denoiseQuality = f("denoiseQuality", 1f),
            sharpness = f("sharpness"),
            clarity = f("clarity"),
            texture = f("texture"),
            dehaze = f("dehaze"),
            vignette = f("vignette"),
            grain = f("grain"),
            grainSize = f("grainSize", 50f),
            grainRoughness = f("grainRoughness", 50f),
            bloom = f("bloom"),
            bloomTemp = f("bloomTemp"),
            flare = flareValue,
            flareLength = f("flareLength", f("streakLength", 50f)),
            flareSoftness = f("flareSoftness", f("streakSoftness", 50f)),
            flareSharpness = f("flareSharpness", f("streakSharpness", 50f)),
            flareTemp = f("flareTemp", f("streakTemp")),
            chroma = f("chroma"),
            blurFx = f("blurFx"),
            lutIntensity = f("lutIntensity", 100f)
        )
        val curveArray = o.optJSONArray("curve")
        val points = if (curveArray != null && curveArray.length() >= 4) {
            List(curveArray.length() / 2) { i ->
                Offset(
                    curveArray.optDouble(i * 2).toFloat(),
                    curveArray.optDouble(i * 2 + 1).toFloat()
                )
            }
        } else {
            defaultCurvePoints()
        }
        val cropObj = o.optJSONObject("crop")
        val crop = if (cropObj != null) {
            val aspectValue = cropObj.optDouble("aspect", -1.0)
            CropState(
                aspect = if (aspectValue > 0) aspectValue.toFloat() else null,
                zoom = cropObj.optDouble("zoom", 1.0).toFloat(),
                panX = cropObj.optDouble("panX", 0.0).toFloat(),
                panY = cropObj.optDouble("panY", 0.0).toFloat(),
                fit = cropObj.optBoolean("fit", false)
            )
        } else {
            CropState()
        }
        fun floatList(name: String): List<Float> {
            val arr = o.optJSONArray(name) ?: return List(8) { 0f }
            return List(8) { i -> arr.optDouble(i, 0.0).toFloat() }
        }
        val hsl = HslAdjustments(
            hue = floatList("hslHue"),
            saturation = floatList("hslSat"),
            luminance = floatList("hslLum")
        )
        fun wheelFrom(name: String): ColorWheel {
            val w = o.optJSONObject(name) ?: return ColorWheel()
            return ColorWheel(
                hue = w.optDouble("h", 0.0).toFloat(),
                saturation = w.optDouble("s", 0.0).toFloat(),
                luminance = w.optDouble("l", 0.0).toFloat()
            )
        }
        val colorGrade = ColorGradeState(
            shadows = wheelFrom("cgShadows"),
            midtones = wheelFrom("cgMidtones"),
            highlights = wheelFrom("cgHighlights")
        )
        EditSession(
            grade = grade,
            curves = mapOf("Master" to points),
            lutUri = o.optString("lutUri").ifEmpty { null },
            lutName = o.optString("lutName").ifEmpty { null },
            crop = crop,
            hsl = hsl,
            colorGrade = colorGrade,
            techLutUri = o.optString("techLutUri").ifEmpty { null },
            techLutName = o.optString("techLutName").ifEmpty { null },
            techIntensity = o.optDouble("techIntensity", 100.0).toFloat(),
            output = o.optString("output").ifEmpty { "BT.709 SDR" },
            trimStartMs = o.optLong("trimStartMs", 0L),
            trimEndMs = o.optLong("trimEndMs", 0L),
            speed = o.optDouble("speed", 1.0).toFloat().coerceIn(0.25f, 2f),
            overlayText = o.optString("overlayText", ""),
            overlaySize = o.optDouble("overlaySize", 1.4).toFloat().coerceIn(0.6f, 2.5f),
            overlayPosition = o.optInt("overlayPosition", 1).coerceIn(0, 2)
        )
    } catch (e: Exception) {
        null
    }
}

private fun saveSession(
    context: Context,
    videoUri: String,
    grade: GradeState,
    curves: Map<String, List<Offset>>,
    crop: CropState,
    hsl: HslAdjustments,
    colorGrade: ColorGradeState,
    lutUri: Uri?,
    lutName: String?,
    techLutUri: Uri? = null,
    techLutName: String? = null,
    techIntensity: Float = 100f,
    output: String = "BT.709 SDR",
    trimStartMs: Long = 0L,
    trimEndMs: Long = 0L,
    speed: Float = 1f,
    overlayText: String = "",
    overlaySize: Float = 1.4f,
    overlayPosition: Int = 1
) {
    val o = JSONObject()
    o.put("exposure", grade.exposure.toDouble())
    o.put("contrast", grade.contrast.toDouble())
    o.put("midtones", grade.midtones.toDouble())
    o.put("pivot", grade.pivot.toDouble())
    o.put("highlights", grade.highlights.toDouble())
    o.put("shadows", grade.shadows.toDouble())
    o.put("whites", grade.whites.toDouble())
    o.put("blacks", grade.blacks.toDouble())
    o.put("temperature", grade.temperature.toDouble())
    o.put("tint", grade.tint.toDouble())
    o.put("saturation", grade.saturation.toDouble())
    o.put("vibrance", grade.vibrance.toDouble())
    o.put("hueShift", grade.hueShift.toDouble())
    o.put("denoise", grade.denoise.toDouble())
    o.put("colorDenoise", grade.colorDenoise.toDouble())
    o.put("denoiseQuality", grade.denoiseQuality.toDouble())
    o.put("sharpness", grade.sharpness.toDouble())
    o.put("clarity", grade.clarity.toDouble())
    o.put("texture", grade.texture.toDouble())
    o.put("dehaze", grade.dehaze.toDouble())
    o.put("vignette", grade.vignette.toDouble())
    o.put("grain", grade.grain.toDouble())
    o.put("grainSize", grade.grainSize.toDouble())
    o.put("grainRoughness", grade.grainRoughness.toDouble())
    o.put("bloom", grade.bloom.toDouble())
    o.put("bloomTemp", grade.bloomTemp.toDouble())
    o.put("hlCompression", grade.hlCompression.toDouble())
    o.put("flare", grade.flare.toDouble())
    o.put("flareLength", grade.flareLength.toDouble())
    o.put("flareSoftness", grade.flareSoftness.toDouble())
    o.put("flareSharpness", grade.flareSharpness.toDouble())
    o.put("flareTemp", grade.flareTemp.toDouble())
    o.put("chroma", grade.chroma.toDouble())
    o.put("blurFx", grade.blurFx.toDouble())
    o.put("lutIntensity", grade.lutIntensity.toDouble())
    val curveArray = JSONArray()
    (curves["Master"] ?: defaultCurvePoints()).forEach { p ->
        curveArray.put(p.x.toDouble())
        curveArray.put(p.y.toDouble())
    }
    o.put("curve", curveArray)
    val cropObj = JSONObject()
    cropObj.put("aspect", crop.aspect?.toDouble() ?: -1.0)
    cropObj.put("zoom", crop.zoom.toDouble())
    cropObj.put("panX", crop.panX.toDouble())
    cropObj.put("panY", crop.panY.toDouble())
    cropObj.put("fit", crop.fit)
    o.put("crop", cropObj)
    fun wheelJson(wheel: ColorWheel): JSONObject {
        val w = JSONObject()
        w.put("h", wheel.hue.toDouble())
        w.put("s", wheel.saturation.toDouble())
        w.put("l", wheel.luminance.toDouble())
        return w
    }
    o.put("cgShadows", wheelJson(colorGrade.shadows))
    o.put("cgMidtones", wheelJson(colorGrade.midtones))
    o.put("cgHighlights", wheelJson(colorGrade.highlights))
    o.put("hslHue", JSONArray(hsl.hue.map { it.toDouble() }))
    o.put("hslSat", JSONArray(hsl.saturation.map { it.toDouble() }))
    o.put("hslLum", JSONArray(hsl.luminance.map { it.toDouble() }))
    o.put("lutUri", lutUri?.toString() ?: "")
    o.put("lutName", lutName ?: "")
    o.put("techLutUri", techLutUri?.toString() ?: "")
    o.put("techLutName", techLutName ?: "")
    o.put("techIntensity", techIntensity.toDouble())
    o.put("output", output)
    o.put("trimStartMs", trimStartMs)
    o.put("trimEndMs", trimEndMs)
    o.put("speed", speed.toDouble())
    o.put("overlayText", overlayText)
    o.put("overlaySize", overlaySize.toDouble())
    o.put("overlayPosition", overlayPosition)
    sessionPrefs(context).edit()
        .putString(sessionKey(videoUri), o.toString())
        .apply()
}

private data class LutFile(val name: String, val uri: Uri)

private fun scanLutFiles(context: Context, treeUri: Uri): List<LutFile> {
    val files = mutableListOf<LutFile>()
    try {
        val treeId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameColumn) ?: continue
                if (!name.endsWith(".cube", ignoreCase = true)) continue
                val docId = cursor.getString(idColumn) ?: continue
                val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                files += LutFile(name, uri)
            }
        }
    } catch (e: Exception) {
        // Folder may have been revoked; settings lets the user remove it.
    }
    return files.sortedBy { it.name.lowercase() }
}

private fun treeDisplayName(treeUri: Uri): String {
    val id = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
    return id?.substringAfterLast('/') ?: treeUri.lastPathSegment ?: "LUT folder"
}

private val lutCache = object : LinkedHashMap<String, LutData>(16, 0.75f, true) {
    override fun removeEldestEntry(
        eldest: MutableMap.MutableEntry<String, LutData>?
    ): Boolean = size > 12
}

/** Thumbnail LUT parses run at most 2-at-a-time; a folder can hold dozens
 *  of 65^3 LUTs and parsing all of them concurrently OOMs the app. */
private val lutThumbDispatcher = Dispatchers.IO.limitedParallelism(3)

private fun loadLutCached(context: Context, uri: Uri): LutData? {
    val key = uri.toString()
    synchronized(lutCache) {
        lutCache[key]?.let { return it }
    }
    val parsed = try {
        context.contentResolver.openInputStream(uri)?.use { parseCubeLutDetailed(it).first }
    } catch (e: Exception) {
        null
    }
    if (parsed != null) {
        synchronized(lutCache) { lutCache[key] = parsed }
    }
    return parsed
}

private fun loadFrameBitmap(context: Context, uri: Uri): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val frame = retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        if (frame != null) {
            val targetWidth = 360
            val targetHeight = (targetWidth * frame.height / frame.width.coerceAtLeast(1))
                .coerceIn(1, 480)
            Bitmap.createScaledBitmap(frame, targetWidth, targetHeight, true)
        } else {
            null
        }
    } catch (e: Exception) {
        null
    } finally {
        retriever.release()
    }
}

private fun proxyDir(context: Context): File =
    File(context.cacheDir, "proxies").apply { mkdirs() }

private fun cacheDirUsage(dir: File): Pair<Long, Int> {
    val files = dir.listFiles()?.filter { it.isFile } ?: return 0L to 0
    return files.sumOf { it.length() } to files.size
}

private fun formatCacheSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    if (bytes < 1024 * 1024) return "%.1f KB".format(bytes / 1024.0)
    return "%.1f MB".format(bytes / (1024.0 * 1024.0))
}

private fun clearCacheDir(dir: File): Int =
    dir.listFiles()?.count { it.isFile && it.delete() } ?: 0

private fun proxyFileFor(context: Context, videoUri: Uri): File {
    val dir = proxyDir(context)
    val name = Integer.toHexString(videoUri.toString().hashCode()) + "_v2.mp4"
    return File(dir, name)
}

/**
 * Proxy transcode (max 1920px long edge, H.264) via Media3 Transformer,
 * which applies source rotation itself. Suspends until done; cancelling
 * cancels the export. The preview keeps playing the full-res source.
 */
private suspend fun generateProxy(
    context: Context,
    uri: Uri,
    output: File,
    onProgress: (Int) -> Unit
): Boolean {
    output.parentFile?.mkdirs()
    if (output.exists()) output.delete()

    var srcW = 0
    var srcH = 0
    var rot = 0
    withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            srcW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            srcH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            rot = loadRotation(context, uri)
        } catch (e: Exception) {
            // Fall through with unknown size: export at source size.
        } finally {
            retriever.release()
        }
    }
    val swapped = rot == 90 || rot == 270
    val dispW = if (swapped) srcH else srcW
    val dispH = if (swapped) srcW else srcH
    val longEdge = maxOf(dispW, dispH)
    val scale = if (longEdge > 1920 && longEdge > 0) 1920f / longEdge else 1f

    val mediaItem = MediaItem.Builder().setUri(uri).build()
    val itemBuilder = EditedMediaItem.Builder(mediaItem)
    if (scale < 1f) {
        val effect = ScaleAndRotateTransformation.Builder()
            .setScale(scale, scale)
            .build()
        itemBuilder.setEffects(Effects(emptyList(), listOf(effect)))
    }
    val item = itemBuilder.build()

    return suspendCancellableCoroutine { cont ->
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, result: ExportResult) {
                    if (cont.isActive) cont.resume(true)
                }

                override fun onError(
                    composition: Composition,
                    result: ExportResult,
                    exception: ExportException
                ) {
                    Log.e("McLogsome", "proxy generation failed", exception)
                    AppLog.add("proxy failed: ${exception.errorCodeName}: ${exception.message}")
                    if (cont.isActive) cont.resume(false)
                }
            })
            .build()
        val holder = ProgressHolder()
        val poller = object : Runnable {
            override fun run() {
                if (!cont.isActive) return
                try {
                    transformer.getProgress(holder)
                    onProgress(holder.progress.toInt().coerceIn(0, 100))
                } catch (e: Exception) {
                    // Progress is best-effort only.
                }
                handler.postDelayed(this, 300)
            }
        }
        cont.invokeOnCancellation {
            handler.removeCallbacks(poller)
            try {
                transformer.cancel()
            } catch (e: Exception) {
                // Already finished.
            }
        }
        handler.post(poller)
        transformer.start(item, output.absolutePath)
    }
}

private fun applyLutToBitmap(src: Bitmap, lut: LutData): Bitmap {
    val w = src.width
    val h = src.height
    val pixels = IntArray(w * h)
    src.getPixels(pixels, 0, w, 0, 0, w, h)
    val size = lut.size
    val maxIndex = size - 1
    for (i in pixels.indices) {
        val pixel = pixels[i]
        val r = ((pixel shr 16) and 0xFF) / 255f
        val g = ((pixel shr 8) and 0xFF) / 255f
        val b = (pixel and 0xFF) / 255f
        val ri = (r * maxIndex).roundToInt().coerceIn(0, maxIndex)
        val gi = (g * maxIndex).roundToInt().coerceIn(0, maxIndex)
        val bi = (b * maxIndex).roundToInt().coerceIn(0, maxIndex)
        val o = ((bi * size + gi) * size + ri) * 3
        val nr = (lut.rgb[o].coerceIn(0f, 1f) * 255f).roundToInt()
        val ng = (lut.rgb[o + 1].coerceIn(0f, 1f) * 255f).roundToInt()
        val nb = (lut.rgb[o + 2].coerceIn(0f, 1f) * 255f).roundToInt()
        pixels[i] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
    }
    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
}

private data class VideoItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long = 0L,
    val mimeType: String = ""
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
        MediaStore.Video.Media.HEIGHT,
        MediaStore.Video.Media.SIZE,
        MediaStore.Video.Media.MIME_TYPE,
        MediaStore.Video.Media.RELATIVE_PATH,
        MediaStore.Video.Media.VOLUME_NAME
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
        val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
        val mimeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
        val relPathColumn = cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
        val volumeColumn = cursor.getColumnIndex(MediaStore.Video.Media.VOLUME_NAME)
        val libraryPrefixes = logLibraryPrefixes(context)
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idColumn)
            val itemUri = ContentUris.withAppendedId(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id
            )
            // Home shows LOG repository videos, exports, and anything
            // already edited (has a saved session) — nothing else.
            val relPath = if (relPathColumn >= 0) {
                cursor.getString(relPathColumn) ?: ""
            } else {
                ""
            }
            val volumeName = if (volumeColumn >= 0) {
                cursor.getString(volumeColumn) ?: ""
            } else {
                ""
            }
            val inRepository = libraryPrefixes.any { (volume, prefix) ->
                (volumeName.isEmpty() || volumeName == volume) &&
                    relPath.startsWith(prefix)
            }
            if (!inRepository && !hasSession(context, itemUri.toString())) {
                continue
            }
            videos += VideoItem(
                id = id,
                uri = itemUri,
                name = cursor.getString(nameColumn) ?: "Video",
                durationMs = cursor.getLong(durationColumn),
                width = cursor.getInt(widthColumn),
                height = cursor.getInt(heightColumn),
                sizeBytes = cursor.getLong(sizeColumn),
                mimeType = cursor.getString(mimeColumn) ?: ""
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

internal fun tintOf(wheel: ColorWheel): FloatArray {
    val c = Color.hsv(
        wheel.hue,
        (wheel.saturation / 100f).coerceIn(0f, 1f),
        1f
    )
    val strength = wheel.saturation / 100f
    return floatArrayOf(c.red * strength, c.green * strength, c.blue * strength)
}

internal fun loadRotation(context: Context, uri: Uri): Int {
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

private data class AuroraRibbon(
    val y: Float,
    val thickness: Float,
    val amplitude: Float,
    val phase: Float,
    val wavelengthCycles: Float,
    val alpha: Float
)

/**
 * Dim aurora wave ribbons behind the home/library: teal on the left
 * flowing into purple/magenta on the right, soft edges faked with
 * expanded faint copies. Static by default (matches the reference), so
 * no continuous redraw cost while scrolling.
 */
@Composable
private fun AuroraWavesBackground(
    modifier: Modifier = Modifier,
    phase: Float = 0f,
    gradientColors: List<Color> = listOf(
        Color(0xFF126E6E),
        Color(0xFF265F71),
        Color(0xFF423266),
        Color(0xFF5C2462)
    ),
    alphaScale: Float = 1f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val ribbons = listOf(
            AuroraRibbon(0.28f, 0.17f, 0.020f, 0.4f, 0.8f, 0.18f),
            AuroraRibbon(0.46f, 0.15f, 0.027f, 2.2f, 0.65f, 0.14f),
            AuroraRibbon(0.62f, 0.18f, 0.023f, 4.1f, 0.9f, 0.16f),
            AuroraRibbon(0.79f, 0.16f, 0.029f, 1.3f, 0.6f, 0.12f),
            AuroraRibbon(0.94f, 0.15f, 0.021f, 5.4f, 0.85f, 0.10f)
        )
        val steps = 48
        ribbons.forEach { ribbon ->
            fun waveTop(x: Float, phase: Float): Float {
                val u = x / w
                val twoPi = 2f * PI.toFloat()
                val main = sin(u * ribbon.wavelengthCycles * twoPi + phase)
                val fine = sin(u * ribbon.wavelengthCycles * 2.7f * twoPi + phase * 2f)
                return h * ribbon.y + h * ribbon.amplitude * (main * 0.72f + fine * 0.28f)
            }
            fun ribbonPath(growPx: Float): Path {
                val thick = h * ribbon.thickness + growPx * 2f
                val path = Path()
                var x = 0f
                path.moveTo(0f, waveTop(0f, ribbon.phase + phase) - growPx)
                while (x < w) {
                    x = min(x + w / steps, w)
                    path.lineTo(x, waveTop(x, ribbon.phase + phase) - growPx)
                }
                var bx = w
                path.lineTo(
                    w,
                    waveTop(w, ribbon.phase + 0.9f + phase) + thick - growPx
                )
                while (bx > 0f) {
                    bx = max(bx - w / steps, 0f)
                    path.lineTo(
                        bx,
                        waveTop(bx, ribbon.phase + 0.9f + phase) + thick - growPx
                    )
                }
                path.close()
                return path
            }
            fun brushFor(scale: Float): Brush {
                val factors = listOf(1f, 0.75f, 1f, 0.85f)
                return Brush.horizontalGradient(
                    colors = gradientColors.mapIndexed { index, baseColor ->
                        baseColor.copy(
                            alpha = ribbon.alpha * alphaScale *
                                factors.getOrElse(index) { 1f } * scale
                        )
                    }
                )
            }
            // Soft edges: expanded, fainter copies under the main band.
            listOf(30.dp.toPx() to 0.22f, 16.dp.toPx() to 0.45f, 7.dp.toPx() to 0.7f)
                .forEach { (grow, a) ->
                    drawPath(ribbonPath(grow), brushFor(a))
                }
            drawPath(ribbonPath(0f), brushFor(1f))
        }
    }
}

/**
 * Moving version used behind the home/library and the Export page
 * (same flowing ribbons, same recording-sampled teal-to-purple
 * palette on both). The sine phase travels continuously, so the
 * ribbons appear to flow sideways while content stays put.
 */
@Composable
private fun AnimatedAuroraWavesBackground(
    modifier: Modifier = Modifier,
    gradientColors: List<Color> = listOf(
        Color(0xFF126E6E),
        Color(0xFF265F71),
        Color(0xFF423266),
        Color(0xFF5C2462)
    ),
    alphaScale: Float = 1.1f
) {
    val transition = rememberInfiniteTransition(label = "exportAuroraWaves")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "exportWavePhase"
    )
    AuroraWavesBackground(
        modifier = modifier,
        phase = phase,
        gradientColors = gradientColors,
        alphaScale = alphaScale
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeEntryCards(
    videoCount: Int,
    onTimeline: () -> Unit,
    onExportJobs: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeEntryCard(
            icon = R.drawable.ic_home_timeline,
            title = "Timeline",
            subtitle = "Multi-clip editor",
            onClick = onTimeline,
            modifier = Modifier.weight(1f)
        )
        HomeEntryCard(
            icon = R.drawable.ic_home_gallery,
            title = "LOG Gallery",
            subtitle = "$videoCount videos",
            onClick = null,
            modifier = Modifier.weight(1f)
        )
        HomeEntryCard(
            icon = R.drawable.ic_home_jobs,
            title = "Export Jobs",
            subtitle = "Queue & history",
            onClick = onExportJobs,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeEntryCard(
    icon: Int,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick ?: {},
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
                maxLines = 2
            )
        }
    }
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
    onOpenSettings: () -> Unit,
    onOpenExportJobs: () -> Unit,
    onOpenTimeline: () -> Unit,
    onOpen: (EditorTarget) -> Unit
) {
    var homeInfo by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val repoCount = remember(context) { loadLogRepoFolders(context).size }
    val info = homeInfo
    if (info != null) {
        AlertDialog(
            onDismissRequest = { homeInfo = null },
            title = { Text(info) },
            text = {
                Text(
                    if (info == "Timeline") {
                        "Multi-clip timeline (stitch, split, music) is on the roadmap. For now, tap a video below to grade, trim, speed-ramp and caption a single clip."
                    } else {
                        "The export render engine is on the roadmap. The Export sheet in the editor already has codec, quality and resolution choices ready to wire up."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { homeInfo = null }) { Text("OK") }
            }
        )
    }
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
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings"
                        )
                    }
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
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedAuroraWavesBackground(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                gradientColors = listOf(
                    Color(0xFF126E6E),
                    Color(0xFF265F71),
                    Color(0xFF423266),
                    Color(0xFF5C2462)
                ),
                alphaScale = 1.1f
            )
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                ) {
                    HomeEntryCards(
                        videoCount = videos.size,
                        onTimeline = onOpenTimeline,
                        onExportJobs = onOpenExportJobs
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            videos.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                ) {
                    HomeEntryCards(
                        videoCount = videos.size,
                        onTimeline = onOpenTimeline,
                        onExportJobs = onOpenExportJobs
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No LOG videos found yet. Point McLogsome at your MotionCam folder in Settings (gear icon \u2192 LOG Videos Repository), record a clip, or import one with the + button.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "home-cards") {
                        HomeEntryCards(
                            videoCount = videos.size,
                            onTimeline = onOpenTimeline,
                            onExportJobs = onOpenExportJobs
                        )
                    }
                    item(key = "folder-line") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings_folder),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "LOG: $repoCount \u2022 ",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                            Text(
                                text = "${videos.size} videos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    item(key = "header") {
                        Text(
                            text = "LOG Videos (${videos.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    lazyColumnItems(videos, key = { it.id }) { video ->
                        VideoRow(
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
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun VideoRow(video: VideoItem, onOpen: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val thumbnail by produceState<Bitmap?>(initialValue = null, video.uri) {
        value = try {
            withContext(Dispatchers.IO) {
                context.contentResolver.loadThumbnail(video.uri, Size(336, 240), null)
            }
        } catch (e: Exception) {
            null
        }
    }
    val trackInfo by produceState<Pair<String, Float?>?>(initialValue = null, video.uri) {
        value = withContext(Dispatchers.IO) {
            try {
                val extractor = android.media.MediaExtractor()
                extractor.setDataSource(context, video.uri, null)
                var result: Pair<String, Float?>? = null
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(android.media.MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("video/")) {
                        val fpsValue = try {
                            format.getFloat(
                                android.media.MediaFormat.KEY_FRAME_RATE, 0f
                            )
                        } catch (e: Exception) {
                            format.getInteger(
                                android.media.MediaFormat.KEY_FRAME_RATE, 0
                            ).toFloat()
                        }
                        result = mime to fpsValue.takeIf { it > 0f }
                        break
                    }
                }
                extractor.release()
                result
            } catch (e: Exception) {
                null
            }
        }
    }
    val trackMime = trackInfo?.first ?: video.mimeType
    val codecLabel = when {
        trackMime.contains("hevc", true) || trackMime.contains("hvc", true) -> "HEVC"
        trackMime.contains("avc", true) -> "H.264"
        else -> "Video"
    }
    val fps = trackInfo?.second
    var showFullName by remember { mutableStateOf(false) }
    if (showFullName) {
        AlertDialog(
            onDismissRequest = { showFullName = false },
            title = { Text("File name") },
            text = {
                Column {
                    SelectionContainer {
                        Text(
                            text = video.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = listOfNotNull(
                            formatDuration(video.durationMs),
                            if (video.width > 0 && video.height > 0) {
                                "${video.width}x${video.height}"
                            } else {
                                null
                            },
                            fps?.let { "%.0f fps".format(it) },
                            formatCacheSize(video.sizeBytes)
                        ).joinToString(" \u2022 "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showFullName = false }) { Text("OK") }
            }
        )
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onOpen,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showFullName = true
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 112.dp, height = 72.dp)
                    .clip(RoundedCornerShape(12.dp))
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
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = codecLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = formatDuration(video.durationMs),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 4.dp)
            ) {
                Text(
                    text = video.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Video",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    if (video.width > 0 && video.height > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${video.width}x${video.height}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
                val fpsText = fps?.let { "%.0f fps".format(it) } ?: "— fps"
                Text(
                    text = "$fpsText \u2022 ${formatCacheSize(video.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                    maxLines = 1
                )
            }
            IconButton(onClick = onOpen) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit video",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private val ToolTabs = listOf(
    "Technical LUT", "LUT", "Light", "Color", "HSL", "Curves", "Detail", "Effects", "Denoise", "Crop", "Export"
)

private val ToolIcons: Map<String, Int> = mapOf(
    "Technical LUT" to R.drawable.ic_tab_tech,
    "LUT" to R.drawable.ic_tab_luts,
    "Light" to R.drawable.ic_tab_light,
    "Color" to R.drawable.ic_tab_color,
    "HSL" to R.drawable.ic_tab_hsl,
    "Curves" to R.drawable.ic_tab_curves,
    "Detail" to R.drawable.ic_tab_detail,
    "Denoise" to R.drawable.ic_tab_denoise,
    "Crop" to R.drawable.ic_tab_crop,
    "Effects" to R.drawable.ic_tab_effects,
    "Export" to R.drawable.ic_tab_export
)

@Composable
private fun ToolTabButton(
    tab: String,
    icon: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = tab,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = tab,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/**
 * Thin custom slider: 3dp track, small thumb, 1:1 finger tracking with no
 * touch-slop delay, and double-tap to reset (consumed in the gesture loop
 * so the thumb never jumps to the tap position on the second tap).
 */
@Composable
private fun ThinSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    resetValue: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    showTrack: Boolean = true,
    onGestureEnd: (Float) -> Unit = {}
) {
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnGestureEnd by rememberUpdatedState(onGestureEnd)
    val currentValue by rememberUpdatedState(value)
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val activeColor = MaterialTheme.colorScheme.primary
    val thumbColor = MaterialTheme.colorScheme.primary
    val thumbInnerColor = MaterialTheme.colorScheme.background
    val fraction = ((value - valueRange.start) /
        (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
    ) {
        val thumbRadiusPx = with(LocalDensity.current) { 9.dp.toPx() }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackStartX = thumbRadiusPx
            val trackEndX = size.width - thumbRadiusPx
            val cy = size.height / 2
            val thumbX = trackStartX + fraction * (trackEndX - trackStartX)
            if (showTrack) {
                drawLine(
                    color = trackColor,
                    start = Offset(trackStartX, cy),
                    end = Offset(trackEndX, cy),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = activeColor,
                    start = Offset(trackStartX, cy),
                    end = Offset(thumbX, cy),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            drawCircle(color = thumbColor, radius = thumbRadiusPx, center = Offset(thumbX, cy))
            drawCircle(
                color = thumbInnerColor,
                radius = 3.5.dp.toPx(),
                center = Offset(thumbX, cy)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(valueRange, resetValue) {
                    var lastTapMs = 0L
                    fun valueAt(x: Float): Float {
                        val f = ((x - thumbRadiusPx) /
                            (size.width - 2 * thumbRadiusPx)).coerceIn(0f, 1f)
                        return valueRange.start +
                            f * (valueRange.endInclusive - valueRange.start)
                    }
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitPointerEvent(PointerEventPass.Main)
                                .changes.firstOrNull { it.changedToDown() } ?: continue
                            val now = down.uptimeMillis
                            if (now - lastTapMs < 300) {
                                lastTapMs = 0L
                                currentOnChange(resetValue)
                                currentOnGestureEnd(resetValue)
                                down.consume()
                                while (true) {
                                    val e = awaitPointerEvent(PointerEventPass.Main)
                                    val c = e.changes.firstOrNull { it.id == down.id }
                                    if (c == null || !c.pressed) break
                                    c.consume()
                                }
                                continue
                            }
                            lastTapMs = now
                            // Direction lock: a mostly-vertical drag is a
                            // panel scroll (release it unconsumed so the
                            // parent scrollable takes over); a mostly-
                            // horizontal drag drives the slider. A plain
                            // tap still jumps to the tapped position.
                            var totalDx = 0f
                            var totalDy = 0f
                            var lastPos = down.position
                            var decided = false
                            var horizontal = false
                            var emitted = currentValue
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                totalDx += change.position.x - lastPos.x
                                totalDy += change.position.y - lastPos.y
                                lastPos = change.position
                                if (!decided) {
                                    val adx = abs(totalDx)
                                    val ady = abs(totalDy)
                                    if (ady > viewConfiguration.touchSlop && ady > adx) {
                                        decided = true
                                        horizontal = false
                                    } else if (adx > viewConfiguration.touchSlop && adx >= ady) {
                                        decided = true
                                        horizontal = true
                                        emitted = valueAt(change.position.x)
                                        currentOnChange(emitted)
                                        change.consume()
                                    }
                                } else if (horizontal) {
                                    emitted = valueAt(change.position.x)
                                    currentOnChange(emitted)
                                    change.consume()
                                }
                                if (!change.pressed) {
                                    if (!decided) {
                                        val tapValue = valueAt(change.position.x)
                                        currentOnChange(tapValue)
                                        currentOnGestureEnd(tapValue)
                                    } else if (horizontal) {
                                        currentOnGestureEnd(emitted)
                                    }
                                    break
                                }
                            }
                        }
                    }
                }
        )
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    resetValue: Float = 0f,
    format: (Float) -> String = { val s = "%.0f".format(it); if (it > 0f) "+$s" else s },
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
        var lastTick by remember { mutableStateOf(0) }
        val haptic = LocalHapticFeedback.current
        ThinSlider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            valueRange = valueRange,
            resetValue = resetValue,
            onValueChange = { raw ->
                // Snap-to-zero detent plus haptic ticks while dragging.
                // Double-tap reset also lands here (resetValue == 0), giving
                // the heavier Confirm "thock" whenever it snaps home.
                val snapped = if (abs(raw) < 2.5f) 0f else raw
                if (snapped == 0f && value != 0f) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                } else if (snapped.toInt() != lastTick) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                lastTick = snapped.toInt()
                onValueChange(snapped)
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
private fun PlaybackControls(
    player: ExoPlayer,
    trimStartMs: Long = 0L,
    trimEndMs: Long = 0L,
    speed: Float = 1f,
    onSeeked: () -> Unit = {}
) {
    var isPlaying by remember(player) { mutableStateOf(false) }
    var positionMs by remember(player) { mutableStateOf(0L) }
    var durationMs by remember(player) { mutableStateOf(0L) }
    var scrubPos by remember(player) { mutableStateOf<Float?>(null) }
    var fps by remember(player) { mutableStateOf(0f) }

    LaunchedEffect(player, speed) {
        player.playbackParameters = PlaybackParameters(speed)
    }

    LaunchedEffect(player, trimStartMs, trimEndMs) {
        while (true) {
            positionMs = player.currentPosition
            val d = player.duration
            if (d > 0) durationMs = d
            isPlaying = player.isPlaying
            val fr = player.videoFormat?.frameRate ?: 0f
            if (fr > 0f) fps = fr
            // Keep playback inside the trim window.
            val endBound = if (trimEndMs > 0) trimEndMs else durationMs
            if (durationMs > 0 && endBound > trimStartMs &&
                (positionMs >= endBound || positionMs < trimStartMs)
            ) {
                player.seekTo(trimStartMs)
                onSeeked()
            }
            delay(100)
        }
    }

    Column {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = {
                if (player.isPlaying) player.pause() else player.play()
            },
            modifier = Modifier.size(40.dp)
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
        ThinSlider(
            value = (scrubPos ?: positionMs.toFloat())
                .coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
            valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
            resetValue = 0f,
            onValueChange = { scrubPos = it },
            onGestureEnd = { endValue ->
                player.seekTo(endValue.toLong())
                onSeeked()
                scrubPos = null
            },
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
}

@Composable
private fun TrimRangeBar(
    durationMs: Long,
    startMs: Long,
    endMs: Long,
    onChange: (Long, Long) -> Unit
) {
    if (durationMs <= 0) return
    val effectiveEnd = if (endMs > 0) endMs else durationMs
    val minGap = 500L
    val haptic = LocalHapticFeedback.current
    var trackPx by remember { mutableStateOf(0f) }
    val density = LocalDensity.current
    val boxHeightPx = with(density) { 36.dp.toPx() }
    val handlePx = with(density) { 20.dp.toPx() }
    val trackHPx = with(density) { 6.dp.toPx() }
    val startFrac = (startMs.toFloat() / durationMs).coerceIn(0f, 1f)
    val endFrac = (effectiveEnd.toFloat() / durationMs).coerceIn(0f, 1f)
    val currentStart by rememberUpdatedState(startMs)
    val currentEnd by rememberUpdatedState(endMs)
    val currentDuration by rememberUpdatedState(durationMs)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Trim",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${formatDuration(startMs)} — ${formatDuration(effectiveEnd)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp)
            )
            if (startMs > 0 || endMs > 0) {
                TextButton(onClick = { onChange(0, 0) }) {
                    Text("Reset")
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .onSizeChanged { trackPx = it.width.toFloat() }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            if (trackPx > 0f) {
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (startFrac * trackPx).toInt(),
                                ((boxHeightPx - trackHPx) / 2).toInt()
                            )
                        }
                        .width(with(density) { (trackPx * (endFrac - startFrac)).toDp() })
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
                listOf(true, false).forEach { isStart ->
                    val frac = if (isStart) startFrac else endFrac
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (frac * trackPx - handlePx / 2)
                                        .toInt()
                                        .coerceIn(
                                            0,
                                            maxOf(0, (trackPx - handlePx).toInt())
                                        ),
                                    ((boxHeightPx - handlePx) / 2).toInt()
                                )
                            }
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(2.dp, Color.White, CircleShape)
                            .pointerInput(isStart) {
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        haptic.performHapticFeedback(
                                            HapticFeedbackType.TextHandleMove
                                        )
                                    }
                                ) { change, dragAmount ->
                                    change.consume()
                                    if (trackPx > 0f && currentDuration > 0) {
                                        val curEnd = if (currentEnd > 0) {
                                            currentEnd
                                        } else {
                                            currentDuration
                                        }
                                        val curFrac = (
                                            if (isStart) currentStart else curEnd
                                            ).toFloat() / currentDuration
                                        val newFrac = (curFrac + dragAmount / trackPx)
                                            .coerceIn(0f, 1f)
                                        val newMs = (newFrac * currentDuration).toLong()
                                        if (isStart) {
                                            onChange(
                                                minOf(newMs, curEnd - minGap)
                                                    .coerceAtLeast(0),
                                                currentEnd
                                            )
                                        } else {
                                            val clamped = maxOf(
                                                newMs, currentStart + minGap
                                            )
                                            onChange(
                                                currentStart,
                                                if (clamped >= currentDuration) 0L else clamped
                                            )
                                        }
                                    }
                                }
                            }
                    )
                }
            }
        }
    }
}

private sealed interface LutView {
    object Folders : LutView
    object Favorites : LutView
    data class Folder(val uri: Uri) : LutView
}

@Composable
private fun LutPanel(
    lutData: LutData?,
    lutName: String?,
    lutError: String?,
    videoUri: Uri,
    folders: List<Uri>,
    favorites: Set<String>,
    selectedLutUri: Uri?,
    intensity: Float,
    onIntensityChange: (Float) -> Unit,
    onToggleFavorite: (Uri) -> Unit,
    onRemove: () -> Unit,
    onApply: (Uri, String) -> Unit,
    isTechnical: Boolean = false
) {
    val context = LocalContext.current
    var view by remember(folders) { mutableStateOf<LutView>(LutView.Folders) }
    val frameBitmap by produceState<Bitmap?>(initialValue = null, videoUri) {
        value = withContext(Dispatchers.IO) { loadFrameBitmap(context, videoUri) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
    when (val current = view) {
        is LutView.Folders -> {
            if (favorites.isNotEmpty()) {
                Surface(
                    onClick = { view = LutView.Favorites },
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Favourites",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Favourites",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 10.dp)
                        )
                        Text(
                            text = favorites.size.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (folders.isEmpty()) {
                Text(
                    text = if (isTechnical) {
                        "No technical LUT folders yet. A technical (conversion) LUT turns flat LOG into a normal Rec.709 image first — e.g. Samsung Log to Rec709 — before any creative LUT is applied on top. Add folders in Settings (gear icon on the home page)."
                    } else {
                        "No LUT folders yet. Add your LUT folders in Settings (gear icon on the home page) to browse them here."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )
            } else {
                folders.forEach { folder ->
                    val count by produceState(initialValue = 0, folder) {
                        value = withContext(Dispatchers.IO) { scanLutFiles(context, folder).size }
                    }
                    Surface(
                        onClick = { view = LutView.Folder(folder) },
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = treeDisplayName(folder),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$count LUTs",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = " ›",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Text(
                text = "Manage folders in Settings (gear icon on the home page).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
        is LutView.Favorites -> {
            LutListHeader(title = "Favourites") { view = LutView.Folders }
            val files = favorites.sorted().map { uriString ->
                val uri = Uri.parse(uriString)
                LutFile(queryDisplayName(context, uri) ?: uri.lastPathSegment ?: "LUT", uri)
            }
            LutGrid(
                files = files,
                frameBitmap = frameBitmap,
                favorites = favorites,
                selectedUri = selectedLutUri,
                onToggleFavorite = onToggleFavorite,
                onApply = onApply,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            )
        }
        is LutView.Folder -> {
            LutListHeader(title = treeDisplayName(current.uri)) { view = LutView.Folders }
            val files by produceState(initialValue = emptyList(), current.uri) {
                value = withContext(Dispatchers.IO) { scanLutFiles(context, current.uri) }
            }
            if (files.isEmpty()) {
                Text(
                    text = "No .cube files found in this folder.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )
            } else {
                LutGrid(
                    files = files,
                    frameBitmap = frameBitmap,
                    favorites = favorites,
                    selectedUri = selectedLutUri,
                    onToggleFavorite = onToggleFavorite,
                    onApply = onApply,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                )
            }
        }
    }

    if (lutError != null) {
        Text(
            text = lutError,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
    if (lutData != null) {
        Text(
            text = lutName ?: "Loaded LUT",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 16.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        SliderRow(
            label = "Intensity",
            value = intensity,
            valueRange = 0f..100f,
            onValueChange = onIntensityChange
        )
        TextButton(
            onClick = onRemove,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text("Remove LUT")
        }
    }
    }
}

@Composable
private fun LutListHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to LUT folders"
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LutGrid(
    files: List<LutFile>,
    frameBitmap: Bitmap?,
    favorites: Set<String>,
    selectedUri: Uri?,
    onToggleFavorite: (Uri) -> Unit,
    onApply: (Uri, String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Horizontal scroller: swipe sideways to browse. Lazy so thumbnail
    // LUT parses only run for visible items; composing every file in a
    // folder at once OOMs on large (65^3) LUT packs. Edge fades appear
    // only where more LUTs exist in that direction.
    Box(modifier = modifier) {
        val listState = rememberLazyListState()
        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(end = 8.dp)
        ) {
            lazyRowItems(files, key = { it.uri.toString() }) { file ->
                LutThumbItem(
                    file = file,
                    frameBitmap = frameBitmap,
                    isFavorite = file.uri.toString() in favorites,
                    selected = file.uri.toString() == selectedUri?.toString(),
                    onToggleFavorite = { onToggleFavorite(file.uri) },
                    onApply = { onApply(file.uri, file.name) },
                    modifier = Modifier.size(88.dp)
                )
            }
        }
        if (listState.canScrollBackward) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .width(36.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surface,
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        if (listState.canScrollForward) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .width(36.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun LutThumbItem(
    file: LutFile,
    frameBitmap: Bitmap?,
    isFavorite: Boolean,
    selected: Boolean,
    onToggleFavorite: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val thumb by produceState<Bitmap?>(initialValue = null, file.uri, frameBitmap) {
        val frame = frameBitmap
        value = if (frame == null) {
            null
        } else {
            withContext(lutThumbDispatcher) {
                val lut = loadLutCached(context, file.uri)
                if (lut == null) null else applyLutToBitmap(frame, lut)
            }
        }
    }
    BoxWithConstraints(modifier = modifier) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(MaterialTheme.shapes.medium)
            .then(
                if (selected) {
                    Modifier.border(3.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
                } else {
                    Modifier
                }
            )
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onApply() }
    ) {
        val bmp = thumb
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = file.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
        ) {
            if (isFavorite) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = "Remove from favourites",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favourite",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(
            text = file.name,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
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
        format = { "%+.2f EV".format(it / 50f) }
    )
    SliderRow("Contrast", grade.contrast, -100f..100f) { gradeState.value = grade.copy(contrast = it) }
    SliderRow("Highlights", grade.highlights, -100f..100f) { gradeState.value = grade.copy(highlights = it) }
    SliderRow("Highlight compression", grade.hlCompression, 0f..100f) {
        gradeState.value = grade.copy(hlCompression = it)
    }
    SliderRow("Shadows", grade.shadows, -100f..100f) { gradeState.value = grade.copy(shadows = it) }
    SliderRow("Whites", grade.whites, -100f..100f) { gradeState.value = grade.copy(whites = it) }
    SliderRow("Blacks", grade.blacks, -100f..100f) { gradeState.value = grade.copy(blacks = it) }
    SliderRow("Midtones", grade.midtones, -100f..100f) { gradeState.value = grade.copy(midtones = it) }
    SliderRow(
        label = "Pivot",
        value = grade.pivot,
        valueRange = -45f..45f,
        format = { "%.2f".format(0.5f + it / 100f) }
    ) { gradeState.value = grade.copy(pivot = it) }
}

@Composable
private fun ColorPanel(gradeState: MutableState<GradeState>) {
    val grade = gradeState.value
    TempSliderRow(showKelvin = true, value = grade.temperature) {
        gradeState.value = grade.copy(temperature = it)
    }
    TempSliderRow(
        label = "Tint",
        colors = listOf(Color(0xFF4CAF50), Color.White, Color(0xFFE04090)),
        value = grade.tint
    ) { gradeState.value = grade.copy(tint = it) }
    SliderRow("Saturation", grade.saturation, -100f..100f) { gradeState.value = grade.copy(saturation = it) }
    SliderRow("Vibrance", grade.vibrance, -100f..100f) { gradeState.value = grade.copy(vibrance = it) }
    SliderRow("Hue shift", grade.hueShift, -100f..100f) { gradeState.value = grade.copy(hueShift = it) }
}

@Composable
private fun DetailPanel(gradeState: MutableState<GradeState>) {
    val grade = gradeState.value
    SliderRow("Sharpness", grade.sharpness, -100f..100f) { gradeState.value = grade.copy(sharpness = it) }
    SliderRow("Clarity", grade.clarity, -100f..100f) { gradeState.value = grade.copy(clarity = it) }
    SliderRow("Texture", grade.texture, -100f..100f) { gradeState.value = grade.copy(texture = it) }
    SliderRow("Dehaze", grade.dehaze, -100f..100f) { gradeState.value = grade.copy(dehaze = it) }
}

@Composable
private fun ExpandableEffectRow(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    expanded: Boolean,
    onToggle: () -> Unit,
    format: (Float) -> String = { val s = "%.0f".format(it); if (it > 0f) "+$s" else s },
    onValueChange: (Float) -> Unit,
    content: @Composable () -> Unit
) {
    var lastTick by remember { mutableStateOf(0) }
    val haptic = LocalHapticFeedback.current
    Column(modifier = Modifier.padding(top = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = format(value),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle()
                },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
            ) {
                Text(
                    text = if (expanded) "▾" else "▸",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        ThinSlider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            valueRange = valueRange,
            resetValue = 0f,
            onValueChange = { raw ->
                val snapped = if (abs(raw) < 2.5f) 0f else raw
                if (snapped == 0f && value != 0f) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                } else if (snapped.toInt() != lastTick) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                lastTick = snapped.toInt()
                onValueChange(snapped)
            }
        )
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(start = 14.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun EffectsPanel(gradeState: MutableState<GradeState>) {
    val grade = gradeState.value
    var bloomOpen by remember { mutableStateOf(false) }
    var streaksOpen by remember { mutableStateOf(false) }
    var grainOpen by remember { mutableStateOf(false) }

    SliderRow("Vignette", grade.vignette, -100f..100f) {
        gradeState.value = grade.copy(vignette = it)
    }
    ExpandableEffectRow(
        title = "Bloom",
        value = grade.bloom,
        valueRange = 0f..100f,
        expanded = bloomOpen,
        onToggle = { bloomOpen = !bloomOpen },
        onValueChange = { gradeState.value = grade.copy(bloom = it) }
    ) {
        TempSliderRow(label = "Bloom temperature", value = grade.bloomTemp) {
            gradeState.value = grade.copy(bloomTemp = it)
        }
    }
    ExpandableEffectRow(
        title = "Lens flare",
        value = grade.flare,
        valueRange = 0f..100f,
        expanded = streaksOpen,
        onToggle = { streaksOpen = !streaksOpen },
        onValueChange = { gradeState.value = grade.copy(flare = it) }
    ) {
        SliderRow("Length", grade.flareLength, 0f..100f) {
            gradeState.value = grade.copy(flareLength = it)
        }
        SliderRow("Softness", grade.flareSoftness, 0f..100f) {
            gradeState.value = grade.copy(flareSoftness = it)
        }
        SliderRow("Sharpness", grade.flareSharpness, 0f..100f) {
            gradeState.value = grade.copy(flareSharpness = it)
        }
        TempSliderRow(label = "Flare temperature", value = grade.flareTemp) {
            gradeState.value = grade.copy(flareTemp = it)
        }
    }
    ExpandableEffectRow(
        title = "Grain",
        value = grade.grain,
        valueRange = 0f..100f,
        expanded = grainOpen,
        onToggle = { grainOpen = !grainOpen },
        onValueChange = { gradeState.value = grade.copy(grain = it) }
    ) {
        SliderRow("Grain size", grade.grainSize, 0f..100f) {
            gradeState.value = grade.copy(grainSize = it)
        }
        SliderRow("Roughness", grade.grainRoughness, 0f..100f) {
            gradeState.value = grade.copy(grainRoughness = it)
        }
    }
    SliderRow("Chromatic aberration", grade.chroma, 0f..100f) {
        gradeState.value = grade.copy(chroma = it)
    }
    SliderRow("Blur", grade.blurFx, 0f..100f) {
        gradeState.value = grade.copy(blurFx = it)
    }
}

@Composable
private fun TempSliderRow(
    label: String = "Temperature",
    colors: List<Color> = listOf(
        Color(0xFF4A90D9),
        Color(0xFFBFE3FF),
        Color.White,
        Color(0xFFFFD9A0),
        Color(0xFFF2994A)
    ),
    showKelvin: Boolean = false,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    var lastTick by remember { mutableStateOf(0) }
    val haptic = LocalHapticFeedback.current
    Column(modifier = Modifier.padding(top = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            val valueText = if (showKelvin) {
                "${(5500f + value * 35f).toInt().coerceIn(2000, 9000)}K"
            } else {
                val signed = "%.0f".format(value)
                if (value > 0f) "+$signed" else signed
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Brush.horizontalGradient(colors))
            )
            ThinSlider(
                value = value,
                valueRange = -100f..100f,
                resetValue = 0f,
                showTrack = false,
                onValueChange = { raw ->
                    val snapped = if (abs(raw) < 2.5f) 0f else raw
                    if (snapped == 0f && value != 0f) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else if (snapped.toInt() != lastTick) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    lastTick = snapped.toInt()
                    onValueChange(snapped)
                }
            )
        }
    }
}

@Composable
private fun DenoisePanel(gradeState: MutableState<GradeState>) {
    val grade = gradeState.value
    Text(
        text = "Quality",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 12.dp)
    )
    Box(modifier = Modifier.padding(top = 8.dp)) {
        val qualityNames = listOf("Light", "Standard", "Heavy")
        ExportSegmentedRow(
            options = qualityNames,
            selected = qualityNames[grade.denoiseQuality.toInt().coerceIn(0, 2)],
            onSelect = { selected ->
                gradeState.value = gradeState.value.copy(
                    denoiseQuality = qualityNames.indexOf(selected).toFloat()
                )
            }
        )
    }
    Text(
        text = "Applies to both Denoise and Color denoise. Heavy is " +
            "slower and uses more power, especially at export.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp)
    )
    SliderRow("Denoise", grade.denoise, 0f..100f) { gradeState.value = grade.copy(denoise = it) }
    SliderRow("Color denoise", grade.colorDenoise, 0f..100f) { gradeState.value = grade.copy(colorDenoise = it) }
    Text(
        text = "Temporal (previous-frame) plus spatial GPU denoise; the same pass bakes into exports.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CropPanel(
    cropState: MutableState<CropState>,
    durationMs: Long = 0L,
    trimStartMs: Long = 0L,
    trimEndMs: Long = 0L,
    onTrimChange: (Long, Long) -> Unit = { _, _ -> },
    speed: Float = 1f,
    onSpeedChange: (Float) -> Unit = {}
) {
    val crop = cropState.value
    var customRatio by remember { mutableStateOf(1.78f) }
    Text(
        text = "Aspect ratio",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 12.dp)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val presets = listOf<Pair<String, Float?>>(
            "Original" to null,
            "4:3" to 4f / 3f,
            "3:4" to 3f / 4f,
            "16:9" to 16f / 9f,
            "9:16" to 9f / 16f,
            "1:1" to 1f,
            "2.39:1" to 2.39f
        )
        presets.forEach { (label, aspect) ->
            AssistChip(
                onClick = { cropState.value = crop.copy(aspect = aspect) },
                label = { Text(label) },
                colors = if (crop.aspect == aspect) {
                    AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        labelColor = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    AssistChipDefaults.assistChipColors()
                }
            )
        }
        AssistChip(
            onClick = { cropState.value = crop.copy(aspect = customRatio) },
            label = { Text("Custom") },
            colors = if (crop.aspect != null && presets.none { it.second == crop.aspect }) {
                AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    labelColor = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                AssistChipDefaults.assistChipColors()
            }
        )
    }
    SliderRow(
        label = "Custom ratio",
        value = customRatio * 100f,
        valueRange = 50f..250f,
        resetValue = 100f,
        format = { "%.2f:1".format(it / 100f) }
    ) { v ->
        customRatio = v / 100f
        cropState.value = cropState.value.copy(aspect = customRatio)
    }
    Text(
        text = "Framing",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 16.dp)
    )
    Row(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AssistChip(
            onClick = { cropState.value = crop.copy(fit = false) },
            label = { Text("Fill frame") },
            colors = if (!crop.fit) {
                AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    labelColor = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                AssistChipDefaults.assistChipColors()
            }
        )
        AssistChip(
            onClick = { cropState.value = crop.copy(fit = true) },
            label = { Text("Fit (letterbox)") },
            colors = if (crop.fit) {
                AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    labelColor = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                AssistChipDefaults.assistChipColors()
            }
        )
    }
    SliderRow(
        label = "Zoom",
        value = crop.zoom * 100f,
        valueRange = 100f..300f,
        resetValue = 100f,
        format = { "%.1fx".format(it / 100f) }
    ) { cropState.value = cropState.value.copy(zoom = it / 100f) }
    SliderRow("Pan X", crop.panX, -100f..100f) { cropState.value = cropState.value.copy(panX = it) }
    SliderRow("Pan Y", crop.panY, -100f..100f) { cropState.value = cropState.value.copy(panY = it) }

    TrimRangeBar(
        durationMs = durationMs,
        startMs = trimStartMs,
        endMs = trimEndMs,
        onChange = onTrimChange
    )
    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        SliderRow(
            label = "Speed",
            value = speed,
            valueRange = 0.25f..2f,
            resetValue = 1f,
            format = { "%.2fx".format(it) },
            onValueChange = onSpeedChange
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
}

@Composable
private fun ColorWheel(
    wheel: ColorWheel,
    selected: Boolean,
    onSelect: () -> Unit,
    onChange: (ColorWheel) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentWheel by rememberUpdatedState(wheel)
    val currentOnChange by rememberUpdatedState(onChange)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(176.dp)
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                } else {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                }
            )
            .pointerInput(Unit) {
                var lastTapMs = 0L
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitPointerEvent(PointerEventPass.Initial)
                            .changes.firstOrNull { it.changedToDown() } ?: continue
                        val now = down.uptimeMillis
                        if (now - lastTapMs < 300) {
                            // Double-tap: reset this wheel (with a haptic thock).
                            lastTapMs = 0L
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnChange(ColorWheel())
                            down.consume()
                            while (true) {
                                val e = awaitPointerEvent(PointerEventPass.Initial)
                                val c = e.changes.firstOrNull { it.id == down.id }
                                if (c == null || !c.pressed) break
                                c.consume()
                            }
                            continue
                        }
                        lastTapMs = now
                        currentOnSelect()
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f
                        val maxRadius = minOf(size.width, size.height) / 2f
                        var spokeHue = currentWheel.hue
                        var spokeCos = 0f
                        var spokeSin = -1f
                        var spokeLocked = false
                        fun applyFinger(pos: Offset) {
                            val dx = (pos.x - centerX).toDouble()
                            val dy = (pos.y - centerY).toDouble()
                            val dist = kotlin.math.sqrt(dx * dx + dy * dy).toFloat()
                            if (!spokeLocked || dist < maxRadius * 0.08f) {
                                // New direction (or back at the centre): pick hue from angle.
                                var hue = Math.toDegrees(kotlin.math.atan2(dy, dx)).toFloat()
                                hue = (hue + 360f) % 360f
                                hue = (hue + 90f) % 360f
                                spokeHue = hue
                                val rad = Math.toRadians((hue - 90).toDouble())
                                spokeCos = kotlin.math.cos(rad).toFloat()
                                spokeSin = kotlin.math.sin(rad).toFloat()
                                spokeLocked = dist >= maxRadius * 0.08f
                            }
                            // Project the finger onto the locked spoke: only
                            // distance along it changes, hue never drifts.
                            val projected = dx.toFloat() * spokeCos + dy.toFloat() * spokeSin
                            val sat = (projected / maxRadius).coerceIn(0f, 1f) * 100f
                            currentOnChange(
                                currentWheel.copy(hue = spokeHue, saturation = sat)
                            )
                        }
                        isDragging = true
                        applyFinger(down.position)
                        down.consume()
                        while (true) {
                            val e = awaitPointerEvent(PointerEventPass.Initial)
                            val c = e.changes.firstOrNull { it.id == down.id } ?: break
                            applyFinger(c.position)
                            c.consume()
                            if (!c.pressed) break
                        }
                        isDragging = false
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2
            for (deg in 0 until 360 step 3) {
                drawArc(
                    color = Color.hsv(deg.toFloat(), 1f, 0.92f),
                    startAngle = deg - 90f,
                    sweepAngle = 3.5f,
                    useCenter = true,
                    size = androidx.compose.ui.geometry.Size(size.width, size.height)
                )
            }
            // Desaturate towards the centre (grey hub), like Lightroom wheels.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF808080), Color.Transparent),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
            val angRad = Math.toRadians((wheel.hue - 90).toDouble())
            val dotDist = (wheel.saturation / 100f) * radius
            val dotPos = Offset(
                center.x + (kotlin.math.cos(angRad) * dotDist).toFloat(),
                center.y + (kotlin.math.sin(angRad) * dotDist).toFloat()
            )
            if (wheel.saturation > 1f) {
                // Dotted spoke line along the locked direction.
                drawLine(
                    color = Color.White.copy(alpha = if (isDragging) 0.85f else 0.35f),
                    start = center,
                    end = dotPos,
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )
            }
            drawCircle(color = Color.White, radius = 5.dp.toPx(), center = dotPos)
            drawCircle(
                color = Color.Black.copy(alpha = 0.4f),
                radius = 5.dp.toPx(),
                center = dotPos,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
    }
}

@Composable
private fun ColorWheelSection(
    title: String,
    wheel: ColorWheel,
    selected: Boolean,
    onSelect: () -> Unit,
    onChange: (ColorWheel) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "H ${wheel.hue.toInt()}° · I ${wheel.saturation.toInt()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier.padding(top = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            ColorWheel(
                wheel = wheel,
                selected = selected,
                onSelect = onSelect,
                onChange = onChange
            )
        }
        SliderRow("Luminance", wheel.luminance, -100f..100f) { v ->
            onChange(wheel.copy(luminance = v))
        }
    }
}

@Composable
private fun HslPanel(
    hslState: MutableState<HslAdjustments>,
    gradeState: MutableState<ColorGradeState>
) {
    val hsl = hslState.value
    val colorGrade = gradeState.value
    var selected by remember { mutableStateOf(0) }
    var selectedWheel by remember { mutableStateOf(1) }
    val names = listOf("Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Magenta")
    val baseColors = listOf(
        Color(0xFFE53935),
        Color(0xFFFB8C00),
        Color(0xFFFDD835),
        Color(0xFF43A047),
        Color(0xFF00ACC1),
        Color(0xFF1E88E5),
        Color(0xFF8E24AA),
        Color(0xFFD81B60)
    )

    val hslScroll = rememberScrollState()
    LaunchedEffect(Unit) { hslScroll.scrollTo(0) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(hslScroll)
            .padding(bottom = 8.dp)
    ) {
        Text(
            text = "Color wheels",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 12.dp)
        )

        ColorWheelSection(
            title = "Shadows",
            wheel = colorGrade.shadows,
            selected = selectedWheel == 0,
            onSelect = { selectedWheel = 0 },
            onChange = { gradeState.value = gradeState.value.copy(shadows = it) }
        )
        ColorWheelSection(
            title = "Midtones",
            wheel = colorGrade.midtones,
            selected = selectedWheel == 1,
            onSelect = { selectedWheel = 1 },
            onChange = { gradeState.value = gradeState.value.copy(midtones = it) }
        )
        ColorWheelSection(
            title = "Highlights",
            wheel = colorGrade.highlights,
            selected = selectedWheel == 2,
            onSelect = { selectedWheel = 2 },
            onChange = { gradeState.value = gradeState.value.copy(highlights = it) }
        )
        HorizontalDivider(modifier = Modifier.padding(top = 20.dp))
        Text(
            text = "Colors",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 16.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            baseColors.forEachIndexed { index, color ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color)
                        .then(
                            if (index == selected) {
                                Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            } else {
                                Modifier.border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                            }
                        )
                        .clickable { selected = index }
                )
            }
        }
        Text(
            text = names[selected],
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp)
        )
        SliderRow("Hue", hsl.hue[selected], -100f..100f) { v ->
            val cur = hslState.value
            hslState.value = cur.copy(
                hue = cur.hue.mapIndexed { idx, old -> if (idx == selected) v else old }
            )
        }
        SliderRow("Saturation", hsl.saturation[selected], -100f..100f) { v ->
            val cur = hslState.value
            hslState.value = cur.copy(
                saturation = cur.saturation.mapIndexed { idx, old -> if (idx == selected) v else old }
            )
        }
        SliderRow("Luminance", hsl.luminance[selected], -100f..100f) { v ->
            val cur = hslState.value
            hslState.value = cur.copy(
                luminance = cur.luminance.mapIndexed { idx, old -> if (idx == selected) v else old }
            )
        }
        Text(
            text = "Tap a colour disc, then tune it with the sliders. Double-tap a slider to reset it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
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
private fun EditorScreen(
    target: EditorTarget,
    initialSession: EditSession?,
    onBack: () -> Unit,
    onOpenExportJobs: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(ToolTabs[0]) }
    var controlsExpanded by remember { mutableStateOf(false) }
    var curveDragging by remember { mutableStateOf(false) }
    // State holders are passed down and read only inside leaf panels, so a
    // slider/curve drag recomposes just that panel — not the whole editor.
    val gradeState = remember(target.uri) {
        mutableStateOf(initialSession?.grade ?: GradeState())
    }
    val curvesState = remember(target.uri) {
        mutableStateOf(initialSession?.curves ?: defaultCurves())
    }
    val cropState = remember(target.uri) {
        mutableStateOf(initialSession?.crop ?: CropState())
    }
    val hslState = remember(target.uri) {
        mutableStateOf(initialSession?.hsl ?: HslAdjustments())
    }
    val colorGradeState = remember(target.uri) {
        mutableStateOf(initialSession?.colorGrade ?: ColorGradeState())
    }
    val trimStartState = remember(target.uri) {
        mutableStateOf(initialSession?.trimStartMs ?: 0L)
    }
    val trimEndState = remember(target.uri) {
        mutableStateOf(initialSession?.trimEndMs ?: 0L)
    }
    val speedState = remember(target.uri) {
        mutableStateOf(initialSession?.speed?.coerceIn(0.25f, 2f) ?: 1f)
    }
    val editorProbe by produceState<VideoProbe?>(initialValue = null, target.uri) {
        value = probeVideo(context, target.uri)
    }
    val overlayTextState = remember(target.uri) {
        mutableStateOf(initialSession?.overlayText ?: "")
    }
    val overlaySizeState = remember(target.uri) {
        mutableStateOf(initialSession?.overlaySize?.coerceIn(0.6f, 2.5f) ?: 1.4f)
    }
    val overlayPosState = remember(target.uri) {
        mutableStateOf(initialSession?.overlayPosition?.coerceIn(0, 2) ?: 1)
    }
    var techLutUri by remember(target.uri) {
        mutableStateOf<Uri?>(initialSession?.techLutUri?.let { Uri.parse(it) })
    }
    var techLutName by remember(target.uri) { mutableStateOf<String?>(initialSession?.techLutName) }
    var techLutData by remember { mutableStateOf<LutData?>(null) }
    var techLutError by remember { mutableStateOf<String?>(null) }
    var techFolders by remember { mutableStateOf(loadTechLutFolders(context)) }
    val techIntensityState = remember(target.uri) {
        mutableStateOf(initialSession?.techIntensity ?: 100f)
    }
    var outputProfile by remember(target.uri) {
        mutableStateOf(initialSession?.output ?: "BT.709 SDR")
    }
    var compareOn by remember { mutableStateOf(false) }
    var backdropIndex by remember { mutableStateOf(0) }
    var proxyProgress by remember { mutableStateOf<Int?>(null) }
    var proxyStarted by remember(target.uri) { mutableStateOf(false) }
    // Letterbox stays grey (triple-tap cycles a 1-entry list = no-op).
    val backdropColors = listOf(Color(0xFF2A2A2A))
    var lutUri by remember(target.uri) {
        mutableStateOf<Uri?>(initialSession?.lutUri?.let { Uri.parse(it) })
    }
    var lutName by remember(target.uri) { mutableStateOf<String?>(initialSession?.lutName) }
    var lutFolders by remember { mutableStateOf(loadLutFolders(context)) }
    var favorites by remember { mutableStateOf(loadFavorites(context)) }
    var exportCodec by remember { mutableStateOf("HEVC") }
    var exportQuality by remember { mutableStateOf("Original") }
    var exportResolution by remember { mutableStateOf("Source") }
    var exportFolderUri by remember { mutableStateOf(loadExportFolderUri(context)) }
    var exportMusicUri by remember {
        mutableStateOf(appPrefs(context).getString("export_music_uri", "") ?: "")
    }
    var exportMusicName by remember {
        mutableStateOf(appPrefs(context).getString("export_music_name", "") ?: "")
    }
    var exportMusicGain by remember {
        mutableStateOf(appPrefs(context).getFloat("export_music_gain", 1f))
    }
    var showExportPage by remember { mutableStateOf(false) }

    BackHandler(enabled = showExportPage) {
        showExportPage = false
    }
    var showOriginal by remember { mutableStateOf(false) }
    val hapticFeedback = LocalHapticFeedback.current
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
        }).also { it.shaderCacheEnabled = shaderCacheEnabled(context) }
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
    // Autosave only once something actually differs from how the editor
    // opened, so merely opening a clip doesn't create a resume prompt.
    val initialGradeSnapshot = gradeState.value
    val initialCurvesSnapshot = curvesState.value
    val initialCropSnapshot = cropState.value
    val initialHslSnapshot = hslState.value
    val initialColorGradeSnapshot = colorGradeState.value
    val initialTechIntensitySnapshot = techIntensityState.value
    val initialTrimStartSnapshot = trimStartState.value
    val initialTrimEndSnapshot = trimEndState.value
    val initialSpeedSnapshot = speedState.value
    val initialOverlaySnapshot =
        Triple(overlayTextState.value, overlaySizeState.value, overlayPosState.value)
    val initialOutputSnapshot = outputProfile
    val initialLutUriString = initialSession?.lutUri
    val initialTechLutUriString = initialSession?.techLutUri
    fun maybeSaveSession(g: GradeState, c: Map<String, List<Offset>>) {
        if (g != initialGradeSnapshot ||
            c != initialCurvesSnapshot ||
            cropState.value != initialCropSnapshot ||
            hslState.value != initialHslSnapshot ||
            colorGradeState.value != initialColorGradeSnapshot ||
            techIntensityState.value != initialTechIntensitySnapshot ||
            trimStartState.value != initialTrimStartSnapshot ||
            trimEndState.value != initialTrimEndSnapshot ||
            speedState.value != initialSpeedSnapshot ||
            Triple(
                overlayTextState.value, overlaySizeState.value, overlayPosState.value
            ) != initialOverlaySnapshot ||
            outputProfile != initialOutputSnapshot ||
            lutUri?.toString() != initialLutUriString ||
            techLutUri?.toString() != initialTechLutUriString
        ) {
            saveSession(
                context, target.uri.toString(), g, c,
                cropState.value, hslState.value, colorGradeState.value, lutUri, lutName,
                techLutUri = techLutUri,
                techLutName = techLutName,
                techIntensity = techIntensityState.value,
                output = outputProfile,
                trimStartMs = trimStartState.value,
                trimEndMs = trimEndState.value,
                speed = speedState.value,
                overlayText = overlayTextState.value,
                overlaySize = overlaySizeState.value,
                overlayPosition = overlayPosState.value
            )
        }
    }

    LaunchedEffect(renderer) {
        snapshotFlow { gradeState.value }
            .conflate()
            .collect { g ->
                renderer.uniforms = g.toUniforms()
                maybeSaveSession(g, curvesState.value)
                glViewHolder[0]?.requestRender()
            }
    }
    LaunchedEffect(renderer) {
        snapshotFlow { curvesState.value }
            .conflate()
            .collect { c ->
                renderer.setCurves(buildCurveTextureBytes(c))
                maybeSaveSession(gradeState.value, c)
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
                saveSession(
                    context, target.uri.toString(), gradeState.value, curvesState.value,
                    cropState.value, hslState.value, colorGradeState.value, uri, lutName,
                    trimStartMs = trimStartState.value,
                    trimEndMs = trimEndState.value,
                    speed = speedState.value,
                    overlayText = overlayTextState.value,
                    overlaySize = overlaySizeState.value,
                    overlayPosition = overlayPosState.value
                )
            }
        }
    }

    val exportMusicLauncher = rememberLauncherForActivityResult(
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
            val name = queryDisplayName(context, uri) ?: "Music track"
            exportMusicUri = uri.toString()
            exportMusicName = name
            appPrefs(context).edit()
                .putString("export_music_uri", uri.toString())
                .putString("export_music_name", name)
                .apply()
        }
    }

    val exportFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (e: Exception) {
                // Session grant still applies right now.
            }
            exportFolderUri = uri
            saveExportFolderUri(context, uri)
        }
    }

    fun captureExportSnapshot(): GradeExportSnapshot {
        val crop = cropState.value
        val hsl = hslState.value
        val cg = colorGradeState.value
        return GradeExportSnapshot(
            uniforms = gradeState.value.toUniforms(),
            curveBytes = buildCurveTextureBytes(curvesState.value),
            lutData = lutData,
            techLutData = techLutData,
            techIntensity = (techIntensityState.value / 100f).coerceIn(0f, 1f),
            tintShadow = tintOf(cg.shadows),
            tintMid = tintOf(cg.midtones),
            tintHigh = tintOf(cg.highlights),
            gradeLumShadow = cg.shadows.luminance,
            gradeLumMid = cg.midtones.luminance,
            gradeLumHigh = cg.highlights.luminance,
            hslHue = hsl.hue.toFloatArray(),
            hslSat = hsl.saturation.toFloatArray(),
            hslLum = hsl.luminance.toFloatArray(),
            cropZoom = crop.zoom,
            cropPanX = crop.panX / 100f,
            cropPanY = crop.panY / 100f,
            cropFit = if (crop.fit) 1f else 0f,
            outputAspect = crop.aspect,
            shortEdgeCap = resolutionShortEdgeCap(exportResolution),
            outputOetf = outputOetfForProfile(outputProfile)
        )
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
    val sourceDisplayRatio = if (rotation == 90 || rotation == 270) {
        1f / storedRatio
    } else {
        storedRatio
    }
    val ratio = cropState.value.aspect ?: sourceDisplayRatio

    LaunchedEffect(cropState.value, sourceDisplayRatio) {
        val crop = cropState.value
        renderer.cropZoom = crop.zoom
        renderer.cropPanX = crop.panX / 100f
        renderer.cropPanY = crop.panY / 100f
        renderer.cropFit = if (crop.fit) 1f else 0f
        renderer.imageAspect = sourceDisplayRatio
        glViewHolder[0]?.requestRender()
    }
    LaunchedEffect(hslState.value) {
        val hsl = hslState.value
        renderer.hslHue = hsl.hue.toFloatArray()
        renderer.hslSat = hsl.saturation.toFloatArray()
        renderer.hslLum = hsl.luminance.toFloatArray()
        glViewHolder[0]?.requestRender()
    }
    LaunchedEffect(colorGradeState.value) {
        val cg = colorGradeState.value
        renderer.tintShadow = tintOf(cg.shadows)
        renderer.tintMid = tintOf(cg.midtones)
        renderer.tintHigh = tintOf(cg.highlights)
        renderer.gradeLumShadow = cg.shadows.luminance
        renderer.gradeLumMid = cg.midtones.luminance
        renderer.gradeLumHigh = cg.highlights.luminance
        glViewHolder[0]?.requestRender()
    }

    // Collapsed: video takes most of the screen. Expanded: the panel owns
    // the bottom and grows (video shrinks) the further it is scrolled.
    val panelScroll = rememberScrollState()
    LaunchedEffect(selectedTab) { panelScroll.scrollTo(0) }
    val scrollFraction = (panelScroll.value / 600f).coerceIn(0f, 1f)
    var handleFraction by remember { mutableStateOf<Float?>(null) }
    val currentHandleFraction by rememberUpdatedState(handleFraction)
    val currentControlsExpanded by rememberUpdatedState(controlsExpanded)
    val currentScrollFraction by rememberUpdatedState(scrollFraction)
    val targetVideoWeight = handleFraction?.let { dragFraction ->
        2.4f + (0.55f - 2.4f) * dragFraction
    } ?: if (controlsExpanded) {
        1.35f + (0.5f - 1.35f) * scrollFraction
    } else {
        2.4f
    }
    // Direct weight (no tween): an animated weight here was collapsing
    // the video to zero height on sentinel targets during scroll.
    val videoWeight = targetVideoWeight
    LaunchedEffect(videoWeight) {
        glViewHolder[0]?.requestRender()
    }
    LaunchedEffect(showOriginal, compareOn) {
        renderer.bypassGrade = showOriginal || compareOn
        glViewHolder[0]?.requestRender()
    }
    LaunchedEffect(techLutUri) {
        val uri = techLutUri
        if (uri == null) {
            techLutData = null
            techLutError = null
        } else {
            techLutName = withContext(Dispatchers.IO) { queryDisplayName(context, uri) }
                ?: techLutName
            val result = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { parseCubeLutDetailed(it) }
                } catch (e: Exception) {
                    null to "Could not open that file (${e.message ?: "unknown error"})."
                }
            }
            if (result?.first == null) {
                techLutData = null
                techLutError = result?.second
            } else {
                techLutData = result.first
                techLutError = null
            }
        }
    }
    LaunchedEffect(techLutData) {
        renderer.setTechLut(techLutData)
        glViewHolder[0]?.requestRender()
    }
    LaunchedEffect(renderer) {
        snapshotFlow { techIntensityState.value }
            .conflate()
            .collect { v ->
                renderer.techIntensity = v / 100f
                maybeSaveSession(gradeState.value, curvesState.value)
                glViewHolder[0]?.requestRender()
            }
    }
    // Proxy generation intentionally not run here: preview always plays
    // the full-res source now, so building a proxy would just compete
    // with grading for CPU/encoder. generateProxy() stays for the
    // future timeline scrubbing path.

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
                },
                actions = {
                    IconButton(onClick = { compareOn = !compareOn }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_compare),
                            contentDescription = "Compare original",
                            tint = if (compareOn) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    TextButton(onClick = { showExportPage = true }) {
                        Text("Export")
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("BT.709 SDR", "BT.709", "BT.2100 HLG", "BT.2100 PQ").forEach { out ->
                    AssistChip(
                        onClick = { outputProfile = out },
                        label = { Text(out) },
                        colors = if (out == outputProfile) {
                            AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                labelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            AssistChipDefaults.assistChipColors()
                        }
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(videoWeight)
                    .background(backdropColors[backdropIndex]),
                contentAlignment = Alignment.Center
            ) {
                    val videoWidth = minOf(maxWidth, maxHeight * ratio)
                    val videoHeight = videoWidth / ratio
                    Box(
                        modifier = Modifier
                            .size(videoWidth, videoHeight)
                            .background(Color.Black)
                            .pointerInput(Unit) {
                                // Hold 0.5s on the video to peek the original
                                // (haptic thock on switch); triple-tap cycles
                                // the letterbox background colour.
                                var tapCount = 0
                                var lastTapEndMs = 0L
                                awaitPointerEventScope {
                                    while (true) {
                                        val downEvent = awaitPointerEvent(PointerEventPass.Main)
                                        val down = downEvent.changes
                                            .firstOrNull { it.changedToDown() } ?: continue
                                        if (downEvent.changes.count { it.pressed } > 1) {
                                            // Multi-touch (pinch): never counts as a tap.
                                            tapCount = 0
                                            continue
                                        }
                                        var maxPointers = 1
                                        var releasedAt = down.uptimeMillis
                                        val releasedEarly = withTimeoutOrNull(500) {
                                            while (true) {
                                                val e = awaitPointerEvent(PointerEventPass.Main)
                                                if (e.changes.count { it.pressed } > 1) {
                                                    maxPointers = 2
                                                }
                                                val c = e.changes.firstOrNull { it.id == down.id }
                                                if (c == null || !c.pressed) {
                                                    releasedAt = c?.uptimeMillis ?: down.uptimeMillis
                                                    return@withTimeoutOrNull true
                                                }
                                            }
                                        }
                                        if (releasedEarly == null) {
                                            // Held 0.5s: peek the original, unless a
                                            // second finger joined (pinch in progress).
                                            if (maxPointers == 1) {
                                                hapticFeedback.performHapticFeedback(
                                                    HapticFeedbackType.LongPress
                                                )
                                                showOriginal = true
                                            }
                                            while (true) {
                                                val e = awaitPointerEvent(PointerEventPass.Main)
                                                if (e.changes.count { it.pressed } > 1) {
                                                    maxPointers = 2
                                                    showOriginal = false
                                                }
                                                val c = e.changes.firstOrNull { it.id == down.id }
                                                if (c == null || !c.pressed) {
                                                    releasedAt = c?.uptimeMillis ?: releasedAt
                                                    break
                                                }
                                            }
                                            showOriginal = false
                                            tapCount = 0
                                        } else if (
                                            maxPointers == 1 &&
                                            releasedAt - down.uptimeMillis < 300
                                        ) {
                                            // Quick single-pointer tap, counted on
                                            // release so pinches never qualify.
                                            if (releasedAt - lastTapEndMs > 450) tapCount = 0
                                            tapCount++
                                            if (tapCount >= 3) {
                                                tapCount = 0
                                                backdropIndex =
                                                    (backdropIndex + 1) % backdropColors.size
                                                hapticFeedback.performHapticFeedback(
                                                    HapticFeedbackType.TextHandleMove
                                                )
                                            }
                                        } else {
                                            tapCount = 0
                                        }
                                        lastTapEndMs = releasedAt
                                    }
                                }
                            }
                            .pointerInput(Unit) {
                                detectTransformGestures { centroid, pan, zoom, _ ->
                                    val current = cropState.value
                                    if (zoom != 1f) {
                                        val newZoom = (current.zoom * zoom).coerceIn(1f, 4f)
                                        cropState.value = current.copy(
                                            zoom = newZoom,
                                            panX = if (newZoom <= 1.01f) 0f else {
                                                (current.panX + pan.x / 300f).coerceIn(-100f, 100f)
                                            },
                                            panY = if (newZoom <= 1.01f) 0f else {
                                                (current.panY + pan.y / 300f).coerceIn(-100f, 100f)
                                            }
                                        )
                                    } else if (current.zoom > 1.01f && pan != Offset.Zero) {
                                        cropState.value = current.copy(
                                            panX = (current.panX + pan.x / 300f).coerceIn(-100f, 100f),
                                            panY = (current.panY + pan.y / 300f).coerceIn(-100f, 100f)
                                        )
                                    }
                                }
                            }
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
                        val overlayText = overlayTextState.value
                        if (overlayText.isNotBlank()) {
                            val fontSizeDp =
                                this@BoxWithConstraints.maxWidth * 0.05f *
                                    overlaySizeState.value
                            val fontSize = with(LocalDensity.current) {
                                fontSizeDp.toSp()
                            }
                            Text(
                                text = overlayText,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = fontSize,
                                lineHeight = fontSize * 1.15f,
                                textAlign = TextAlign.Center,
                                style = TextStyle(
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.55f),
                                        offset = Offset(0f, 2f),
                                        blurRadius = 6f
                                    )
                                ),
                                maxLines = 3,
                                modifier = Modifier
                                    .align(
                                        when (overlayPosState.value) {
                                            0 -> Alignment.TopCenter
                                            1 -> Alignment.Center
                                            else -> Alignment.BottomCenter
                                        }
                                    )
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 30.dp)
                            )
                        }
                        val progress = proxyProgress
                        if (progress != null) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Building proxy cache $progress%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                                LinearProgressIndicator(
                                    progress = { progress / 100f },
                                    modifier = Modifier
                                        .width(150.dp)
                                        .padding(top = 6.dp)
                                )
                            }
                        }

                    }
            }

            PlaybackControls(
                player = player,
                trimStartMs = trimStartState.value,
                trimEndMs = trimEndState.value,
                speed = speedState.value,
                onSeeked = {
                    renderer.invalidatePrev()
                    glViewHolder[0]?.requestRender()
                }
            )

            // Drag handle: drag down to collapse back to the big video,
            // drag up to bring the controls panel up.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .pointerInput(Unit) {
                        var startFraction = 0f
                        detectDragGestures(
                            onDragStart = {
                                startFraction = when {
                                    currentHandleFraction != null -> currentHandleFraction!!
                                    currentControlsExpanded ->
                                        ((1.05f + 0.85f * currentScrollFraction) / 1.85f)
                                            .coerceIn(0f, 1f)
                                    else -> 0f
                                }
                                handleFraction = startFraction
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val current = handleFraction ?: startFraction
                                handleFraction =
                                    (current - dragAmount.y / 600f).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                val f = handleFraction ?: startFraction
                                controlsExpanded = f > 0.35f
                                handleFraction = null
                            },
                            onDragCancel = { handleFraction = null }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .width(48.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                )
            }

            val tabsScroll = rememberScrollState()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .horizontalScroll(tabsScroll)
            ) {
                ToolTabs.forEach { tab ->
                    ToolTabButton(
                        tab = tab,
                        icon = ToolIcons[tab] ?: R.drawable.ic_tab_effects,
                        selected = tab == selectedTab,
                        onClick = {
                            if (tab == "Export") {
                                showExportPage = true
                            } else if (tab == selectedTab) {
                                controlsExpanded = !controlsExpanded
                            } else {
                                selectedTab = tab
                                controlsExpanded = true
                            }
                        }
                    )
                }
            }
            // Edge fades only where more tabs exist in that direction.
            if (tabsScroll.canScrollBackward) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .width(36.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.background,
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
            if (tabsScroll.canScrollForward) {
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .width(36.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )
            }
            }

            AnimatedVisibility(
                visible = controlsExpanded,
                enter = slideInVertically(initialOffsetY = { it / 3 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut(),
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 12.dp)
            ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxSize()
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
                    } else if (selectedTab == "HSL") {
                        HslPanel(hslState, colorGradeState)
                    } else if (selectedTab == "LUT" || selectedTab == "Technical LUT") {
                        val isTech = selectedTab == "Technical LUT"
                        LutPanel(
                            lutData = if (isTech) techLutData else lutData,
                            lutName = if (isTech) techLutName else lutName,
                            lutError = if (isTech) techLutError else lutError,
                            videoUri = target.uri,
                            folders = if (isTech) techFolders else lutFolders,
                            favorites = favorites,
                            selectedLutUri = if (isTech) techLutUri else lutUri,
                            intensity = if (isTech) techIntensityState.value else gradeState.value.lutIntensity,
                            onIntensityChange = { v ->
                                if (isTech) {
                                    techIntensityState.value = v
                                } else {
                                    gradeState.value = gradeState.value.copy(lutIntensity = v)
                                }
                            },
                            onToggleFavorite = { uri ->
                                val newFavorites = if (uri.toString() in favorites) {
                                    favorites - uri.toString()
                                } else {
                                    favorites + uri.toString()
                                }
                                favorites = newFavorites
                                saveFavorites(context, newFavorites)
                            },
                            onRemove = {
                                if (isTech) techLutUri = null else lutUri = null
                            },
                            isTechnical = isTech,
                            onApply = { uri, name ->
                                if (isTech) {
                                    techLutUri = uri
                                    techLutName = name
                                } else {
                                    lutUri = uri
                                    lutName = name
                                }
                            }
                        )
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
                        "Light" -> {
                            LightPanel(gradeState)
                        }
                        "Color" -> {
                            ColorPanel(gradeState)
                        }
                        "Detail" -> {
                            DetailPanel(gradeState)
                        }
                        "Denoise" -> {
                            DenoisePanel(gradeState)
                        }
                        "Crop" -> {
                            CropPanel(
                                cropState = cropState,
                                durationMs = editorProbe?.durationMs ?: 0L,
                                trimStartMs = trimStartState.value,
                                trimEndMs = trimEndState.value,
                                onTrimChange = { s, e ->
                                    trimStartState.value = s
                                    trimEndState.value = e
                                    maybeSaveSession(
                                        gradeState.value, curvesState.value
                                    )
                                },
                                speed = speedState.value,
                                onSpeedChange = { v ->
                                    speedState.value = v
                                    maybeSaveSession(
                                        gradeState.value, curvesState.value
                                    )
                                }
                            )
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

    val currentExportJob = ExportEngine.jobs.firstOrNull {
        it.kind == "single" &&
            it.videoUri == target.uri.toString() &&
            (it.status == ExportStatus.QUEUED || it.status == ExportStatus.RENDERING)
    }
    if (showExportPage) {
        ExportPage(
            targetName = target.name,
            targetUri = target.uri,
            targetWidth = target.width,
            targetHeight = target.height,
            outputProfile = outputProfile,
            onOutputChange = { outputProfile = it },
            codec = exportCodec,
            onCodecChange = { exportCodec = it },
            quality = exportQuality,
            onQualityChange = { exportQuality = it },
            resolution = exportResolution,
            onResolutionChange = { exportResolution = it },
            folderLabel = exportFolderUri?.let { treeDisplayName(it) }
                ?: "Default (Movies/McLogsome)",
            onPickFolder = { exportFolderLauncher.launch(null) },
            defaultFileName = exportOutputFileName(target.name, outputProfile),
            manualQueue = manualQueueEnabled(context),
            currentJob = currentExportJob,
            overlayText = overlayTextState.value,
            onOverlayTextChange = { v ->
                overlayTextState.value = v
                maybeSaveSession(gradeState.value, curvesState.value)
            },
            overlaySize = overlaySizeState.value,
            onOverlaySizeChange = { v ->
                overlaySizeState.value = v
                maybeSaveSession(gradeState.value, curvesState.value)
            },
            overlayPosition = overlayPosState.value,
            onOverlayPositionChange = { v ->
                overlayPosState.value = v
                maybeSaveSession(gradeState.value, curvesState.value)
            },
            musicUri = exportMusicUri,
            musicName = exportMusicName,
            musicGain = exportMusicGain,
            onMusicGainChange = { v ->
                exportMusicGain = v
                appPrefs(context).edit().putFloat("export_music_gain", v).apply()
            },
            onPickMusic = { exportMusicLauncher.launch(arrayOf("audio/*")) },
            onRemoveMusic = {
                exportMusicUri = ""
                exportMusicName = ""
                appPrefs(context).edit()
                    .putString("export_music_uri", "")
                    .putString("export_music_name", "")
                    .apply()
            },
            onBack = { showExportPage = false },
            onExport = { fileName, frameRateLabel, includeAudio, bitrate ->
                ExportEngine.enqueue(
                    context, target.uri, target.name, fileName,
                    exportCodec, outputProfile, exportQuality, exportResolution,
                    frameRateLabel, includeAudio, bitrate,
                    trimStartState.value, trimEndState.value, speedState.value,
                    overlayTextState.value, overlaySizeState.value, overlayPosState.value,
                    exportMusicUri, exportMusicGain,
                    captureExportSnapshot()
                )
            },
            onCancelJob = { ExportEngine.cancelJob(it) },
            onViewJobs = onOpenExportJobs
        )
    }
}

internal fun exportOutputFileName(sourceName: String, outputProfile: String): String {
    val base = sourceName
        .removeSuffix(".mp4")
        .replace(Regex("[^A-Za-z0-9._-]"), "_")
        .ifEmpty { "video" }
    val tag = when (outputProfile) {
        "BT.709" -> "709"
        "BT.2100 HLG" -> "HLG"
        "BT.2100 PQ" -> "PQ"
        else -> "709SDR"
    }
    return base + "_McLogsome_" + tag + ".mp4"
}

@Composable
private fun ExportSegmentedRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        }
                    )
                    .clickable { onSelect(option) }
                    .padding(vertical = 9.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ExportSectionHeader(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 20.dp)
    )
}

@Composable
private fun ExportCard(content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}

private fun formatClock(totalSec: Float): String {
    val sec = totalSec.toInt().coerceAtLeast(0)
    val m = sec / 60
    val s = sec % 60
    return if (m > 0) "$m:${s.toString().padStart(2, '0')}" else "${s}s"
}

@Composable
private fun ExportStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportPage(
    targetName: String,
    targetUri: Uri,
    targetWidth: Int,
    targetHeight: Int,
    outputProfile: String,
    onOutputChange: (String) -> Unit,
    codec: String,
    onCodecChange: (String) -> Unit,
    quality: String,
    onQualityChange: (String) -> Unit,
    resolution: String,
    onResolutionChange: (String) -> Unit,
    folderLabel: String,
    onPickFolder: () -> Unit,
    defaultFileName: String,
    manualQueue: Boolean,
    currentJob: ExportJobState?,
    overlayText: String,
    onOverlayTextChange: (String) -> Unit,
    overlaySize: Float,
    onOverlaySizeChange: (Float) -> Unit,
    overlayPosition: Int,
    onOverlayPositionChange: (Int) -> Unit,
    musicUri: String,
    musicName: String,
    musicGain: Float,
    onMusicGainChange: (Float) -> Unit,
    onPickMusic: () -> Unit,
    onRemoveMusic: () -> Unit,
    onBack: () -> Unit,
    onExport: (
        fileName: String,
        frameRateLabel: String,
        includeAudio: Boolean,
        bitrate: Int
    ) -> Unit,
    onCancelJob: (String) -> Unit,
    onViewJobs: () -> Unit
) {
    val context = LocalContext.current
    val probe by produceState<VideoProbe?>(initialValue = null, targetUri) {
        value = probeVideo(context, targetUri)
    }
    var frameRateLabel by remember(targetUri) { mutableStateOf("Source") }
    var audioLabel by remember(targetUri) { mutableStateOf("Keep audio") }
    var fileName by remember(targetUri) {
        mutableStateOf(defaultFileName)
    }
    var bitrateMbps by remember(targetUri) { mutableStateOf(8f) }
    var bitrateMode by remember(targetUri) { mutableStateOf("Source") }

    val presetBitrate = probe?.let { estimateBitrate(it, codec, quality, resolution) }
        ?: 8_000_000
    val effectiveBitrate = if (bitrateMode == "Source") {
        presetBitrate
    } else {
        (bitrateMbps * 1_000_000f).toInt().coerceIn(500_000, 200_000_000)
    }
    val durationSec = (probe?.durationMs ?: 0L) / 1000f
    val estMb = (((effectiveBitrate).toFloat() +
        if (audioLabel == "Keep audio") 256_000f else 0f) * durationSec / 8_000_000f)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Export") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to editor"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedAuroraWavesBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            ExportSectionHeader("Source")
            ExportCard {
                Text(
                    text = targetName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val p = probe
                Text(
                    text = if (p != null) {
                        val dw = if (p.rotation == 90 || p.rotation == 270) p.height else p.width
                        val dh = if (p.rotation == 90 || p.rotation == 270) p.width else p.height
                        "$dw×$dh • ${"%.0f".format(p.fps)} fps • ${formatDuration(p.durationMs)}"
                    } else if (targetWidth > 0 && targetHeight > 0) {
                        "$targetWidth×$targetHeight"
                    } else {
                        " "
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            ExportSectionHeader("Output")
            ExportCard {
                ExportSegmentedRow(
                    options = listOf("BT.709 SDR", "BT.709", "BT.2100 HLG", "BT.2100 PQ"),
                    selected = outputProfile,
                    onSelect = onOutputChange
                )
            }

            ExportSectionHeader("Codec")
            ExportCard {
                ExportSegmentedRow(
                    options = listOf("H.264", "HEVC"),
                    selected = codec,
                    onSelect = onCodecChange
                )
                Text(
                    text = "Quality",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 14.dp)
                )
                Box(modifier = Modifier.padding(top = 8.dp)) {
                    ExportSegmentedRow(
                        options = listOf("Original", "High", "Medium", "Low"),
                        selected = quality,
                        onSelect = onQualityChange
                    )
                }
                Text(
                    text = "Bitrate",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 14.dp)
                )
                Box(modifier = Modifier.padding(top = 8.dp)) {
                    ExportSegmentedRow(
                        options = listOf("Source", "Custom"),
                        selected = bitrateMode,
                        onSelect = { mode ->
                            bitrateMode = mode
                            if (mode == "Custom") {
                                bitrateMbps = (presetBitrate / 1_000_000f)
                                    .coerceIn(1f, 120f)
                            }
                        }
                    )
                }
                if (bitrateMode == "Custom") {
                    SliderRow(
                        label = "Custom bitrate",
                        value = bitrateMbps,
                        valueRange = 1f..120f,
                        resetValue = (presetBitrate / 1_000_000f).coerceIn(1f, 120f),
                        format = { "%.1f Mbps".format(it) },
                        onValueChange = { v -> bitrateMbps = v }
                    )
                } else {
                    Text(
                        text = "\u2248 ${"%.1f".format(presetBitrate / 1_000_000f)} Mbps " +
                            "from your source clip (Original = its shot bitrate)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
                Text(
                    text = if (isHdrProfile(outputProfile)) {
                        "${outputProfile} export: 10-bit HEVC (Main10) with " +
                            "the matching output transform, tagged BT.2020."
                    } else {
                        "HEVC exports are 8-bit; pick BT.2100 HLG or PQ above for 10-bit HDR."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            ExportSectionHeader("Frame rate")
            ExportCard {
                ExportSegmentedRow(
                    options = listOf("Source", "24", "30", "60"),
                    selected = frameRateLabel,
                    onSelect = { frameRateLabel = it }
                )
            }

            ExportSectionHeader("Resolution")
            ExportCard {
                ExportSegmentedRow(
                    options = listOf("Source", "1440p", "1080p", "720p"),
                    selected = resolution,
                    onSelect = onResolutionChange
                )
                Text(
                    text = "Your editor crop/aspect is always applied on top.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            ExportSectionHeader("Audio")
            ExportCard {
                ExportSegmentedRow(
                    options = listOf("Keep audio", "No audio"),
                    selected = audioLabel,
                    onSelect = { audioLabel = it }
                )
            }

            ExportSectionHeader("Music")
            ExportCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = "Background music",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (musicUri.isBlank()) {
                                "None — clip audio only"
                            } else {
                                "$musicName (loops)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (musicUri.isBlank()) {
                        TextButton(onClick = onPickMusic) {
                            Text("Add")
                        }
                    } else {
                        TextButton(onClick = onRemoveMusic) {
                            Text("Remove")
                        }
                    }
                }
                if (musicUri.isNotBlank()) {
                    SliderRow(
                        label = "Music volume",
                        value = musicGain,
                        valueRange = 0f..2f,
                        resetValue = 1f,
                        format = { "%.0f%%".format(it * 100f) },
                        onValueChange = onMusicGainChange
                    )
                }
            }

            ExportSectionHeader("Text overlay")
            ExportCard {
                OutlinedTextField(
                    value = overlayText,
                    onValueChange = onOverlayTextChange,
                    label = { Text("Title / caption") },
                    placeholder = { Text("Empty = no overlay") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (overlayText.isNotBlank()) {
                    SliderRow(
                        label = "Text size",
                        value = overlaySize,
                        valueRange = 0.6f..2.5f,
                        resetValue = 1.4f,
                        format = { "%.1fx".format(it) },
                        onValueChange = onOverlaySizeChange
                    )
                    Text(
                        text = "Position",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                    Box(modifier = Modifier.padding(top = 8.dp)) {
                        val positions = listOf("Top", "Center", "Bottom")
                        ExportSegmentedRow(
                            options = positions,
                            selected = positions[overlayPosition.coerceIn(0, 2)],
                            onSelect = { onOverlayPositionChange(positions.indexOf(it)) }
                        )
                    }
                }
            }

            ExportSectionHeader("Destination")
            ExportCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings_folder),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp)
                    ) {
                        Text(
                            text = "Video Export Folder",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = folderLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    TextButton(onClick = onPickFolder) {
                        Text("Change")
                    }
                }
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("File name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )
            }

            val job = currentJob
            if (job != null) {
                ExportSectionHeader("Export")
                ExportCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (job.status == ExportStatus.RENDERING) {
                                "Rendering… ${job.progress}%"
                            } else {
                                "Queued"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onCancelJob(job.id) }) {
                            Text("Cancel")
                        }
                    }
                    LinearProgressIndicator(
                        progress = { job.progress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    )
                    if (job.status == ExportStatus.RENDERING) {
                        val elapsedSec = if (job.startedAtMs > 0) {
                            (System.currentTimeMillis() - job.startedAtMs) / 1000f
                        } else {
                            0f
                        }
                        val etaSec = if (job.renderFps > 0.5f && job.framesTotal > 0) {
                            (job.framesTotal - job.framesDone) / job.renderFps
                        } else {
                            0f
                        }
                        Row(
                            modifier = Modifier.padding(top = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(28.dp)
                        ) {
                            ExportStat(
                                label = "Render speed",
                                value = if (job.renderFps > 0.5f) {
                                    "≈ ${job.renderFps.roundToInt()} fps"
                                } else {
                                    "— fps"
                                }
                            )
                            ExportStat(
                                label = "Frames",
                                value = if (job.framesTotal > 0) {
                                    "${job.framesDone} / ${job.framesTotal}"
                                } else {
                                    "—"
                                }
                            )
                            ExportStat(
                                label = "Elapsed",
                                value = formatClock(elapsedSec)
                            )
                            if (etaSec > 0f) {
                                ExportStat(
                                    label = "ETA",
                                    value = formatClock(etaSec)
                                )
                            }
                        }
                    }
                    TextButton(onClick = onViewJobs) {
                        Text("View in Export Jobs")
                    }
                }
            } else {
                Button(
                    onClick = {
                        val base = fileName
                            .removeSuffix(".mp4")
                            .replace(Regex("[^A-Za-z0-9._-]"), "_")
                            .ifEmpty { defaultFileName.removeSuffix(".mp4") }
                        onExport(
                            base + ".mp4",
                            frameRateLabel,
                            audioLabel == "Keep audio",
                            effectiveBitrate
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                        .height(52.dp)
                ) {
                    Text(
                        text = if (manualQueue) "Add to queue" else "Export",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "≈ ${"%.1f".format(estMb)} MB • $codec • $resolution • " +
                        "${if (frameRateLabel == "Source") "source fps" else "$frameRateLabel fps"}" +
                        (if (manualQueue) {
                            "\nManual queue processing is on: the job waits until you press Process in Export Jobs."
                        } else {
                            "\nBakes in your grade, LUTs and crop."
                        }),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
                TextButton(onClick = onViewJobs) {
                    Text("View Export Jobs")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var folders by remember { mutableStateOf(loadLutFolders(context)) }
    var techFolders by remember { mutableStateOf(loadTechLutFolders(context)) }
    var exportFolderUri by remember { mutableStateOf(loadExportFolderUri(context)) }
    var manualQueueOn by remember { mutableStateOf(manualQueueEnabled(context)) }
    var logRepos by remember { mutableStateOf(loadLogRepoFolders(context)) }
    var shaderCacheOn by remember { mutableStateOf(shaderCacheEnabled(context)) }
    var proxyUsage by remember { mutableStateOf(cacheDirUsage(proxyDir(context))) }
    var logCount by remember { mutableStateOf(AppLog.snapshot().size) }
    val scope = rememberCoroutineScope()
    val accent = accentColorState.value
    val background = backgroundColorState.value

    val treeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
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
            if (uri !in folders) {
                folders = folders + uri
                saveLutFolders(context, folders)
            }
        }
    }

    val techTreeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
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
            if (uri !in techFolders) {
                techFolders = techFolders + uri
                saveTechLutFolders(context, techFolders)
            }
        }
    }

    val logRepoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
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
            val entry = uri.toString()
            if (entry !in logRepos) {
                logRepos = logRepos + entry
                saveLogRepoFolders(context, logRepos)
            }
        }
    }

    val exportTreeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (e: Exception) {
                // Session grant still applies right now.
            }
            exportFolderUri = uri
            saveExportFolderUri(context, uri)
        }
    }

    val accentOptions = listOf(
        "Cyan" to Color(0xFF38E1FF),
        "Violet" to Color(0xFFB388FF),
        "Amber" to Color(0xFFFFC24B),
        "Rose" to Color(0xFFFF6B8A),
        "Green" to Color(0xFF7BE8A0),
        "Blue" to Color(0xFF6BB8FF)
    )
    val backgroundOptions = listOf(
        "Ink" to InkBackground,
        "AMOLED" to Color.Black,
        "Slate" to Color(0xFF10151C)
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Appearance",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Accent color",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 16.dp)
            )
            Row(
                modifier = Modifier.padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                accentOptions.forEach { (name, color) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable {
                                    accentColorState.value = color
                                    appPrefs(context).edit()
                                        .putInt("accent", color.toArgb())
                                        .apply()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (accent == color) {
                                Text(
                                    text = "✓",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
            Text(
                text = "Background",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 20.dp)
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                backgroundOptions.forEach { (name, color) ->
                    AssistChip(
                        onClick = {
                            backgroundColorState.value = color
                            appPrefs(context).edit()
                                .putInt("background", color.toArgb())
                                .apply()
                        },
                        label = { Text(name) },
                        colors = if (background == color) {
                            AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                labelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            AssistChipDefaults.assistChipColors()
                        }
                    )
                }
            }

            Text(
                text = "Export Locations",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 32.dp)
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings_folder),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 14.dp)
                        ) {
                            Text(
                                text = "Video Export Folder",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = exportFolderUri?.let { treeDisplayName(it) }
                                    ?: "Default (Movies/McLogsome)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        IconButton(onClick = { exportTreeLauncher.launch(null) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings_folder),
                                contentDescription = "Choose export folder",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    if (exportFolderUri != null) {
                        TextButton(
                            onClick = {
                                exportFolderUri = null
                                saveExportFolderUri(context, null)
                            },
                            modifier = Modifier.padding(start = 12.dp)
                        ) {
                            Text("Use default (Movies/McLogsome)")
                        }
                    }
                }
            }

            Text(
                text = "Export Queue",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 32.dp)
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_home_jobs),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 14.dp, end = 12.dp)
                    ) {
                        Text(
                            text = "Manual Queue Processing",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "When enabled, exports stay queued until you press Process in Jobs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Switch(
                        checked = manualQueueOn,
                        onCheckedChange = { v ->
                            manualQueueOn = v
                            saveManualQueueEnabled(context, v)
                            AppLog.add("manual queue ${if (v) "on" else "off"}")
                            logCount = AppLog.snapshot().size
                        }
                    )
                }
            }

            Text(
                text = "Media Repositories",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 32.dp)
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings_folder),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 14.dp, end = 12.dp)
                        ) {
                            Text(
                                text = "LOG Videos Repository",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${logRepos.size} active folder(s) — only these (plus your exports and edited clips) show on the home screen",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        TextButton(onClick = { logRepoLauncher.launch(null) }) {
                            Text("Add Folder")
                        }
                    }
                    logRepos.forEach { entry ->
                        Row(
                            modifier = Modifier.padding(
                                start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 40.dp, end = 8.dp)
                            ) {
                                Text(
                                    text = logRepoDisplayName(context, entry),
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Shown in main gallery",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                            TextButton(
                                onClick = {
                                    logRepos = logRepos - entry
                                    saveLogRepoFolders(context, logRepos)
                                }
                            ) {
                                Text(
                                    text = "Remove",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    if (logRepos.isEmpty()) {
                        TextButton(
                            onClick = {
                                logRepos = listOf(DEFAULT_LOG_REPO)
                                saveLogRepoFolders(context, logRepos)
                            },
                            modifier = Modifier.padding(start = 12.dp)
                        ) {
                            Text("Restore default (DCIM/MotionCam)")
                        }
                    }
                }
            }

            Text(
                text = "LUT repository (creative)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 32.dp)
            )
            Text(
                text = "Folders you add here appear in the editor's LUT tab, grouped by folder with live previews. Tap the heart on any LUT to favourite it. Creative LUTs are applied after the technical LUT.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
            if (folders.isEmpty()) {
                Text(
                    text = "No LUT folders added yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )
            } else {
                folders.forEach { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = treeDisplayName(folder),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = {
                                folders = folders - folder
                                saveLutFolders(context, folders)
                            }
                        ) {
                            Text("Remove")
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = { treeLauncher.launch(null) }) {
                    Text("Add LUT folder")
                }
                if (folders.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            folders = emptyList()
                            saveLutFolders(context, folders)
                        }
                    ) {
                        Text("Clear all")
                    }
                }
            }

            Text(
                text = "Technical LUT repository",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 32.dp)
            )
            Text(
                text = "Conversion LUTs (Log to Rec.709, LogC, etc.) live here instead. In the editor they are applied BEFORE the creative LUT, with their own intensity slider, and the choice is saved per video.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
            if (techFolders.isEmpty()) {
                Text(
                    text = "No technical LUT folders added yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )
            } else {
                techFolders.forEach { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = treeDisplayName(folder),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = {
                                techFolders = techFolders - folder
                                saveTechLutFolders(context, techFolders)
                            }
                        ) {
                            Text("Remove")
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = { techTreeLauncher.launch(null) }) {
                    Text("Add technical LUT folder")
                }
                if (techFolders.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            techFolders = emptyList()
                            saveTechLutFolders(context, techFolders)
                        }
                    ) {
                        Text("Clear all")
                    }
                }
            }

            Text(
                text = "Storage",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 32.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Proxy cache",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "${formatCacheSize(proxyUsage.first)} • ${proxyUsage.second} files. Opening a video builds a small proxy once; clearing it only forces a rebuild next time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                TextButton(
                    onClick = {
                        scope.launch {
                            val dir = proxyDir(context)
                            val removed = withContext(Dispatchers.IO) { clearCacheDir(dir) }
                            proxyUsage = cacheDirUsage(dir)
                            AppLog.add("proxy cache cleared ($removed files)")
                            logCount = AppLog.snapshot().size
                        }
                    }
                ) {
                    Text("Clear")
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Shader cache",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Delete the previous grading program before recompiling on surface changes. Leave on unless the preview looks stuck.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Switch(
                    checked = shaderCacheOn,
                    onCheckedChange = { v ->
                        shaderCacheOn = v
                        setShaderCacheEnabled(context, v)
                        AppLog.add("shader cache ${if (v) "on" else "off"}")
                        logCount = AppLog.snapshot().size
                    }
                )
            }

            Text(
                text = "Diagnostics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 32.dp)
            )
            Text(
                text = "Internal log: $logCount ${if (logCount == 1) "entry" else "entries"}",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                text = "Captured this session: proxy builds, cache clears, shader toggle. Nothing is sent anywhere unless you share it yourself.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(
                modifier = Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        val version = try {
                            context.packageManager
                                .getPackageInfo(context.packageName, 0).versionName
                        } catch (e: Exception) {
                            "0.1.0"
                        }
                        val logText = AppLog.snapshot().joinToString("\n")
                            .ifEmpty { "(log empty - open a video to build a proxy first)" }
                        val text = """
                            McLogsome diagnostics
                            Version: $version
                            Device: ${Build.MODEL}
                            Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
                            Creative LUT folders: ${folders.size}
                            Technical LUT folders: ${techFolders.size}
                            Proxy cache: ${formatCacheSize(proxyUsage.first)} (${proxyUsage.second} files)
                            Shader cache: ${if (shaderCacheOn) "on" else "off"}

                            --- internal log ---
                            $logText
                        """.trimIndent()
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "McLogsome diagnostics")
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(send, "Share diagnostics"))
                    }
                ) {
                    Text("Share diagnostics")
                }
                TextButton(
                    onClick = {
                        AppLog.clear()
                        logCount = 0
                    }
                ) {
                    Text("Clear log")
                }
            }

            Text(
                text = "About",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 32.dp)
            )
            Text(
                text = "McLogsome 0.1.0 — free forever, everything stays on your phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimelineScreen(
    videos: List<VideoItem>,
    onBack: () -> Unit,
    onOpenEditor: (EditorTarget) -> Unit,
    onOpenExportJobs: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clips = remember {
        mutableStateListOf<TimelineClip>().apply {
            addAll(loadTimelineClips(context))
        }
    }
    fun persistClips() {
        saveTimelineClips(context, clips.toList())
    }
    var codec by remember { mutableStateOf("HEVC") }
    var quality by remember { mutableStateOf("High") }
    var expandedIndex by remember { mutableStateOf(-1) }
    var musicUriStr by remember { mutableStateOf(loadTimelineMusicUri(context)) }
    var musicGain by remember { mutableStateOf(loadTimelineMusicGain(context)) }
    var musicName by remember { mutableStateOf(loadTimelineMusicName(context)) }
    val musicPicker = rememberLauncherForActivityResult(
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
            val name = queryDisplayName(context, uri) ?: "Music track"
            musicUriStr = uri.toString()
            musicName = name
            saveTimelineMusic(context, uri.toString(), name)
        }
    }

    val player = remember {
        androidx.media3.exoplayer.ExoPlayer.Builder(context).build()
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    val clipsKey = clips.joinToString("|") { it.uri }
    LaunchedEffect(clipsKey) {
        val items = clips.map { clip ->
            val session = loadSession(context, clip.uri)
            val builder = MediaItem.Builder().setUri(Uri.parse(clip.uri))
            val trimStart = session?.trimStartMs ?: 0L
            val trimEnd = session?.trimEndMs ?: 0L
            if (trimStart > 0 || trimEnd > 0) {
                val clipBuilder = MediaItem.ClippingConfiguration.Builder()
                if (trimStart > 0) clipBuilder.setStartPositionUs(trimStart * 1000L)
                if (trimEnd > 0) clipBuilder.setEndPositionUs(trimEnd * 1000L)
                builder.setClippingConfiguration(clipBuilder.build())
            }
            builder.build()
        }
        player.setMediaItems(items)
        player.prepare()
    }

    val timelineJob = ExportEngine.jobs.firstOrNull {
        it.kind == "timeline" &&
            (it.status == ExportStatus.QUEUED || it.status == ExportStatus.RENDERING)
    }
    // Free decoder memory for the render: pause the preview while a
    // timeline export is queued/rendering.
    LaunchedEffect(timelineJob?.id, timelineJob?.status) {
        if (timelineJob != null) {
            player.pause()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Timeline") },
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
        ) {
            AndroidView(
                factory = { ctx ->
                    androidx.media3.ui.PlayerView(ctx).apply {
                        this.player = player
                        useController = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
            )
            Text(
                text = "Preview is ungraded — each clip's saved grade, trim, " +
                    "speed and caption bake in at export. Tap a clip to grade it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Box(
                modifier = Modifier.padding(
                    start = 16.dp, end = 16.dp, top = 12.dp
                )
            ) {
                ExportSegmentedRow(
                    options = listOf("H.264", "HEVC"),
                    selected = codec,
                    onSelect = { codec = it }
                )
            }
            Box(
                modifier = Modifier.padding(
                    start = 16.dp, end = 16.dp, top = 8.dp
                )
            ) {
                ExportSegmentedRow(
                    options = listOf("Original", "High", "Medium", "Low"),
                    selected = quality,
                    onSelect = { quality = it }
                )
            }
            val job = timelineJob
            if (job != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (job.status == ExportStatus.RENDERING) {
                                    "Rendering… ${job.progress}%" +
                                        if (job.renderFps > 0.5f) {
                                            " • ≈${job.renderFps.roundToInt()} fps"
                                        } else {
                                            ""
                                        }
                                } else {
                                    "Queued"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { ExportEngine.cancelJob(job.id) }) {
                                Text("Cancel")
                            }
                        }
                        LinearProgressIndicator(
                            progress = { job.progress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                        )
                        TextButton(onClick = onOpenExportJobs) {
                            Text("View in Export Jobs")
                        }
                    }
                }
            } else {
                Button(
                    onClick = {
                        scope.launch {
                            val first = clips.firstOrNull()
                            val bitrate = if (first != null) {
                                val probe = probeVideo(context, Uri.parse(first.uri))
                                estimateBitrate(probe, codec, quality, "Source")
                            } else {
                                8_000_000
                            }
                            ExportEngine.enqueueTimeline(
                                context, clips.toList(), codec, quality, bitrate,
                                musicUriStr, musicGain
                            )
                        }
                    },
                    enabled = clips.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(52.dp)
                ) {
                    Text(
                        text = "Export timeline",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = "Background music",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (musicUriStr.isBlank()) {
                                "None — clip audio only"
                            } else {
                                "$musicName (loops)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (musicUriStr.isBlank()) {
                        TextButton(
                            onClick = { musicPicker.launch(arrayOf("audio/*")) }
                        ) {
                            Text("Add")
                        }
                    } else {
                        TextButton(
                            onClick = {
                                musicUriStr = ""
                                musicName = ""
                                saveTimelineMusic(context, "", "")
                            }
                        ) {
                            Text("Remove")
                        }
                    }
                }
                if (musicUriStr.isNotBlank()) {
                    Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                        SliderRow(
                            label = "Music volume",
                            value = musicGain,
                            valueRange = 0f..2f,
                            resetValue = 1f,
                            format = { "%.0f%%".format(it * 100f) },
                            onValueChange = { v ->
                                musicGain = v
                                saveTimelineMusicGain(context, v)
                            }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "clips-header") {
                    Text(
                        text = "Clips (${clips.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (clips.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = "No clips yet — add from the gallery below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                lazyColumnItemsIndexed(
                    clips,
                    key = { index, _ -> "clip-$index" }
                ) { index, clip ->
                    TimelineClipRow(
                        clip = clip,
                        expanded = expandedIndex == index,
                        onToggleExpand = {
                            expandedIndex = if (expandedIndex == index) -1 else index
                        },
                        onMoveUp = {
                            if (index > 0) {
                                clips.removeAt(index)
                                clips.add(index - 1, clip)
                                expandedIndex = when (expandedIndex) {
                                    index -> index - 1
                                    index - 1 -> index
                                    else -> expandedIndex
                                }
                                persistClips()
                            }
                        },
                        onMoveDown = {
                            if (index < clips.lastIndex) {
                                clips.removeAt(index)
                                clips.add(index + 1, clip)
                                expandedIndex = when (expandedIndex) {
                                    index -> index + 1
                                    index + 1 -> index
                                    else -> expandedIndex
                                }
                                persistClips()
                            }
                        },
                        onRemove = {
                            clips.removeAt(index)
                            expandedIndex = when {
                                expandedIndex == index -> -1
                                expandedIndex > index -> expandedIndex - 1
                                else -> expandedIndex
                            }
                            persistClips()
                        },
                        onSplit = {
                            scope.launch {
                                val probe = probeVideo(context, Uri.parse(clip.uri))
                                val endBound = if (clip.trimEndMs > 0) {
                                    clip.trimEndMs
                                } else {
                                    probe.durationMs
                                }
                                val startBound = clip.trimStartMs
                                if (endBound - startBound > 1000) {
                                    val mid = (startBound + endBound) / 2
                                    val first = clip.copy(trimEndMs = mid)
                                    val second = clip.copy(trimStartMs = mid)
                                    clips.removeAt(index)
                                    clips.add(index, second)
                                    clips.add(index, first)
                                    persistClips()
                                }
                            }
                        },
                        onToggleMute = {
                            clips[index] = clip.copy(muted = !clip.muted)
                            persistClips()
                        },
                        onTrimChange = { s, e ->
                            clips[index] = clip.copy(trimStartMs = s, trimEndMs = e)
                            persistClips()
                        },
                        speed = clip.speed,
                        onSpeedChange = { v ->
                            clips[index] = clip.copy(speed = v)
                            persistClips()
                        },
                        onEdit = {
                            onOpenEditor(
                                EditorTarget(
                                    uri = Uri.parse(clip.uri),
                                    name = clip.name,
                                    width = clip.width,
                                    height = clip.height
                                )
                            )
                        }
                    )
                }
                item(key = "add-header") {
                    Text(
                        text = "Add from gallery",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                val available = videos.filter { v ->
                    clips.none { it.uri == v.uri.toString() }
                }
                lazyColumnItems(available, key = { "add-" + it.id }) { video ->
                    TimelineAddRow(
                        video = video,
                        onAdd = {
                            val sess = loadSession(context, video.uri.toString())
                            clips.add(
                                TimelineClip(
                                    uri = video.uri.toString(),
                                    name = video.name,
                                    width = video.width,
                                    height = video.height,
                                    trimStartMs = sess?.trimStartMs ?: 0L,
                                    trimEndMs = sess?.trimEndMs ?: 0L,
                                    speed = sess?.speed ?: 1f
                                )
                            )
                            persistClips()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineThumb(uriString: String) {
    val context = LocalContext.current
    val thumb by produceState<Bitmap?>(initialValue = null, uriString) {
        value = try {
            withContext(Dispatchers.IO) {
                context.contentResolver.loadThumbnail(
                    Uri.parse(uriString), Size(240, 180), null
                )
            }
        } catch (e: Exception) {
            null
        }
    }
    Box(
        modifier = Modifier
            .size(width = 84.dp, height = 56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val bmp = thumb
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun TimelineClipRow(
    clip: TimelineClip,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onSplit: () -> Unit,
    onToggleMute: () -> Unit,
    onTrimChange: (Long, Long) -> Unit,
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    onEdit: () -> Unit
) {
    val context = LocalContext.current
    val probe by produceState<VideoProbe?>(initialValue = null, clip.uri, expanded) {
        if (expanded) {
            value = probeVideo(context, Uri.parse(clip.uri))
        }
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TimelineThumb(clip.uri)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp, end = 4.dp)
                ) {
                    Text(
                        text = clip.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (clip.width > 0 && clip.height > 0) {
                        Text(
                            text = "${clip.width}x${clip.height}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit clip",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                TextButton(onClick = onRemove) { Text("\u2715") }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onMoveUp) { Text("\u2191 Up") }
                TextButton(onClick = onMoveDown) { Text("\u2193 Down") }
                TextButton(onClick = onSplit) { Text("Split") }
                TextButton(onClick = onToggleMute) {
                    Text(if (clip.muted) "Unmute" else "Mute")
                }
                TextButton(onClick = onToggleExpand) {
                    Text(if (expanded) "Done" else "Trim")
                }
            }
            if (expanded) {
                val p = probe
                if (p != null && p.durationMs > 0) {
                    TrimRangeBar(
                        durationMs = p.durationMs,
                        startMs = clip.trimStartMs,
                        endMs = clip.trimEndMs,
                        onChange = onTrimChange
                    )
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SliderRow(
                            label = "Speed",
                            value = speed,
                            valueRange = 0.25f..2f,
                            resetValue = 1f,
                            format = { "%.2fx".format(it) },
                            onValueChange = onSpeedChange
                        )
                    }
                } else {
                    Text(
                        text = "Loading clip info\u2026",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineAddRow(video: VideoItem, onAdd: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TimelineThumb(video.uri.toString())
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 4.dp)
            ) {
                Text(
                    text = video.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatDuration(video.durationMs)}" +
                        if (video.width > 0 && video.height > 0) {
                            " • ${video.width}x${video.height}"
                        } else {
                            ""
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            TextButton(onClick = onAdd) {
                Text("Add")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportJobsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val jobs = ExportEngine.jobs
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Export Jobs") },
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
        ) {
            if (ExportEngine.hasQueued()) {
                Button(
                    onClick = {
                        ExportEngine.init(context)
                        ExportEngine.processQueue()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(52.dp)
                ) {
                    Text(
                        text = "Process queue",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (jobs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No exports yet. Grade a video, then tap Export in the editor.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    lazyColumnItems(jobs, key = { it.id }) { job ->
                        ExportJobCard(job)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportJobCard(job: ExportJobState) {
    val context = LocalContext.current
    val thumb by produceState<Bitmap?>(initialValue = null, job.videoUri) {
        value = try {
            withContext(Dispatchers.IO) {
                context.contentResolver.loadThumbnail(
                    Uri.parse(job.videoUri), Size(240, 240), null
                )
            }
        } catch (e: Exception) {
            null
        }
    }
    val dateText = java.text.SimpleDateFormat(
        "d MMM, HH:mm", java.util.Locale.US
    ).format(java.util.Date(job.createdAt))
    val (statusLabel, statusColor) = when (job.status) {
        ExportStatus.QUEUED -> "Queued" to MaterialTheme.colorScheme.onSurfaceVariant
        ExportStatus.RENDERING -> ("Rendering ${job.progress}%" +
            if (job.renderFps > 0.5f) " • ≈${job.renderFps.roundToInt()} fps" else "") to
            MaterialTheme.colorScheme.primary
        ExportStatus.DONE -> "Done" to Color(0xFF7BE8A0)
        ExportStatus.FAILED -> "Failed" to MaterialTheme.colorScheme.error
        ExportStatus.CANCELLED -> "Cancelled" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(84.dp)
                        .height(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    val bmp = thumb
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        text = job.outputName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${job.codec} • ${job.resolution} • ${job.outputProfile}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (job.status == ExportStatus.RENDERING) {
                LinearProgressIndicator(
                    progress = { job.progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )
            }
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusLabel,
                    color = statusColor,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                when (job.status) {
                    ExportStatus.RENDERING, ExportStatus.QUEUED -> {
                        TextButton(onClick = { ExportEngine.cancelJob(job.id) }) {
                            Text("Cancel")
                        }
                    }
                    ExportStatus.DONE -> {
                        TextButton(
                            onClick = {
                                val dest = job.destUri
                                if (dest != null) {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, Uri.parse(dest))
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    try {
                                        context.startActivity(
                                            Intent.createChooser(intent, "Share export")
                                        )
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "No app found to share this export.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        ) {
                            Text("Share")
                        }
                        TextButton(
                            onClick = {
                                val dest = job.destUri
                                if (dest != null) {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.parse(dest), "video/mp4")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    try {
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "No app found to open the export.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        ) {
                            Text("Open")
                        }
                        TextButton(onClick = { ExportEngine.deleteJob(job.id) }) {
                            Text("Remove")
                        }
                    }
                    ExportStatus.FAILED, ExportStatus.CANCELLED -> {
                        TextButton(onClick = { ExportEngine.retryJob(job.id) }) {
                            Text("Retry")
                        }
                        TextButton(onClick = { ExportEngine.deleteJob(job.id) }) {
                            Text("Remove")
                        }
                    }
                }
            }
            val error = job.errorMessage
            if (job.status == ExportStatus.FAILED && error != null) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp)
                )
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
    var editorSession by remember { mutableStateOf<EditSession?>(null) }
    var pendingTarget by remember { mutableStateOf<EditorTarget?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showExportJobs by remember { mutableStateOf(false) }
    var showTimeline by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        ExportEngine.init(context)
    }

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
            editorSession = null
            editorTarget = EditorTarget(uri = uri, name = "Imported video", width = 0, height = 0)
        }
    }

    LaunchedEffect(granted, showSettings) {
        if (granted && !showSettings) {
            loading = true
            videos = withContext(Dispatchers.IO) { loadVideos(context) }
            loading = false
        }
    }

    BackHandler(
        enabled = editorTarget != null || showSettings || showExportJobs ||
            showTimeline
    ) {
        if (showSettings && editorTarget == null) {
            showSettings = false
        } else if (showExportJobs && editorTarget == null) {
            showExportJobs = false
        } else if (showTimeline && editorTarget == null) {
            showTimeline = false
        } else {
            editorTarget = null
            editorSession = null
        }
    }

    val pending = pendingTarget
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { pendingTarget = null },
            title = { Text("Continue editing?") },
            text = {
                Text("You've already edited this video. Resume where you left off, or start over with a fresh grade?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        editorSession = loadSession(context, pending.uri.toString())
                        editorTarget = pending
                        pendingTarget = null
                    }
                ) {
                    Text("Resume")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        clearSession(context, pending.uri.toString())
                        editorSession = null
                        editorTarget = pending
                        pendingTarget = null
                    }
                ) {
                    Text("Start new")
                }
            }
        )
    }

    fun openEditorSmart(clicked: EditorTarget) {
        if (hasSession(context, clicked.uri.toString())) {
            pendingTarget = clicked
        } else {
            editorSession = null
            editorTarget = clicked
        }
    }

    val target = editorTarget
    if (target != null) {
        EditorScreen(
            target = target,
            initialSession = editorSession,
            onBack = {
                editorTarget = null
                editorSession = null
            },
            onOpenExportJobs = {
                editorTarget = null
                editorSession = null
                showExportJobs = true
            }
        )
    } else if (showSettings) {
        SettingsScreen(onBack = { showSettings = false })
    } else if (showExportJobs) {
        ExportJobsScreen(onBack = { showExportJobs = false })
    } else if (showTimeline) {
        TimelineScreen(
            videos = videos,
            onBack = { showTimeline = false },
            onOpenEditor = { clicked ->
                showTimeline = false
                openEditorSmart(clicked)
            },
            onOpenExportJobs = {
                showTimeline = false
                showExportJobs = true
            }
        )
    } else {
        LibraryScreen(
            granted = granted,
            deniedOnce = deniedOnce,
            loading = loading,
            videos = videos,
            onAllow = { permissionLauncher.launch(permission) },
            onImport = { importLauncher.launch(arrayOf("video/*")) },
            onOpenSettings = { showSettings = true },
            onOpenExportJobs = { showExportJobs = true },
            onOpenTimeline = { showTimeline = true },
            onOpen = { clicked -> openEditorSmart(clicked) }
        )
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = appPrefs(this)
        accentColorState.value = Color(prefs.getInt("accent", Accent.toArgb()))
        backgroundColorState.value = Color(prefs.getInt("background", InkBackground.toArgb()))
        setContent {
            McLogsomeTheme(
                accent = accentColorState.value,
                background = backgroundColorState.value
            ) {
                McLogsomeApp()
            }
        }
    }
}
