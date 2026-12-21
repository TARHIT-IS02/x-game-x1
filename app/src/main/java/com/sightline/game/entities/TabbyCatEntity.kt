package com.sightline.game.entities

import com.sightline.game.core.Vec3
import kotlin.math.sin

class TabbyCatEntity(val pos: Vec3) {
    var tailAngle = 0f
    private var t = 0f

    fun update(dt: Float) {
        t += dt
        tailAngle = sin(t * 2.4f) * 0.35f
    }
}
