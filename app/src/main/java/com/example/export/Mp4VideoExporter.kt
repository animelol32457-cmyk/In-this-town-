package com.example.export

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Surface
import androidx.core.content.FileProvider
import com.example.engine3d.BlockySceneRenderer
import com.example.model.CharacterConfig
import com.example.model.StoryScene
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer

data class ExportResult(
    val fileName: String,
    val shareUri: Uri,
    val displayLocation: String,
    val sizeBytes: Long,
    val durationSec: Float,
    val frameCount: Int,
)

data class ExportProgress(
    val fraction: Float,
    val currentFrame: Int,
    val totalFrames: Int,
    val currentSceneIndex: Int,
    val totalScenes: Int,
    val statusText: String,
)

object Mp4VideoExporter {
    private const val MIME_TYPE = "video/avc"
    private const val VIDEO_WIDTH = 540
    private const val VIDEO_HEIGHT = 960
    private const val FPS = 24
    private const val BIT_RATE = 2_800_000
    private const val I_FRAME_INTERVAL = 1
    private const val EGL_RECORDABLE_ANDROID = 0x3142

    fun exportSequence(
        context: Context,
        scenes: List<StoryScene>,
        characters: List<CharacterConfig>,
        showSubtitles: Boolean,
        isCancelled: () -> Boolean,
        onProgress: (ExportProgress) -> Unit,
    ): ExportResult {
        require(scenes.isNotEmpty()) { "Add at least one scene before exporting." }

        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "TownStory_$timeStamp.mp4"
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outputFile = File(exportsDir, fileName)
        if (outputFile.exists()) outputFile.delete()

        val totalFrames = scenes.sumOf {
            ceil(it.durationSec.coerceAtLeast(1.0f) * FPS).toInt().coerceAtLeast(12)
        }.coerceAtLeast(12)
        val fallbackChar = characters.firstOrNull()
            ?: error("At least one character is required to export.")

        var encoder: MediaCodec? = null
        var inputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        var eglState: EncoderEgl? = null
        val renderer = BlockySceneRenderer()

        try {
            val format = MediaFormat.createVideoFormat(MIME_TYPE, VIDEO_WIDTH, VIDEO_HEIGHT).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
                setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL)
            }

            encoder = MediaCodec.createEncoderByType(MIME_TYPE)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            eglState = EncoderEgl(inputSurface)
            eglState.makeCurrent()
            renderer.initGl()
            renderer.setViewport(VIDEO_WIDTH, VIDEO_HEIGHT)

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()

            var globalFrame = 0
            val frameDurationNs = 1_000_000_000L / FPS

            for ((sceneIdx, scene) in scenes.withIndex()) {
                val sceneDur = scene.durationSec.coerceAtLeast(1.0f)
                val sceneFrames = ceil(sceneDur * FPS).toInt().coerceAtLeast(12)
                val character = characters.firstOrNull { it.id == scene.characterId } ?: fallbackChar

                for (localFrame in 0 until sceneFrames) {
                    if (isCancelled()) {
                        throw InterruptedException("Export cancelled by user.")
                    }

                    // Drain available encoded packets before feeding next frame
                    val drainRes = drainEncoder(encoder, muxer, bufferInfo, endOfStream = false, currentTrack = trackIndex, started = muxerStarted)
                    trackIndex = drainRes.trackIndex
                    muxerStarted = drainRes.muxerStarted

                    val localTimeSec = localFrame.toFloat() / FPS.toFloat()
                    renderer.drawFrame(
                        scene = scene,
                        character = character,
                        elapsedSec = localTimeSec,
                        userYawDeg = 0f,
                        userPitchDeg = 0f,
                        showSubtitles = showSubtitles,
                        drawSubtitleOverlayInGl = true,
                    )
                    val presentationNs = globalFrame * frameDurationNs
                    eglState.setPresentationTime(presentationNs)
                    eglState.swapBuffers()

                    globalFrame++
                    if (globalFrame % 3 == 0 || globalFrame == totalFrames) {
                        onProgress(
                            ExportProgress(
                                fraction = (globalFrame.toFloat() / max(globalFrame, totalFrames)).coerceIn(0f, 1f),
                                currentFrame = globalFrame,
                                totalFrames = max(globalFrame, totalFrames),
                                currentSceneIndex = sceneIdx + 1,
                                totalScenes = scenes.size,
                                statusText = "Rendering scene ${sceneIdx + 1} of ${scenes.size}",
                            ),
                        )
                    }
                }
            }

            // Signal end of stream & drain final frames
            val finalDrain = drainEncoder(encoder, muxer, bufferInfo, endOfStream = true, currentTrack = trackIndex, started = muxerStarted)
            muxerStarted = finalDrain.muxerStarted

            if (!muxerStarted || !outputFile.exists() || outputFile.length() < 1024L) {
                throw IllegalStateException("Video encoder produced an empty file on this device.")
            }

            // Publish copy into MediaStore (Gallery / Movies/TownStoryAI) on API 29+ with zero storage permissions
            val displayLocation = publishToMediaStore(context, outputFile, fileName)
            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outputFile,
            )

            return ExportResult(
                fileName = fileName,
                shareUri = shareUri,
                displayLocation = displayLocation,
                sizeBytes = outputFile.length(),
                durationSec = globalFrame.toFloat() / FPS.toFloat(),
                frameCount = globalFrame,
            )
        } finally {
            try {
                renderer.release()
            } catch (_: Throwable) {
            }
            try {
                eglState?.release()
            } catch (_: Throwable) {
            }
            try {
                encoder?.stop()
            } catch (_: Throwable) {
            }
            try {
                encoder?.release()
            } catch (_: Throwable) {
            }
            try {
                inputSurface?.release()
            } catch (_: Throwable) {
            }
            try {
                if (muxerStarted) muxer?.stop()
            } catch (_: Throwable) {
            }
            try {
                muxer?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private data class DrainResult(val trackIndex: Int, val muxerStarted: Boolean)

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        currentTrack: Int,
        started: Boolean,
    ): DrainResult {
        var trackIndex = currentTrack
        var muxerStarted = started

        if (endOfStream) {
            encoder.signalEndOfInputStream()
        }

        val timeoutUs = if (endOfStream) 10_000L else 0L
        var eosRetries = 0
        while (true) {
            val outIndex = encoder.dequeueOutputBuffer(bufferInfo, timeoutUs)
            when {
                outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream || eosRetries++ > 80) break
                }
                outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (muxerStarted) {
                        throw IllegalStateException("Encoder output format changed twice.")
                    }
                    trackIndex = muxer.addTrack(encoder.outputFormat)
                    muxer.start()
                    muxerStarted = true
                }
                outIndex >= 0 -> {
                    val encodedData = encoder.getOutputBuffer(outIndex)
                        ?: throw IllegalStateException("Null encoder output buffer.")

                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                        bufferInfo.size = 0
                    }

                    if (bufferInfo.size != 0 && muxerStarted) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                    }

                    encoder.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
        return DrainResult(trackIndex, muxerStarted)
    }

    private fun publishToMediaStore(context: Context, sourceFile: File, fileName: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return try {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/TownStoryAI")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(sourceFile).use { input ->
                            input.copyTo(out)
                        }
                    }
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    "Movies/TownStoryAI/$fileName"
                } else {
                    "App Exports/$fileName"
                }
            } catch (_: Throwable) {
                "App Exports/$fileName"
            }
        }
        return "App Exports/$fileName"
    }

    private class EncoderEgl(surface: Surface) {
        private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

        init {
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            require(eglDisplay !== EGL14.EGL_NO_DISPLAY) { "Unable to get EGL14 display." }

            val version = IntArray(2)
            require(EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) {
                "Unable to initialize EGL14."
            }

            val attribs = intArrayOf(
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, 16,
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL_RECORDABLE_ANDROID, 1,
                EGL14.EGL_NONE,
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            require(EGL14.eglChooseConfig(eglDisplay, attribs, 0, configs, 0, 1, numConfigs, 0)) {
                "Unable to find recordable RGB8888 EGLConfig."
            }
            val config = configs[0] ?: error("No matching EGLConfig for MediaCodec surface.")

            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            eglContext = EGL14.eglCreateContext(eglDisplay, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            require(eglContext !== EGL14.EGL_NO_CONTEXT) { "Failed to create EGLContext." }

            val surfAttribs = intArrayOf(EGL14.EGL_NONE)
            eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, config, surface, surfAttribs, 0)
            require(eglSurface !== EGL14.EGL_NO_SURFACE) { "Failed to create EGL encoder surface." }
        }

        fun makeCurrent() {
            require(EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
                "eglMakeCurrent failed for video encoder."
            }
        }

        fun setPresentationTime(nanos: Long) {
            EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, nanos)
        }

        fun swapBuffers() {
            EGL14.eglSwapBuffers(eglDisplay, eglSurface)
        }

        fun release() {
            if (eglDisplay !== EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (eglSurface !== EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
                if (eglContext !== EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
                EGL14.eglTerminate(eglDisplay)
            }
            eglDisplay = EGL14.EGL_NO_DISPLAY
            eglContext = EGL14.EGL_NO_CONTEXT
            eglSurface = EGL14.EGL_NO_SURFACE
        }
    }
}
