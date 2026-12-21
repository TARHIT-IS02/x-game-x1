package com.sightline.game.world

import com.sightline.game.core.Vec3
import kotlin.math.floor

data class ChunkCoord(val cx: Int, val cz: Int)

/**
 * Spatial chunk streaming manager dividing open-world terraces into fixed 16m chunks.
 * Keeps active chunks within viewRadius loaded while culling distant chunks.
 */
class ChunkManager(private val chunkSize: Float = 16f, private val viewRadiusChunks: Int = 4) {
    private val activeChunks = HashSet<ChunkCoord>()

    fun update(playerPos: Vec3): Set<ChunkCoord> {
        val pcx = floor(playerPos.x / chunkSize).toInt()
        val pcz = floor(playerPos.z / chunkSize).toInt()
        activeChunks.clear()
        for (dz in -viewRadiusChunks..viewRadiusChunks) {
            for (dx in -viewRadiusChunks..viewRadiusChunks) {
                activeChunks.add(ChunkCoord(pcx + dx, pcz + dz))
            }
        }
        return activeChunks
    }

    fun isVisible(worldX: Float, worldZ: Float): Boolean {
        val key = ChunkCoord(floor(worldX / chunkSize).toInt(), floor(worldZ / chunkSize).toInt())
        return activeChunks.isEmpty() || activeChunks.contains(key)
    }
}
