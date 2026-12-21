package com.sightline.game.render

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interleaved VAO/VBO mesh: [px, py, pz, nx, ny, nz, u, v] (8 floats per vertex).
 */
class Mesh(vertices: FloatArray) {
    val vaoId: Int
    val vboId: Int
    val vertexCount: Int = vertices.size / 8

    init {
        val vao = IntArray(1)
        val vbo = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(1, vbo, 0)
        vaoId = vao[0]
        vboId = vbo[0]

        val buf = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(vertices)
        buf.position(0)

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, buf, GLES30.GL_STATIC_DRAW)

        val stride = 8 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)
        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, vertexCount)
        GLES30.glBindVertexArray(0)
    }

    fun dispose() {
        GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
    }
}

object MeshFactory {
    private fun push(list: MutableList<Float>, x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
        list.add(x); list.add(y); list.add(z)
        list.add(nx); list.add(ny); list.add(nz)
        list.add(u); list.add(v)
    }

    fun createBox(): Mesh {
        val v = ArrayList<Float>(36 * 8)
        // Front (+Z)
        push(v, -0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 0f, 1f)
        push(v, 0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 1f, 1f)
        push(v, 0.5f, 0.5f, 0.5f, 0f, 0f, 1f, 1f, 0f)
        push(v, -0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 0f, 1f)
        push(v, 0.5f, 0.5f, 0.5f, 0f, 0f, 1f, 1f, 0f)
        push(v, -0.5f, 0.5f, 0.5f, 0f, 0f, 1f, 0f, 0f)
        // Back (-Z)
        push(v, 0.5f, -0.5f, -0.5f, 0f, 0f, -1f, 0f, 1f)
        push(v, -0.5f, -0.5f, -0.5f, 0f, 0f, -1f, 1f, 1f)
        push(v, -0.5f, 0.5f, -0.5f, 0f, 0f, -1f, 1f, 0f)
        push(v, 0.5f, -0.5f, -0.5f, 0f, 0f, -1f, 0f, 1f)
        push(v, -0.5f, 0.5f, -0.5f, 0f, 0f, -1f, 1f, 0f)
        push(v, 0.5f, 0.5f, -0.5f, 0f, 0f, -1f, 0f, 0f)
        // Left (-X)
        push(v, -0.5f, -0.5f, -0.5f, -1f, 0f, 0f, 0f, 1f)
        push(v, -0.5f, -0.5f, 0.5f, -1f, 0f, 0f, 1f, 1f)
        push(v, -0.5f, 0.5f, 0.5f, -1f, 0f, 0f, 1f, 0f)
        push(v, -0.5f, -0.5f, -0.5f, -1f, 0f, 0f, 0f, 1f)
        push(v, -0.5f, 0.5f, 0.5f, -1f, 0f, 0f, 1f, 0f)
        push(v, -0.5f, 0.5f, -0.5f, -1f, 0f, 0f, 0f, 0f)
        // Right (+X)
        push(v, 0.5f, -0.5f, 0.5f, 1f, 0f, 0f, 0f, 1f)
        push(v, 0.5f, -0.5f, -0.5f, 1f, 0f, 0f, 1f, 1f)
        push(v, 0.5f, 0.5f, -0.5f, 1f, 0f, 0f, 1f, 0f)
        push(v, 0.5f, -0.5f, 0.5f, 1f, 0f, 0f, 0f, 1f)
        push(v, 0.5f, 0.5f, -0.5f, 1f, 0f, 0f, 1f, 0f)
        push(v, 0.5f, 0.5f, 0.5f, 1f, 0f, 0f, 0f, 0f)
        // Top (+Y)
        push(v, -0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 0f, 1f)
        push(v, 0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 1f, 1f)
        push(v, 0.5f, 0.5f, -0.5f, 0f, 1f, 0f, 1f, 0f)
        push(v, -0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 0f, 1f)
        push(v, 0.5f, 0.5f, -0.5f, 0f, 1f, 0f, 1f, 0f)
        push(v, -0.5f, 0.5f, -0.5f, 0f, 1f, 0f, 0f, 0f)
        // Bottom (-Y)
        push(v, -0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 0f, 1f)
        push(v, 0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 1f, 1f)
        push(v, 0.5f, -0.5f, 0.5f, 0f, -1f, 0f, 1f, 0f)
        push(v, -0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 0f, 1f)
        push(v, 0.5f, -0.5f, 0.5f, 0f, -1f, 0f, 1f, 0f)
        push(v, -0.5f, -0.5f, 0.5f, 0f, -1f, 0f, 0f, 0f)
        return Mesh(v.toFloatArray())
    }

    fun createQuad(u0: Float = 0f, u1: Float = 1f): Mesh {
        val v = ArrayList<Float>(6 * 8)
        push(v, -0.5f, -0.5f, 0f, 0f, 0f, 1f, u0, 1f)
        push(v, 0.5f, -0.5f, 0f, 0f, 0f, 1f, u1, 1f)
        push(v, 0.5f, 0.5f, 0f, 0f, 0f, 1f, u1, 0f)
        push(v, -0.5f, -0.5f, 0f, 0f, 0f, 1f, u0, 1f)
        push(v, 0.5f, 0.5f, 0f, 0f, 0f, 1f, u1, 0f)
        push(v, -0.5f, 0.5f, 0f, 0f, 0f, 1f, u0, 0f)
        return Mesh(v.toFloatArray())
    }

    fun createCylinder(segments: Int = 12): Mesh {
        val v = ArrayList<Float>()
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val x0 = cos(a0) * 0.5f; val z0 = sin(a0) * 0.5f
            val x1 = cos(a1) * 0.5f; val z1 = sin(a1) * 0.5f
            // Side quad
            push(v, x0, -0.5f, z0, cos(a0), 0f, sin(a0), 0f, 1f)
            push(v, x1, -0.5f, z1, cos(a1), 0f, sin(a1), 1f, 1f)
            push(v, x1, 0.5f, z1, cos(a1), 0f, sin(a1), 1f, 0f)
            push(v, x0, -0.5f, z0, cos(a0), 0f, sin(a0), 0f, 1f)
            push(v, x1, 0.5f, z1, cos(a1), 0f, sin(a1), 1f, 0f)
            push(v, x0, 0.5f, z0, cos(a0), 0f, sin(a0), 0f, 0f)
            // Top cap
            push(v, 0f, 0.5f, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            push(v, x0, 0.5f, z0, 0f, 1f, 0f, 0.5f + x0, 0.5f + z0)
            push(v, x1, 0.5f, z1, 0f, 1f, 0f, 0.5f + x1, 0.5f + z1)
        }
        return Mesh(v.toFloatArray())
    }

    fun createCone(segments: Int = 8): Mesh {
        val v = ArrayList<Float>()
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val x0 = cos(a0) * 0.5f; val z0 = sin(a0) * 0.5f
            val x1 = cos(a1) * 0.5f; val z1 = sin(a1) * 0.5f
            val mx = cos((a0 + a1) * 0.5f)
            val mz = sin((a0 + a1) * 0.5f)
            push(v, x0, -0.5f, z0, mx, 0.45f, mz, 0f, 1f)
            push(v, x1, -0.5f, z1, mx, 0.45f, mz, 1f, 1f)
            push(v, 0f, 0.5f, 0f, mx, 0.45f, mz, 0.5f, 0f)
        }
        return Mesh(v.toFloatArray())
    }

    fun createSphere(stacks: Int = 10, slices: Int = 14): Mesh {
        val v = ArrayList<Float>()
        for (st in 0 until stacks) {
            val p0 = (st.toFloat() / stacks) * PI.toFloat() - PI.toFloat() * 0.5f
            val p1 = ((st + 1).toFloat() / stacks) * PI.toFloat() - PI.toFloat() * 0.5f
            for (sl in 0 until slices) {
                val t0 = (sl.toFloat() / slices) * 2f * PI.toFloat()
                val t1 = ((sl + 1).toFloat() / slices) * 2f * PI.toFloat()
                val ax = cos(p0) * cos(t0); val ay = sin(p0); val az = cos(p0) * sin(t0)
                val bx = cos(p0) * cos(t1); val by = sin(p0); val bz = cos(p0) * sin(t1)
                val cx = cos(p1) * cos(t1); val cy = sin(p1); val cz = cos(p1) * sin(t1)
                val dx = cos(p1) * cos(t0); val dy = sin(p1); val dz = cos(p1) * sin(t0)
                push(v, ax * 0.5f, ay * 0.5f, az * 0.5f, ax, ay, az, 0f, 0f)
                push(v, bx * 0.5f, by * 0.5f, bz * 0.5f, bx, by, bz, 1f, 0f)
                push(v, cx * 0.5f, cy * 0.5f, cz * 0.5f, cx, cy, cz, 1f, 1f)
                push(v, ax * 0.5f, ay * 0.5f, az * 0.5f, ax, ay, az, 0f, 0f)
                push(v, cx * 0.5f, cy * 0.5f, cz * 0.5f, cx, cy, cz, 1f, 1f)
                push(v, dx * 0.5f, dy * 0.5f, dz * 0.5f, dx, dy, dz, 0f, 1f)
            }
        }
        return Mesh(v.toFloatArray())
    }
}
