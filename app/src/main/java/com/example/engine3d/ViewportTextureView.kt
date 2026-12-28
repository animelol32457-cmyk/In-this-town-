package com.example.engine3d

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.util.Log
import android.view.TextureView
import com.example.model.CharacterConfig
import com.example.model.StoryScene
import java.util.concurrent.atomic.AtomicReference

data class ViewportRenderSnapshot(
    val scene: StoryScene,
    val character: CharacterConfig,
    val elapsedSec: Float,
    val userYawDeg: Float,
    val userPitchDeg: Float,
    val showSubtitles: Boolean,
)

class ViewportTextureView(context: Context) : TextureView(context), TextureView.SurfaceTextureListener {
    private val snapshotRef = AtomicReference<ViewportRenderSnapshot?>(null)
    private var renderThread: RenderThread? = null

    init {
        isOpaque = true
        surfaceTextureListener = this
    }

    fun pushSnapshot(snapshot: ViewportRenderSnapshot) {
        snapshotRef.set(snapshot)
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        stopRenderThread()
        val thread = RenderThread(surface, width, height, snapshotRef)
        renderThread = thread
        thread.start()
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        renderThread?.updateSize(width, height)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        stopRenderThread()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    fun onHostPause() {
        renderThread?.setPaused(true)
    }

    fun onHostResume() {
        renderThread?.setPaused(false)
    }

    private fun stopRenderThread() {
        renderThread?.requestStop()
        try {
            renderThread?.join(600)
        } catch (_: InterruptedException) {
        }
        renderThread = null
    }

    private class RenderThread(
        private val surfaceTexture: SurfaceTexture,
        @Volatile private var width: Int,
        @Volatile private var height: Int,
        private val snapshotRef: AtomicReference<ViewportRenderSnapshot?>,
    ) : Thread("TownStory-GLThread") {

        @Volatile private var running = true
        @Volatile private var paused = false
        @Volatile private var sizeDirty = true

        private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
        private val renderer = BlockySceneRenderer()

        fun updateSize(w: Int, h: Int) {
            width = w.coerceAtLeast(1)
            height = h.coerceAtLeast(1)
            sizeDirty = true
        }

        fun setPaused(value: Boolean) {
            paused = value
        }

        fun requestStop() {
            running = false
            interrupt()
        }

        override fun run() {
            if (!initEgl()) {
                Log.e("ViewportTextureView", "EGL initialization failed")
                return
            }
            try {
                renderer.initGl()
                renderer.setViewport(width, height)
                sizeDirty = false

                while (running) {
                    if (paused) {
                        sleepQuietly(60)
                        continue
                    }
                    if (sizeDirty) {
                        renderer.setViewport(width, height)
                        sizeDirty = false
                    }
                    val snap = snapshotRef.get()
                    if (snap != null) {
                        renderer.drawFrame(
                            scene = snap.scene,
                            character = snap.character,
                            elapsedSec = snap.elapsedSec,
                            userYawDeg = snap.userYawDeg,
                            userPitchDeg = snap.userPitchDeg,
                            showSubtitles = snap.showSubtitles,
                            drawSubtitleOverlayInGl = false,
                        )
                        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
                    }
                    sleepQuietly(16)
                }
            } catch (t: Throwable) {
                Log.e("ViewportTextureView", "GL render error", t)
            } finally {
                renderer.release()
                releaseEgl()
            }
        }

        private fun sleepQuietly(ms: Long) {
            try {
                sleep(ms)
            } catch (_: InterruptedException) {
            }
        }

        private fun initEgl(): Boolean {
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (eglDisplay === EGL14.EGL_NO_DISPLAY) return false

            val version = IntArray(2)
            if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) return false

            val attribList = intArrayOf(
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, 16,
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_NONE,
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(eglDisplay, attribList, 0, configs, 0, 1, numConfigs, 0)) {
                return false
            }
            val config = configs[0] ?: return false

            val contextAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            eglContext = EGL14.eglCreateContext(eglDisplay, config, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
            if (eglContext === EGL14.EGL_NO_CONTEXT) return false

            val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
            eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, config, surfaceTexture, surfaceAttribs, 0)
            if (eglSurface === EGL14.EGL_NO_SURFACE) return false

            return EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
        }

        private fun releaseEgl() {
            if (eglDisplay !== EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (eglSurface !== EGL14.EGL_NO_SURFACE) {
                    EGL14.eglDestroySurface(eglDisplay, eglSurface)
                }
                if (eglContext !== EGL14.EGL_NO_CONTEXT) {
                    EGL14.eglDestroyContext(eglDisplay, eglContext)
                }
                EGL14.eglTerminate(eglDisplay)
            }
            eglDisplay = EGL14.EGL_NO_DISPLAY
            eglContext = EGL14.EGL_NO_CONTEXT
            eglSurface = EGL14.EGL_NO_SURFACE
        }
    }
}
