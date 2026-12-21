package com.sightline.game.input

import android.graphics.RectF
import kotlin.math.hypot

enum class ActionType {
    USE,
    PLACE,
    JUMP,
    SPRINT,
    REWIND,
    PAUSE,
    MUTE
}

data class CircleButton(
    val type: ActionType,
    val label: String,
    var cx: Float = 0f,
    var cy: Float = 0f,
    var radius: Float = 44f
) {
    fun contains(x: Float, y: Float): Boolean = hypot(x - cx, y - cy) <= radius * 1.15f
}

class ActionButtons {
    val useBtn = CircleButton(ActionType.USE, "USE")
    val placeBtn = CircleButton(ActionType.PLACE, "STAMP")
    val jumpBtn = CircleButton(ActionType.JUMP, "JUMP")
    val sprintBtn = CircleButton(ActionType.SPRINT, "RUN")
    val rewindRect = RectF()
    val muteRect = RectF()
    val pauseRect = RectF()

    var sprintHeld = false
    var jumpHeld = false
    private var sprintPointerId = -1
    private var jumpPointerId = -1

    fun layout(viewW: Float, viewH: Float, density: Float) {
        useBtn.radius = 30f * density
        useBtn.cx = viewW - 58f * density
        useBtn.cy = viewH - 134f * density

        placeBtn.radius = 28f * density
        placeBtn.cx = viewW - 132f * density
        placeBtn.cy = viewH - 134f * density

        jumpBtn.radius = 30f * density
        jumpBtn.cx = viewW - 58f * density
        jumpBtn.cy = viewH - 64f * density

        sprintBtn.radius = 24f * density
        sprintBtn.cx = viewW - 132f * density
        sprintBtn.cy = viewH - 64f * density

        val size = 38f * density
        val top = 14f * density
        val gap = 8f * density
        pauseRect.set(viewW - 14f * density - size, top, viewW - 14f * density, top + size)
        muteRect.set(pauseRect.left - gap - size, top, pauseRect.left - gap, top + size)
        rewindRect.set(muteRect.left - gap - size, top, muteRect.left - gap, top + size)
    }

    fun onDown(pointerId: Int, x: Float, y: Float, showStamp: Boolean): ActionType? {
        if (pauseRect.contains(x, y)) return ActionType.PAUSE
        if (muteRect.contains(x, y)) return ActionType.MUTE
        if (rewindRect.contains(x, y)) return ActionType.REWIND
        if (useBtn.contains(x, y)) return ActionType.USE
        if (showStamp && placeBtn.contains(x, y)) return ActionType.PLACE
        if (jumpBtn.contains(x, y)) {
            jumpPointerId = pointerId
            jumpHeld = true
            return ActionType.JUMP
        }
        if (sprintBtn.contains(x, y)) {
            sprintPointerId = pointerId
            sprintHeld = true
            return ActionType.SPRINT
        }
        return null
    }

    fun onUp(pointerId: Int) {
        if (pointerId == jumpPointerId) {
            jumpPointerId = -1
            jumpHeld = false
        }
        if (pointerId == sprintPointerId) {
            sprintPointerId = -1
            sprintHeld = false
        }
    }

    fun reset() {
        jumpPointerId = -1
        sprintPointerId = -1
        jumpHeld = false
        sprintHeld = false
    }
}
