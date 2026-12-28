package com.example.engine3d

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.model.CameraMove
import com.example.model.CharacterConfig
import com.example.model.EnvironmentType
import com.example.model.StoryScene
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class BlockySceneRenderer {
    private var boxProgram = 0
    private var skyProgram = 0
    private var quadProgram = 0

    // Box shader handles
    private var uMvpHandle = 0
    private var uModelHandle = 0
    private var uNormalMatHandle = 0
    private var uColorHandle = 0
    private var uEmissiveHandle = 0
    private var uSpecHandle = 0
    private var uUnlitHandle = 0
    private var uCamPosHandle = 0
    private var uKeyDirHandle = 0
    private var uKeyColHandle = 0
    private var uRimColHandle = 0
    private var uAmbSkyHandle = 0
    private var uAmbGroundHandle = 0
    private var uFogColHandle = 0
    private var uFogDensityHandle = 0
    private var aPosHandle = 0
    private var aNormHandle = 0

    // Sky shader handles
    private var aSkyPosHandle = 0
    private var uSkyTopHandle = 0
    private var uSkyBottomHandle = 0

    // Subtitle quad shader handles
    private var aQuadPosHandle = 0
    private var aQuadUvHandle = 0
    private var uQuadTexHandle = 0

    private var cubeVertexBuffer: FloatBuffer? = null
    private var cubeNormalBuffer: FloatBuffer? = null
    private var cubeIndexBuffer: ShortBuffer? = null
    private var skyQuadBuffer: FloatBuffer? = null
    private var subQuadBuffer: FloatBuffer? = null

    private val batch = BoxBatch()
    private val subtitleHelper = SubtitleTextureHelper()

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val normalMat3 = FloatArray(9)

    private var width = 1
    private var height = 1
    private var initialized = false

    fun initGl() {
        buildGeometryBuffers()
        boxProgram = createProgram(BOX_VERTEX_SHADER, BOX_FRAGMENT_SHADER)
        skyProgram = createProgram(SKY_VERTEX_SHADER, SKY_FRAGMENT_SHADER)
        quadProgram = createProgram(QUAD_VERTEX_SHADER, QUAD_FRAGMENT_SHADER)

        aPosHandle = GLES20.glGetAttribLocation(boxProgram, "aPosition")
        aNormHandle = GLES20.glGetAttribLocation(boxProgram, "aNormal")
        uMvpHandle = GLES20.glGetUniformLocation(boxProgram, "uMvpMatrix")
        uModelHandle = GLES20.glGetUniformLocation(boxProgram, "uModelMatrix")
        uNormalMatHandle = GLES20.glGetUniformLocation(boxProgram, "uNormalMatrix")
        uColorHandle = GLES20.glGetUniformLocation(boxProgram, "uColor")
        uEmissiveHandle = GLES20.glGetUniformLocation(boxProgram, "uEmissive")
        uSpecHandle = GLES20.glGetUniformLocation(boxProgram, "uSpecularity")
        uUnlitHandle = GLES20.glGetUniformLocation(boxProgram, "uUnlit")
        uCamPosHandle = GLES20.glGetUniformLocation(boxProgram, "uCameraPos")
        uKeyDirHandle = GLES20.glGetUniformLocation(boxProgram, "uKeyDir")
        uKeyColHandle = GLES20.glGetUniformLocation(boxProgram, "uKeyColor")
        uRimColHandle = GLES20.glGetUniformLocation(boxProgram, "uRimColor")
        uAmbSkyHandle = GLES20.glGetUniformLocation(boxProgram, "uAmbSky")
        uAmbGroundHandle = GLES20.glGetUniformLocation(boxProgram, "uAmbGround")
        uFogColHandle = GLES20.glGetUniformLocation(boxProgram, "uFogColor")
        uFogDensityHandle = GLES20.glGetUniformLocation(boxProgram, "uFogDensity")

        aSkyPosHandle = GLES20.glGetAttribLocation(skyProgram, "aPosition")
        uSkyTopHandle = GLES20.glGetUniformLocation(skyProgram, "uTopColor")
        uSkyBottomHandle = GLES20.glGetUniformLocation(skyProgram, "uBottomColor")

        aQuadPosHandle = GLES20.glGetAttribLocation(quadProgram, "aPosition")
        aQuadUvHandle = GLES20.glGetAttribLocation(quadProgram, "aTexCoord")
        uQuadTexHandle = GLES20.glGetUniformLocation(quadProgram, "uTexture")

        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        initialized = true
    }

    fun setViewport(w: Int, h: Int) {
        width = w.coerceAtLeast(1)
        height = h.coerceAtLeast(1)
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.25f, 60f)
    }

    fun drawFrame(
        scene: StoryScene,
        character: CharacterConfig,
        elapsedSec: Float,
        userYawDeg: Float = 0f,
        userPitchDeg: Float = 0f,
        showSubtitles: Boolean = true,
        drawSubtitleOverlayInGl: Boolean = true,
    ) {
        if (!initialized) return

        val mood = EnvironmentBuilder.getMood(scene.environment)
        val duration = scene.durationSec.coerceAtLeast(1.0f)
        val progress = GlMath.clamp01((elapsedSec % duration) / duration)

        GLES20.glClearColor(0.06f, 0.05f, 0.09f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // 1. Background gradient sky pass
        drawSkyGradient(mood.skyTop, mood.skyBottom)

        // 2. Evaluate character pose and camera
        val pose = BlockyCharacterRig.evaluatePose(scene.animation, elapsedSec, duration)
        val cam = computeCamera(scene.cameraMove, scene.environment, progress, elapsedSec, pose, userYawDeg, userPitchDeg)

        Matrix.setLookAtM(
            viewMatrix, 0,
            cam[0], cam[1], cam[2],
            cam[3], cam[4], cam[5],
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 3. Emit 3D environment & articulated blocky character
        batch.clear()
        EnvironmentBuilder.emitEnvironment(batch, scene.environment, elapsedSec)
        BlockyCharacterRig.emitCharacter(batch, character, pose)

        // 4. Draw opaque geometry pass first, then alpha-blended pass
        GLES20.glUseProgram(boxProgram)
        GLES20.glEnableVertexAttribArray(aPosHandle)
        GLES20.glEnableVertexAttribArray(aNormHandle)
        GLES20.glVertexAttribPointer(aPosHandle, 3, GLES20.GL_FLOAT, false, 0, cubeVertexBuffer)
        GLES20.glVertexAttribPointer(aNormHandle, 3, GLES20.GL_FLOAT, false, 0, cubeNormalBuffer)

        // Upload shared environment lighting uniforms
        val kd = mood.keyLightDir
        val kdLen = sqrt(kd[0] * kd[0] + kd[1] * kd[1] + kd[2] * kd[2]).coerceAtLeast(0.001f)
        GLES20.glUniform3f(uKeyDirHandle, kd[0] / kdLen, kd[1] / kdLen, kd[2] / kdLen)
        GLES20.glUniform3fv(uKeyColHandle, 1, GlMath.hexToRgba(mood.keyLightColor), 0)
        GLES20.glUniform3fv(uRimColHandle, 1, GlMath.hexToRgba(mood.rimLightColor), 0)
        GLES20.glUniform3fv(uAmbSkyHandle, 1, GlMath.hexToRgba(mood.ambientSky), 0)
        GLES20.glUniform3fv(uAmbGroundHandle, 1, GlMath.hexToRgba(mood.ambientGround), 0)
        GLES20.glUniform3fv(uFogColHandle, 1, GlMath.hexToRgba(mood.fogColor), 0)
        GLES20.glUniform1f(uFogDensityHandle, mood.fogDensity)
        GLES20.glUniform3f(uCamPosHandle, cam[0], cam[1], cam[2])

        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        for (cmd in batch.commands) {
            if (cmd.a >= 0.99f) {
                drawBoxCommand(cmd)
            }
        }

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        for (cmd in batch.commands) {
            if (cmd.a < 0.99f) {
                drawBoxCommand(cmd)
            }
        }
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDisableVertexAttribArray(aPosHandle)
        GLES20.glDisableVertexAttribArray(aNormHandle)

        // 5. Optional GL burned-in subtitle overlay (used in MP4 export & optional preview)
        if (showSubtitles && drawSubtitleOverlayInGl) {
            subtitleHelper.ensureUploaded(scene.narration, width)
            if (subtitleHelper.hasSubtitle()) {
                drawSubtitleOverlay()
            }
        }
    }

    private fun drawBoxCommand(cmd: BoxCommand) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, cmd.matrix, 0)
        computeNormalMatrix3x3(cmd.matrix, normalMat3)

        GLES20.glUniformMatrix4fv(uMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelHandle, 1, false, cmd.matrix, 0)
        GLES20.glUniformMatrix3fv(uNormalMatHandle, 1, false, normalMat3, 0)
        GLES20.glUniform4f(uColorHandle, cmd.r, cmd.g, cmd.b, cmd.a)
        GLES20.glUniform1f(uEmissiveHandle, cmd.emissive)
        GLES20.glUniform1f(uSpecHandle, cmd.specularity)
        GLES20.glUniform1f(uUnlitHandle, if (cmd.unlit) 1f else 0f)

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, 36, GLES20.GL_UNSIGNED_SHORT, cubeIndexBuffer)
    }

    private fun drawSkyGradient(topHex: Int, bottomHex: Int) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(skyProgram)
        GLES20.glEnableVertexAttribArray(aSkyPosHandle)
        GLES20.glVertexAttribPointer(aSkyPosHandle, 2, GLES20.GL_FLOAT, false, 0, skyQuadBuffer)
        GLES20.glUniform3fv(uSkyTopHandle, 1, GlMath.hexToRgba(topHex), 0)
        GLES20.glUniform3fv(uSkyBottomHandle, 1, GlMath.hexToRgba(bottomHex), 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(aSkyPosHandle)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun drawSubtitleOverlay() {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        GLES20.glUseProgram(quadProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, subtitleHelper.getTextureId())
        GLES20.glUniform1i(uQuadTexHandle, 0)

        val buf = subQuadBuffer ?: return
        buf.position(0)
        GLES20.glEnableVertexAttribArray(aQuadPosHandle)
        GLES20.glVertexAttribPointer(aQuadPosHandle, 2, GLES20.GL_FLOAT, false, 16, buf)
        buf.position(2)
        GLES20.glEnableVertexAttribArray(aQuadUvHandle)
        GLES20.glVertexAttribPointer(aQuadUvHandle, 2, GLES20.GL_FLOAT, false, 16, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(aQuadPosHandle)
        GLES20.glDisableVertexAttribArray(aQuadUvHandle)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun computeCamera(
        move: CameraMove,
        env: EnvironmentType,
        progress: Float,
        timeSec: Float,
        pose: CharacterPose,
        userYawDeg: Float,
        userPitchDeg: Float,
    ): FloatArray {
        val targetX = pose.rootX * 0.35f
        val targetY = 1.25f + pose.rootY * 0.25f
        val targetZ = pose.rootZ * 0.55f

        var baseDist = when (env) {
            EnvironmentType.SCHOOL_HALLWAY -> 5.0f
            EnvironmentType.HOUSE_INTERIOR -> 4.9f
            EnvironmentType.TOWN_STREET -> 5.4f
        }
        var yawDeg = 0f
        var pitchDeg = 10f

        when (move) {
            CameraMove.ORBIT_DRIFT -> {
                yawDeg = sin(timeSec * 0.65f) * 20f
                pitchDeg = 9f + cos(timeSec * 0.45f) * 3f
            }
            CameraMove.DOLLY_IN -> {
                baseDist -= GlMath.smoothStep(0f, 1f, progress) * 1.45f
                yawDeg = -14f + progress * 24f
                pitchDeg = 8f
            }
            CameraMove.HERO_LOW -> {
                baseDist -= 0.45f
                yawDeg = 18f - progress * 22f
                pitchDeg = 3.5f
            }
            CameraMove.SIDE_TRACK -> {
                yawDeg = 46f - progress * 20f
                pitchDeg = 11f
                baseDist += 0.3f
            }
            CameraMove.DRAMATIC_ZOOM -> {
                val punch = GlMath.easeOutBack((progress * 2.2f).coerceIn(0f, 1f))
                baseDist -= punch * 1.6f
                yawDeg = -10f + sin(timeSec * 1.2f) * 6f
                pitchDeg = 7f
            }
        }

        val totalYaw = (yawDeg + userYawDeg) * GlMath.DEG_TO_RAD
        val totalPitch = (pitchDeg + userPitchDeg).coerceIn(-6f, 48f) * GlMath.DEG_TO_RAD

        val horiz = baseDist * cos(totalPitch)
        val cx = targetX + horiz * sin(totalYaw)
        val cy = (targetY + baseDist * sin(totalPitch)).coerceAtLeast(0.45f)
        val cz = targetZ + horiz * cos(totalYaw)

        // Prevent clipping through interior walls or hallway lockers
        val clampedX = when (env) {
            EnvironmentType.SCHOOL_HALLWAY -> cx.coerceIn(-2.2f, 2.2f)
            EnvironmentType.HOUSE_INTERIOR -> cx.coerceIn(-3.8f, 3.8f)
            EnvironmentType.TOWN_STREET -> cx
        }
        val clampedZ = when (env) {
            EnvironmentType.HOUSE_INTERIOR -> cz.coerceIn(-2.0f, 4.9f)
            else -> cz
        }

        return floatArrayOf(clampedX, cy, clampedZ, targetX, targetY, targetZ)
    }

    private fun computeNormalMatrix3x3(m: FloatArray, out: FloatArray) {
        // Upper-left 3x3 inverse transpose (column-major)
        val a00 = m[0]; val a01 = m[4]; val a02 = m[8]
        val a10 = m[1]; val a11 = m[5]; val a12 = m[9]
        val a20 = m[2]; val a21 = m[6]; val a22 = m[10]

        val b01 = a22 * a11 - a12 * a21
        val b11 = -a22 * a10 + a12 * a20
        val b21 = a21 * a10 - a11 * a20

        var det = a00 * b01 + a01 * b11 + a02 * b21
        if (kotlin.math.abs(det) < 1e-6f) {
            out[0] = 1f; out[1] = 0f; out[2] = 0f
            out[3] = 0f; out[4] = 1f; out[5] = 0f
            out[6] = 0f; out[7] = 0f; out[8] = 1f
            return
        }
        det = 1f / det

        // Inverse transpose in column-major order
        out[0] = b01 * det
        out[1] = (-a22 * a01 + a02 * a21) * det
        out[2] = (a12 * a01 - a02 * a11) * det

        out[3] = b11 * det
        out[4] = (a22 * a00 - a02 * a20) * det
        out[5] = (-a12 * a00 + a02 * a10) * det

        out[6] = b21 * det
        out[7] = (-a21 * a00 + a01 * a20) * det
        out[8] = (a11 * a00 - a01 * a10) * det
    }

    fun release() {
        subtitleHelper.release()
        if (boxProgram != 0) GLES20.glDeleteProgram(boxProgram)
        if (skyProgram != 0) GLES20.glDeleteProgram(skyProgram)
        if (quadProgram != 0) GLES20.glDeleteProgram(quadProgram)
        boxProgram = 0
        skyProgram = 0
        quadProgram = 0
        initialized = false
    }

    private fun buildGeometryBuffers() {
        // Unit cube centered at origin (-0.5..+0.5) with crisp flat face normals
        val vertices = floatArrayOf(
            // Front (+Z)
            -0.5f, -0.5f, 0.5f,   0.5f, -0.5f, 0.5f,   0.5f, 0.5f, 0.5f,   -0.5f, 0.5f, 0.5f,
            // Back (-Z)
            0.5f, -0.5f, -0.5f,  -0.5f, -0.5f, -0.5f,  -0.5f, 0.5f, -0.5f,   0.5f, 0.5f, -0.5f,
            // Right (+X)
            0.5f, -0.5f, 0.5f,    0.5f, -0.5f, -0.5f,   0.5f, 0.5f, -0.5f,   0.5f, 0.5f, 0.5f,
            // Left (-X)
            -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f,   -0.5f, 0.5f, 0.5f,   -0.5f, 0.5f, -0.5f,
            // Top (+Y)
            -0.5f, 0.5f, 0.5f,    0.5f, 0.5f, 0.5f,     0.5f, 0.5f, -0.5f,  -0.5f, 0.5f, -0.5f,
            // Bottom (-Y)
            -0.5f, -0.5f, -0.5f,  0.5f, -0.5f, -0.5f,   0.5f, -0.5f, 0.5f,  -0.5f, -0.5f, 0.5f,
        )
        val normals = floatArrayOf(
            // Front
            0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,
            // Back
            0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f,
            // Right
            1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,
            // Left
            -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f,
            // Top
            0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f,
            // Bottom
            0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f,
        )
        val indices = shortArrayOf(
            0, 1, 2,  0, 2, 3,
            4, 5, 6,  4, 6, 7,
            8, 9, 10, 8, 10, 11,
            12, 13, 14, 12, 14, 15,
            16, 17, 18, 16, 18, 19,
            20, 21, 22, 20, 22, 23,
        )

        cubeVertexBuffer = allocateFloatBuffer(vertices)
        cubeNormalBuffer = allocateFloatBuffer(normals)
        cubeIndexBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .put(indices)
            .apply { position(0) }

        skyQuadBuffer = allocateFloatBuffer(
            floatArrayOf(
                -1f, -1f,
                1f, -1f,
                -1f, 1f,
                1f, 1f,
            ),
        )

        // Lower-third Shorts subtitle quad (x, y, u, v)
        subQuadBuffer = allocateFloatBuffer(
            floatArrayOf(
                -0.92f, -0.84f, 0f, 1f,
                0.92f, -0.84f, 1f, 1f,
                -0.92f, -0.46f, 0f, 0f,
                0.92f, -0.46f, 1f, 0f,
            ),
        )
    }

    private fun allocateFloatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(data)
            .apply { position(0) }

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(prog)
            GLES20.glDeleteProgram(prog)
            throw RuntimeException("GL program link failed: $log")
        }
        return prog
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("GL shader compile failed: $log")
        }
        return shader
    }

    companion object {
        private const val BOX_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform mat3 uNormalMatrix;
            attribute vec4 aPosition;
            attribute vec3 aNormal;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            void main() {
                vec4 worldPos = uModelMatrix * aPosition;
                vWorldPos = worldPos.xyz;
                vNormal = normalize(uNormalMatrix * aNormal);
                gl_Position = uMvpMatrix * aPosition;
            }
        """

        private const val BOX_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uEmissive;
            uniform float uSpecularity;
            uniform float uUnlit;
            uniform vec3 uCameraPos;
            uniform vec3 uKeyDir;
            uniform vec3 uKeyColor;
            uniform vec3 uRimColor;
            uniform vec3 uAmbSky;
            uniform vec3 uAmbGround;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            void main() {
                if (uUnlit > 0.5) {
                    vec3 col = uColor.rgb * (1.0 + uEmissive * 0.35);
                    gl_FragColor = vec4(col, uColor.a);
                    return;
                }
                vec3 N = normalize(vNormal);
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 L = normalize(uKeyDir);

                float hemi = N.y * 0.5 + 0.5;
                vec3 ambient = mix(uAmbGround, uAmbSky, hemi) * 0.72;

                float diff = max(dot(N, L), 0.0);
                vec3 key = uKeyColor * diff * 0.92;

                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), 28.0) * uSpecularity;

                // Stylized violet rim backlight for strong figure-ground separation
                float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0);
                vec3 rimLight = uRimColor * rim * 0.58;

                vec3 color = uColor.rgb * (ambient + key) + vec3(spec) * uKeyColor + rimLight + uColor.rgb * uEmissive;

                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(exp(-pow(dist * uFogDensity, 1.85)), 0.0, 1.0);
                color = mix(uFogColor, color, fogFactor);

                gl_FragColor = vec4(color, uColor.a);
            }
        """

        private const val SKY_VERTEX_SHADER = """
            attribute vec2 aPosition;
            varying float vY;
            void main() {
                vY = aPosition.y * 0.5 + 0.5;
                gl_Position = vec4(aPosition, 0.999, 1.0);
            }
        """

        private const val SKY_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uTopColor;
            uniform vec3 uBottomColor;
            varying float vY;
            void main() {
                vec3 col = mix(uBottomColor, uTopColor, smoothstep(0.0, 1.0, vY));
                gl_FragColor = vec4(col, 1.0);
            }
        """

        private const val QUAD_VERTEX_SHADER = """
            attribute vec2 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            void main() {
                vTexCoord = aTexCoord;
                gl_Position = vec4(aPosition, 0.0, 1.0);
            }
        """

        private const val QUAD_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexture;
            varying vec2 vTexCoord;
            void main() {
                gl_FragColor = texture2D(uTexture, vTexCoord);
            }
        """
    }
}
