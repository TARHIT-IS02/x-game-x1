package com.sightline.game.world

import com.sightline.game.core.Vec3
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ambient sunset day/night shift + localized rain streak emitter inside Stage 1's shrine.
 */
class DayNightWeather(rainCount: Int = 180) {
    var timeOfDay = 0.72f // Dreamy golden/pastel sunset default
    var rainActive = false
    val rainDrops: Array<Vec3> = Array(rainCount) {
        Vec3((Random.nextFloat() - 0.5f) * 8f, Random.nextFloat() * 5f, -3.2f + (Random.nextFloat() - 0.5f) * 7f)
    }

    fun update(dt: Float, sunOut: Vec3) {
        // Subtle gentle sun drift
        timeOfDay = (timeOfDay + dt * 0.002f) % 1f
        val angle = timeOfDay * 6.28318f
        sunOut.set(-0.35f + sin(angle) * 0.1f, 0.42f + cos(angle) * 0.05f, 0.65f)

        if (rainActive) {
            for (d in rainDrops) {
                d.y -= 11f * dt
                if (d.y < 0f) {
                    d.y = 4.6f + Random.nextFloat() * 1.4f
                }
            }
        }
    }
}
