package com.sightline.game.core

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

object GameLogic {
    const val PLAYER_RADIUS = 0.42f
    const val PLAYER_HEIGHT = 1.72f
    const val EYE_OFFSET = 1.54f
    const val STEP_HEIGHT = 0.56f
    const val GRAVITY = 21.5f
    const val JUMP_VELOCITY = 8.1f
    const val WALK_SPEED = 5.4f
    const val SPRINT_SPEED = 8.1f
    const val COYOTE_TIME = 0.11f
    const val JUMP_BUFFER_TIME = 0.12f

    fun computeAlignmentScore(
        playerEye: Vec3,
        viewDir: Vec3,
        spot: SweetSpot,
        snapThreshold: Float = 0.80f
    ): AlignmentResult {
        val dx = playerEye.x - spot.pos.x
        val dy = playerEye.y - spot.pos.y
        val dz = playerEye.z - spot.pos.z
        val horizDist = hypot(dx, dz)
        val absDy = abs(dy)
        val tooLow = spot.minY != null && playerEye.y < spot.minY

        val distNorm = MathUtils.clamp(1f - horizDist / spot.maxDist, 0f, 1f)
        val vertNorm = MathUtils.clamp(1f - absDy / max(0.5f, spot.maxVertDiff), 0f, 1f)
        val distanceRatio = distNorm * vertNorm

        val nView = viewDir.normalized()
        val nTarget = spot.lookDir.normalized()
        val dot = nView.dot(nTarget)
        val angleRatio = MathUtils.clamp((dot - spot.minDot) / max(0.01f, 1f - spot.minDot), 0f, 1f)

        var score = sqrt(distanceRatio) * angleRatio.pow(0.72f)
        if (tooLow) score *= 0.25f
        score = MathUtils.clamp(score, 0f, 1f)

        val aligned = !tooLow &&
            score >= snapThreshold &&
            horizDist <= spot.maxDist * 0.72f &&
            dot >= spot.minDot

        return AlignmentResult(score = score, aligned = aligned, tooLow = tooLow)
    }

    fun boxOverlapsColumn(
        box: AABB,
        x: Float,
        footY: Float,
        z: Float,
        radius: Float = PLAYER_RADIUS,
        height: Float = PLAYER_HEIGHT
    ): Boolean {
        if (!box.active) return false
        return x + radius > box.minX &&
            x - radius < box.maxX &&
            z + radius > box.minZ &&
            z - radius < box.maxZ &&
            footY + height > box.minY + 0.02f &&
            footY < box.maxY - 0.02f
    }

    fun collidesAt(solids: List<AABB>, x: Float, y: Float, z: Float): Boolean {
        for (i in solids.indices) {
            if (boxOverlapsColumn(solids[i], x, y, z)) return true
        }
        return false
    }

    fun resolveMovement(
        pos: Vec3,
        vel: Vec3,
        onGroundRef: BooleanArray,
        coyoteRef: FloatArray,
        jumpBufRef: FloatArray,
        moveX: Float,
        moveZ: Float,
        sprint: Boolean,
        jumpJustPressed: Boolean,
        jumpHeld: Boolean,
        solids: List<AABB>,
        rawDt: Float
    ): Pair<Boolean, Boolean> {
        val dt = MathUtils.clamp(rawDt, 0f, 0.05f)
        val wasGrounded = onGroundRef[0]

        if (wasGrounded) coyoteRef[0] = COYOTE_TIME
        else coyoteRef[0] = max(0f, coyoteRef[0] - dt)

        if (jumpJustPressed) jumpBufRef[0] = JUMP_BUFFER_TIME
        else jumpBufRef[0] = max(0f, jumpBufRef[0] - dt)

        val targetSpeed = if (sprint) SPRINT_SPEED else WALK_SPEED
        val moveLen = hypot(moveX, moveZ)
        val nx = if (moveLen > 1e-4f) moveX / max(1f, moveLen) else 0f
        val nz = if (moveLen > 1e-4f) moveZ / max(1f, moveLen) else 0f
        val accel = if (wasGrounded) 14f else 7.5f
        val blend = 1f - exp(-accel * dt)
        vel.x += (nx * targetSpeed - vel.x) * blend
        vel.z += (nz * targetSpeed - vel.z) * blend

        var jumped = false
        if (jumpBufRef[0] > 0f && coyoteRef[0] > 0f) {
            vel.y = JUMP_VELOCITY
            onGroundRef[0] = false
            coyoteRef[0] = 0f
            jumpBufRef[0] = 0f
            jumped = true
        }

        if (!jumpHeld && vel.y > 0.5f) {
            vel.y *= 1f - 0.55f * dt * 8f
        }
        vel.y = max(-28f, vel.y - GRAVITY * dt)

        // X sweep with stair step-up
        val nextX = pos.x + vel.x * dt
        var blockX = false
        for (i in solids.indices) {
            val b = solids[i]
            if (boxOverlapsColumn(b, nextX, pos.y, pos.z)) {
                val step = b.maxY - pos.y
                if (onGroundRef[0] && step > 0f && step <= STEP_HEIGHT && !collidesAt(solids, nextX, b.maxY, pos.z)) {
                    pos.y = b.maxY
                    continue
                }
                blockX = true
                break
            }
        }
        if (!blockX) pos.x = nextX else vel.x = 0f

        // Z sweep with stair step-up
        val nextZ = pos.z + vel.z * dt
        var blockZ = false
        for (i in solids.indices) {
            val b = solids[i]
            if (boxOverlapsColumn(b, pos.x, pos.y, nextZ)) {
                val step = b.maxY - pos.y
                if (onGroundRef[0] && step > 0f && step <= STEP_HEIGHT && !collidesAt(solids, pos.x, b.maxY, nextZ)) {
                    pos.y = b.maxY
                    continue
                }
                blockZ = true
                break
            }
        }
        if (!blockZ) pos.z = nextZ else vel.z = 0f

        // Vertical resolution
        val nextY = pos.y + vel.y * dt
        var grounded = false
        if (vel.y <= 0f) {
            var supportY = Float.NEGATIVE_INFINITY
            for (i in solids.indices) {
                val b = solids[i]
                if (!b.active) continue
                val inXZ = pos.x + PLAYER_RADIUS > b.minX &&
                    pos.x - PLAYER_RADIUS < b.maxX &&
                    pos.z + PLAYER_RADIUS > b.minZ &&
                    pos.z - PLAYER_RADIUS < b.maxZ
                if (inXZ && pos.y >= b.maxY - 0.14f && nextY <= b.maxY + 0.02f) {
                    if (b.maxY > supportY) supportY = b.maxY
                }
            }
            if (supportY > Float.NEGATIVE_INFINITY) {
                pos.y = supportY
                vel.y = 0f
                grounded = true
            } else {
                pos.y = nextY
            }
        } else {
            var hitHead = false
            for (i in solids.indices) {
                val b = solids[i]
                if (boxOverlapsColumn(b, pos.x, nextY, pos.z)) {
                    pos.y = b.minY - PLAYER_HEIGHT
                    vel.y = 0f
                    hitHead = true
                    break
                }
            }
            if (!hitHead) pos.y = nextY
        }

        onGroundRef[0] = grounded
        return Pair(jumped, !wasGrounded && grounded)
    }

    fun evaluateCircuitPad(pad: CircuitPadState, batteryPositions: List<Vec3>): Pair<Int, Boolean> {
        var count = 0
        for (p in batteryPositions) {
            val inXZ = abs(p.x - pad.center.x) <= pad.halfWidth &&
                abs(p.z - pad.center.z) <= pad.halfDepth
            val inY = abs(p.y - pad.center.y) <= 1.25f
            if (inXZ && inY) count++
        }
        return Pair(count, count >= pad.requiredCount)
    }

    fun shouldCarveWall(wall: AABB, placeCenter: Vec3, radius: Float): Boolean {
        if (wall.carveGroup == null) return false
        val dx = wall.centerX() - placeCenter.x
        val dy = (wall.centerY() - placeCenter.y) * 0.5f
        val dz = wall.centerZ() - placeCenter.z
        return sqrt(dx * dx + dy * dy + dz * dz) <= radius
    }

    fun formatClock(seconds: Float): String {
        val s = max(0, seconds.toInt())
        val m = s / 60
        val r = s % 60
        return "%02d:%02d".format(m, r)
    }
}
