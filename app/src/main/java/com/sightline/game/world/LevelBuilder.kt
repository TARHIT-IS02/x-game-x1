package com.sightline.game.world

import com.sightline.game.core.AABB
import com.sightline.game.core.CircuitPadState
import com.sightline.game.core.PhotoItem
import com.sightline.game.core.PhotoKind
import com.sightline.game.core.SweetSpot
import com.sightline.game.core.Vec3
import com.sightline.game.entities.BatteryEntity
import com.sightline.game.entities.TabbyCatEntity
import com.sightline.game.entities.TeleporterEntity
import com.sightline.game.entities.TripodCameraEntity
import com.sightline.game.render.ProceduralTextures
import kotlin.math.cos
import kotlin.math.sin

enum class PrimitiveKind { BOX, QUAD, CYLINDER, CONE, SPHERE }

data class DrawItem(
    val id: String,
    val primitive: PrimitiveKind,
    val pos: Vec3,
    val rot: Vec3 = Vec3(0f, 0f, 0f),
    val scale: Vec3 = Vec3(1f, 1f, 1f),
    val colorR: Float = 1f,
    val colorG: Float = 1f,
    val colorB: Float = 1f,
    val roughness: Float = 0.78f,
    val texId: Int = 0,
    val uvX: Float = 1f,
    val uvY: Float = 1f,
    val unlit: Boolean = false,
    val alphaCutoff: Float = 0.1f,
    val emissiveR: Float = 0f,
    val emissiveG: Float = 0f,
    val emissiveB: Float = 0f,
    var visible: Boolean = true,
    val carveGroup: String? = null,
    val revealGroup: String? = null,
    val hideOnSolveGroup: String? = null,
    val sliceGroup: String? = null,
    val isCircuitPad: Boolean = false
)

data class SlicePuzzle(
    val id: String,
    val label: String,
    val spot: SweetSpot,
    val enableSolidIds: List<String>,
    val disableSolidIds: List<String>,
    val isTeleporterReveal: Boolean = false,
    val enableRain: Boolean = false,
    var solved: Boolean = false
)

data class PhotoPickup(
    val id: String,
    val pos: Vec3,
    val item: PhotoItem,
    var collected: Boolean = false
)

class LevelData(
    val stageId: Int,
    val spawn: Vec3,
    val spawnYaw: Float,
    val drawItems: MutableList<DrawItem>,
    val solids: MutableList<AABB>,
    val puzzles: MutableList<SlicePuzzle>,
    val teleporter: TeleporterEntity,
    val photoPickups: MutableList<PhotoPickup>,
    val batteries: MutableList<BatteryEntity>,
    val tripods: MutableList<TripodCameraEntity>,
    val circuitPad: CircuitPadState?,
    var circuitPowered: Boolean = false,
    val cat: TabbyCatEntity? = null,
    var bridgePlaced: Boolean = false,
    val tourCenter: Vec3 = Vec3(2.2f, 3.1f, 9.8f),
    val tourTarget: Vec3 = Vec3(0f, 2f, 1.5f)
)

object LevelBuilder {
    private fun addSolidBox(
        items: MutableList<DrawItem>,
        solids: MutableList<AABB>,
        id: String,
        minX: Float, maxX: Float,
        minY: Float, maxY: Float,
        minZ: Float, maxZ: Float,
        r: Float, g: Float, b: Float,
        texId: Int = 0,
        uvX: Float = 1f, uvY: Float = 1f,
        carveGroup: String? = null,
        revealGroup: String? = null,
        solidActive: Boolean = true
    ) {
        items.add(
            DrawItem(
                id = id,
                primitive = PrimitiveKind.BOX,
                pos = Vec3((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f),
                scale = Vec3(maxX - minX, maxY - minY, maxZ - minZ),
                colorR = r, colorG = g, colorB = b,
                texId = texId, uvX = uvX, uvY = uvY,
                carveGroup = carveGroup,
                revealGroup = revealGroup,
                visible = revealGroup == null
            )
        )
        solids.add(AABB(id, minX, maxX, minY, maxY, minZ, maxZ, active = solidActive, carveGroup = carveGroup))
    }

    private fun addMountains(items: MutableList<DrawItem>) {
        for (i in 0 until 16) {
            val a = (i.toFloat() / 16f) * 6.28318f
            val dist = 82f + (i % 3) * 16f
            val h = 16f + ((i * 13) % 14)
            val rad = 36f + ((i * 9) % 14)
            items.add(
                DrawItem(
                    id = "mtn_$i",
                    primitive = PrimitiveKind.CONE,
                    pos = Vec3(cos(a) * dist, -9f + h * 0.25f, sin(a) * dist),
                    scale = Vec3(rad, h, rad * 0.7f),
                    colorR = if (i % 2 == 0) 0.65f else 0.76f,
                    colorG = if (i % 2 == 0) 0.53f else 0.61f,
                    colorB = if (i % 2 == 0) 0.62f else 0.70f,
                    roughness = 0.96f
                )
            )
        }
    }

    fun build(stageId: Int, tex: ProceduralTextures): LevelData {
        val items = ArrayList<DrawItem>()
        val solids = ArrayList<AABB>()
        val puzzles = ArrayList<SlicePuzzle>()
        val pickups = ArrayList<PhotoPickup>()
        val batteries = ArrayList<BatteryEntity>()
        val tripods = ArrayList<TripodCameraEntity>()
        addMountains(items)

        return when (stageId) {
            0 -> buildCourtyard(items, solids, puzzles, pickups, batteries, tripods, tex)
            1 -> buildReveal(items, solids, puzzles, pickups, batteries, tripods, tex)
            else -> buildDuplicate(items, solids, puzzles, pickups, batteries, tripods, tex)
        }
    }

    private fun buildCourtyard(
        items: MutableList<DrawItem>,
        solids: MutableList<AABB>,
        puzzles: MutableList<SlicePuzzle>,
        pickups: MutableList<PhotoPickup>,
        batteries: MutableList<BatteryEntity>,
        tripods: MutableList<TripodCameraEntity>,
        tex: ProceduralTextures
    ): LevelData {
        addSolidBox(items, solids, "s1_court", -9f, 9f, -1f, 0f, 2f, 13f, 1f, 1f, 1f, tex.terracottaTile, 4f, 4f)
        addSolidBox(items, solids, "s1_w", -9f, -8.3f, 0f, 3.6f, 2f, 13f, 0.79f, 0.55f, 0.49f)
        addSolidBox(items, solids, "s1_e", 8.3f, 9f, 0f, 3.6f, 2f, 13f, 0.79f, 0.55f, 0.49f)
        addSolidBox(items, solids, "s1_s", -9f, 9f, 0f, 1.3f, 12.4f, 13f, 0.8f, 0.57f, 0.5f)
        // Cedar wall with cutout + diagonal slats
        addSolidBox(items, solids, "s1_cl", -8.4f, -2.35f, 0f, 4.8f, 1.65f, 2.15f, 1f, 1f, 1f, tex.cedarWood, 2f, 1f)
        addSolidBox(items, solids, "s1_cr", 2.35f, 8.4f, 0f, 4.8f, 1.65f, 2.15f, 1f, 1f, 1f, tex.cedarWood, 2f, 1f)
        items.add(DrawItem("s1_slat1", PrimitiveKind.BOX, Vec3(-1.42f, 2.02f, 2f), Vec3(0f, 0f, 0.25f), Vec3(1.1f, 4.35f, 0.24f), texId = tex.cedarWood, hideOnSolveGroup = "p1_shrine"))
        items.add(DrawItem("s1_slat2", PrimitiveKind.BOX, Vec3(1.48f, 2.02f, 2f), Vec3(0f, 0f, 0.25f), Vec3(1.1f, 4.35f, 0.24f), texId = tex.cedarWood, hideOnSolveGroup = "p1_shrine"))
        items.add(DrawItem("s1_note", PrimitiveKind.QUAD, Vec3(-3.15f, 1.9f, 2.18f), Vec3(0f, 0f, -0.08f), Vec3(0.58f, 0.58f, 1f), texId = tex.stickyNote, unlit = true))
        solids.add(AABB("s1_shrine_gate", -2.4f, 2.4f, 0f, 4.1f, 1.65f, 2.25f, true))

        // Shrine staggered slices
        items.add(DrawItem("p1_slice", PrimitiveKind.QUAD, Vec3(0f, 2.15f, -1.6f), scale = Vec3(4.2f, 3.6f, 1f), texId = tex.sliceShrine, unlit = true, sliceGroup = "p1_shrine"))

        // Shrine reveal geometry (solid toggled active on solve — no duplicates)
        addSolidBox(items, solids, "s1_shrine_floor", -5.2f, 4.2f, -1f, 0f, -7.8f, 2.1f, 0.30f, 0.55f, 0.29f, revealGroup = "p1_shrine", solidActive = false)
        items.add(DrawItem("s1_roof", PrimitiveKind.BOX, Vec3(0f, 4.6f, -3.6f), Vec3(0f, 0f, 0f), Vec3(8f, 0.35f, 6.2f), texId = tex.shrineRoof, uvX = 2f, revealGroup = "p1_shrine", visible = false))
        items.add(DrawItem("s1_pL", PrimitiveKind.CYLINDER, Vec3(-2.9f, 2.1f, -1.3f), scale = Vec3(0.32f, 4.2f, 0.32f), colorR = 0.27f, colorG = 0.37f, colorB = 0.37f, revealGroup = "p1_shrine", visible = false))
        items.add(DrawItem("s1_pR", PrimitiveKind.CYLINDER, Vec3(2.9f, 2.1f, -1.3f), scale = Vec3(0.32f, 4.2f, 0.32f), colorR = 0.27f, colorG = 0.37f, colorB = 0.37f, revealGroup = "p1_shrine", visible = false))

        puzzles.add(
            SlicePuzzle(
                id = "p1_shrine",
                label = "Align the Shrine",
                spot = SweetSpot("p1_shrine", "Align the Shrine", Vec3(0f, 1.54f, 7.6f), Vec3(0f, 0f, -1f), 3.6f, 0.86f),
                enableSolidIds = listOf("s1_shrine_floor"),
                disableSolidIds = listOf("s1_shrine_gate"),
                enableRain = true
            )
        )

        // Bridge puzzle + East plaza + Teleporter
        items.add(DrawItem("p1_br_slice", PrimitiveKind.QUAD, Vec3(7.4f, 2.1f, -3.5f), Vec3(0f, -1.57f, 0f), Vec3(4.2f, 3.4f, 1f), texId = tex.sliceBridge, unlit = true, sliceGroup = "p1_bridge"))
        addSolidBox(items, solids, "s1_bridge", 4f, 15f, -0.55f, 0.05f, -5.6f, -1.4f, 1f, 1f, 1f, tex.brickPath, 2f, 4f, revealGroup = "p1_bridge", solidActive = false)
        items.add(DrawItem("s1_cherry_trunk", PrimitiveKind.CYLINDER, Vec3(11.4f, 1.5f, -4.9f), scale = Vec3(0.45f, 3f, 0.45f), colorR = 0.32f, colorG = 0.24f, colorB = 0.23f, revealGroup = "p1_bridge", visible = false))
        items.add(DrawItem("s1_cherry_top", PrimitiveKind.SPHERE, Vec3(11.4f, 3.7f, -4.9f), scale = Vec3(2.8f, 2.1f, 2.8f), colorR = 0.71f, colorG = 0.49f, colorB = 0.77f, revealGroup = "p1_bridge", visible = false))

        puzzles.add(
            SlicePuzzle(
                id = "p1_bridge",
                label = "Align the Cherry Bridge",
                spot = SweetSpot("p1_bridge", "Align the Cherry Bridge", Vec3(0.4f, 1.6f, -3.5f), Vec3(1f, 0f, 0f), 3.4f, 0.85f),
                enableSolidIds = listOf("s1_bridge"),
                disableSolidIds = emptyList()
            )
        )

        addSolidBox(items, solids, "s1_east", 14.5f, 27.5f, -1f, 0f, -9.5f, 5.5f, 1f, 1f, 1f, tex.terracottaTile, 3f, 3f)
        for (i in 0 until 6) {
            addSolidBox(items, solids, "s1_st_$i", 15.2f + i * 0.65f, 15.2f + (i + 1) * 0.65f, 0f, (i + 1) * 0.4f, -8.6f, -5.6f, 0.82f, 0.59f, 0.52f)
        }
        addSolidBox(items, solids, "s1_deck", 19.1f, 24.4f, 0f, 2.4f, -8.8f, -5.4f, 1f, 1f, 1f, tex.terracottaTile, 2f, 1f)
        items.add(DrawItem("p1_tp_slice", PrimitiveKind.QUAD, Vec3(22.4f, 1.4f, 1.4f), Vec3(0f, 3.14f, 0f), Vec3(2.4f, 2.7f, 1f), texId = tex.sliceTeleporter, unlit = true, sliceGroup = "p1_tp"))

        puzzles.add(
            SlicePuzzle(
                id = "p1_tp",
                label = "Climb stairs to align Teleporter",
                spot = SweetSpot("p1_tp", "Align Teleporter", Vec3(21.2f, 3.94f, -6.5f), Vec3(0.14f, -0.3f, 0.94f), 3.8f, 0.80f, minY = 3.0f),
                enableSolidIds = emptyList(),
                disableSolidIds = emptyList(),
                isTeleporterReveal = true
            )
        )

        return LevelData(
            stageId = 0,
            spawn = Vec3(0f, 0f, 10.6f),
            spawnYaw = 0f,
            drawItems = items,
            solids = solids,
            puzzles = puzzles,
            teleporter = TeleporterEntity(Vec3(22.4f, 0f, 1.4f), yaw = 3.14f, powered = true, visible = false),
            photoPickups = pickups,
            batteries = batteries,
            tripods = tripods,
            circuitPad = null
        )
    }

    private fun buildReveal(
        items: MutableList<DrawItem>,
        solids: MutableList<AABB>,
        puzzles: MutableList<SlicePuzzle>,
        pickups: MutableList<PhotoPickup>,
        batteries: MutableList<BatteryEntity>,
        tripods: MutableList<TripodCameraEntity>,
        tex: ProceduralTextures
    ): LevelData {
        addSolidBox(items, solids, "s2_south", -8f, 8f, -1f, 0f, 2.5f, 11.5f, 1f, 1f, 1f, tex.terracottaTile, 3f, 3f)
        addSolidBox(items, solids, "s2_mid", -8f, 8f, -1f, 0f, -4.5f, 2.5f, 1f, 1f, 1f, tex.terracottaTile, 3f, 2f)
        addSolidBox(items, solids, "s2_desk", 1.8f, 4.2f, 0.72f, 0.84f, 7.2f, 8.6f, 1f, 1f, 1f, tex.cedarWood)
        items.add(DrawItem("s2_photo_card", PrimitiveKind.QUAD, Vec3(3f, 0.88f, 7.9f), Vec3(-1.57f, 0f, 0f), Vec3(0.62f, 0.62f, 1f), texId = tex.sliceMountain, unlit = true))
        pickups.add(PhotoPickup("s2_mtn", Vec3(3f, 0.88f, 7.9f), PhotoItem("mtn", PhotoKind.MOUNTAIN_CARVE, "Mountain Sky", true)))

        // Dividing wall & ornate wrought-iron gate
        addSolidBox(items, solids, "s2_gL", -7.4f, -2.5f, 0f, 3.6f, 2.2f, 2.8f, 0.79f, 0.57f, 0.50f, carveGroup = "plaza_gate")
        addSolidBox(items, solids, "s2_gR", 2.5f, 7.4f, 0f, 3.6f, 2.2f, 2.8f, 0.79f, 0.57f, 0.50f, carveGroup = "plaza_gate")
        items.add(DrawItem("s2_iron", PrimitiveKind.QUAD, Vec3(0f, 1.8f, 2.5f), scale = Vec3(5.1f, 3.6f, 1f), texId = tex.ironGate, alphaCutoff = 0.35f, carveGroup = "plaza_gate"))
        solids.add(AABB("s2_iron_col", -2.6f, 2.6f, 0f, 3.6f, 2.25f, 2.75f, true, carveGroup = "plaza_gate"))

        // Courtyard Easel 1
        items.add(DrawItem("p2_e1", PrimitiveKind.QUAD, Vec3(0f, 1.85f, -5.8f), scale = Vec3(4.2f, 3.4f, 1f), texId = tex.sliceGardenEasel, unlit = true, sliceGroup = "p2_garden"))
        addSolidBox(items, solids, "s2_gpad", -4.5f, 4.5f, -0.8f, 0.02f, -14.2f, -4.4f, 1f, 1f, 1f, tex.brickPath, 2f, 3f, revealGroup = "p2_garden", solidActive = false)
        puzzles.add(
            SlicePuzzle(
                id = "p2_garden",
                label = "Align the Courtyard Easel",
                spot = SweetSpot("p2_garden", "Align Courtyard", Vec3(0f, 1.54f, 0.2f), Vec3(0f, 0f, -1f), 3.4f, 0.85f),
                enableSolidIds = listOf("s2_gpad"),
                disableSolidIds = emptyList()
            )
        )

        // Teleporter Easel 2
        items.add(DrawItem("p2_e2", PrimitiveKind.QUAD, Vec3(5.8f, 1.75f, -10.2f), Vec3(0f, -1.57f, 0f), Vec3(3.8f, 3.2f, 1f), texId = tex.sliceGardenTp, unlit = true, sliceGroup = "p2_tp"))
        addSolidBox(items, solids, "s2_tppad", 4.4f, 12.2f, -0.8f, 0.02f, -12.6f, -7.8f, 1f, 1f, 1f, tex.brickPath, 2f, 2f, revealGroup = "p2_tp", solidActive = false)
        puzzles.add(
            SlicePuzzle(
                id = "p2_tp",
                label = "Align the Teleporter Easel",
                spot = SweetSpot("p2_tp", "Align Teleporter", Vec3(0.4f, 1.54f, -10.2f), Vec3(1f, 0f, 0f), 3.4f, 0.85f),
                enableSolidIds = listOf("s2_tppad"),
                disableSolidIds = emptyList(),
                isTeleporterReveal = true
            )
        )

        return LevelData(
            stageId = 1,
            spawn = Vec3(0f, 0f, 9.8f),
            spawnYaw = 0f,
            drawItems = items,
            solids = solids,
            puzzles = puzzles,
            teleporter = TeleporterEntity(Vec3(9.8f, 0f, -10.2f), yaw = -1.57f, powered = true, visible = false),
            photoPickups = pickups,
            batteries = batteries,
            tripods = tripods,
            circuitPad = null,
            tourCenter = Vec3(2.4f, 3.2f, 9.6f),
            tourTarget = Vec3(0f, 1.8f, 2.5f)
        )
    }

    private fun buildDuplicate(
        items: MutableList<DrawItem>,
        solids: MutableList<AABB>,
        puzzles: MutableList<SlicePuzzle>,
        pickups: MutableList<PhotoPickup>,
        batteries: MutableList<BatteryEntity>,
        tripods: MutableList<TripodCameraEntity>,
        tex: ProceduralTextures
    ): LevelData {
        addSolidBox(items, solids, "s3_main", -9f, 9f, -1f, 0f, -1.6f, 8.8f, 1f, 1f, 1f, tex.terracottaTile, 3f, 3f)
        addSolidBox(items, solids, "s3_balcony", -1.8f, 6.2f, -0.8f, 0f, -13.2f, -8.4f, 1f, 1f, 1f, tex.terracottaTile, 2f, 2f)
        addSolidBox(items, solids, "s3_cat_perch", 5.5f, 6.9f, 0f, 1.15f, -1.3f, 0.1f, 0.8f, 0.57f, 0.5f)
        items.add(
            DrawItem(
                id = "s3_circuit",
                primitive = PrimitiveKind.BOX,
                pos = Vec3(-4.4f, 0.04f, 2.8f),
                scale = Vec3(3.8f, 0.08f, 3.8f),
                texId = tex.circuitOff,
                isCircuitPad = true
            )
        )

        tripods.add(TripodCameraEntity("s3_tripod", Vec3(2.2f, 0f, 0.4f), shotsLeft = 5))
        batteries.add(BatteryEntity("s3_bat_orig", Vec3(2.2f, 0f, -10.5f)))

        return LevelData(
            stageId = 2,
            spawn = Vec3(0f, 0f, 6.8f),
            spawnYaw = 0f,
            drawItems = items,
            solids = solids,
            puzzles = puzzles,
            teleporter = TeleporterEntity(Vec3(-4.4f, 0f, -0.2f), yaw = 0f, powered = false, visible = true),
            photoPickups = pickups,
            batteries = batteries,
            tripods = tripods,
            circuitPad = CircuitPadState(Vec3(-4.4f, 0.02f, 2.8f), 2.1f, 2.1f, 2),
            cat = TabbyCatEntity(Vec3(6.2f, 1.15f, -0.6f)),
            tourCenter = Vec3(-1.5f, 3.4f, 7.4f),
            tourTarget = Vec3(0.8f, 1.2f, -3.5f)
        )
    }
}
