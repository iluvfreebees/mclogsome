package com.mclogsome.app

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.media.MediaCodecInfo
import android.media.metrics.LogSessionId
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.ColorInfo
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.CanvasOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.transformer.Codec
import androidx.media3.transformer.DefaultCodec
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.mclogsome.app.editor.ColorGradeState
import com.mclogsome.app.editor.CropState
import com.mclogsome.app.editor.GradeExportEffect
import com.mclogsome.app.editor.GradeExportSnapshot
import com.mclogsome.app.editor.GradeState
import com.mclogsome.app.editor.HslAdjustments
import com.mclogsome.app.editor.buildCurveTextureBytes
import com.mclogsome.app.editor.defaultCurves
import com.mclogsome.app.editor.parseCubeLutDetailed
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Output pill -> shader OETF selector (0 SDR, 1 HLG, 2 PQ). */
fun outputOetfForProfile(profile: String): Float = when (profile) {
    "BT.2100 HLG" -> 1f
    "BT.2100 PQ" -> 2f
    else -> 0f
}

fun isHdrProfile(profile: String): Boolean = outputOetfForProfile(profile) > 0.5f

/** BT.2020 + PQ/HLG limited-range ColorInfo for an HDR output pill. */
fun hdrColorInfoForProfile(profile: String): ColorInfo? = when (profile) {
    "BT.2100 PQ" -> ColorInfo.Builder()
        .setColorSpace(C.COLOR_SPACE_BT2020)
        .setColorTransfer(C.COLOR_TRANSFER_ST2084)
        .setColorRange(C.COLOR_RANGE_LIMITED)
        .build()
    "BT.2100 HLG" -> ColorInfo.Builder()
        .setColorSpace(C.COLOR_SPACE_BT2020)
        .setColorTransfer(C.COLOR_TRANSFER_HLG)
        .setColorRange(C.COLOR_RANGE_LIMITED)
        .build()
    else -> null
}

/**
 * Decorating encoder factory that rewrites the video Format's
 * ColorInfo to HDR before the default factory builds the encoder
 * MediaFormat — this is what actually tags the bitstream (SPS VUI).
 */
private class HdrTaggingEncoderFactory(
    private val delegate: Codec.EncoderFactory,
    private val hdrColorInfo: ColorInfo
) : Codec.EncoderFactory {
    override fun createForVideoEncoding(
        format: Format,
        logSessionId: LogSessionId?
    ): Codec {
        val tagged = format.buildUpon().setColorInfo(hdrColorInfo).build()
        return delegate.createForVideoEncoding(tagged, logSessionId)
    }

    override fun createForAudioEncoding(
        format: Format,
        logSessionId: LogSessionId?
    ): Codec = delegate.createForAudioEncoding(format, logSessionId)

    override fun audioNeedsEncoding(): Boolean = delegate.audioNeedsEncoding()

    override fun videoNeedsEncoding(): Boolean = delegate.videoNeedsEncoding()
}

/** Qualcomm's plain HEVC encoder component name, if present. */
private fun findPlainHevcEncoderName(): String? {
    try {
        val list = android.media.MediaCodecList(
            android.media.MediaCodecList.ALL_CODECS
        )
        for (info in list.codecInfos) {
            if (info.isEncoder && info.name == "c2.qti.hevc.encoder") {
                return info.name
            }
        }
    } catch (e: Exception) {
        AppLog.add("findPlainHevcEncoderName failed: ${e.message}")
    }
    return null
}

/**
 * Direct encoder factory for HDR jobs on Qualcomm parts. Media3's
 * DefaultEncoderFactory rejects/downscales here: with PQ/HLG
 * ColorInfo it selects `c2.qti.hevc.encoder.hdr` (frame height capped
 * at 2176, silently downscaling open-gate sources), while its
 * capability filtering refuses the plain `c2.qti.hevc.encoder` even
 * though MediaCodec itself accepts Main10 + PQ/HLG at full size
 * (verified on-device). Configure that encoder directly instead.
 */
private class DirectHdrEncoderFactory(
    private val context: Context,
    private val hdrColorInfo: ColorInfo,
    private val bitrate: Int,
    private val bitrateMode: Int,
    private val encoderName: String,
    private val audioDelegate: Codec.EncoderFactory
) : Codec.EncoderFactory {
    override fun createForVideoEncoding(
        format: Format,
        logSessionId: LogSessionId?
    ): Codec {
        val mediaFormat = android.media.MediaFormat().apply {
            setString(android.media.MediaFormat.KEY_MIME, MimeTypes.VIDEO_H265)
            setInteger(android.media.MediaFormat.KEY_WIDTH, format.width)
            setInteger(android.media.MediaFormat.KEY_HEIGHT, format.height)
            setInteger("bitrate", bitrate)
            setInteger("bitrate-mode", bitrateMode)
            val fps = format.frameRate
            setFloat(
                android.media.MediaFormat.KEY_FRAME_RATE,
                if (fps > 0f && fps < 1000f) fps else 30f
            )
            setInteger(
                android.media.MediaFormat.KEY_PROFILE,
                android.media.MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10
            )
            setInteger(
                android.media.MediaFormat.KEY_LEVEL,
                android.media.MediaCodecInfo.CodecProfileLevel.HEVCMainTierLevel51
            )
            setInteger(
                android.media.MediaFormat.KEY_COLOR_STANDARD,
                hdrColorInfo.colorSpace
            )
            setInteger(
                android.media.MediaFormat.KEY_COLOR_TRANSFER,
                hdrColorInfo.colorTransfer
            )
            setInteger(
                android.media.MediaFormat.KEY_COLOR_RANGE,
                hdrColorInfo.colorRange
            )
            setInteger(
                android.media.MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
            )
            setFloat(android.media.MediaFormat.KEY_I_FRAME_INTERVAL, 1f)
        }
        val taggedFormat = format.buildUpon().setColorInfo(hdrColorInfo).build()
        return DefaultCodec(
            context, taggedFormat, mediaFormat, encoderName, false, null
        )
    }

    override fun createForAudioEncoding(
        format: Format,
        logSessionId: LogSessionId?
    ): Codec = audioDelegate.createForAudioEncoding(format, logSessionId)

    override fun audioNeedsEncoding(): Boolean = audioDelegate.audioNeedsEncoding()

    override fun videoNeedsEncoding(): Boolean = audioDelegate.videoNeedsEncoding()
}

enum class ExportStatus { QUEUED, RENDERING, DONE, FAILED, CANCELLED }

class ExportJobState(
    val id: String,
    val videoUri: String,
    val videoName: String,
    val outputName: String,
    val codec: String,
    val outputProfile: String,
    val quality: String,
    val resolution: String,
    val frameRateLabel: String,
    val includeAudio: Boolean,
    val bitrate: Int,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val speed: Float,
    val overlayText: String,
    val overlaySize: Float,
    val overlayPosition: Int,
    val createdAt: Long,
    val kind: String = "single",
    val clipsJson: String = "",
    val musicUri: String = "",
    val musicGain: Float = 1f
) {
    var status by mutableStateOf(ExportStatus.QUEUED)
    var progress by mutableStateOf(0)
    var destUri by mutableStateOf<String?>(null)
    var errorMessage by mutableStateOf<String?>(null)
    /** Live render speed in frames per second (average since start). */
    var renderFps by mutableStateOf(0f)
    var framesDone by mutableStateOf(0)
    var framesTotal by mutableStateOf(0)
    var startedAtMs by mutableStateOf(0L)
}

internal data class VideoProbe(
    val width: Int,
    val height: Int,
    val fps: Float,
    val durationMs: Long,
    val rotation: Int,
    val bitrate: Int = 0
)

internal suspend fun probeVideo(context: Context, uri: Uri): VideoProbe {
    var w = 1920
    var h = 1080
    var fps = 24f
    var durationMs = 0L
    var sourceBitrate = 0
    withContext(Dispatchers.IO) {
        try {
            val retriever = android.media.MediaMetadataRetriever()
            retriever.setDataSource(context, uri)
            w = retriever.extractMetadata(
                android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH
            )?.toIntOrNull() ?: w
            h = retriever.extractMetadata(
                android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT
            )?.toIntOrNull() ?: h
            fps = runCatching {
                val extractor = android.media.MediaExtractor()
                extractor.setDataSource(context, uri, null)
                var frameRate = fps
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(android.media.MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("video/")) {
                        frameRate = try {
                            format.getFloat(
                                android.media.MediaFormat.KEY_FRAME_RATE,
                                fps
                            )
                        } catch (e: Exception) {
                            format.getInteger(
                                android.media.MediaFormat.KEY_FRAME_RATE,
                                fps.toInt()
                            ).toFloat()
                        }
                        val durationUs = format.getLong(
                            android.media.MediaFormat.KEY_DURATION,
                            0L
                        )
                        if (durationUs > 0) durationMs = durationUs / 1000L
                        try {
                            sourceBitrate = format.getInteger(
                                android.media.MediaFormat.KEY_BIT_RATE, 0
                            )
                        } catch (e: Exception) {
                            sourceBitrate = format.getFloat(
                                android.media.MediaFormat.KEY_BIT_RATE, 0f
                            ).toInt()
                        }
                        break
                    }
                }
                extractor.release()
                frameRate
            }.getOrDefault(fps)
            if (durationMs == 0L) {
                durationMs = retriever.extractMetadata(
                    android.media.MediaMetadataRetriever.METADATA_KEY_DURATION
                )?.toLongOrNull() ?: 0L
            }
            if (durationMs == 0L || sourceBitrate == 0) {
                // MediaStore usually knows duration (and size, for the
                // average bitrate) even when retriever/extractor do not.
                try {
                    context.contentResolver.query(
                        uri,
                        arrayOf(
                            MediaStore.Video.Media.DURATION,
                            MediaStore.Video.Media.SIZE
                        ),
                        null, null, null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            if (durationMs == 0L) {
                                durationMs = cursor.getLong(0)
                            }
                            val sizeBytes = cursor.getLong(1)
                            if (sourceBitrate == 0 && durationMs > 0 && sizeBytes > 0) {
                                sourceBitrate =
                                    (sizeBytes * 8 * 1000L / durationMs).toInt()
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Leave duration/bitrate unknown.
                }
            }
            retriever.release()
            return@withContext VideoProbe(
                w, h, fps.coerceIn(1f, 240f).let { if (it == 0f) 24f else it },
                durationMs, loadRotation(context, uri), sourceBitrate
            )
        } catch (e: Exception) {
            // Fall through to defaults below.
        }
    }
    return VideoProbe(
        w, h, if (fps == 0f) 24f else fps, durationMs,
        loadRotation(context, uri), sourceBitrate
    )
}

internal fun estimateBitrate(
    probe: VideoProbe,
    codec: String,
    quality: String,
    resolution: String
): Int {
    val dispW = if (probe.rotation == 90 || probe.rotation == 270) probe.height else probe.width
    val dispH = if (probe.rotation == 90 || probe.rotation == 270) probe.width else probe.height
    var outW = dispW.toFloat()
    var outH = dispH.toFloat()
    val cap = resolutionShortEdgeCap(resolution)
    if (cap != null && minOf(outW, outH) > cap) {
        val s = cap / minOf(outW, outH)
        outW *= s
        outH *= s
    }
    // When the source bitrate is known, Original copies it directly
    // and the lower qualities are fractions of it (scaled by any
    // resolution cap). Falls back to a bits-per-pixel estimate.
    if (probe.bitrate > 0) {
        val factor = when (quality) {
            "Original" -> 1f
            "High" -> 0.55f
            "Medium" -> 0.30f
            else -> 0.15f
        }
        val areaScale = (outW * outH) /
            (dispW.toFloat() * dispH.toFloat()).coerceAtLeast(1f)
        return (probe.bitrate * factor * areaScale).toInt()
            .coerceIn(500_000, 200_000_000)
    }
    val bitsPerPixel = when (quality) {
        "Original" -> 0.85f
        "High" -> 0.45f
        "Medium" -> 0.20f
        else -> 0.10f
    }
    val codecFactor = if (codec == "HEVC") 0.7f else 1f
    val raw = outW * outH * probe.fps.coerceIn(1f, 60f) * bitsPerPixel * codecFactor
    return raw.toInt().coerceIn(500_000, 200_000_000)
}

internal fun loadExportFolderUri(context: Context): Uri? =
    appPrefs(context).getString("export_folder_uri", null)?.let { Uri.parse(it) }

internal fun saveExportFolderUri(context: Context, uri: Uri?) {
    appPrefs(context).edit()
        .putString("export_folder_uri", uri?.toString())
        .apply()
}

internal fun manualQueueEnabled(context: Context): Boolean =
    appPrefs(context).getBoolean("manual_queue", false)

internal fun saveManualQueueEnabled(context: Context, enabled: Boolean) {
    appPrefs(context).edit().putBoolean("manual_queue", enabled).apply()
}

internal data class TimelineClip(
    val uri: String,
    val name: String,
    val width: Int,
    val height: Int,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val speed: Float = 1f,
    val muted: Boolean = false
)

internal fun clipsToJson(clips: List<TimelineClip>): String {
    val arr = JSONArray()
    clips.forEach { clip ->
        val o = JSONObject()
        o.put("uri", clip.uri)
        o.put("name", clip.name)
        o.put("width", clip.width)
        o.put("height", clip.height)
        o.put("trimStartMs", clip.trimStartMs)
        o.put("trimEndMs", clip.trimEndMs)
        o.put("speed", clip.speed.toDouble())
        o.put("muted", clip.muted)
        arr.put(o)
    }
    return arr.toString()
}

internal fun parseTimelineClips(json: String): List<TimelineClip> {
    if (json.isBlank()) return emptyList()
    return try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            TimelineClip(
                uri = o.optString("uri"),
                name = o.optString("name", "Video"),
                width = o.optInt("width", 0),
                height = o.optInt("height", 0),
                trimStartMs = o.optLong("trimStartMs", 0L),
                trimEndMs = o.optLong("trimEndMs", 0L),
                speed = o.optDouble("speed", 1.0).toFloat().coerceIn(0.25f, 2f),
                muted = o.optBoolean("muted", false)
            )
        }.filter { it.uri.isNotBlank() }
    } catch (e: Exception) {
        emptyList()
    }
}

internal fun loadTimelineClips(context: Context): List<TimelineClip> =
    parseTimelineClips(appPrefs(context).getString("timeline_clips_v1", "") ?: "")

internal fun saveTimelineClips(context: Context, clips: List<TimelineClip>) {
    appPrefs(context).edit()
        .putString("timeline_clips_v1", clipsToJson(clips))
        .apply()
}

internal fun loadTimelineMusicUri(context: Context): String =
    appPrefs(context).getString("timeline_music_uri", "") ?: ""

internal fun loadTimelineMusicName(context: Context): String =
    appPrefs(context).getString("timeline_music_name", "") ?: ""

internal fun saveTimelineMusic(context: Context, uri: String, name: String) {
    appPrefs(context).edit()
        .putString("timeline_music_uri", uri)
        .putString("timeline_music_name", name)
        .apply()
}

internal fun loadTimelineMusicGain(context: Context): Float =
    appPrefs(context).getFloat("timeline_music_gain", 1f).coerceIn(0f, 2f)

internal fun saveTimelineMusicGain(context: Context, gain: Float) {
    appPrefs(context).edit().putFloat("timeline_music_gain", gain).apply()
}

internal fun resolutionShortEdgeCap(label: String): Int? = when (label) {
    "1440p" -> 1440
    "1080p" -> 1080
    "720p" -> 720
    else -> null
}

/** Simple PCM gain stage (music volume / clip mute). */
private class GainAudioProcessor(
    private val gain: Float
) : androidx.media3.common.audio.BaseAudioProcessor() {
    override fun onConfigure(
        inputAudioFormat: androidx.media3.common.audio.AudioProcessor.AudioFormat
    ): androidx.media3.common.audio.AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != androidx.media3.common.C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != androidx.media3.common.C.ENCODING_PCM_FLOAT
        ) {
            throw androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException(
                inputAudioFormat
            )
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: java.nio.ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val format = inputAudioFormat
        val inputBytes = ByteArray(inputBuffer.remaining())
        inputBuffer.get(inputBytes)
        val view = java.nio.ByteBuffer.wrap(inputBytes)
            .order(java.nio.ByteOrder.nativeOrder())
        val outputBuffer = replaceOutputBuffer(inputBytes.size)
        val outView = outputBuffer.order(java.nio.ByteOrder.nativeOrder())
        if (format.encoding == androidx.media3.common.C.ENCODING_PCM_FLOAT) {
            val floats = view.asFloatBuffer()
            val outFloats = outView.asFloatBuffer()
            while (floats.hasRemaining()) {
                outFloats.put((floats.get() * gain).coerceIn(-1f, 1f))
            }
        } else {
            val shorts = view.asShortBuffer()
            val outShorts = outView.asShortBuffer()
            while (shorts.hasRemaining()) {
                val v = shorts.get() * gain
                outShorts.put(v.coerceIn(-32768f, 32767f).toInt().toShort())
            }
        }
        outputBuffer.position(inputBytes.size)
        outputBuffer.flip()
    }
}

/** Bold white caption with a soft shadow, sized to the output frame. */
private class TextCanvasOverlay(
    private val text: String,
    private val sizeScale: Float,
    private val positionIndex: Int
) : CanvasOverlay(true) {
    override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        if (w <= 0f || h <= 0f || text.isBlank()) return
        val lines = text.split("\n").filter { it.isNotBlank() }
        if (lines.isEmpty()) return
        val paint = Paint().apply {
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            setShadowLayer(
                h * 0.008f, 0f, h * 0.004f,
                android.graphics.Color.argb(170, 0, 0, 0)
            )
        }
        var textSize = w * 0.05f * sizeScale
        paint.textSize = textSize
        val maxW = w * 0.9f
        var widest = lines.maxOf { paint.measureText(it) }
        while (widest > maxW && textSize > 8f) {
            textSize *= 0.92f
            paint.textSize = textSize
            widest = lines.maxOf { paint.measureText(it) }
        }
        val fm = paint.fontMetrics
        val lineH = (fm.descent - fm.ascent) * 1.15f
        val blockH = lineH * lines.size
        var baseline = when (positionIndex) {
            0 -> h * 0.08f - fm.ascent
            1 -> (h - blockH) / 2f - fm.ascent
            else -> h * 0.92f - fm.descent - lineH * (lines.size - 1)
        }
        lines.forEach { line ->
            canvas.drawText(line, w / 2f, baseline, paint)
            baseline += lineH
        }
    }
}

/**
 * Export queue + history ("Queue & history" like the reference app).
 * One render at a time; with manual queue processing on, jobs wait
 * until Process is pressed in Export Jobs.
 */
object ExportEngine {
    val jobs = mutableStateListOf<ExportJobState>()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val snapshots = HashMap<String, GradeExportSnapshot>()
    private var appContext: Context? = null
    private var currentTask: Job? = null
    private var currentJobId: String? = null
    private var initialized = false

    fun init(context: Context) {
        appContext = context.applicationContext
        if (initialized) return
        initialized = true
        val restored = loadPersisted(context.applicationContext)
        restored.forEach { job ->
            if (job.status == ExportStatus.RENDERING) {
                job.status = ExportStatus.FAILED
                job.errorMessage = "Interrupted — tap Retry to render again."
            }
        }
        jobs.addAll(restored)
        // Resume anything left queued by a previous session (unless
        // manual queue processing is on).
        if (!manualQueueEnabled(context) && hasQueued()) {
            processQueue()
        }
    }

    fun enqueue(
        context: Context,
        videoUri: Uri,
        videoName: String,
        outputName: String,
        codec: String,
        outputProfile: String,
        quality: String,
        resolution: String,
        frameRateLabel: String,
        includeAudio: Boolean,
        bitrate: Int,
        trimStartMs: Long,
        trimEndMs: Long,
        speed: Float,
        overlayText: String,
        overlaySize: Float,
        overlayPosition: Int,
        musicUri: String = "",
        musicGain: Float = 1f,
        snapshot: GradeExportSnapshot
    ): ExportJobState {
        init(context)
        val job = ExportJobState(
            id = UUID.randomUUID().toString(),
            videoUri = videoUri.toString(),
            videoName = videoName,
            outputName = outputName,
            codec = codec,
            outputProfile = outputProfile,
            quality = quality,
            resolution = resolution,
            frameRateLabel = frameRateLabel,
            includeAudio = includeAudio,
            bitrate = bitrate,
            trimStartMs = trimStartMs,
            trimEndMs = trimEndMs,
            speed = speed.coerceIn(0.25f, 2f),
            overlayText = overlayText,
            overlaySize = overlaySize.coerceIn(0.6f, 2.5f),
            overlayPosition = overlayPosition.coerceIn(0, 2),
            createdAt = System.currentTimeMillis(),
            musicUri = musicUri,
            musicGain = musicGain.coerceIn(0f, 2f)
        )
        snapshots[job.id] = snapshot
        jobs.add(0, job)
        persist(context.applicationContext)
        AppLog.add("export queued: $outputName ($codec, $outputProfile, $resolution)")
        if (!manualQueueEnabled(context)) {
            processQueue()
        }
        return job
    }

    internal fun enqueueTimeline(
        context: Context,
        clips: List<TimelineClip>,
        codec: String,
        quality: String,
        bitrate: Int,
        musicUri: String = "",
        musicGain: Float = 1f
    ): ExportJobState {
        init(context)
        val job = ExportJobState(
            id = UUID.randomUUID().toString(),
            videoUri = clips.first().uri,
            videoName = "Timeline (${clips.size} clips)",
            outputName = "McLogsome_Timeline.mp4",
            codec = codec,
            outputProfile = "BT.709 SDR",
            quality = quality,
            resolution = "Source",
            frameRateLabel = "Source",
            includeAudio = true,
            bitrate = bitrate,
            trimStartMs = 0L,
            trimEndMs = 0L,
            speed = 1f,
            overlayText = "",
            overlaySize = 1.4f,
            overlayPosition = 1,
            createdAt = System.currentTimeMillis(),
            kind = "timeline",
            clipsJson = clipsToJson(clips),
            musicUri = musicUri,
            musicGain = musicGain.coerceIn(0f, 2f)
        )
        jobs.add(0, job)
        persist(context.applicationContext)
        AppLog.add("timeline export queued: ${clips.size} clips ($codec, $quality)")
        if (!manualQueueEnabled(context)) {
            processQueue()
        }
        return job
    }

    fun hasQueued(): Boolean = jobs.any { it.status == ExportStatus.QUEUED }

    fun processQueue() {
        val context = appContext ?: return
        if (currentTask?.isActive == true) return
        val next = jobs.firstOrNull { it.status == ExportStatus.QUEUED } ?: return
        currentJobId = next.id
        currentTask = scope.launch { renderJob(next) }
    }

    fun cancelJob(id: String) {
        val job = jobs.firstOrNull { it.id == id } ?: return
        when (job.status) {
            ExportStatus.RENDERING -> {
                if (currentJobId == id) {
                    currentTask?.cancel()
                } else {
                    job.status = ExportStatus.CANCELLED
                }
            }
            ExportStatus.QUEUED -> job.status = ExportStatus.CANCELLED
            else -> Unit
        }
        appContext?.let { persist(it) }
    }

    fun deleteJob(id: String) {
        val context = appContext
        if (currentJobId == id) currentTask?.cancel()
        snapshots.remove(id)
        jobs.removeAll { it.id == id }
        if (context != null) persist(context)
    }

    fun retryJob(id: String) {
        val context = appContext ?: return
        val job = jobs.firstOrNull { it.id == id } ?: return
        job.status = ExportStatus.QUEUED
        job.progress = 0
        job.errorMessage = null
        persist(context)
        if (!manualQueueEnabled(context)) {
            processQueue()
        }
    }

    private suspend fun renderJob(job: ExportJobState) {
        val context = appContext ?: return
        job.status = ExportStatus.RENDERING
        job.progress = 0
        job.errorMessage = null
        val temp = File(File(context.cacheDir, "exports").apply { mkdirs() }, job.id + ".mp4")
        try {
            val dest: String
            if (job.kind == "timeline") {
                dest = renderTimelineJob(job, temp)
            } else {
                val snapshot = snapshots[job.id]
                    ?: buildSnapshotFromSession(context, job)
                    ?: throw IllegalStateException("No saved grade found for this video.")
                val probe = probeVideo(context, Uri.parse(job.videoUri))
                val bitrate = if (job.bitrate > 0) {
                    job.bitrate
                } else {
                    estimateBitrate(probe, job.codec, job.quality, job.resolution)
                }
                val outFps = job.frameRateLabel.toIntOrNull()?.toFloat() ?: probe.fps
                val clipDurationMs = (if (job.trimEndMs > 0) job.trimEndMs else probe.durationMs) -
                    job.trimStartMs
                val totalFrames = ((clipDurationMs.coerceAtLeast(0) / 1000f) *
                    outFps / job.speed.coerceIn(0.25f, 2f)).toInt()
                job.framesTotal = totalFrames
                job.framesDone = 0
                job.renderFps = 0f
                val renderStartMs = System.currentTimeMillis()
                job.startedAtMs = renderStartMs
                // HDR outputs always encode HEVC Main10 (H.264 path has
                // no HDR10 profile on this pipeline).
                val hdr = isHdrProfile(job.outputProfile)
                val mime = if (hdr || job.codec == "HEVC") {
                    MimeTypes.VIDEO_H265
                } else {
                    MimeTypes.VIDEO_H264
                }
                val ok = exportVideo(
                    context, Uri.parse(job.videoUri), temp, snapshot, mime, bitrate,
                    job.frameRateLabel.toIntOrNull(), !job.includeAudio,
                    job.trimStartMs, job.trimEndMs, job.speed,
                    job.overlayText, job.overlaySize, job.overlayPosition,
                    job.musicUri, job.musicGain, job.quality, job.outputProfile
                ) { p ->
                    job.progress = p
                    if (totalFrames > 0) {
                        job.framesDone = (totalFrames * p / 100).coerceIn(0, totalFrames)
                        val elapsedSec = (System.currentTimeMillis() - renderStartMs) / 1000f
                        if (elapsedSec > 0.5f) {
                            job.renderFps = job.framesDone / elapsedSec
                        }
                    }
                }
                if (!ok) throw IllegalStateException("Encoder reported an error.")
                dest = withContext(Dispatchers.IO) {
                    copyToDestination(context, temp, job.outputName, loadExportFolderUri(context))
                }
            }
            job.destUri = dest
            job.progress = 100
            job.status = ExportStatus.DONE
        } catch (e: CancellationException) {
            job.status = ExportStatus.CANCELLED
            AppLog.add("export cancelled: ${job.outputName}")
            throw e
        } catch (e: Exception) {
            job.status = ExportStatus.FAILED
            job.errorMessage = e.message ?: "Export failed."
            Log.e("McLogsome", "export failed for ${job.outputName}", e)
            AppLog.add("export failed: ${job.outputName} (${e.message})")
        } finally {
            try {
                temp.delete()
            } catch (e: Exception) {
                // Nothing to clean.
            }
            snapshots.remove(job.id)
            if (currentJobId == job.id) currentJobId = null
            persist(context)
            // Drain the queue (manual mode: Process keeps going through
            // queued jobs one at a time).
            processQueue()
        }
    }

    private suspend fun snapshotFromSession(
        context: Context,
        session: EditSession?,
        resolutionLabel: String,
        outputOetfOverride: Float? = null
    ): GradeExportSnapshot {
        val lutData = session?.lutUri?.let { uriString ->
            withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(Uri.parse(uriString))
                        ?.use { parseCubeLutDetailed(it).first }
                } catch (e: Exception) {
                    null
                }
            }
        }
        val techLutData = session?.techLutUri?.let { uriString ->
            withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(Uri.parse(uriString))
                        ?.use { parseCubeLutDetailed(it).first }
                } catch (e: Exception) {
                    null
                }
            }
        }
        val cg = session?.colorGrade ?: ColorGradeState()
        val crop = session?.crop ?: CropState()
        val hsl = session?.hsl ?: HslAdjustments()
        return GradeExportSnapshot(
            uniforms = (session?.grade ?: GradeState()).toUniforms(),
            curveBytes = buildCurveTextureBytes(session?.curves ?: defaultCurves()),
            lutData = lutData,
            techLutData = techLutData,
            techIntensity = ((session?.techIntensity ?: 100f) / 100f).coerceIn(0f, 1f),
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
            shortEdgeCap = resolutionShortEdgeCap(resolutionLabel),
            outputOetf = outputOetfOverride
                ?: outputOetfForProfile(session?.output ?: "BT.709 SDR")
        )
    }

    private suspend fun buildSnapshotFromSession(
        context: Context,
        job: ExportJobState
    ): GradeExportSnapshot? {
        val session = loadSession(context, job.videoUri) ?: return null
        return snapshotFromSession(context, session, job.resolution)
    }

    private fun buildEffects(
        snapshot: GradeExportSnapshot,
        overlayText: String,
        overlaySize: Float,
        overlayPosition: Int,
        speed: Float,
        audioGain: Float = 1f
    ): Effects {
        val videoEffects = mutableListOf<androidx.media3.common.Effect>(
            GradeExportEffect(snapshot)
        )
        if (overlayText.isNotBlank()) {
            videoEffects.add(
                OverlayEffect(
                    listOf(TextCanvasOverlay(overlayText, overlaySize, overlayPosition))
                )
            )
        }
        val audioProcessors = mutableListOf<androidx.media3.common.audio.AudioProcessor>()
        if (audioGain != 1f) {
            audioProcessors.add(GainAudioProcessor(audioGain.coerceIn(0f, 2f)))
        }
        return if (speed < 0.99f || speed > 1.01f) {
            val speedProvider = object : androidx.media3.common.audio.SpeedProvider {
                override fun getSpeed(presentationTimeUs: Long): Float = speed
                override fun getNextSpeedChangeTimeUs(
                    presentationTimeUs: Long
                ): Long = Long.MAX_VALUE / 4
            }
            val speedPair = Effects.createExperimentalSpeedChangingEffect(speedProvider)
            Effects(
                audioProcessors + speedPair.first,
                videoEffects + speedPair.second
            )
        } else {
            Effects(audioProcessors, videoEffects)
        }
    }

    private suspend fun renderTimelineJob(job: ExportJobState, temp: File): String {
        val context = appContext ?: throw IllegalStateException("Export engine not ready.")
        val clips = parseTimelineClips(job.clipsJson)
        if (clips.isEmpty()) throw IllegalStateException("Timeline is empty.")
        val items = clips.map { clip ->
            val session = loadSession(context, clip.uri)
            // Timeline exports are always SDR (job outputProfile forced).
            val snapshot = snapshotFromSession(context, session, "Source", 0f)
            val mediaBuilder = MediaItem.Builder().setUri(Uri.parse(clip.uri))
            val trimStart = clip.trimStartMs
            val trimEnd = clip.trimEndMs
            if (trimStart > 0 || trimEnd > 0) {
                val clipBuilder = MediaItem.ClippingConfiguration.Builder()
                if (trimStart > 0) clipBuilder.setStartPositionUs(trimStart * 1000L)
                if (trimEnd > 0) clipBuilder.setEndPositionUs(trimEnd * 1000L)
                mediaBuilder.setClippingConfiguration(clipBuilder.build())
            }
            val item = EditedMediaItem.Builder(mediaBuilder.build())
                .setEffects(
                    buildEffects(
                        snapshot,
                        session?.overlayText ?: "",
                        session?.overlaySize ?: 1.4f,
                        session?.overlayPosition ?: 1,
                        clip.speed,
                        audioGain = if (clip.muted) 0f else 1f
                    )
                )
                .build()
            item
        }
        val sequences = mutableListOf(EditedMediaItemSequence(items))
        if (job.musicUri.isNotBlank()) {
            val musicItem = EditedMediaItem.Builder(
                MediaItem.Builder().setUri(Uri.parse(job.musicUri)).build()
            ).setEffects(
                Effects(
                    listOf(GainAudioProcessor(job.musicGain.coerceIn(0f, 2f))),
                    emptyList()
                )
            ).build()
            sequences.add(EditedMediaItemSequence(listOf(musicItem), true))
        }
        val composition = Composition.Builder(sequences).build()
        var totalFrames = 0
        var bitrate = job.bitrate
        var firstProbe: VideoProbe? = null
        for (clip in clips) {
            val probe = probeVideo(context, Uri.parse(clip.uri))
            if (firstProbe == null) firstProbe = probe
            val clipDurMs = ((if (clip.trimEndMs > 0) clip.trimEndMs else probe.durationMs) -
                clip.trimStartMs).coerceAtLeast(0)
            val clipSpeed = clip.speed.coerceIn(0.25f, 2f)
            totalFrames += ((clipDurMs / 1000f) * probe.fps / clipSpeed).toInt()
        }
        if (bitrate <= 0 && firstProbe != null) {
            bitrate = estimateBitrate(firstProbe, job.codec, job.quality, "Source")
        }
        job.framesTotal = totalFrames
        job.framesDone = 0
        job.renderFps = 0f
        val renderStartMs = System.currentTimeMillis()
        job.startedAtMs = renderStartMs
        val mime = if (job.codec == "HEVC") MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264
        val ok = runTransformerExport(context, mime, bitrate, { p ->
            job.progress = p
            if (totalFrames > 0) {
                job.framesDone = (totalFrames * p / 100).coerceIn(0, totalFrames)
                val elapsedSec = (System.currentTimeMillis() - renderStartMs) / 1000f
                if (elapsedSec > 0.5f) job.renderFps = job.framesDone / elapsedSec
            }
        }, starter = { it.start(composition, temp.absolutePath) },
            bitrateMode = if (job.quality == "Original" || job.quality == "High") {
                android.media.MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR
            } else {
                android.media.MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR
            })
        if (!ok) throw IllegalStateException("Timeline encoder reported an error.")
        return withContext(Dispatchers.IO) {
            copyToDestination(context, temp, job.outputName, loadExportFolderUri(context))
        }
    }

    private suspend fun exportVideo(
        context: Context,
        uri: Uri,
        output: File,
        snapshot: GradeExportSnapshot,
        videoMime: String,
        bitrate: Int,
        frameRate: Int?,
        removeAudio: Boolean,
        clipStartMs: Long,
        clipEndMs: Long,
        speed: Float,
        overlayText: String,
        overlaySize: Float,
        overlayPosition: Int,
        musicUri: String,
        musicGain: Float,
        qualityLabel: String,
        outputProfile: String = "BT.709 SDR",
        onProgress: (Int) -> Unit
    ): Boolean {
        if (output.exists()) output.delete()
        val mediaItemBuilder = MediaItem.Builder().setUri(uri)
        if (clipStartMs > 0 || clipEndMs > 0) {
            val clipBuilder = MediaItem.ClippingConfiguration.Builder()
            if (clipStartMs > 0) {
                clipBuilder.setStartPositionUs(clipStartMs * 1000L)
            }
            if (clipEndMs > 0) {
                clipBuilder.setEndPositionUs(clipEndMs * 1000L)
            }
            mediaItemBuilder.setClippingConfiguration(clipBuilder.build())
        }
        val mediaItem = mediaItemBuilder.build()
        val effects = buildEffects(
            snapshot, overlayText, overlaySize, overlayPosition, speed
        )
        val itemBuilder = EditedMediaItem.Builder(mediaItem)
            .setEffects(effects)
            .setRemoveAudio(removeAudio)
        if (frameRate != null && frameRate > 0) {
            itemBuilder.setFrameRate(frameRate)
        }
        val item = itemBuilder.build()
        val starter: (Transformer) -> Unit
        if (musicUri.isNotBlank()) {
            val musicItem = EditedMediaItem.Builder(
                MediaItem.Builder().setUri(Uri.parse(musicUri)).build()
            ).setEffects(
                Effects(
                    listOf(GainAudioProcessor(musicGain.coerceIn(0f, 2f))),
                    emptyList()
                )
            ).build()
            val compositionBuilder = Composition.Builder(
                mutableListOf(
                    EditedMediaItemSequence(listOf(item)),
                    EditedMediaItemSequence(listOf(musicItem), true)
                )
            )
            if (isHdrProfile(outputProfile)) {
                compositionBuilder.setHdrMode(Composition.HDR_MODE_KEEP_HDR)
            }
            val composition = compositionBuilder.build()
            starter = { transformer: Transformer ->
                transformer.start(composition, output.absolutePath)
            }
        } else if (isHdrProfile(outputProfile)) {
            val composition = Composition.Builder(
                listOf(EditedMediaItemSequence(listOf(item)))
            ).setHdrMode(Composition.HDR_MODE_KEEP_HDR).build()
            starter = { transformer: Transformer ->
                transformer.start(composition, output.absolutePath)
            }
        } else {
            starter = { transformer: Transformer ->
                transformer.start(item, output.absolutePath)
            }
        }
        val bitrateMode = if (qualityLabel == "Original" || qualityLabel == "High") {
            android.media.MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR
        } else {
            android.media.MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR
        }
        return runTransformerExport(
            context, videoMime, bitrate, onProgress, starter, bitrateMode,
            hdrProfile = if (isHdrProfile(outputProfile)) outputProfile else null,
            hdrColorInfo = hdrColorInfoForProfile(outputProfile)
        )
    }

    private suspend fun runTransformerExport(
        context: Context,
        videoMime: String,
        bitrate: Int,
        onProgress: (Int) -> Unit,
        starter: (Transformer) -> Unit,
        bitrateMode: Int = android.media.MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR,
        hdrProfile: String? = null,
        hdrColorInfo: ColorInfo? = null
    ): Boolean = suspendCancellableCoroutine { cont ->
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        val settingsBuilder = VideoEncoderSettings.Builder()
            .setBitrate(bitrate)
            .setBitrateMode(bitrateMode)
            .setiFrameIntervalSeconds(1f)
        if (hdrProfile != null) {
            // 10-bit HEVC Main10 for both flavours. (Main10HDR10 selects
            // Qualcomm's .hdr encoder variant whose size range caps
            // height ~2176 and silently downscales open-gate sources;
            // plain Main10 + PQ/HLG ColorInfo tags correctly at full
            // resolution.) Level 5.1 covers 4K-class sources at <=60fps.
            val profile =
                android.media.MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10
            settingsBuilder.setEncodingProfileLevel(
                profile,
                android.media.MediaCodecInfo.CodecProfileLevel.HEVCMainTierLevel51
            )
            AppLog.add("HDR encode requested: $hdrProfile")
        }
        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(settingsBuilder.build())
            .build()
        val effectiveEncoderFactory = if (hdrColorInfo != null) {
            val plainEncoder = findPlainHevcEncoderName()
            if (plainEncoder != null) {
                DirectHdrEncoderFactory(
                    context, hdrColorInfo, bitrate, bitrateMode,
                    plainEncoder, encoderFactory
                )
            } else {
                HdrTaggingEncoderFactory(encoderFactory, hdrColorInfo)
            }
        } else {
            encoderFactory
        }
        val transformerBuilder = Transformer.Builder(context)
            .setVideoMimeType(videoMime)
            .setEncoderFactory(effectiveEncoderFactory)
        // NOTE: no frame-processor factory here — overriding the
        // processor output ColorInfo makes Media3 linearize textures
        // before effects (working space), which double-gammas the
        // grade shader. The encoder factory below is the only tagger:
        // processor stays on the SDR path, shader applies the OETF,
        // and the encoder MediaFormat carries BT.2020/HDR.
        if (hdrColorInfo != null) {
            AppLog.add("HDR pipeline: encoder ColorInfo override")
        }
        val transformer = transformerBuilder
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, result: ExportResult) {
                    if (cont.isActive) cont.resume(true)
                }

                override fun onError(
                    composition: Composition,
                    result: ExportResult,
                    exception: ExportException
                ) {
                    Log.e("McLogsome", "export failed", exception)
                    AppLog.add(
                        "export failed: ${exception.errorCodeName}: ${exception.message}"
                    )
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
        starter(transformer)
    }

    private fun copyToDestination(
        context: Context,
        temp: File,
        fileName: String,
        treeUri: Uri?
    ): String {
        val resolver = context.contentResolver
        if (treeUri != null) {
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            val docUri = DocumentsContract.createDocument(
                resolver, parentDocUri, "video/mp4", fileName
            ) ?: throw IllegalStateException("Could not create the file in the chosen folder.")
            resolver.openOutputStream(docUri, "w")?.use { out ->
                temp.inputStream().use { it.copyTo(out) }
            } ?: throw IllegalStateException("Could not open the destination file.")
            return docUri.toString()
        }
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_MOVIES + "/McLogsome"
                )
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create the export in Movies.")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    temp.inputStream().use { it.copyTo(out) }
                } ?: throw IllegalStateException("Could not open the destination file.")
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return uri.toString()
        }
        val dir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_MOVIES),
            "McLogsome"
        ).apply { mkdirs() }
        val dest = File(dir, fileName)
        temp.copyTo(dest, overwrite = true)
        return "file://${dest.absolutePath}"
    }

    private fun persist(context: Context) {
        val arr = JSONArray()
        jobs.forEach { job ->
            val o = JSONObject()
            o.put("id", job.id)
            o.put("videoUri", job.videoUri)
            o.put("videoName", job.videoName)
            o.put("outputName", job.outputName)
            o.put("codec", job.codec)
            o.put("outputProfile", job.outputProfile)
            o.put("quality", job.quality)
            o.put("resolution", job.resolution)
            o.put("frameRateLabel", job.frameRateLabel)
            o.put("includeAudio", job.includeAudio)
            o.put("bitrate", job.bitrate)
            o.put("trimStartMs", job.trimStartMs)
            o.put("trimEndMs", job.trimEndMs)
            o.put("speed", job.speed.toDouble())
            o.put("overlayText", job.overlayText)
            o.put("overlaySize", job.overlaySize.toDouble())
            o.put("overlayPosition", job.overlayPosition)
            o.put("kind", job.kind)
            o.put("clipsJson", job.clipsJson)
            o.put("musicUri", job.musicUri)
            o.put("musicGain", job.musicGain.toDouble())
            o.put("createdAt", job.createdAt)
            o.put("status", job.status.name)
            o.put("progress", job.progress)
            o.put("destUri", job.destUri ?: "")
            o.put("error", job.errorMessage ?: "")
            arr.put(o)
        }
        // Keep the most recent 30 entries (list is newest-first).
        val trimmed = JSONArray()
        val keepTo = minOf(30, arr.length())
        for (i in 0 until keepTo) trimmed.put(arr.get(i))
        appPrefs(context).edit().putString("export_jobs_v1", trimmed.toString()).apply()
    }

    private fun loadPersisted(context: Context): List<ExportJobState> {
        val raw = appPrefs(context).getString("export_jobs_v1", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ExportJobState(
                    id = o.optString("id"),
                    videoUri = o.optString("videoUri"),
                    videoName = o.optString("videoName"),
                    outputName = o.optString("outputName"),
                    codec = o.optString("codec", "H.264"),
                    outputProfile = o.optString("outputProfile", "BT.709 SDR"),
                    quality = o.optString("quality", "High"),
                    resolution = o.optString("resolution", "Source"),
                    frameRateLabel = o.optString("frameRateLabel", "Source"),
                    includeAudio = o.optBoolean("includeAudio", true),
                    bitrate = o.optInt("bitrate", 0),
                    trimStartMs = o.optLong("trimStartMs", 0L),
                    trimEndMs = o.optLong("trimEndMs", 0L),
                    speed = o.optDouble("speed", 1.0).toFloat().coerceIn(0.25f, 2f),
                    overlayText = o.optString("overlayText", ""),
                    overlaySize = o.optDouble("overlaySize", 1.4).toFloat()
                        .coerceIn(0.6f, 2.5f),
                    overlayPosition = o.optInt("overlayPosition", 1).coerceIn(0, 2),
                    createdAt = o.optLong("createdAt", 0L),
                    kind = o.optString("kind", "single"),
                    clipsJson = o.optString("clipsJson", ""),
                    musicUri = o.optString("musicUri", ""),
                    musicGain = o.optDouble("musicGain", 1.0).toFloat().coerceIn(0f, 2f)
                ).apply {
                    status = runCatching {
                        ExportStatus.valueOf(o.optString("status", "QUEUED"))
                    }.getOrDefault(ExportStatus.QUEUED)
                    progress = o.optInt("progress", 0)
                    destUri = o.optString("destUri").ifEmpty { null }
                    errorMessage = o.optString("error").ifEmpty { null }
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
