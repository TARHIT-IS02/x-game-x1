package com.sightline.game.world

import android.opengl.GLES30
import com.sightline.game.core.Vec3
import com.sightline.game.render.MeshFactory
import com.sightline.game.render.ShaderProgram

class SkyDome(private val shader: ShaderProgram) {
    private val sphere = MeshFactory.createSphere(stacks = 12, slices = 20)
    private var elapsed = 0f

    fun update(dt: Float) {
        elapsed += dt
    }

    fun draw(viewProj: FloatArray, camPos: Vec3, sunDir: Vec3) {
        GLES30.glDepthMask(false)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        shader.use()
        shader.setMat4("uViewProj", viewProj)
        shader.setVec3("uCameraPos", camPos.x, camPos.y, camPos.z)
        shader.setFloat("uTime", elapsed)
        shader.setVec3("uHorizon", 0.95f, 0.75f, 0.79f)
        shader.setVec3("uMid", 0.80f, 0.69f, 0.87f)
        shader.setVec3("uZenith", 0.55f, 0.65f, 0.85f)
        shader.setVec3("uLower", 0.87f, 0.70f, 0.76f)
        shader.setVec3("uSunDir", sunDir.x, sunDir.y, sunDir.z)
        sphere.draw()
        GLES30.glDepthMask(true)
    }

    fun dispose() = sphere.dispose()
}
