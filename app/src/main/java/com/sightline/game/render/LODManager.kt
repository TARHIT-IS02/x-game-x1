package com.sightline.game.render

import com.sightline.game.core.GraphicsQuality
import com.sightline.game.core.Vec3

enum class LodLevel {
    HIGH,
    MEDIUM,
    CULLED
}

/**
 * Distance-based LOD selector + simple forward cone frustum culling.
 */
class LODManager {
    private var cullDistance = 120f
    private var medDistance = 36f

    fun configure(quality: GraphicsQuality) {
        if (quality == GraphicsQuality.HIGH) {
            medDistance = 40f
            cullDistance = 135f
        } else {
            medDistance = 24f
            cullDistance = 88f
        }
    }

    fun evaluate(camPos: Vec3, camForward: Vec3, objPos: Vec3, radius: Float = 2.5f): LodLevel {
        val dx = objPos.x - camPos.x
        val dy = objPos.y - camPos.y
        val dz = objPos.z - camPos.z
        val dist = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
        if (dist - radius > cullDistance) return LodLevel.CULLED
        if (dist > radius + 3f) {
            val dot = (dx * camForward.x + dy * camForward.y + dz * camForward.z) / dist
            if (dot < -0.35f) return LodLevel.CULLED
        }
        return if (dist > medDistance) LodLevel.MEDIUM else LodLevel.HIGH
    }
}
