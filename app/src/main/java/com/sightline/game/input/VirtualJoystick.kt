package com.sightline.game.input

import kotlin.math.hypot

/**
 * Smooth virtual thumbstick with deadzone and normalized output [-1, 1].
 */
class VirtualJoystick {
    var centerX = 0f
    var centerY = 0f
    var radius = 120f
    var knobX = 0f
    var knobY = 0f
    var activePointerId = -1
    var moveX = 0f
    var moveY = 0f

    fun layout(viewW: Float, viewH: Float, density: Float) {
        radius = 56f * density
        centerX = 88f * density
        centerY = viewH - 88f * density
        if (activePointerId == -1) {
            knobX = centerX
            knobY = centerY
        }
        @Suppress("UNUSED_VARIABLE")
        val unused = viewW
    }

    fun tryBegin(pointerId: Int, x: Float, y: Float): Boolean {
        if (activePointerId != -1) return false
        val dist = hypot(x - centerX, y - centerY)
        if (dist <= radius * 1.45f) {
            activePointerId = pointerId
            update(x, y)
            return true
        }
        return false
    }

    fun update(x: Float, y: Float) {
        var dx = x - centerX
        var dy = y - centerY
        val dist = hypot(dx, dy)
        if (dist > radius) {
            dx = dx / dist * radius
            dy = dy / dist * radius
        }
        knobX = centerX + dx
        knobY = centerY + dy
        val nx = dx / radius
        val ny = -dy / radius
        moveX = if (kotlin.math.abs(nx) < 0.1f) 0f else nx
        moveY = if (kotlin.math.abs(ny) < 0.1f) 0f else ny
    }

    fun end(pointerId: Int) {
        if (pointerId == activePointerId) {
            activePointerId = -1
            knobX = centerX
            knobY = centerY
            moveX = 0f
            moveY = 0f
        }
    }

    fun reset() {
        activePointerId = -1
        knobX = centerX
        knobY = centerY
        moveX = 0f
        moveY = 0f
    }
}
