package com.sightline.game.entities

import com.sightline.game.core.Vec3

class TeleporterEntity(
    val pos: Vec3,
    var yaw: Float = 0f,
    var powered: Boolean = true,
    var visible: Boolean = true
) {
    var pulsePhase = 0f

    fun update(dt: Float) {
        if (visible && powered) {
            pulsePhase += dt * 2.2f
        }
    }
}
