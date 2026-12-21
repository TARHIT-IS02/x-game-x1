package com.sightline.game.render

import com.sightline.game.core.GraphicsQuality
import com.sightline.game.core.Vec3

/**
 * Warm sunset directional key light + cool lavender hemisphere fill + horizon fog.
 */
class LightingRig {
    val sunDir = Vec3(-0.35f, 0.45f, 0.65f).normalized()
    var sunR = 1.0f; var sunG = 0.85f; var sunB = 0.71f
    var skyR = 0.72f; var skyG = 0.64f; var skyB = 0.86f
    var gndR = 0.46f; var gndG = 0.33f; var gndB = 0.31f
    var fogR = 0.89f; var fogG = 0.71f; var fogB = 0.77f
    var fogDensity = 0.0115f

    fun applyQuality(quality: GraphicsQuality) {
        fogDensity = if (quality == GraphicsQuality.HIGH) 0.0115f else 0.016f
    }

    fun bindTo(shader: ShaderProgram) {
        shader.setVec3("uSunDir", sunDir.x, sunDir.y, sunDir.z)
        shader.setVec3("uSunColor", sunR, sunG, sunB)
        shader.setVec3("uSkyFillColor", skyR, skyG, skyB)
        shader.setVec3("uGroundFillColor", gndR, gndG, gndB)
        shader.setVec3("uFogColor", fogR, fogG, fogB)
        shader.setFloat("uFogDensity", fogDensity)
    }
}
