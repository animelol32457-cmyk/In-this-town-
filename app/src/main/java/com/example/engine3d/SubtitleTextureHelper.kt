package com.example.engine3d

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint

class SubtitleTextureHelper {
    private var textureId = 0
    private var cachedText: String? = null
    private var cachedWidth = 0
    private var hasContent = false

    fun hasSubtitle(): Boolean = hasContent && textureId != 0

    fun getTextureId(): Int = textureId

    fun ensureUploaded(text: String, viewportWidthPx: Int) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            hasContent = false
            cachedText = ""
            return
        }
        val targetWidth = viewportWidthPx.coerceIn(320, 720)
        if (cachedText == trimmed && cachedWidth == targetWidth && textureId != 0) {
            hasContent = true
            return
        }

        val targetHeight = (targetWidth * 0.34f).toInt().coerceAtLeast(140)
        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val textSize = targetWidth * 0.054f
        val maxTextWidth = (targetWidth * 0.86f).toInt()

        val fillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            this.textSize = textSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(6f, 0f, 3f, Color.argb(210, 8, 6, 16))
        }

        val layout = StaticLayout.Builder.obtain(trimmed, 0, trimmed.length, fillPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(4f, 1.08f)
            .setMaxLines(3)
            .build()

        val padX = targetWidth * 0.045f
        val padY = targetHeight * 0.08f
        val pillWidth = (0 until layout.lineCount).maxOfOrNull { layout.getLineWidth(it) } ?: 0f
        val boxW = (pillWidth + padX * 2f).coerceAtMost(targetWidth * 0.94f)
        val boxH = (layout.height + padY * 2f).coerceAtMost(targetHeight - 8f)
        val left = (targetWidth - boxW) * 0.5f
        val top = (targetHeight - boxH) * 0.5f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(182, 14, 11, 24)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 167, 139, 250)
            style = Paint.Style.STROKE
            strokeWidth = (targetWidth * 0.004f).coerceAtLeast(1.5f)
        }
        val rect = RectF(left, top, left + boxW, top + boxH)
        val radius = targetWidth * 0.036f
        canvas.drawRoundRect(rect, radius, radius, bgPaint)
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        canvas.save()
        canvas.translate((targetWidth - maxTextWidth) * 0.5f, top + padY)
        layout.draw(canvas)
        canvas.restore()

        if (textureId == 0) {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            textureId = ids[0]
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)

        bitmap.recycle()
        cachedText = trimmed
        cachedWidth = targetWidth
        hasContent = true
    }

    fun release() {
        if (textureId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(textureId), 0)
            textureId = 0
        }
        cachedText = null
        hasContent = false
    }
}
