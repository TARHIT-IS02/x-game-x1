package com.sightline.game.core

import kotlin.random.Random

class PooledParticle(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = -999f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 1f
)

/**
 * Zero-allocation ring-buffer object pool for particle bursts.
 */
class ObjectPool(private val capacity: Int = 128) {
    val particles: Array<PooledParticle> = Array(capacity) { PooledParticle() }
    private var cursor = 0

    fun spawnBurst(origin: Vec3, count: Int = 24, spread: Float = 4.5f) {
        for (i in 0 until count) {
            val p = particles[cursor]
            cursor = (cursor + 1) % capacity
            p.active = true
            p.x = origin.x + (Random.nextFloat() - 0.5f) * 1.1f
            p.y = origin.y + (Random.nextFloat() - 0.5f) * 1.1f
            p.z = origin.z + (Random.nextFloat() - 0.5f) * 1.1f
            p.vx = (Random.nextFloat() - 0.5f) * spread
            p.vy = 1.4f + Random.nextFloat() * spread * 0.6f
            p.vz = (Random.nextFloat() - 0.5f) * spread
            p.life = 0f
            p.maxLife = 0.45f + Random.nextFloat() * 0.55f
        }
    }

    fun update(dt: Float) {
        for (p in particles) {
            if (!p.active) continue
            p.life += dt
            if (p.life >= p.maxLife) {
                p.active = false
                p.y = -999f
                continue
            }
            p.vy -= 9.8f * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
        }
    }
}
