package com.sightline.game.input

import com.sightline.game.core.MathUtils

/**
 * Right-half touch-drag camera look controller with pitch clamp.
 */
class CameraController {
    var activePointerId = -1
    private var lastX = 0f
    private var lastY = 0f
    private var pendingYaw = 0f
    private var pendingPitch = 0f
    var sensitivity = 0.0046f

    fun tryBegin(pointerId: Int, x: Float, y: Float, viewW: Float): Boolean {
        if (activePointerId != -1 || x < viewW * 0.42f) return false
        activePointerId = pointerId
        lastX = x
        lastY = y
        return true
    }

    fun move(x: Float, y: Float) {
        val dx = x - lastX
        val dy = y - lastY
        lastX = x
        lastY = y
        pendingYaw -= dx * sensitivity
        pendingPitch -= dy * sensitivity
    }

    fun end(pointerId: Int) {
        if (pointerId == activePointerId) activePointerId = -1
    }

    fun consume(yawPitchOut: FloatArray) {
        yawPitchOut[0] += pendingYaw
        yawPitchOut[1] = MathUtils.clamp(yawPitchOut[1] + pendingPitch, -1.25f, 1.25f)
        pendingYaw = 0f
        pendingPitch = 0f
    }

    fun reset() {
        activePointerId = -1
        pendingYaw = 0f
        pendingPitch = 0f
    }
}
