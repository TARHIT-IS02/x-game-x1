package com.sightline.game.entities

import com.sightline.game.core.Vec3

class Player {
    val pos = Vec3(0f, 0f, 10.6f)
    val vel = Vec3(0f, 0f, 0f)
    var yaw = 0f
    var pitch = -0.02f
    val onGroundRef = booleanArrayOf(true)
    val coyoteRef = floatArrayOf(0f)
    val jumpBufRef = floatArrayOf(0f)
    var headBobPhase = 0f
    var stepDistAccum = 0f

    fun reset(spawn: Vec3, spawnYaw: Float) {
        pos.copyFrom(spawn)
        vel.set(0f, 0f, 0f)
        yaw = spawnYaw
        pitch = -0.02f
        onGroundRef[0] = true
        coyoteRef[0] = 0f
        jumpBufRef[0] = 0f
        headBobPhase = 0f
        stepDistAccum = 0f
    }
}
