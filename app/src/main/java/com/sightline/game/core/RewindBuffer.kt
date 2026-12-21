package com.sightline.game.core

class RewindBuffer<T>(private val capacity: Int = 90) {
    private val items = ArrayDeque<T>(capacity)

    fun push(item: T) {
        if (items.size >= capacity) {
            items.removeFirst()
        }
        items.addLast(item)
    }

    fun pop(): T? = if (items.isEmpty()) null else items.removeLast()

    fun clear() = items.clear()

    val size: Int get() = items.size
}

data class RewindFrame(
    val x: Float,
    val y: Float,
    val z: Float,
    val yaw: Float,
    val pitch: Float,
    val heldPhoto: PhotoItem?,
    val heldBatteryId: String?,
    val placingMode: Boolean
)
