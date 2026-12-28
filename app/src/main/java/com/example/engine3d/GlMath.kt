package com.example.engine3d

import android.opengl.Matrix
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object GlMath {
    const val DEG_TO_RAD = (PI / 180.0).toFloat()

    fun hexToRgba(hex: Int, alpha: Float = 1f): FloatArray {
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        return floatArrayOf(r, g, b, alpha)
    }

    fun darken(hex: Int, factor: Float): Int {
        val r = (((hex shr 16) and 0xFF) * factor).toInt().coerceIn(0, 255)
        val g = (((hex shr 8) and 0xFF) * factor).toInt().coerceIn(0, 255)
        val b = ((hex and 0xFF) * factor).toInt().coerceIn(0, 255)
        return (r shl 16) or (g shl 8) or b
    }

    fun lighten(hex: Int, amount: Float): Int {
        val r = (((hex shr 16) and 0xFF) + (255 - ((hex shr 16) and 0xFF)) * amount).toInt().coerceIn(0, 255)
        val g = (((hex shr 8) and 0xFF) + (255 - ((hex shr 8) and 0xFF)) * amount).toInt().coerceIn(0, 255)
        val b = ((hex and 0xFF) + (255 - (hex and 0xFF)) * amount).toInt().coerceIn(0, 255)
        return (r shl 16) or (g shl 8) or b
    }

    fun clamp01(v: Float): Float = max(0f, min(1f, v))

    fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = clamp01((x - edge0) / (edge1 - edge0))
        return t * t * (3f - 2f * t)
    }

    fun easeOutBack(tRaw: Float): Float {
        val t = clamp01(tRaw)
        val c1 = 1.70158f
        val c3 = c1 + 1f
        val x = t - 1f
        return 1f + c3 * x * x * x + c1 * x * x
    }

    fun easeInQuad(tRaw: Float): Float {
        val t = clamp01(tRaw)
        return t * t
    }

    fun bounceDecay(tRaw: Float): Float {
        val t = clamp01(tRaw)
        return kotlin.math.abs(sin(t * PI.toFloat() * 2.5f)) * (1f - t) * (1f - t)
    }

    fun setIdentity(m: FloatArray) = Matrix.setIdentityM(m, 0)

    fun copy(dst: FloatArray, src: FloatArray) {
        System.arraycopy(src, 0, dst, 0, 16)
    }

    fun translate(m: FloatArray, x: Float, y: Float, z: Float) = Matrix.translateM(m, 0, x, y, z)

    fun rotateX(m: FloatArray, deg: Float) = Matrix.rotateM(m, 0, deg, 1f, 0f, 0f)

    fun rotateY(m: FloatArray, deg: Float) = Matrix.rotateM(m, 0, deg, 0f, 1f, 0f)

    fun rotateZ(m: FloatArray, deg: Float) = Matrix.rotateM(m, 0, deg, 0f, 0f, 1f)

    fun scale(m: FloatArray, x: Float, y: Float, z: Float) = Matrix.scaleM(m, 0, x, y, z)
}

class BoxCommand(
    val matrix: FloatArray,
    val r: Float,
    val g: Float,
    val b: Float,
    val a: Float = 1f,
    val emissive: Float = 0f,
    val specularity: Float = 0.25f,
    val unlit: Boolean = false,
)

class BoxBatch {
    val commands = ArrayList<BoxCommand>(256)
    private val temp = FloatArray(16)

    fun clear() {
        commands.clear()
    }

    fun addBox(
        parent: FloatArray?,
        cx: Float,
        cy: Float,
        cz: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        colorHex: Int,
        alpha: Float = 1f,
        emissive: Float = 0f,
        specularity: Float = 0.22f,
        unlit: Boolean = false,
        rx: Float = 0f,
        ry: Float = 0f,
        rz: Float = 0f,
    ) {
        val m = FloatArray(16)
        if (parent != null) {
            GlMath.copy(m, parent)
        } else {
            GlMath.setIdentity(m)
        }
        GlMath.translate(m, cx, cy, cz)
        if (ry != 0f) GlMath.rotateY(m, ry)
        if (rx != 0f) GlMath.rotateX(m, rx)
        if (rz != 0f) GlMath.rotateZ(m, rz)
        GlMath.scale(m, sx, sy, sz)

        val r = ((colorHex shr 16) and 0xFF) / 255f
        val g = ((colorHex shr 8) and 0xFF) / 255f
        val b = (colorHex and 0xFF) / 255f
        commands.add(BoxCommand(m, r, g, b, alpha, emissive, specularity, unlit))
    }

    fun buildMatrix(
        parent: FloatArray?,
        tx: Float = 0f,
        ty: Float = 0f,
        tz: Float = 0f,
        rx: Float = 0f,
        ry: Float = 0f,
        rz: Float = 0f,
    ): FloatArray {
        val out = FloatArray(16)
        if (parent != null) {
            GlMath.copy(temp, parent)
        } else {
            GlMath.setIdentity(temp)
        }
        GlMath.translate(temp, tx, ty, tz)
        if (ry != 0f) GlMath.rotateY(temp, ry)
        if (rx != 0f) GlMath.rotateX(temp, rx)
        if (rz != 0f) GlMath.rotateZ(temp, rz)
        GlMath.copy(out, temp)
        return out
    }
}
