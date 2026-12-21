package com.sightline.game.core

enum class GamePhase {
    TITLE,
    PLAYING,
    PAUSED,
    VICTORY,
    COMPLETE
}

enum class GraphicsQuality {
    HIGH,
    BALANCED
}

enum class PhotoKind {
    MOUNTAIN_CARVE,
    LEDGE_BRIDGE,
    BATTERY_DUPE
}

data class PhotoItem(
    val id: String,
    val kind: PhotoKind,
    val title: String,
    val isCarve: Boolean,
    val hasBattery: Boolean = false
)

data class SweetSpot(
    val id: String,
    val label: String,
    val pos: Vec3,
    val lookDir: Vec3,
    val maxDist: Float,
    val minDot: Float,
    val minY: Float? = null,
    val maxVertDiff: Float = 1.6f
)

data class AlignmentResult(
    val score: Float,
    val aligned: Boolean,
    val tooLow: Boolean
)

data class CircuitPadState(
    val center: Vec3,
    val halfWidth: Float,
    val halfDepth: Float,
    val requiredCount: Int
)

data class StageMeta(
    val id: Int,
    val code: String,
    val name: String,
    val objectiveTotal: Int
)

data class SaveData(
    val highestStage: Int = 0,
    val playerX: Float = 0f,
    val playerY: Float = 0f,
    val playerZ: Float = 10.6f,
    val playerStage: Int = 0,
    val totalPhotos: Int = 0,
    val totalAlignments: Int = 0,
    val quality: GraphicsQuality = GraphicsQuality.HIGH,
    val fpsCap: Int = 120,
    val muted: Boolean = false
)

data class HudSnapshot(
    val phase: GamePhase = GamePhase.TITLE,
    val stageId: Int = 0,
    val stageCode: String = "01",
    val stageName: String = "COURTYARD",
    val objectiveLabel: String = "Align the Shrine",
    val objectivesDone: Int = 0,
    val objectivesTotal: Int = 3,
    val promptKey: String? = null,
    val promptText: String? = null,
    val alignmentScore: Float = 0f,
    val alignmentHint: String? = null,
    val heldPhoto: PhotoItem? = null,
    val heldBattery: Boolean = false,
    val placingMode: Boolean = false,
    val cameraAiming: Boolean = false,
    val shotsLeft: Int = 5,
    val rewindActive: Boolean = false,
    val flashAlpha: Float = 0f,
    val catBanner: String? = null,
    val elapsedSeconds: Float = 0f,
    val photosSnapped: Int = 0,
    val alignmentsDone: Int = 0,
    val fps: Int = 60,
    val quality: GraphicsQuality = GraphicsQuality.HIGH,
    val fpsCap: Int = 120,
    val muted: Boolean = false,
    val playerYaw: Float = 0f,
    val highestStage: Int = 0
)

object Stages {
    val ALL: List<StageMeta> = listOf(
        StageMeta(0, "01", "COURTYARD", 3),
        StageMeta(1, "02", "REVEAL", 3),
        StageMeta(2, "03", "DUPLICATE", 3)
    )
}
