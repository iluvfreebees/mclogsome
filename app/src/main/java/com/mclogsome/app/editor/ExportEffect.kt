package com.mclogsome.app.editor

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLES30
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.Size
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Immutable snapshot of everything the grade shader needs, captured when
 * an export is queued so editing can continue (or the job can be retried
 * from the saved session) without changing the queued render.
 */
class GradeExportSnapshot(
    val uniforms: GradeUniforms,
    val curveBytes: ByteArray,
    val lutData: LutData?,
    val techLutData: LutData?,
    val techIntensity: Float,
    val tintShadow: FloatArray,
    val tintMid: FloatArray,
    val tintHigh: FloatArray,
    val gradeLumShadow: Float,
    val gradeLumMid: Float,
    val gradeLumHigh: Float,
    val hslHue: FloatArray,
    val hslSat: FloatArray,
    val hslLum: FloatArray,
    val cropZoom: Float,
    val cropPanX: Float,
    val cropPanY: Float,
    val cropFit: Float,
    /** Null = full source frame aspect. */
    val outputAspect: Float?,
    /** Null = source resolution. Otherwise the output short edge cap. */
    val shortEdgeCap: Int?,
    /** 0 = SDR passthrough, 1 = HLG OETF, 2 = PQ OETF. */
    val outputOetf: Float = 0f
)

private const val COPY_FRAGMENT = """
    #version 300 es
    precision highp float;
    uniform sampler2D uTexture;
    in vec2 vUv;
    out vec4 outColor;
    void main() {
        outColor = vec4(texture(uTexture, vUv).rgb, 1.0);
    }
"""

/** Media3 video effect that runs the exact preview grading shader. */
class GradeExportEffect(private val snapshot: GradeExportSnapshot) : GlEffect {
    override fun toGlShaderProgram(
        context: Context,
        useUpdatedTransformerGraph: Boolean
    ): GlShaderProgram = GradeExportShaderProgram(snapshot, useUpdatedTransformerGraph)

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean = false
}

/**
 * Renders each decoded frame through the preview fragment shader into
 * the Transformer's output texture. The pipeline hands us an already
 * display-oriented 2D texture, so the shader's SurfaceTexture matrix
 * becomes identity and its sampler becomes sampler2D; everything else
 * (crop math, LUTs, curves, grain from presentation time) is shared.
 */
private class GradeExportShaderProgram(
    private val snapshot: GradeExportSnapshot,
    useUpdatedTransformerGraph: Boolean
) : BaseGlShaderProgram(useUpdatedTransformerGraph, 1) {

    private var program: Int = 0
    private var vao: Int = 0
    private val lutTextureId = IntArray(1)
    private val techLutTextureId = IntArray(1)
    private val curveTextureId = IntArray(1)
    private val prevTextureId = IntArray(1)
    private val prevFboId = IntArray(1)
    private var copyProgram: Int = 0
    private var prevAllocW = 0
    private var prevAllocH = 0
    private var hasPrev = false
    private var hasLut = false
    private var hasTechLut = false
    private var inWidth = 0
    private var inHeight = 0
    private var outWidth = 0
    private var outHeight = 0
    private val locations = HashMap<String, Int>()

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        inWidth = inputWidth
        inHeight = inputHeight
        // The pipeline hands us display-oriented textures (rotation
        // already applied); output dims stay as given and the container
        // rotation metadata is preserved (verified pixel-identical).
        val aspect = snapshot.outputAspect
            ?: if (inputHeight > 0) inputWidth.toFloat() / inputHeight else 1f
        var w = inputWidth.toFloat()
        var h = inputHeight.toFloat()
        if (snapshot.outputAspect != null) {
            val inAspect = inputWidth.toFloat() / inputHeight.coerceAtLeast(1)
            if (aspect > inAspect) {
                h = w / aspect
            } else {
                w = h * aspect
            }
        }
        val cap = snapshot.shortEdgeCap
        if (cap != null && minOf(w, h) > cap) {
            val s = cap / minOf(w, h)
            w *= s
            h *= s
        }
        outWidth = evenDim(w)
        outHeight = evenDim(h)
        ensureGlInit()
        if (copyProgram != 0 && inputWidth > 0 && inputHeight > 0 &&
            (inputWidth != prevAllocW || inputHeight != prevAllocH)
        ) {
            allocatePrevTexture(inputWidth, inputHeight)
        }
        return Size(outWidth, outHeight)
    }

    private fun evenDim(v: Float): Int {
        val i = (v + 0.5f).toInt()
        return if (i % 2 == 0) maxOf(i, 2) else maxOf(i - 1, 2)
    }

    override fun drawFrame(inputTextureId: Int, presentationTimeUs: Long) {
        if (program == 0) ensureGlInit()
        if (inWidth <= 0) {
            inWidth = 1920
            inHeight = 1080
        }
        if (outWidth <= 0) {
            outWidth = inWidth
            outHeight = inHeight
        }
        val hadPrev = hasPrev && copyProgram != 0 && prevAllocW > 0
        val u = snapshot.uniforms
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glUseProgram(program)
        GLES30.glBindVertexArray(vao)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, inputTextureId)
        uniform1i("uTexture", 0)
        uniformMatrix4("uTexMatrix", IDENTITY_MATRIX)
        uniform2f("uTexel", 1f / inWidth, 1f / inHeight)
        uniform1i("uRotStep", 0)
        uniform1f("uRotateUv", 0f)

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
        uniform1f("uOutputOetf", snapshot.outputOetf)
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
            (inWidth.toFloat() / 560f).coerceIn(1f, 6f)
        )
        uniform1f(
            "uDownscale",
            inWidth.toFloat() / outWidth.coerceAtLeast(1).toFloat()
        )
        uniform3f("uTintShadow", snapshot.tintShadow)
        uniform3f("uTintMid", snapshot.tintMid)
        uniform3f("uTintHigh", snapshot.tintHigh)
        uniform1f("uGradeLumShadow", snapshot.gradeLumShadow)
        uniform1f("uGradeLumMid", snapshot.gradeLumMid)
        uniform1f("uGradeLumHigh", snapshot.gradeLumHigh)
        uniform1f("uChroma", u.chroma)
        uniform1f("uBlurFx", u.blurFx)
        uniform1f("uTime", presentationTimeUs / 1_000_000f)
        uniform1f("uCropZoom", snapshot.cropZoom)
        uniform2f("uCropPan", snapshot.cropPanX, snapshot.cropPanY)
        uniform1f("uCropFit", snapshot.cropFit)
        uniform1f("uBypass", 0f)
        uniform1f("uImgAspect", inWidth.toFloat() / inHeight.coerceAtLeast(1))
        uniform1f("uBoxAspect", outWidth.toFloat() / outHeight.coerceAtLeast(1))
        uniformArray1f("uHslHue", snapshot.hslHue)
        uniformArray1f("uHslSat", snapshot.hslSat)
        uniformArray1f("uHslLum", snapshot.hslLum)
        uniform1f("uLutIntensity", u.lutIntensity)
        uniform1f("uHasTech", if (hasTechLut) 1f else 0f)
        uniform1f("uTechIntensity", snapshot.techIntensity)
        uniform1f("uHasLut", if (hasLut) 1f else 0f)
        uniform1f("uHasPrev", if (hadPrev) 1f else 0f)
        uniform2f(
            "uPrevTexel",
            if (prevAllocW > 0) 1f / prevAllocW else 0f,
            if (prevAllocH > 0) 1f / prevAllocH else 0f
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
        // for the next frame's temporal denoise.
        if (copyProgram != 0 && prevFboId[0] != 0 && prevAllocW > 0 &&
            (snapshot.uniforms.denoise > 0.5f || snapshot.uniforms.colorDenoise > 0.5f)
        ) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, prevFboId[0])
            GLES20.glViewport(0, 0, prevAllocW, prevAllocH)
            GLES20.glUseProgram(copyProgram)
            GLES30.glBindVertexArray(vao)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, inputTextureId)
            val texLoc = GLES20.glGetUniformLocation(copyProgram, "uTexture")
            if (texLoc >= 0) GLES20.glUniform1i(texLoc, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES30.glBindVertexArray(0)
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
            GLES20.glViewport(0, 0, outWidth, outHeight)
            hasPrev = true
        }
    }

    override fun release() {
        try {
            if (program != 0) {
                GLES20.glDeleteProgram(program)
                program = 0
            }
            if (vao != 0) {
                GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
                vao = 0
            }
            GLES20.glDeleteTextures(1, lutTextureId, 0)
            GLES20.glDeleteTextures(1, techLutTextureId, 0)
            GLES20.glDeleteTextures(1, curveTextureId, 0)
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
            hasPrev = false
            prevAllocW = 0
            prevAllocH = 0
        } catch (e: Exception) {
            // GL context may already be gone.
        }
        super.release()
    }

    private fun ensureGlInit() {
        if (program != 0) return
        program = buildProgram()
        if (program == 0) {
            throw VideoFrameProcessingException("grade shader failed to compile", 0L)
        }
        val positions = floatArrayOf(
            -1f, -1f,
            1f, -1f,
            -1f, 1f,
            1f, 1f
        )
        val vboIds = IntArray(1)
        GLES20.glGenBuffers(1, vboIds, 0)
        val vaoIds = IntArray(1)
        GLES30.glGenVertexArrays(1, vaoIds, 0)
        vao = vaoIds[0]
        GLES30.glBindVertexArray(vao)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboIds[0])
        val buffer = ByteBuffer.allocateDirect(positions.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(positions)
                position(0)
            }
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            positions.size * 4,
            buffer,
            GLES20.GL_STATIC_DRAW
        )
        GLES20.glEnableVertexAttribArray(0)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, 0)
        GLES30.glBindVertexArray(0)

        val textureIds = IntArray(3)
        GLES20.glGenTextures(3, textureIds, 0)
        lutTextureId[0] = textureIds[0]
        curveTextureId[0] = textureIds[1]
        techLutTextureId[0] = textureIds[2]

        hasLut = uploadLutTexture(lutTextureId[0], snapshot.lutData)
        hasTechLut = uploadLutTexture(techLutTextureId[0], snapshot.techLutData)
        uploadCurveTexture()

        GLES20.glGenTextures(1, prevTextureId, 0)
        GLES20.glGenFramebuffers(1, prevFboId, 0)
        copyProgram = buildCopyProgram()
        prevAllocW = 0
        prevAllocH = 0
        hasPrev = false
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
        prevAllocW = width
        prevAllocH = height
        hasPrev = false
    }

    private fun buildCopyProgram(): Int {
        val vertex = compileShader(GLES20.GL_VERTEX_SHADER, GradeRenderer.VERTEX_SHADER)
        if (vertex == 0) return 0
        val frag = compileShader(GLES20.GL_FRAGMENT_SHADER, COPY_FRAGMENT)
        if (frag == 0) {
            GLES20.glDeleteShader(vertex)
            return 0
        }
        val prog = GLES20.glCreateProgram()
        if (prog == 0) return 0
        GLES20.glAttachShader(prog, vertex)
        GLES20.glAttachShader(prog, frag)
        GLES20.glLinkProgram(prog)
        GLES20.glDeleteShader(vertex)
        GLES20.glDeleteShader(frag)
        val status = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            GLES20.glDeleteProgram(prog)
            return 0
        }
        return prog
    }

    private fun buildProgram(): Int {
        val fragment = GradeRenderer.FRAGMENT_SHADER
            .replace("#extension GL_OES_EGL_image_external_essl3 : require\n", "")
            .replace("uniform samplerExternalOES uTexture;", "uniform sampler2D uTexture;")
        val vertex = compileShader(GLES20.GL_VERTEX_SHADER, GradeRenderer.VERTEX_SHADER)
        if (vertex == 0) return 0
        val frag = compileShader(GLES20.GL_FRAGMENT_SHADER, fragment)
        if (frag == 0) {
            GLES20.glDeleteShader(vertex)
            return 0
        }
        val prog = GLES20.glCreateProgram()
        if (prog == 0) return 0
        GLES20.glAttachShader(prog, vertex)
        GLES20.glAttachShader(prog, frag)
        GLES20.glLinkProgram(prog)
        GLES20.glDeleteShader(vertex)
        GLES20.glDeleteShader(frag)
        val status = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            GLES20.glDeleteProgram(prog)
            return 0
        }
        locations.clear()
        return prog
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        if (shader == 0) return 0
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    private fun uploadCurveTexture() {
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
        val buffer = ByteBuffer.wrap(snapshot.curveBytes)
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
        if (data == null) return false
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
            GLES20.GL_CLAMP_TO_EDGE
        )
        GLES20.glTexParameteri(
            GLES30.GL_TEXTURE_3D,
            0x8072, // GL_TEXTURE_WRAP_R (not exposed in the GLES20/GLES30 stubs)
            GLES30.GL_CLAMP_TO_EDGE
        )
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
            ByteBuffer.wrap(bytes)
        )
        return true
    }

    private fun loc(name: String): Int =
        locations.getOrPut(name) { GLES20.glGetUniformLocation(program, name) }

    private fun uniform1f(name: String, v: Float) {
        GLES20.glUniform1f(loc(name), v)
    }

    private fun uniform2f(name: String, x: Float, y: Float) {
        GLES20.glUniform2f(loc(name), x, y)
    }

    private fun uniform3f(name: String, v: FloatArray) {
        if (v.size >= 3) GLES20.glUniform3f(loc(name), v[0], v[1], v[2])
    }

    private fun uniform1i(name: String, v: Int) {
        GLES20.glUniform1i(loc(name), v)
    }

    private fun uniformArray1f(name: String, v: FloatArray) {
        if (v.isNotEmpty()) GLES20.glUniform1fv(loc(name), v.size, v, 0)
    }

    private fun uniformMatrix4(name: String, v: FloatArray) {
        GLES20.glUniformMatrix4fv(loc(name), 1, false, v, 0)
    }

    private companion object {
        val IDENTITY_MATRIX = floatArrayOf(
            1f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0f, 0f, 1f
        )
    }
}
