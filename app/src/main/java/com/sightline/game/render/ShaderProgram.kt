package com.sightline.game.render

import android.content.Context
import android.opengl.GLES30

class ShaderProgram(
    context: Context,
    vertAssetPath: String,
    fragAssetPath: String
) {
    val programId: Int
    private val uniformCache = HashMap<String, Int>()

    init {
        val vertSrc = context.assets.open(vertAssetPath).bufferedReader().use { it.readText() }
        val fragSrc = context.assets.open(fragAssetPath).bufferedReader().use { it.readText() }
        val vs = compile(GLES30.GL_VERTEX_SHADER, vertSrc, vertAssetPath)
        val fs = compile(GLES30.GL_FRAGMENT_SHADER, fragSrc, fragAssetPath)
        val id = GLES30.glCreateProgram()
        GLES30.glAttachShader(id, vs)
        GLES30.glAttachShader(id, fs)
        GLES30.glLinkProgram(id)
        val status = IntArray(1)
        GLES30.glGetProgramiv(id, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES30.glGetProgramInfoLog(id)
            GLES30.glDeleteProgram(id)
            throw RuntimeException("Shader link error ($vertAssetPath + $fragAssetPath): $log")
        }
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        programId = id
    }

    private fun compile(type: Int, src: String, label: String): Int {
        val id = GLES30.glCreateShader(type)
        GLES30.glShaderSource(id, src)
        GLES30.glCompileShader(id)
        val status = IntArray(1)
        GLES30.glGetShaderiv(id, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES30.glGetShaderInfoLog(id)
            GLES30.glDeleteShader(id)
            throw RuntimeException("Shader compile error ($label): $log")
        }
        return id
    }

    fun use() {
        GLES30.glUseProgram(programId)
    }

    fun uniform(name: String): Int =
        uniformCache.getOrPut(name) { GLES30.glGetUniformLocation(programId, name) }

    fun setMat4(name: String, m: FloatArray) {
        GLES30.glUniformMatrix4fv(uniform(name), 1, false, m, 0)
    }

    fun setMat3(name: String, m: FloatArray) {
        GLES30.glUniformMatrix3fv(uniform(name), 1, false, m, 0)
    }

    fun setVec3(name: String, x: Float, y: Float, z: Float) {
        GLES30.glUniform3f(uniform(name), x, y, z)
    }

    fun setVec2(name: String, x: Float, y: Float) {
        GLES30.glUniform2f(uniform(name), x, y)
    }

    fun setFloat(name: String, v: Float) {
        GLES30.glUniform1f(uniform(name), v)
    }

    fun setInt(name: String, v: Int) {
        GLES30.glUniform1i(uniform(name), v)
    }

    fun dispose() {
        GLES30.glDeleteProgram(programId)
    }
}
