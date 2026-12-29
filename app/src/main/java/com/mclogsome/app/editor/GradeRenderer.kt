package com.mclogsome.app.editor

import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Surface
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * OpenGL ES 3.0 renderer: ExoPlayer decodes into [surface] (a SurfaceTexture
 * wrapping an external-OES texture), and every frame the video is sampled and
 * graded through the shader chain before being drawn to the GLSurfaceView.
 *
 * Denoise runs first, then exposure/WB, the 3D LUT, tone controls, curves,
 * saturation/vibrance, detail (clarity/sharpness) and finally fade/vignette.
 */
class GradeRenderer(
    private val onSurfaceReady: (Surface) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile
    var uniforms: GradeUniforms = GradeUniforms()

    @Volatile
    var rotationDegrees: Int = 0

    @Volatile
    var frameWidth: Int = 1920

    @Volatile
    var frameHeight: Int = 1080

    @Volatile
    var hslHue = FloatArray(8)

    @Volatile
    var hslSat = FloatArray(8)

    @Volatile
    var hslLum = FloatArray(8)

    @Volatile
    var cropZoom: Float = 1f

    @Volatile
    var cropPanX: Float = 0f

    @Volatile
    var cropPanY: Float = 0f

    @Volatile
    var cropFit: Float = 0f

    /** When true, the shader outputs the untouched decoded frame. */
    @Volatile
    var bypassGrade: Boolean = false

    /** Technical (conversion) LUT applied before the creative LUT. */
    @Volatile
    var techLutData: LutData? = null

    @Volatile
    private var techLutDirty: Boolean = false

    @Volatile
    var techIntensity: Float = 1f

    /**
     * When false, the previous program is deleted before recompiling on
     * surface recreation instead of being left for the driver to cache.
     */
    @Volatile
    var shaderCacheEnabled: Boolean = true

    /** Color-grading wheel tints (RGB, premultiplied by saturation 0..1). */
    @Volatile
    var tintShadow = FloatArray(3)

    @Volatile
    var tintMid = FloatArray(3)

    @Volatile
    var tintHigh = FloatArray(3)

    @Volatile
    var gradeLumShadow: Float = 0f

    @Volatile
    var gradeLumMid: Float = 0f

    @Volatile
    var gradeLumHigh: Float = 0f

    /** Display-space source aspect (width/height after rotation swap). */
    @Volatile
    var imageAspect: Float = 1.333f

    private var boxWidth: Int = 1
    private var boxHeight: Int = 1

    /** Preview denoise quality scaler (0.55 while playing, 1 paused). */
    @Volatile
    var previewDenoiseScale: Float = 1f

    /** While playing, the grade renders at 0.75x and blits up (DRS). */
    @Volatile
    var previewPlaying: Boolean = false

    /** Called (on any thread) whenever a decoded frame is available. */
    @Volatile
    var onFrameAvailable: (() -> Unit)? = null

    @Volatile
    private var curveBytes: ByteArray? = null

    @Volatile
    private var curveDirty: Boolean = false

    @Volatile
    private var lutData: LutData? = null

    @Volatile
    private var lutDirty: Boolean = false

    private val mainHandler = Handler(Looper.getMainLooper())

    private var surfaceTexture: SurfaceTexture? = null
    private var surface: Surface? = null
    private var program: Int = 0
    private var vao: Int = 0
    private val videoTextureId = IntArray(1)
    private val lutTextureId = IntArray(1)
    private val curveTextureId = IntArray(1)
    private val techLutTextureId = IntArray(1)
    private val prevTextureId = IntArray(1)
    private val prevFboId = IntArray(1)
    private val gradeTextureId = IntArray(1)
    private val gradeFboId = IntArray(1)
    private var blitProgram: Int = 0
    private var gradeW: Int = 0
    private var gradeH: Int = 0
    private var copyProgram: Int = 0
    private var prevWidth: Int = 0
    private var prevHeight: Int = 0
    private var hasPrevFrame: Boolean = false
    private var hasLut: Boolean = false
    private var hasTechLut: Boolean = false
    private val transformMatrix = FloatArray(16)

    /** Drop the temporal-denoise previous frame (e.g. after a seek). */
    fun invalidatePrev() {
        hasPrevFrame = false
    }

    fun setCurves(bytes: ByteArray) {
        curveBytes = bytes
        curveDirty = true
    }

    fun setLut(data: LutData?) {
        lutData = data
        lutDirty = true
    }

    fun setTechLut(data: LutData?) {
        techLutData = data
        techLutDirty = true
    }

    fun release() {
        try {
            surface?.release()
        } catch (e: Exception) {
            // Already released.
        }
        surface = null
        try {
            surfaceTexture?.release()
        } catch (e: Exception) {
            // Already released.
        }
        surfaceTexture = null
        hasPrevFrame = false
        try {
            if (copyProgram != 0) {
                GLES20.glDeleteProgram(copyProgram)
                copyProgram = 0
            }
            if (prevTextureId[0] != 0) {
                GLES20.glDeleteTextures(1, prevTextureId, 0)
                prevTextureId[0] = 0
            }
            if (prevFboId[0] != 0) {
                GLES20.glDeleteFramebuffers(1, prevFboId, 0)
                prevFboId[0] = 0
            }
            if (blitProgram != 0) {
                GLES20.glDeleteProgram(blitProgram)
                blitProgram = 0
            }
            if (gradeTextureId[0] != 0) {
                GLES20.glDeleteTextures(1, gradeTextureId, 0)
                gradeTextureId[0] = 0
            }
            if (gradeFboId[0] != 0) {
                GLES20.glDeleteFramebuffers(1, gradeFboId, 0)
                gradeFboId[0] = 0
            }
            gradeW = 0
            gradeH = 0
        } catch (e: Exception) {
            // GL context may already be gone.
        }
        prevWidth = 0
        prevHeight = 0
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        // Release any previous producer surface before creating a new one,
        // so the decoder never targets a stale generation.
        release()
        if (!shaderCacheEnabled && program != 0) {
            GLES20.glDeleteProgram(program)
            program = 0
        }
        program = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        if (program == 0) {
            Log.e(TAG, "Shader program failed to build; preview will stay black")
            return
        }

        val positions: FloatBuffer = ByteBuffer
            .allocateDirect(FULLSCREEN_QUAD.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(FULLSCREEN_QUAD)
                position(0)
            }

        val vaoIds = IntArray(1)
        GLES30.glGenVertexArrays(1, vaoIds, 0)
        vao = vaoIds[0]
        GLES30.glBindVertexArray(vao)

        val vboIds = IntArray(1)
        GLES30.glGenBuffers(1, vboIds, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboIds[0])
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            positions.capacity() * 4,
            positions,
            GLES20.GL_STATIC_DRAW
        )
        GLES20.glEnableVertexAttribArray(0)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, 0)

        val textureIds = IntArray(4)
        GLES20.glGenTextures(4, textureIds, 0)
        videoTextureId[0] = textureIds[0]
        lutTextureId[0] = textureIds[1]
        curveTextureId[0] = textureIds[2]
        techLutTextureId[0] = textureIds[3]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, videoTextureId[0])
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_MIN_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_MAG_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_WRAP_S,
            GLES20.GL_CLAMP_TO_EDGE
        )
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_WRAP_T,
            GLES20.GL_CLAMP_TO_EDGE
        )

        // Previous-frame store for temporal denoise (display-oriented
        // copy of the raw input, refreshed after every graded draw).
        GLES20.glGenTextures(1, prevTextureId, 0)
        GLES20.glGenFramebuffers(1, prevFboId, 0)
        copyProgram = buildProgram(VERTEX_SHADER, COPY_FRAGMENT_SHADER)
        GLES20.glGenTextures(1, gradeTextureId, 0)
        GLES20.glGenFramebuffers(1, gradeFboId, 0)
        blitProgram = buildProgram(VERTEX_SHADER, BLIT_FRAGMENT_SHADER)
        gradeW = 0
        gradeH = 0
        prevWidth = 0
        prevHeight = 0
        hasPrevFrame = false

        val st = SurfaceTexture(videoTextureId[0])
        surfaceTexture = st
        st.setOnFrameAvailableListener(
            {
                // Signal only: updateTexImage() must run on the GL thread
                // inside onDrawFrame, never here on the main thread.
                framePending = true
                onFrameAvailable?.invoke()
            },
            mainHandler
        )
        val newSurface = Surface(st)
        surface = newSurface
        mainHandler.post { onSurfaceReady(newSurface) }
    }

    @Volatile
    private var framePending: Boolean = false

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        boxWidth = width
        boxHeight = height
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (program == 0) return
        val st = surfaceTexture ?: return

        if (curveDirty) {
            uploadCurveTexture()
            curveDirty = false
        }
        if (lutDirty) {
            hasLut = uploadLutTexture(lutTextureId[0], lutData)
            lutDirty = false
        }
        if (techLutDirty) {
            hasTechLut = uploadLutTexture(techLutTextureId[0], techLutData)
            techLutDirty = false
        }

        if (framePending) {
            // The frame-available listener (main thread) already called
            // updateTexImage; calling again is harmless and keeps the
            // transform matrix fresh for this draw.
            st.updateTexImage()
            framePending = false
        }
        st.getTransformMatrix(transformMatrix)

        val u = uniforms
        // DRS disabled: preview always renders at full box resolution
        // (maximum quality at all times; the FBO/blit path above stays
        // dormant for a possible future re-enable).
        val useDrs = false
        val renderW = if (useDrs) (boxWidth * 0.75f).toInt().coerceAtLeast(320) else boxWidth
        val renderH = if (useDrs) (boxHeight * 0.75f).toInt().coerceAtLeast(240) else boxHeight
        if (useDrs && (renderW != gradeW || renderH != gradeH)) {
            allocateGradeTexture(renderW, renderH)
        }
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_BLEND)
        if (useDrs && gradeFboId[0] != 0 && gradeW > 0) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, gradeFboId[0])
            GLES20.glViewport(0, 0, gradeW, gradeH)
        }
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        GLES20.glUseProgram(program)
        GLES30.glBindVertexArray(vao)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, videoTextureId[0])
        uniform1i("uTexture", 0)
        uniformMatrix4("uTexMatrix", transformMatrix)

        val texelX = if (frameWidth > 0) 1f / frameWidth else 1f / 1920f
        val texelY = if (frameHeight > 0) 1f / frameHeight else 1f / 1080f
        uniform2f("uTexel", texelX, texelY)

        val swapped = rotationDegrees == 90 || rotationDegrees == 270
        val dispW = if (swapped) frameHeight else frameWidth
        val dispH = if (swapped) frameWidth else frameHeight
        if (copyProgram != 0 && dispW > 0 && dispH > 0 &&
            (dispW != prevWidth || dispH != prevHeight)
        ) {
            allocatePrevTexture(dispW, dispH)
        }
        val hadPrev = hasPrevFrame && copyProgram != 0 && prevWidth > 0

        val rotStep = when (((rotationDegrees % 360) + 360) % 360) {
            90 -> 1
            180 -> 2
            270 -> 3
            else -> 0
        }
        uniform1i("uRotStep", rotStep)

        uniform1f("uExposure", u.exposure)
        uniform1f("uContrast", u.contrast)
        uniform1f("uMidtones", u.midtones)
        uniform1f("uPivot", 0.5f + u.pivot / 100f)
        uniform1f("uHlCompression", u.hlCompression)
        uniform1f("uHighlights", u.highlights)
        uniform1f("uShadows", u.shadows)
        uniform1f("uWhites", u.whites)
        uniform1f("uBlacks", u.blacks)
        uniform1f("uTemperature", u.temperature)
        uniform1f("uTint", u.tint)
        uniform1f("uSaturation", u.saturation)
        uniform1f("uVibrance", u.vibrance)
        uniform1f("uDenoise", u.denoise)
        uniform1f("uColorDenoise", u.colorDenoise)
        uniform1f("uDenoiseScale", 1f)
        uniform1f("uDenoiseQuality", u.denoiseQuality)
        uniform1f("uOutputOetf", 0f)
        uniform1f("uRotateUv", 0f)
        uniform1f("uSharpness", u.sharpness)
        uniform1f("uClarity", u.clarity)
        uniform1f("uVignette", u.vignette)
        uniform1f("uHueShift", u.hueShift)
        uniform1f("uTextureAmt", u.texture)
        uniform1f("uDehaze", u.dehaze)
        uniform1f("uGrain", u.grain)
        uniform1f("uGrainSize", u.grainSize)
        uniform1f("uGrainRoughness", u.grainRoughness)
        uniform1f("uBloom", u.bloom)
        uniform1f("uBloomTemp", u.bloomTemp)
        uniform1f("uFlare", u.flare)
        uniform1f("uFlareLength", u.flareLength)
        uniform1f("uFlareSoftness", u.flareSoftness)
        uniform1f("uFlareSharpness", u.flareSharpness)
        uniform1f("uFlareTemp", u.flareTemp)
        uniform1f(
            "uDenoiseRadius",
            (frameWidth.toFloat() / 560f).coerceIn(1f, 6f)
        )
        uniform1f(
            "uDownscale",
            frameWidth.toFloat() /
                (if (useDrs && gradeW > 0) gradeW else boxWidth).coerceAtLeast(1)
                    .toFloat()
        )
        uniform3f("uTintShadow", tintShadow)
        uniform3f("uTintMid", tintMid)
        uniform3f("uTintHigh", tintHigh)
        uniform1f("uGradeLumShadow", gradeLumShadow)
        uniform1f("uGradeLumMid", gradeLumMid)
        uniform1f("uGradeLumHigh", gradeLumHigh)
        uniform1f("uChroma", u.chroma)
        uniform1f("uBlurFx", u.blurFx)
        uniform1f("uTime", (System.nanoTime() / 1_000_000_000f))
        uniform1f("uCropZoom", cropZoom)
        uniform2f("uCropPan", cropPanX, cropPanY)
        uniform1f("uCropFit", cropFit)
        uniform1f("uBypass", if (bypassGrade) 1f else 0f)
        uniform1f("uImgAspect", imageAspect)
        uniform1f(
            "uBoxAspect",
            if (useDrs && gradeH > 0) {
                gradeW.toFloat() / gradeH
            } else if (boxHeight > 0) {
                boxWidth.toFloat() / boxHeight
            } else {
                1f
            }
        )
        uniformArray1f("uHslHue", hslHue)
        uniformArray1f("uHslSat", hslSat)
        uniformArray1f("uHslLum", hslLum)
        uniform1f("uLutIntensity", u.lutIntensity)
        uniform1f("uHasTech", if (hasTechLut) 1f else 0f)
        uniform1f("uTechIntensity", techIntensity)
        uniform1f("uHasLut", if (hasLut) 1f else 0f)
        uniform1f("uHasPrev", if (hadPrev) 1f else 0f)
        uniform2f(
            "uPrevTexel",
            if (prevWidth > 0) 1f / prevWidth else 0f,
            if (prevHeight > 0) 1f / prevHeight else 0f
        )

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES30.GL_TEXTURE_3D, lutTextureId[0])
        uniform1i("uLut", 1)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, curveTextureId[0])
        uniform1i("uCurve", 2)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE3)
        GLES20.glBindTexture(GLES30.GL_TEXTURE_3D, techLutTextureId[0])
        uniform1i("uTechLut", 3)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE4)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, prevTextureId[0])
        uniform1i("uPrevTex", 4)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glBindVertexArray(0)

        // Refresh the previous-frame store with this frame's raw input
        // (display-oriented, same transform the grade pass samples).
        if (copyProgram != 0 && prevWidth > 0 && prevFboId[0] != 0 &&
            (u.denoise > 0.5f || u.colorDenoise > 0.5f)
        ) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, prevFboId[0])
            GLES20.glViewport(0, 0, prevWidth, prevHeight)
            GLES20.glUseProgram(copyProgram)
            GLES30.glBindVertexArray(vao)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, videoTextureId[0])
            val texLoc = GLES20.glGetUniformLocation(copyProgram, "uTexture")
            if (texLoc >= 0) GLES20.glUniform1i(texLoc, 0)
            val matLoc = GLES20.glGetUniformLocation(copyProgram, "uTexMatrix")
            if (matLoc >= 0) {
                GLES20.glUniformMatrix4fv(matLoc, 1, false, transformMatrix, 0)
            }
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES30.glBindVertexArray(0)
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
            GLES20.glViewport(0, 0, boxWidth, boxHeight)
            hasPrevFrame = true
        }

        if (useDrs && gradeTextureId[0] != 0 && gradeW > 0) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
            GLES20.glViewport(0, 0, boxWidth, boxHeight)
            GLES20.glUseProgram(blitProgram)
            GLES30.glBindVertexArray(vao)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, gradeTextureId[0])
            val texLoc = GLES20.glGetUniformLocation(blitProgram, "uTexture")
            if (texLoc >= 0) GLES20.glUniform1i(texLoc, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES30.glBindVertexArray(0)
        }
    }

    private fun allocateGradeTexture(width: Int, height: Int) {
        if (gradeTextureId[0] == 0 || gradeFboId[0] == 0) return
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, gradeTextureId[0])
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MIN_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MAG_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_WRAP_S,
            GLES20.GL_CLAMP_TO_EDGE
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_WRAP_T,
            GLES20.GL_CLAMP_TO_EDGE
        )
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D,
            0,
            GLES30.GL_RGBA8,
            width,
            height,
            0,
            GLES20.GL_RGBA,
            GLES20.GL_UNSIGNED_BYTE,
            null
        )
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, gradeFboId[0])
        GLES20.glFramebufferTexture2D(
            GLES20.GL_FRAMEBUFFER,
            GLES20.GL_COLOR_ATTACHMENT0,
            GLES20.GL_TEXTURE_2D,
            gradeTextureId[0],
            0
        )
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        gradeW = width
        gradeH = height
    }

    private fun allocatePrevTexture(width: Int, height: Int) {
        if (prevTextureId[0] == 0 || prevFboId[0] == 0) return
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, prevTextureId[0])
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MIN_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MAG_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_WRAP_S,
            GLES20.GL_CLAMP_TO_EDGE
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_WRAP_T,
            GLES20.GL_CLAMP_TO_EDGE
        )
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D,
            0,
            GLES30.GL_RGBA8,
            width,
            height,
            0,
            GLES20.GL_RGBA,
            GLES20.GL_UNSIGNED_BYTE,
            null
        )
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, prevFboId[0])
        GLES20.glFramebufferTexture2D(
            GLES20.GL_FRAMEBUFFER,
            GLES20.GL_COLOR_ATTACHMENT0,
            GLES20.GL_TEXTURE_2D,
            prevTextureId[0],
            0
        )
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        prevWidth = width
        prevHeight = height
        hasPrevFrame = false
    }

    private fun uploadCurveTexture() {
        val bytes = curveBytes ?: return
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, curveTextureId[0])
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MIN_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MAG_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_WRAP_S,
            GLES20.GL_CLAMP_TO_EDGE
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_WRAP_T,
            GLES20.GL_CLAMP_TO_EDGE
        )
        val buffer = ByteBuffer.wrap(bytes)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D,
            0,
            GLES30.GL_RGBA8,
            256,
            1,
            0,
            GLES20.GL_RGBA,
            GLES20.GL_UNSIGNED_BYTE,
            buffer
        )
    }

    private fun uploadLutTexture(texId: Int, data: LutData?): Boolean {
        if (data == null) {
            return false
        }
        val bytes = ByteArray(data.rgb.size / 3 * 4)
        for (i in data.rgb.indices step 3) {
            val o = i / 3 * 4
            bytes[o] = (data.rgb[i].coerceIn(0f, 1f) * 255f + 0.5f).toInt().toByte()
            bytes[o + 1] = (data.rgb[i + 1].coerceIn(0f, 1f) * 255f + 0.5f).toInt().toByte()
            bytes[o + 2] = (data.rgb[i + 2].coerceIn(0f, 1f) * 255f + 0.5f).toInt().toByte()
            bytes[o + 3] = 255.toByte()
        }
        GLES20.glBindTexture(GLES30.GL_TEXTURE_3D, texId)
        GLES20.glTexParameteri(
            GLES30.GL_TEXTURE_3D,
            GLES20.GL_TEXTURE_MIN_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES30.GL_TEXTURE_3D,
            GLES20.GL_TEXTURE_MAG_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES30.GL_TEXTURE_3D,
            GLES20.GL_TEXTURE_WRAP_S,
            GLES20.GL_CLAMP_TO_EDGE
        )
        GLES20.glTexParameteri(
            GLES30.GL_TEXTURE_3D,
            GLES20.GL_TEXTURE_WRAP_T,
            GLES30.GL_CLAMP_TO_EDGE
        )
        GLES20.glTexParameteri(
            GLES30.GL_TEXTURE_3D,
            0x8072, // GL_TEXTURE_WRAP_R (not exposed in the GLES20/GLES30 stubs)
            GLES30.GL_CLAMP_TO_EDGE
        )
        val buffer = ByteBuffer.wrap(bytes)
        GLES30.glTexImage3D(
            GLES30.GL_TEXTURE_3D,
            0,
            GLES30.GL_RGBA8,
            data.size,
            data.size,
            data.size,
            0,
            GLES20.GL_RGBA,
            GLES20.GL_UNSIGNED_BYTE,
            buffer
        )
        return true
    }

    private fun uniform3f(name: String, values: FloatArray) {
        val loc = GLES20.glGetUniformLocation(program, name)
        if (loc >= 0 && values.size >= 3) GLES20.glUniform3f(loc, values[0], values[1], values[2])
    }

    private fun uniformArray1f(name: String, values: FloatArray) {
        val loc = GLES20.glGetUniformLocation(program, "$name[0]")
        if (loc >= 0) GLES20.glUniform1fv(loc, values.size, values, 0)
    }

    private fun uniform1f(name: String, value: Float) {
        val loc = GLES20.glGetUniformLocation(program, name)
        if (loc >= 0) GLES20.glUniform1f(loc, value)
    }

    private fun uniform2f(name: String, x: Float, y: Float) {
        val loc = GLES20.glGetUniformLocation(program, name)
        if (loc >= 0) GLES20.glUniform2f(loc, x, y)
    }

    private fun uniform1i(name: String, value: Int) {
        val loc = GLES20.glGetUniformLocation(program, name)
        if (loc >= 0) GLES20.glUniform1i(loc, value)
    }

    private fun uniformMatrix4(name: String, matrix: FloatArray) {
        val loc = GLES20.glGetUniformLocation(program, name)
        if (loc >= 0) GLES20.glUniformMatrix4fv(loc, 1, false, matrix, 0)
    }

    companion object {
        private const val TAG = "GradeRenderer"

        private val FULLSCREEN_QUAD = floatArrayOf(
            -1f, -1f,
            1f, -1f,
            -1f, 1f,
            1f, 1f
        )

        const val VERTEX_SHADER = """
            #version 300 es
            layout(location = 0) in vec2 aPos;
            out vec2 vUv;
            void main() {
                vUv = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """

        const val COPY_FRAGMENT_SHADER = """
            #version 300 es
            #extension GL_OES_EGL_image_external_essl3 : require
            precision highp float;
            uniform samplerExternalOES uTexture;
            uniform mat4 uTexMatrix;
            in vec2 vUv;
            out vec4 outColor;
            void main() {
                vec2 tuv = (uTexMatrix * vec4(vUv, 0.0, 1.0)).xy;
                outColor = vec4(texture(uTexture, tuv).rgb, 1.0);
            }
        """

        private const val BLIT_FRAGMENT_SHADER = """
            #version 300 es
            precision highp float;
            uniform sampler2D uTexture;
            in vec2 vUv;
            out vec4 outColor;
            void main() {
                outColor = vec4(texture(uTexture, vUv).rgb, 1.0);
            }
        """

        val FRAGMENT_SHADER = """
            #version 300 es
            #extension GL_OES_EGL_image_external_essl3 : require
            precision highp float;

            uniform samplerExternalOES uTexture;
            uniform sampler3D uLut;
            uniform sampler2D uCurve;
            uniform mat4 uTexMatrix;
            uniform vec2 uTexel;
            uniform float uDenoiseRadius;
            uniform float uDownscale;
            uniform float uDenoiseScale;
            uniform float uDenoiseQuality;
            uniform float uOutputOetf;
            uniform int uRotStep;
            uniform float uRotateUv;

            uniform float uExposure;
            uniform float uContrast;
            uniform float uMidtones;
            uniform float uPivot;
            uniform float uHlCompression;
            uniform float uHighlights;
            uniform float uShadows;
            uniform float uWhites;
            uniform float uBlacks;
            uniform float uTemperature;
            uniform float uTint;
            uniform float uSaturation;
            uniform float uVibrance;
            uniform float uDenoise;
            uniform float uColorDenoise;
            uniform float uSharpness;
            uniform float uClarity;
            uniform float uVignette;
            uniform float uHueShift;
            uniform float uTextureAmt;
            uniform float uDehaze;
            uniform float uGrain;
            uniform float uGrainSize;
            uniform float uGrainRoughness;
            uniform float uBloom;
            uniform float uBloomTemp;
            uniform float uFlare;
            uniform float uFlareLength;
            uniform float uFlareSoftness;
            uniform float uFlareSharpness;
            uniform float uFlareTemp;
            uniform vec3 uTintShadow;
            uniform vec3 uTintMid;
            uniform vec3 uTintHigh;
            uniform float uGradeLumShadow;
            uniform float uGradeLumMid;
            uniform float uGradeLumHigh;
            uniform float uChroma;
            uniform float uBlurFx;
            uniform float uTime;
            uniform float uHslHue[8];
            uniform float uHslSat[8];
            uniform float uHslLum[8];
            uniform float uCropZoom;
            uniform vec2 uCropPan;
            uniform float uCropFit;
            uniform float uBypass;
            uniform float uImgAspect;
            uniform float uBoxAspect;
            uniform float uLutIntensity;
            uniform sampler3D uTechLut;
            uniform float uHasTech;
            uniform float uTechIntensity;
            uniform float uHasLut;
            uniform sampler2D uPrevTex;
            uniform float uHasPrev;
            uniform vec2 uPrevTexel;

            in vec2 vUv;
            out vec4 outColor;

            float luma(vec3 c) {
                return dot(c, vec3(0.2126, 0.7152, 0.0722));
            }

            vec2 rotUv(vec2 uv, int step) {
                // Preview: the SurfaceTexture transform matrix already
                // carries the display rotation, so this stays identity
                // (uRotateUv = 0). Export: input textures are stored-
                // orientation, so rotate display-space UVs into stored
                // space here (uRotateUv = 1) to bake rotation into pixels.
                if (uRotateUv < 0.5) return uv;
                if (step == 1) return vec2(uv.y, 1.0 - uv.x);
                if (step == 2) return vec2(1.0 - uv.x, 1.0 - uv.y);
                if (step == 3) return vec2(1.0 - uv.y, uv.x);
                return uv;
            }

            vec2 prevUv(vec2 uv) {
                // Previous-frame store is display-oriented in preview
                // but stored-oriented in export; rotUv bridges export.
                return uRotateUv > 0.5 ? rotUv(uv, uRotStep) : uv;
            }

            vec3 sampleVideo(vec2 uv) {
                vec2 tuv = (uTexMatrix * vec4(uv, 0.0, 1.0)).xy;
                return texture(uTexture, rotUv(tuv, uRotStep)).rgb;
            }

            vec3 toYcbcr(vec3 c) {
                float y = luma(c);
                return vec3(y, c.b - y, c.r - y);
            }

            vec3 fromYcbcr(vec3 ycc) {
                float r = ycc.x + ycc.z;
                float b = ycc.x + ycc.y;
                float g = (ycc.x - 0.2126 * r - 0.0722 * b) / 0.7152;
                return vec3(r, g, b);
            }

            // Bilateral luma denoise. Quality tiers: Light = 3x3 sparse,
            // Standard = 5x5, Heavy = 7x7 denser taps + wider range
            // sigma (slower, cleaner). Adaptive preview scale < 0.8
            // drops back to 3x3.
            vec3 edgePreservingBlur(vec3 center, vec2 centerUv) {
                int rad = uDenoiseQuality < 0.5 ? 1 :
                    (uDenoiseQuality > 1.5 ? 3 : 2);
                if (uDenoiseScale < 0.8) rad = min(rad, 1);
                float stepScale = uDenoiseQuality < 0.5 ? 0.4 :
                    (uDenoiseQuality > 1.5 ? 0.35 : 0.55);
                float sigma = uDenoiseQuality > 1.5 ? 22.0 : 40.0;
                float spatialK = uDenoiseQuality > 1.5 ? 0.12 : 0.22;
                vec3 sum = center;
                float wsum = 1.0;
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dy = -3; dy <= 3; dy++) {
                        if (abs(dx) > rad || abs(dy) > rad) continue;
                        if (dx == 0 && dy == 0) continue;
                        vec3 s = sampleVideo(centerUv + vec2(float(dx), float(dy)) * uTexel * uDenoiseRadius * stepScale);
                        float dist = length(s - center);
                        float spatial = exp(-float(dx * dx + dy * dy) * spatialK);
                        float w = spatial * exp(-dist * dist * sigma);
                        sum += s * w;
                        wsum += w;
                    }
                }
                return sum / wsum;
            }

            // Chroma-only blur for color noise: averages Cb/Cr over a
            // neighborhood, stopped at luma edges so color bleeding
            // across edges stays minimal. Luma untouched. Quality
            // tiers widen the footprint/taps like the luma pass.
            vec3 chromaBlur(vec3 center, vec2 centerUv) {
                vec3 centerYcc = toYcbcr(center);
                vec2 chromaSum = centerYcc.yz;
                float wsum = 1.0;
                int rad = uDenoiseQuality < 0.5 ? 1 :
                    (uDenoiseQuality > 1.5 ? 3 : 2);
                if (uDenoiseScale < 0.8) rad = min(rad, 1);
                float stepScale = uDenoiseQuality < 0.5 ? 0.8 :
                    (uDenoiseQuality > 1.5 ? 1.3 : 1.5);
                float stepPx = uDenoiseRadius * stepScale;
                float spatialK = uDenoiseQuality > 1.5 ? 0.10 : 0.18;
                float lumaSigma = uDenoiseQuality > 1.5 ? 30.0 : 45.0;
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dy = -3; dy <= 3; dy++) {
                        if (abs(dx) > rad || abs(dy) > rad) continue;
                        if (dx == 0 && dy == 0) continue;
                        vec3 s = sampleVideo(centerUv + vec2(float(dx), float(dy)) * uTexel * stepPx);
                        vec3 sYcc = toYcbcr(s);
                        float lumaDiff = abs(sYcc.x - centerYcc.x);
                        float spatial = exp(-float(dx * dx + dy * dy) * spatialK);
                        float w = spatial * exp(-lumaDiff * lumaDiff * lumaSigma);
                        chromaSum += sYcc.yz * w;
                        wsum += w;
                    }
                }
                vec3 outYcc = centerYcc;
                outYcc.yz = chromaSum / wsum;
                return fromYcbcr(outYcc);
            }

            float hue2rgb(float p, float q, float t) {
                if (t < 0.0) t += 1.0;
                if (t > 1.0) t -= 1.0;
                if (t < 1.0 / 6.0) return p + (q - p) * 6.0 * t;
                if (t < 0.5) return q;
                if (t < 2.0 / 3.0) return p + (q - p) * (2.0 / 3.0 - t) * 6.0;
                return p;
            }

            vec3 rgb2hsl(vec3 c) {
                float mx = max(c.r, max(c.g, c.b));
                float mn = min(c.r, min(c.g, c.b));
                float l = (mx + mn) * 0.5;
                if (mx == mn) return vec3(0.0, 0.0, l);
                float d = mx - mn;
                float s = l > 0.5 ? d / (2.0 - mx - mn) : d / (mx + mn);
                float h;
                if (mx == c.r) h = mod((c.g - c.b) / d, 6.0) / 6.0;
                else if (mx == c.g) h = ((c.b - c.r) / d + 2.0) / 6.0;
                else h = ((c.r - c.g) / d + 4.0) / 6.0;
                if (h < 0.0) h += 1.0;
                return vec3(h, s, l);
            }

            vec3 hsl2rgb(vec3 hsl) {
                float h = hsl.x;
                float s = hsl.y;
                float l = hsl.z;
                if (s == 0.0) return vec3(l);
                float q = l < 0.5 ? l * (1.0 + s) : l + s - l * s;
                float p = 2.0 * l - q;
                return vec3(
                    hue2rgb(p, q, h + 1.0 / 3.0),
                    hue2rgb(p, q, h),
                    hue2rgb(p, q, h - 1.0 / 3.0)
                );
            }

            vec3 applyHsl(vec3 c) {
                vec3 hsl = rgb2hsl(c);
                float h = hsl.x;
                float centers[8] = float[8](0.0, 0.0833, 0.1667, 0.3333, 0.5, 0.6667, 0.75, 0.9167);
                float wSum = 0.0;
                float hShift = 0.0;
                float sShift = 0.0;
                float lShift = 0.0;
                for (int i = 0; i < 8; i++) {
                    float dist = abs(h - centers[i]);
                    dist = min(dist, 1.0 - dist);
                    float w = 1.0 - smoothstep(0.03, 0.14, dist);
                    wSum += w;
                    hShift += w * uHslHue[i];
                    sShift += w * uHslSat[i];
                    lShift += w * uHslLum[i];
                }
                if (wSum > 0.001) {
                    hsl.x = fract(h + (hShift / wSum) / 200.0);
                    hsl.y = clamp(hsl.y * (1.0 + (sShift / wSum) / 100.0), 0.0, 1.0);
                    hsl.z = clamp(hsl.z * (1.0 + (lShift / wSum) / 100.0), 0.0, 1.0);
                }
                return hsl2rgb(hsl);
            }

            float hash12(vec2 p) {
                vec3 p3 = fract(vec3(p.xyx) * 0.1031);
                p3 += dot(p3, p3.yzx + 33.33);
                return fract((p3.x + p3.y) * p3.z);
            }

            vec3 tempTint(float temp) {
                float f = clamp(temp / 100.0 * 0.5 + 0.5, 0.0, 1.0);
                return mix(vec3(0.8, 0.9, 1.25), vec3(1.3, 1.05, 0.7), f);
            }

            vec2 cropUv(vec2 uv) {
                float visW;
                float visH;
                if (uCropFit > 0.5) {
                    visW = min(1.0, uImgAspect / uBoxAspect);
                    visH = min(1.0, uBoxAspect / uImgAspect);
                } else {
                    visW = min(1.0, uBoxAspect / uImgAspect);
                    visH = min(1.0, uImgAspect / uBoxAspect);
                }
                vec2 suv = 0.5 + (uv - 0.5) * vec2(visW, visH);
                suv = 0.5 + (suv - 0.5) / max(uCropZoom, 0.05) + uCropPan * 0.25;
                return suv;
            }

            main void_placeholder() {}
        """.replace("main void_placeholder() {}", fragmentMainBody())

        private fun fragmentMainBody(): String = """
            void main() {
                if (uBypass > 0.5) {
                    outColor = vec4(sampleVideo(vUv), 1.0);
                    return;
                }
                vec2 baseUv = cropUv(vUv);
                vec3 color = sampleVideo(baseUv);
                // Video textures have no mipmaps, so heavy downscales
                // (small preview box, capped exports) alias badly.
                // A 2x2 prefilter at the downscale footprint fixes the
                // shimmer without touching 1:1 renders.
                if (uDownscale > 1.5) {
                    vec2 off = uTexel * uDownscale * 0.5;
                    color = (
                        sampleVideo(baseUv + vec2(off.x, off.y)) +
                        sampleVideo(baseUv + vec2(-off.x, off.y)) +
                        sampleVideo(baseUv + vec2(off.x, -off.y)) +
                        sampleVideo(baseUv + vec2(-off.x, -off.y))
                    ) * 0.25;
                }
                if (uChroma > 0.5) {
                    vec2 dir = (vUv - 0.5) * uChroma * 0.0004;
                    color.r = sampleVideo(baseUv + dir).r;
                    color.b = sampleVideo(baseUv - dir).b;
                }

                // Denoise first, before grading amplifies the noise.
                // Temporal pass first (previous raw frame, motion-masked),
                // then spatial bilateral (luma detail) and a dedicated
                // chroma blur (color noise). The bilateral blur also
                // feeds the artistic blur effect.
                if (uDenoise > 0.5 || uColorDenoise > 0.5 || uBlurFx > 0.5) {
                    if (uHasPrev > 0.5 && uDenoiseQuality > 0.5 && (uDenoise > 0.5 || uColorDenoise > 0.5)) {
                        vec3 curYcc = toYcbcr(color);
                        float dLuma = 1.0;
                        float dChroma = 1.0;
                        vec3 prevSum = vec3(0.0);
                        vec3 prevCenter = vec3(0.0);
                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dy = -1; dy <= 1; dy++) {
                                vec3 p = texture(
                                    uPrevTex,
                                    prevUv(baseUv + vec2(float(dx), float(dy)) * uPrevTexel)
                                ).rgb;
                                vec3 pYcc = toYcbcr(p);
                                if (dx == 0 && dy == 0) prevCenter = pYcc;
                                prevSum += pYcc;
                                dLuma = min(dLuma, abs(pYcc.x - curYcc.x));
                                dChroma = min(
                                    dChroma,
                                    length(pYcc.yz - curYcc.yz)
                                );
                            }
                        }
                        // Blend toward a center/average mix of the
                        // previous frame: averaging cuts noise harder
                        // on static areas, but the center weight keeps
                        // fine detail (lettering, edges) from smearing.
                        vec3 prevYcc = mix(prevCenter, prevSum / 9.0, 0.5);
                        float motionL = smoothstep(0.010, 0.060, dLuma);
                        float motionC = smoothstep(0.015, 0.090, dChroma);
                        vec3 blended = curYcc;
                        if (uDenoise > 0.5) {
                            float tw = clamp(uDenoise / 100.0, 0.0, 1.0) *
                                (uDenoiseQuality > 1.5 ? 0.75 : 0.5) * (1.0 - motionL);
                            blended.x = mix(blended.x, prevYcc.x, tw);
                        }
                        if (uColorDenoise > 0.5) {
                            float tw = clamp(uColorDenoise / 100.0, 0.0, 1.0) *
                                (uDenoiseQuality > 1.5 ? 0.9 : 0.85) * (1.0 - motionC);
                            blended.yz = mix(blended.yz, prevYcc.yz, tw);
                        }
                        color = fromYcbcr(blended);
                    }
                    vec3 blurred = edgePreservingBlur(color, baseUv);
                    if (uDenoise > 0.5) {
                        color = mix(color, blurred, clamp(uDenoise / 100.0, 0.0, 1.0) * (uDenoiseQuality > 1.5 ? 0.92 : 0.85));
                    }
                    if (uColorDenoise > 0.5) {
                        vec3 chromaClean = chromaBlur(color, baseUv);
                        color = mix(
                            color, chromaClean,
                            clamp(uColorDenoise / 100.0, 0.0, 1.0) * (uDenoiseQuality > 1.5 ? 0.97 : 0.95)
                        );
                    }
                    if (uBlurFx > 0.5) {
                        color = mix(color, blurred, clamp(uBlurFx / 100.0, 0.0, 1.0) * 0.85);
                    }
                }

                // Exposure + white balance.
                color *= exp2(uExposure);
                color.r *= 1.0 + uTemperature * 0.0018;
                color.b *= 1.0 - uTemperature * 0.0018;
                color.g *= 1.0 + uTint * 0.0012;

                // Technical conversion LUT first, then the creative LUT.
                if (uHasTech > 0.5) {
                    vec3 techColor = texture(uTechLut, clamp(color, 0.0, 1.0)).rgb;
                    color = mix(color, techColor, clamp(uTechIntensity, 0.0, 1.0));
                }

                // 3D LUT (conversion / creative), applied after exposure/WB.
                if (uHasLut > 0.5) {
                    vec3 lutColor = texture(uLut, clamp(color, 0.0, 1.0)).rgb;
                    color = mix(color, lutColor, clamp(uLutIntensity, 0.0, 1.0));
                }

                // Tone shaping.
                float lum = luma(color);
                color *= 1.0 + uShadows * 0.01 * (1.0 - lum) * (1.0 - lum);
                color *= 1.0 + uHighlights * 0.01 * lum * lum;
                color *= 1.0 + uWhites * 0.004 * lum * lum * lum;
                color += vec3(uBlacks * 0.0018) * (1.0 - lum);
                float contrastFactor = 1.0 + uContrast * 0.01;
                color = (color - 0.18) * contrastFactor + 0.18;

                // Midtones gamma around the pivot luminance (Levels-style):
                // the pivot point itself stays fixed, tones either side of
                // it are lifted/darkened by the gamma exponent.
                if (abs(uMidtones) > 0.5) {
                    float piv = clamp(uPivot, 0.05, 0.95);
                    float lumM = luma(color);
                    float gammaExp = exp2(-uMidtones * 0.011);
                    float mapped = piv * pow(max(lumM, 0.0001) / piv, gammaExp);
                    color *= (lumM > 0.001) ? (mapped / lumM) : 1.0;
                }

                // Highlight compression: soft-knee roll-off above the knee
                // to recover detail instead of clipping to white.
                if (uHlCompression > 0.5) {
                    float lumH = luma(color);
                    float knee = 0.7;
                    float excess = max(lumH - knee, 0.0);
                    float amt = uHlCompression / 100.0;
                    float newLum = lumH - amt * excess * excess * 1.6;
                    color *= (lumH > 0.001) ? max(newLum, 0.0) / lumH : 1.0;
                }

                // Tone curve on luminance only (Lightroom-style): remap
                // luma through the curve and scale color to match, which
                // preserves hue ratios instead of shifting channels.
                float lumC = luma(color);
                float mappedLum = texture(uCurve, vec2(clamp(lumC, 0.0, 1.0), 0.5)).r;
                color *= (lumC > 0.001) ? (mappedLum / lumC) : 1.0;

                // Saturation + vibrance.
                float l2 = luma(color);
                float sat = 1.0 + uSaturation * 0.01;
                color = mix(vec3(l2), color, sat);
                float vibranceAmt = uVibrance * 0.01;
                float satMask = clamp(1.0 - abs(color.r - color.g) - abs(color.g - color.b), 0.0, 1.0);
                color = mix(color, mix(vec3(luma(color)), color, 1.0 + vibranceAmt), 0.4 + 0.6 * satMask);

                // Hue rotation in YIQ space (luma preserved).
                if (abs(uHueShift) > 0.5) {
                    float ang = uHueShift * 0.0314159;
                    float cosA = cos(ang);
                    float sinA = sin(ang);
                    float yy = 0.299 * color.r + 0.587 * color.g + 0.114 * color.b;
                    float ii = 0.596 * color.r - 0.274 * color.g - 0.322 * color.b;
                    float qq = 0.211 * color.r - 0.523 * color.g + 0.312 * color.b;
                    float ir = ii * cosA - qq * sinA;
                    float qr = ii * sinA + qq * cosA;
                    color.r = yy + 0.956 * ir + 0.619 * qr;
                    color.g = yy - 0.272 * ir - 0.647 * qr;
                    color.b = yy - 1.106 * ir + 1.703 * qr;
                }

                color = applyHsl(color);

                // Color grading wheels: tint by tonal weight + luminance lift/drop.
                float lumG = luma(color);
                float wShadow = pow(1.0 - lumG, 2.0);
                float wHigh = pow(lumG, 2.0);
                float wMid = clamp(1.0 - wShadow - wHigh, 0.0, 1.0);
                color += uTintShadow * wShadow + uTintMid * wMid + uTintHigh * wHigh;
                float gradeLum = (uGradeLumShadow * wShadow + uGradeLumMid * wMid + uGradeLumHigh * wHigh) / 100.0;
                color *= 1.0 + gradeLum * 0.5;

                // Detail, per Adobe's model:
                // - Texture: fine surface detail (small radius), tonality unchanged.
                // - Clarity: midtone local contrast at a larger scale; negative
                //   blends toward the wide blur, softening edges (dreamy).
                // - Sharpness: fine-edge unsharp mask with a detail threshold
                //   so flat areas and noise aren't sharpened.
                if (abs(uTextureAmt) > 0.5 || abs(uSharpness) > 0.5) {
                    vec3 nearBlur = (
                        sampleVideo(baseUv + vec2(uTexel.x, 0.0)) +
                        sampleVideo(baseUv - vec2(uTexel.x, 0.0)) +
                        sampleVideo(baseUv + vec2(0.0, uTexel.y)) +
                        sampleVideo(baseUv - vec2(0.0, uTexel.y))
                    ) * 0.25;
                    vec3 diff = color - nearBlur;
                    if (abs(uTextureAmt) > 0.5) {
                        if (uTextureAmt > 0.0) {
                            color += diff * uTextureAmt * 0.016;
                        } else {
                            color = mix(color, nearBlur, clamp(-uTextureAmt / 100.0, 0.0, 1.0) * 0.8);
                        }
                    }
                    if (abs(uSharpness) > 0.5) {
                        float gate = smoothstep(0.015, 0.06, abs(luma(diff)));
                        if (uSharpness > 0.0) {
                            color += diff * (uSharpness * 0.02) * gate;
                        } else {
                            color = mix(color, nearBlur, clamp(-uSharpness / 100.0, 0.0, 1.0) * 0.85 * gate);
                        }
                    }
                }
                if (abs(uClarity) > 0.5) {
                    // Local contrast in the luma domain only: scale RGB by
                    // adjusted/original luminance so hue and saturation are
                    // preserved. Negative pulls luma toward the wide local
                    // average (softens edges) instead of blending colours
                    // toward grey.
                    float lumC = luma(color);
                    float blurLum = lumC;
                    float wr[4] = float[4](8.0, 24.0, 64.0, 140.0);
                    float wsum2 = 1.0;
                    for (int i = 0; i < 4; i++) {
                        float r = wr[i];
                        blurLum += luma(sampleVideo(baseUv + vec2(uTexel.x * r, 0.0)));
                        blurLum += luma(sampleVideo(baseUv - vec2(uTexel.x * r, 0.0)));
                        blurLum += luma(sampleVideo(baseUv + vec2(0.0, uTexel.y * r)));
                        blurLum += luma(sampleVideo(baseUv - vec2(0.0, uTexel.y * r)));
                        wsum2 += 4.0;
                    }
                    blurLum /= wsum2;
                    float midMask = clamp(1.0 - abs(lumC - 0.5) * 2.0, 0.0, 1.0);
                    float amt = uClarity / 100.0;
                    float newLum;
                    if (amt > 0.0) {
                        newLum = lumC + (lumC - blurLum) * amt * 1.4 * (0.25 + 0.75 * midMask);
                    } else {
                        newLum = mix(lumC, blurLum, clamp(-amt, 0.0, 1.0) * 0.85 * (0.25 + 0.75 * midMask));
                    }
                    color *= (lumC > 0.001) ? (max(newLum, 0.0) / lumC) : 1.0;
                    // No saturation change: RawTherapee/G'MIC clarity edits
                    // the Lab L channel only and leaves chroma untouched.
                }
                if (abs(uDehaze) > 0.5) {
                    float dh = clamp(uDehaze / 100.0, -1.0, 1.0);
                    color = (color - 0.45) * (1.0 + dh * 0.6) + 0.45;
                    float ld = luma(color);
                    color = mix(vec3(ld), color, 1.0 + dh * 0.35);
                    color *= 1.0 - dh * 0.18 * (1.0 - ld);
                }

                // Bloom: bright edges bleed softly (sun through leaves).
                // Threshold is low (0.58) because LOG highlights sit well
                // below display-white; rings reach far so the halo spreads.
                if (uBloom > 0.5) {
                    vec3 acc = max(color - vec3(0.58), 0.0);
                    float rings[4] = float[4](4.0, 12.0, 32.0, 80.0);
                    for (int i = 0; i < 4; i++) {
                        float r = rings[i];
                        acc += max(sampleVideo(baseUv + vec2(uTexel.x * r, 0.0)) - vec3(0.58), 0.0);
                        acc += max(sampleVideo(baseUv - vec2(uTexel.x * r, 0.0)) - vec3(0.58), 0.0);
                        acc += max(sampleVideo(baseUv + vec2(0.0, uTexel.y * r)) - vec3(0.58), 0.0);
                        acc += max(sampleVideo(baseUv - vec2(0.0, uTexel.y * r)) - vec3(0.58), 0.0);
                    }
                    acc /= 17.0;
                    color += acc * tempTint(uBloomTemp) * (uBloom / 100.0) * 14.0;
                }

                if (abs(uVignette) > 0.5) {
                    float d = distance(vUv, vec2(0.5));
                    float vig = clamp(uVignette / 100.0, -1.0, 1.0);
                    float factor = 1.0 - vig * smoothstep(0.45, 0.95, d * 1.4) * 0.85;
                    color *= factor;
                }

                // Lens flare: anamorphic horizontal streak from bright
                // sources plus a faint mirrored ghost. Length scales the
                // streak taps, softness widens the falloff, sharpness
                // raises the brightness threshold, temp tints the flare.
                if (uFlare > 0.5) {
                    float lenScale = 0.2 + (uFlareLength / 100.0) * 2.8;
                    float soft = uFlareSoftness / 100.0;
                    float thr = mix(0.35, 0.8, uFlareSharpness / 100.0);
                    float hlFlare = smoothstep(thr, thr + 0.3, luma(color));
                    vec3 streak = vec3(0.0);
                    float wSum = 0.0;
                    float offs[5] = float[5](6.0, 18.0, 48.0, 120.0, 260.0);
                    for (int i = 0; i < 5; i++) {
                        float w = exp(-float(i) * (1.7 - soft * 1.3));
                        float o = offs[i] * lenScale;
                        streak += max(sampleVideo(baseUv + vec2(uTexel.x * o, 0.0)) - vec3(thr * 0.7), 0.0) * w;
                        streak += max(sampleVideo(baseUv - vec2(uTexel.x * o, 0.0)) - vec3(thr * 0.7), 0.0) * w;
                        wSum += w * 2.0;
                    }
                    streak /= max(wSum, 0.001);
                    vec3 ghost = max(sampleVideo(vec2(1.0) - baseUv) - vec3(thr * 0.7), 0.0);
                    vec3 flareTint = tempTint(uFlareTemp);
                    color += streak * hlFlare * (uFlare / 100.0) * 2.6 * flareTint;
                    color += ghost * (uFlare / 100.0) * 0.35 * flareTint;
                }

                // Letterbox bars (Fit mode) stay pure black after grading.
                if (uCropFit > 0.5 && (baseUv.x < 0.0 || baseUv.x > 1.0 || baseUv.y < 0.0 || baseUv.y > 1.0)) {
                    color = vec3(0.0);
                }

                // Film grain (animated per frame, stronger in shadows).
                // Size scales the noise cells, roughness shapes its contrast.
                // Value-noise blend (no sine hash) avoids visible patterning;
                // the seed steps at 24fps so paused previews don't crawl.
                if (uGrain > 0.5) {
                    float grainScale = mix(2.2, 0.25, uGrainSize / 100.0);
                    float seed = mod(floor(uTime * 24.0), 240.0);
                    vec2 cell = floor(vUv * vec2(1920.0, 1080.0) * grainScale);
                    float h00 = hash12(cell + seed * 17.0);
                    float h10 = hash12(cell + vec2(1.0, 0.0) + seed * 17.0);
                    float h01 = hash12(cell + vec2(0.0, 1.0) + seed * 17.0);
                    float h11 = hash12(cell + vec2(1.0, 1.0) + seed * 17.0);
                    vec2 f = fract(vUv * vec2(1920.0, 1080.0) * grainScale);
                    f = f * f * (3.0 - 2.0 * f);
                    float clumps = mix(mix(h00, h10, f.x), mix(h01, h11, f.x), f.y);
                    float fine = hash12(floor(vUv * vec2(1920.0, 1080.0)) + seed * 23.0);
                    float rough = mix(0.6, 2.4, uGrainRoughness / 100.0);
                    float n = (clumps - 0.5) * 0.75 + (fine - 0.5) * 0.45;
                    n = sign(n) * pow(clamp(abs(n * 2.0), 0.0, 1.0), rough) * 0.5;
                    float shadowMask = 1.0 - luma(color) * 0.6;
                    color += n * uGrain * 0.004 * shadowMask;
                }

                // Interleaved-gradient dither: breaks up 8-bit banding
                // in flat LOG gradients at ±0.5 code value (invisible
                // elsewhere).
                float ign = fract(
                    52.9829189 * fract(
                        0.06711056 * gl_FragCoord.x +
                        0.00583715 * gl_FragCoord.y
                    )
                );
                color += (ign - 0.5) / 255.0;

                vec3 hdrColor = clamp(color, 0.0, 1.0);
                if (uOutputOetf > 0.5) {
                    // Graded SDR (BT.709 gamma) -> linear, BT.709 ->
                    // BT.2020 primaries, then HLG/PQ OETF. SDR white
                    // (1.0) maps to 1000 nits in both flavours.
                    vec3 lin = pow(hdrColor, vec3(2.2));
                    lin = vec3(
                        lin.r * 0.6274 + lin.g * 0.3293 + lin.b * 0.0433,
                        lin.r * 0.0691 + lin.g * 0.9195 + lin.b * 0.0114,
                        lin.r * 0.0164 + lin.g * 0.0880 + lin.b * 0.9455
                    );
                    lin = clamp(lin, 0.0, 1.0);
                    if (uOutputOetf < 1.5) {
                        // HLG OETF (ARIB STD-B67).
                        float a = 0.17883277;
                        float b = 0.28466892;
                        float c = 0.55991073;
                        vec3 lo = sqrt(3.0 * lin);
                        vec3 hi = a * log(max(12.0 * lin - b, 0.000001)) + c;
                        hdrColor = mix(hi, lo, vec3(lessThanEqual(lin, vec3(1.0 / 12.0))));
                    } else {
                        // PQ OETF (ST 2084); x is linear scaled to
                        // 10000 nits, so SDR white maps to 1000 nits.
                        float m1 = 0.1593017578125;
                        float m2 = 78.84375;
                        float c1 = 0.8359375;
                        float c2 = 18.8515625;
                        float c3 = 18.6875;
                        vec3 xm = pow(lin * 0.1, vec3(m1));
                        hdrColor = pow((c1 + c2 * xm) / (1.0 + c3 * xm), vec3(m2));
                    }
                }
                outColor = vec4(clamp(hdrColor, 0.0, 1.0), 1.0);
            }
        """.trimIndent()

        private fun buildProgram(vertexShader: String, fragmentShader: String): Int {
            val vertex = compileShader(GLES20.GL_VERTEX_SHADER, vertexShader)
            if (vertex == 0) return 0
            val fragment = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentShader)
            if (fragment == 0) {
                GLES20.glDeleteShader(vertex)
                return 0
            }
            val program = GLES20.glCreateProgram()
            GLES20.glAttachShader(program, vertex)
            GLES20.glAttachShader(program, fragment)
            GLES20.glLinkProgram(program)
            val linkStatus = IntArray(1)
            GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
            GLES20.glDeleteShader(vertex)
            GLES20.glDeleteShader(fragment)
            if (linkStatus[0] == 0) {
                Log.e(TAG, "Link failed: ${GLES20.glGetProgramInfoLog(program)}")
                GLES20.glDeleteProgram(program)
                return 0
            }
            return program
        }

        private fun compileShader(type: Int, source: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            val status = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
            if (status[0] == 0) {
                Log.e(TAG, "Compile failed: ${GLES20.glGetShaderInfoLog(shader)}")
                GLES20.glDeleteShader(shader)
                return 0
            }
            return shader
        }
    }
}
