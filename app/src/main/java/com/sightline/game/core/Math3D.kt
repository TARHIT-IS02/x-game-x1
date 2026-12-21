package com.sightline.game.core

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun copyFrom(o: Vec3) {
        x = o.x
        y = o.y
        z = o.z
    }

    fun set(nx: Float, ny: Float, nz: Float) {
        x = nx
        y = ny
        z = nz
    }

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): Vec3 {
        val len = length()
        return if (len < 1e-6f) Vec3(0f, 0f, -1f) else Vec3(x / len, y / len, z / len)
    }

    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z

    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )

    fun distanceTo(o: Vec3): Float = sqrt((x - o.x) * (x - o.x) + (y - o.y) * (y - o.y) + (z - o.z) * (z - o.z))

    fun horizDistanceTo(o: Vec3): Float = hypot(x - o.x, z - o.z)
}

data class AABB(
    val id: String,
    var minX: Float,
    var maxX: Float,
    var minY: Float,
    var maxY: Float,
    var minZ: Float,
    var maxZ: Float,
    var active: Boolean = true,
    val carveGroup: String? = null
) {
    fun centerX(): Float = (minX + maxX) * 0.5f
    fun centerY(): Float = (minY + maxY) * 0.5f
    fun centerZ(): Float = (minZ + maxZ) * 0.5f
}

object MathUtils {
    fun clamp(v: Float, lo: Float, hi: Float): Float = if (v < lo) lo else if (v > hi) hi else v

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun setIdentity(m: FloatArray) {
        for (i in 0..15) m[i] = 0f
        m[0] = 1f
        m[5] = 1f
        m[10] = 1f
        m[15] = 1f
    }

    fun setModelTRS(
        out: FloatArray,
        tx: Float,
        ty: Float,
        tz: Float,
        rotX: Float,
        rotY: Float,
        rotZ: Float,
        sx: Float,
        sy: Float,
        sz: Float
    ) {
        android.opengl.Matrix.setIdentityM(out, 0)
        android.opengl.Matrix.translateM(out, 0, tx, ty, tz)
        if (rotY != 0f) android.opengl.Matrix.rotateM(out, 0, Math.toDegrees(rotY.toDouble()).toFloat(), 0f, 1f, 0f)
        if (rotX != 0f) android.opengl.Matrix.rotateM(out, 0, Math.toDegrees(rotX.toDouble()).toFloat(), 1f, 0f, 0f)
        if (rotZ != 0f) android.opengl.Matrix.rotateM(out, 0, Math.toDegrees(rotZ.toDouble()).toFloat(), 0f, 0f, 1f)
        android.opengl.Matrix.scaleM(out, 0, sx, sy, sz)
    }

    /**
     * Computes column-major inverse-transpose of the upper-left 3x3 of [model]
     * so OpenGL reads it directly as (M^-1)^T with glUniformMatrix3fv(..., false, out, 0).
     */
    fun extractNormalMatrix(model: FloatArray, out: FloatArray) {
        // OpenGL column-major columns of M:
        val a00 = model[0]; val a01 = model[1]; val a02 = model[2] // col 0
        val a10 = model[4]; val a11 = model[5]; val a12 = model[6] // col 1
        val a20 = model[8]; val a21 = model[9]; val a22 = model[10] // col 2

        val b01 = a22 * a11 - a12 * a21
        val b11 = -a22 * a10 + a12 * a20
        val b21 = a21 * a10 - a11 * a20
        val det = a00 * b01 + a01 * b11 + a02 * b21
        if (kotlin.math.abs(det) < 1e-6f) {
            out[0] = 1f; out[1] = 0f; out[2] = 0f
            out[3] = 0f; out[4] = 1f; out[5] = 0f
            out[6] = 0f; out[7] = 0f; out[8] = 1f
            return
        }
        val invDet = 1f / det
        // Column 0 of (M^-1)^T = cofactor col 0 / det
        out[0] = b01 * invDet
        out[1] = b11 * invDet
        out[2] = b21 * invDet
        // Column 1 of (M^-1)^T = cofactor col 1 / det
        out[3] = (-a22 * a01 + a02 * a21) * invDet
        out[4] = (a22 * a00 - a02 * a20) * invDet
        out[5] = (-a21 * a00 + a01 * a20) * invDet
        // Column 2 of (M^-1)^T = cofactor col 2 / det
        out[6] = (a12 * a01 - a02 * a11) * invDet
        out[7] = (-a12 * a00 + a02 * a10) * invDet
        out[8] = (a11 * a00 - a01 * a10) * invDet
    }

    fun forwardFromYawPitch(yaw: Float, pitch: Float): Vec3 {
        val cp = cos(pitch)
        return Vec3(
            -sin(yaw) * cp,
            sin(pitch),
            -cos(yaw) * cp
        ).normalized()
    }
}
