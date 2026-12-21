package com.sightline.game.core

import android.content.Context
import org.json.JSONObject

/**
 * Local-only offline persistence via SharedPreferences.
 * Zero network calls, zero cloud sync, zero analytics.
 */
class SaveSystem(context: Context) {
    private val prefs = context.getSharedPreferences("sightline_local_save", Context.MODE_PRIVATE)

    fun load(): SaveData {
        val raw = prefs.getString(KEY_JSON, null) ?: return SaveData()
        return try {
            val obj = JSONObject(raw)
            SaveData(
                highestStage = obj.optInt("highestStage", 0).coerceIn(0, 2),
                playerX = obj.optDouble("playerX", 0.0).toFloat(),
                playerY = obj.optDouble("playerY", 0.0).toFloat(),
                playerZ = obj.optDouble("playerZ", 10.6).toFloat(),
                playerStage = obj.optInt("playerStage", 0).coerceIn(0, 2),
                totalPhotos = obj.optInt("totalPhotos", 0).coerceAtLeast(0),
                totalAlignments = obj.optInt("totalAlignments", 0).coerceAtLeast(0),
                quality = if (obj.optString("quality") == "BALANCED") GraphicsQuality.BALANCED else GraphicsQuality.HIGH,
                fpsCap = obj.optInt("fpsCap", 120).coerceIn(60, 120),
                muted = obj.optBoolean("muted", false)
            )
        } catch (_: Exception) {
            SaveData()
        }
    }

    fun save(data: SaveData) {
        val obj = JSONObject().apply {
            put("highestStage", data.highestStage)
            put("playerX", data.playerX.toDouble())
            put("playerY", data.playerY.toDouble())
            put("playerZ", data.playerZ.toDouble())
            put("playerStage", data.playerStage)
            put("totalPhotos", data.totalPhotos)
            put("totalAlignments", data.totalAlignments)
            put("quality", data.quality.name)
            put("fpsCap", data.fpsCap)
            put("muted", data.muted)
        }
        prefs.edit().putString(KEY_JSON, obj.toString()).apply()
    }

    companion object {
        private const val KEY_JSON = "save_v1"
    }
}
