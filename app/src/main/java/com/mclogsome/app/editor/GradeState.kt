package com.mclogsome.app.editor

import androidx.compose.ui.geometry.Offset
import java.io.InputStream
import kotlin.math.roundToInt

/** Snapshot of every grading parameter, uploaded to the GPU each frame. */
data class GradeUniforms(
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val whites: Float = 0f,
    val blacks: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val saturation: Float = 0f,
    val vibrance: Float = 0f,
    val denoise: Float = 0f,
    val colorDenoise: Float = 0f,
    val sharpness: Float = 0f,
    val clarity: Float = 0f,
    val vignette: Float = 0f,
    val fade: Float = 0f,
    val lutIntensity: Float = 1f
)

/** UI-side grading state (sliders are -100..100 unless noted). */
data class GradeState(
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val whites: Float = 0f,
    val blacks: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val saturation: Float = 0f,
    val vibrance: Float = 0f,
    val denoise: Float = 0f,
    val colorDenoise: Float = 0f,
    val sharpness: Float = 0f,
    val clarity: Float = 0f,
    val vignette: Float = 0f,
    val fade: Float = 0f,
    val lutIntensity: Float = 100f
) {
    fun toUniforms(): GradeUniforms = GradeUniforms(
        exposure = exposure / 50f,
        contrast = contrast,
        highlights = highlights,
        shadows = shadows,
        whites = whites,
        blacks = blacks,
        temperature = temperature,
        tint = tint,
        saturation = saturation,
        vibrance = vibrance,
        denoise = denoise,
        colorDenoise = colorDenoise,
        sharpness = sharpness,
        clarity = clarity,
        vignette = vignette,
        fade = fade,
        lutIntensity = (lutIntensity / 100f).coerceIn(0f, 1f)
    )
}

class LutData(val size: Int, val rgb: FloatArray)

fun defaultCurvePoints(): List<Offset> = listOf(
    Offset(0f, 0f),
    Offset(0.25f, 0.25f),
    Offset(0.5f, 0.5f),
    Offset(0.75f, 0.75f),
    Offset(1f, 1f)
)

val CurveChannels = listOf("Master", "Red", "Green", "Blue")

fun defaultCurves(): Map<String, List<Offset>> =
    CurveChannels.associateWith { defaultCurvePoints() }

fun evalCurve(points: List<Offset>, x: Float): Float {
    // Points are kept sorted by x (drag clamping preserves order), so no
    // sort is needed on this hot path (called ~1000x per texture build).
    if (points.isEmpty()) return x
    if (x <= points.first().x) return points.first().y.coerceIn(0f, 1f)
    if (x >= points.last().x) return points.last().y.coerceIn(0f, 1f)
    for (i in 0 until points.size - 1) {
        val a = points[i]
        val b = points[i + 1]
        if (x in a.x..b.x) {
            val t = if (b.x - a.x == 0f) 0f else (x - a.x) / (b.x - a.x)
            return (a.y + (b.y - a.y) * t).coerceIn(0f, 1f)
        }
    }
    return x
}

/** Builds a 256x1 RGBA8 curve texture: per-channel curve, then the Master curve. */
fun buildCurveTextureBytes(curves: Map<String, List<Offset>>): ByteArray {
    val master = curves["Master"] ?: defaultCurvePoints()
    val red = curves["Red"] ?: defaultCurvePoints()
    val green = curves["Green"] ?: defaultCurvePoints()
    val blue = curves["Blue"] ?: defaultCurvePoints()
    // Precompute one 256-entry table per curve, then compose by lookup:
    // ~1000 evaluations total instead of ~1500 nested ones per build.
    fun table(pts: List<Offset>): FloatArray =
        FloatArray(256) { evalCurve(pts, it / 255f) }
    val masterTable = table(master)
    val redTable = table(red)
    val greenTable = table(green)
    val blueTable = table(blue)
    val bytes = ByteArray(256 * 4)
    for (i in 0..255) {
        bytes[i * 4] = (masterTable[(redTable[i] * 255f).roundToInt().coerceIn(0, 255)] * 255f)
            .roundToInt().coerceIn(0, 255).toByte()
        bytes[i * 4 + 1] = (masterTable[(greenTable[i] * 255f).roundToInt().coerceIn(0, 255)] * 255f)
            .roundToInt().coerceIn(0, 255).toByte()
        bytes[i * 4 + 2] = (masterTable[(blueTable[i] * 255f).roundToInt().coerceIn(0, 255)] * 255f)
            .roundToInt().coerceIn(0, 255).toByte()
        bytes[i * 4 + 3] = 255.toByte()
    }
    return bytes
}

/**
 * Parses a .cube LUT (LUT_3D_SIZE). Domain is assumed 0..1, which covers
 * virtually all conversion/creative LUTs used for phone LOG workflows.
 * Returns null when the file is not a readable 3D cube LUT.
 */
fun parseCubeLut(stream: InputStream): LutData? {
    var size = 0
    val values = ArrayList<Float>()
    stream.bufferedReader().useLines { lines ->
        for (rawLine in lines) {
            val line = rawLine.substringBefore("#").trim()
            if (line.isEmpty()) continue
            val parts = line.split(Regex("\\s+"))
            val head = parts[0].uppercase()
            when {
                head == "LUT_3D_SIZE" && parts.size >= 2 -> {
                    size = parts[1].toIntOrNull() ?: 0
                }
                head == "LUT_1D_SIZE" -> {
                    // 1D LUTs are not supported in the 3D pipeline.
                    return null
                }
                head[0].isDigit() || head[0] == '.' || head[0] == '-' -> {
                    if (parts.size >= 3) {
                        val r = parts[0].toFloatOrNull()
                        val g = parts[1].toFloatOrNull()
                        val b = parts[2].toFloatOrNull()
                        if (r != null && g != null && b != null) {
                            values += r
                            values += g
                            values += b
                        }
                    }
                }
                // TITLE, DOMAIN_MIN/MAX and other keywords are ignored.
            }
        }
    }
    if (size <= 0) return null
    val expected = size * size * size * 3
    if (values.size < expected) return null
    return LutData(size, values.take(expected).toFloatArray())
}
