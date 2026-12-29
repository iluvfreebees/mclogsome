package com.mclogsome.app.editor

import androidx.compose.ui.geometry.Offset
import java.io.InputStream
import kotlin.math.roundToInt

/** Snapshot of every grading parameter, uploaded to the GPU each frame. */
data class GradeUniforms(
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val midtones: Float = 0f,
    val pivot: Float = 0f,
    val highlights: Float = 0f,
    val hlCompression: Float = 0f,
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
    val denoiseQuality: Float = 1f,
    val sharpness: Float = 0f,
    val clarity: Float = 0f,
    val texture: Float = 0f,
    val dehaze: Float = 0f,
    val vignette: Float = 0f,
    val grain: Float = 0f,
    val grainSize: Float = 50f,
    val grainRoughness: Float = 50f,
    val bloom: Float = 0f,
    val bloomTemp: Float = 0f,
    val flare: Float = 0f,
    val flareLength: Float = 50f,
    val flareSoftness: Float = 50f,
    val flareSharpness: Float = 50f,
    val flareTemp: Float = 0f,
    val chroma: Float = 0f,
    val blurFx: Float = 0f,
    val lutIntensity: Float = 1f
)

/** UI-side grading state (sliders are -100..100 unless noted). */
data class GradeState(
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val midtones: Float = 0f,
    val pivot: Float = 0f,
    val highlights: Float = 0f,
    val hlCompression: Float = 0f,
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
    val denoiseQuality: Float = 1f,
    val sharpness: Float = 0f,
    val clarity: Float = 0f,
    val texture: Float = 0f,
    val dehaze: Float = 0f,
    val vignette: Float = 0f,
    val grain: Float = 0f,
    val grainSize: Float = 50f,
    val grainRoughness: Float = 50f,
    val bloom: Float = 0f,
    val bloomTemp: Float = 0f,
    val flare: Float = 0f,
    val flareLength: Float = 50f,
    val flareSoftness: Float = 50f,
    val flareSharpness: Float = 50f,
    val flareTemp: Float = 0f,
    val chroma: Float = 0f,
    val blurFx: Float = 0f,
    val lutIntensity: Float = 100f
) {
    fun toUniforms(): GradeUniforms = GradeUniforms(
        exposure = exposure / 50f,
        contrast = contrast,
        midtones = midtones,
        pivot = pivot,
        highlights = highlights,
        hlCompression = hlCompression,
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
        denoiseQuality = denoiseQuality,
        sharpness = sharpness,
        clarity = clarity,
        texture = texture,
        dehaze = dehaze,
        vignette = vignette,
        grain = grain,
        grainSize = grainSize,
        grainRoughness = grainRoughness,
        bloom = bloom,
        bloomTemp = bloomTemp,
        flare = flare,
        flareLength = flareLength,
        flareSoftness = flareSoftness,
        flareSharpness = flareSharpness,
        flareTemp = flareTemp,
        chroma = chroma,
        blurFx = blurFx,
        lutIntensity = (lutIntensity / 100f).coerceIn(0f, 1f)
    )
}

class LutData(val size: Int, val rgb: FloatArray)

/** Geometric crop/reframe applied to the preview canvas (and future export). */
data class CropState(
    val aspect: Float? = null,
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val fit: Boolean = false
)

/** One color-grading wheel: hue angle (0-360), saturation/intensity (0-100), luminance (-100..100). */
data class ColorWheel(
    val hue: Float = 0f,
    val saturation: Float = 0f,
    val luminance: Float = 0f
)

/** Lightroom-style three-wheel color grading (shadows / midtones / highlights). */
data class ColorGradeState(
    val shadows: ColorWheel = ColorWheel(),
    val midtones: ColorWheel = ColorWheel(),
    val highlights: ColorWheel = ColorWheel()
)

/** Per-color-range HSL adjustments (Red, Orange, Yellow, Green, Aqua, Blue, Purple, Magenta). */
data class HslAdjustments(
    val hue: List<Float> = List(8) { 0f },
    val saturation: List<Float> = List(8) { 0f },
    val luminance: List<Float> = List(8) { 0f }
)

fun defaultCurvePoints(): List<Offset> = listOf(
    // Gentle S-curve: lifts midtone contrast the way Lightroom's default
    // tone curve does, while keeping endpoints anchored.
    Offset(0f, 0f),
    Offset(0.25f, 0.16f),
    Offset(0.5f, 0.5f),
    Offset(0.75f, 0.84f),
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
    // Primitive growable buffer (a 65^3 LUT is ~800k floats; boxing them
    // into an ArrayList is needlessly slow and memory-hungry).
    var buffer = FloatArray(1 shl 20)
    var count = 0
    fun addValue(v: Float) {
        if (count == buffer.size) buffer = buffer.copyOf(buffer.size * 2)
        buffer[count++] = v
    }
    stream.bufferedReader().useLines { lines ->
        for (rawLine in lines) {
            // Fast path for numeric data lines (the vast majority in a
            // 65^3 LUT): scan three floats manually instead of regex
            // splitting every line.
            var firstIdx = 0
            while (firstIdx < rawLine.length &&
                (rawLine[firstIdx] == ' ' || rawLine[firstIdx] == '\t')
            ) firstIdx++
            if (firstIdx < rawLine.length) {
                val fc = rawLine[firstIdx]
                if (fc.isDigit() || fc == '.' || fc == '-') {
                    var idx = firstIdx
                    var parsed = 0
                    val trip = FloatArray(3)
                    while (idx < rawLine.length && parsed < 3) {
                        while (idx < rawLine.length &&
                            (rawLine[idx] == ' ' || rawLine[idx] == '\t' || rawLine[idx] == ',')
                        ) idx++
                        if (idx >= rawLine.length || rawLine[idx] == '#') break
                        val start = idx
                        while (idx < rawLine.length &&
                            rawLine[idx] != ' ' && rawLine[idx] != '\t' &&
                            rawLine[idx] != ',' && rawLine[idx] != '#'
                        ) idx++
                        val v = rawLine.substring(start, idx).toFloatOrNull() ?: break
                        trip[parsed++] = v
                    }
                    if (parsed == 3) {
                        addValue(trip[0])
                        addValue(trip[1])
                        addValue(trip[2])
                    }
                    continue
                }
            }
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
                            addValue(r)
                            addValue(g)
                            addValue(b)
                        }
                    }
                }
                // TITLE, DOMAIN_MIN/MAX and other keywords are ignored.
            }
        }
    }

    var triplets = count / 3
    var dropTriplets = 0
    if (latSize > 0 && size > 0) {
        val cubeEntries = size * size * size
        if (triplets == latSize + cubeEntries) {
            // Combined file: first latSize entries are the 1D shaper table.
            dropTriplets = latSize
            triplets -= latSize
        }
    }

    if (size <= 0 && latSize > 0) {
        // 1D-only LUT (e.g. Samsung Log to Linear 1DLUT): entries are
        // per-channel curve points, usually stored as grayscale triplets.
        // Bake them into a 32^3 3D texture by sampling each channel's 1D
        // curve independently — applying the raw table as a 3D LUT would
        // force every pixel through grayscale data (black & white output).
        if (triplets < latSize) {
            return null to "1D LUT has $triplets entries but declares $latSize — the file may be truncated."
        }
        val outSize = 32
        fun sample1d(component: Int, coord: Float): Float {
            val pos = coord.coerceIn(0f, 1f) * (latSize - 1)
            val lo = pos.toInt()
            val hi = minOf(lo + 1, latSize - 1)
            val frac = pos - lo
            val a = buffer[lo * 3 + component]
            val b = buffer[hi * 3 + component]
            return a + (b - a) * frac
        }
        val data = FloatArray(outSize * outSize * outSize * 3)
        var o = 0
        for (bi in 0 until outSize) {
            val bCoord = bi / (outSize - 1f)
            for (gi in 0 until outSize) {
                val gCoord = gi / (outSize - 1f)
                for (ri in 0 until outSize) {
                    val rCoord = ri / (outSize - 1f)
                    data[o++] = sample1d(0, rCoord)
                    data[o++] = sample1d(1, gCoord)
                    data[o++] = sample1d(2, bCoord)
                }
            }
        }
        return LutData(outSize, data) to null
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
        return null to "File has $triplets LUT entries but a ${size}^3 LUT needs $expectedEntries — it may be truncated."
    }
    val offset = dropTriplets * 3
    val data = FloatArray(expectedEntries * 3) { buffer[offset + it] }
    return LutData(size, data) to null
}
