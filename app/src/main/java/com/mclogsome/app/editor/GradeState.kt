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
    val hueShift: Float = 0f,
    val denoise: Float = 0f,
    val colorDenoise: Float = 0f,
    val sharpness: Float = 0f,
    val clarity: Float = 0f,
    val texture: Float = 0f,
    val dehaze: Float = 0f,
    val vignette: Float = 0f,
    val fade: Float = 0f,
    val grain: Float = 0f,
    val glow: Float = 0f,
    val chroma: Float = 0f,
    val blurFx: Float = 0f,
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
    val hueShift: Float = 0f,
    val denoise: Float = 0f,
    val colorDenoise: Float = 0f,
    val sharpness: Float = 0f,
    val clarity: Float = 0f,
    val texture: Float = 0f,
    val dehaze: Float = 0f,
    val vignette: Float = 0f,
    val fade: Float = 0f,
    val grain: Float = 0f,
    val glow: Float = 0f,
    val chroma: Float = 0f,
    val blurFx: Float = 0f,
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
        hueShift = hueShift,
        denoise = denoise,
        colorDenoise = colorDenoise,
        sharpness = sharpness,
        clarity = clarity,
        texture = texture,
        dehaze = dehaze,
        vignette = vignette,
        fade = fade,
        grain = grain,
        glow = glow,
        chroma = chroma,
        blurFx = blurFx,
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

/** Single tone (luma) curve, Lightroom-style. The map keeps one "Master" entry. */
fun defaultCurves(): Map<String, List<Offset>> =
    mapOf("Master" to defaultCurvePoints())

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

/**
 * Builds a 256x1 RGBA8 tone-curve texture (grayscale): the shader applies it
 * to luminance only, Lightroom-style, preserving hue ratios.
 */
fun buildCurveTextureBytes(curves: Map<String, List<Offset>>): ByteArray {
    val master = curves["Master"] ?: defaultCurvePoints()
    val bytes = ByteArray(256 * 4)
    for (i in 0..255) {
        val v = (evalCurve(master, i / 255f) * 255f).roundToInt().coerceIn(0, 255).toByte()
        bytes[i * 4] = v
        bytes[i * 4 + 1] = v
        bytes[i * 4 + 2] = v
        bytes[i * 4 + 3] = 255.toByte()
    }
    return bytes
}

fun parseCubeLut(stream: InputStream): LutData? = parseCubeLutDetailed(stream).first

/**
 * Parses a .cube LUT (LUT_3D_SIZE). Domain is assumed 0..1, which covers
 * virtually all conversion/creative LUTs used for phone LOG workflows.
 * Handles combined 1D-shaper + 3D files, comma separators, and files with a
 * missing size header (inferred from the entry count). The second return
 * value carries a human-readable failure reason when the first is null.
 */
fun parseCubeLutDetailed(stream: InputStream): Pair<LutData?, String?> {
    var size = 0
    var latSize = 0
    val values = ArrayList<Float>()
    stream.bufferedReader().useLines { lines ->
        for (rawLine in lines) {
            val line = rawLine.replace(',', ' ').substringBefore("#").trim()
            if (line.isEmpty()) continue
            val parts = line.split(Regex("\\s+"))
            val head = parts[0].uppercase()
            when {
                head == "LUT_3D_SIZE" && parts.size >= 2 -> {
                    size = parts[1].toIntOrNull() ?: 0
                }
                head == "LUT_1D_SIZE" && parts.size >= 2 -> {
                    latSize = parts[1].toIntOrNull() ?: 0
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

    var triplets = values.size / 3
    var dropTriplets = 0
    if (latSize > 0 && size > 0) {
        val cubeEntries = size * size * size
        if (triplets == latSize + cubeEntries) {
            // Combined file: first latSize entries are the 1D shaper table.
            dropTriplets = latSize
            triplets -= latSize
        }
    }
    if (size <= 0) {
        val inferred = Math.cbrt(triplets.toDouble()).roundToInt()
        if (inferred < 2 || inferred * inferred * inferred != triplets) {
            return null to "No LUT_3D_SIZE header and the entry count is not a perfect cube."
        }
        size = inferred
    }
    val expectedEntries = size * size * size
    if (triplets < expectedEntries) {
        return null to "File has $triplets LUT entries but a ${size}^3 LUT needs $expectedEntries — it may be truncated or a 1D-only LUT."
    }
    val offset = dropTriplets * 3
    val data = FloatArray(expectedEntries * 3) { values[offset + it] }
    return LutData(size, data) to null
}
