package com.sightline.game.render

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.sightline.game.audio.SoundSynthesizer
import com.sightline.game.core.AABB
import com.sightline.game.core.GameLogic
import com.sightline.game.core.GamePhase
import com.sightline.game.core.GraphicsQuality
import com.sightline.game.core.HudSnapshot
import com.sightline.game.core.MathUtils
import com.sightline.game.core.ObjectPool
import com.sightline.game.core.PhotoItem
import com.sightline.game.core.PhotoKind
import com.sightline.game.core.RewindBuffer
import com.sightline.game.core.RewindFrame
import com.sightline.game.core.SaveData
import com.sightline.game.core.SaveSystem
import com.sightline.game.core.Stages
import com.sightline.game.core.Vec3
import com.sightline.game.entities.BatteryEntity
import com.sightline.game.entities.Player
import com.sightline.game.world.ChunkManager
import com.sightline.game.world.DayNightWeather
import com.sightline.game.world.DrawItem
import com.sightline.game.world.LevelBuilder
import com.sightline.game.world.LevelData
import com.sightline.game.world.PrimitiveKind
import com.sightline.game.world.SkyDome
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class SceneRenderer(
    private val context: Context,
    private val saveSystem: SaveSystem,
    private val audio: SoundSynthesizer,
    private val onHudUpdate: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private lateinit var litShader: ShaderProgram
    private lateinit var skyShader: ShaderProgram
    private lateinit var textures: ProceduralTextures
    private lateinit var skyDome: SkyDome
    private lateinit var boxMesh: Mesh
    private lateinit var quadMesh: Mesh
    private lateinit var cylMesh: Mesh
    private lateinit var coneMesh: Mesh
    private lateinit var sphereMesh: Mesh

    private val lighting = LightingRig()
    private val lod = LODManager()
    private val chunks = ChunkManager()
    private val weather = DayNightWeather()
    private val particles = ObjectPool(128)
    private val player = Player()
    private val rewind = RewindBuffer<RewindFrame>(90)

    private var saveData: SaveData = saveSystem.load()
    private lateinit var level: LevelData
    @Volatile private var phase: GamePhase = GamePhase.TITLE

    // Matrices & scratch buffers
    private val projM = FloatArray(16)
    private val viewM = FloatArray(16)
    private val viewProjM = FloatArray(16)
    private val modelM = FloatArray(16)
    private val normalM = FloatArray(9)
    private val yawPitchScratch = FloatArray(2)

    // Gameplay state
    private var heldPhoto: PhotoItem? = null
    private var heldBatteryId: String? = null
    private var placingMode = false
    private var cameraAiming = false
    private var flashAlpha = 0f
    private var rewindTimer = 0f
    private var recordTimer = 0f
    private var catBanner: String? = null
    private var catBannerTimer = 0f
    private var elapsedSeconds = 0f
    private var photosSnapped = 0
    private var alignmentsDone = 0
    private var tourTime = 0f

    // Thread-safe look accumulator
    private val lookLock = Any()
    private var pendingYawDelta = 0f
    private var pendingPitchDelta = 0f

    // Input latches written from UI thread
    @Volatile var inputMoveX = 0f
    @Volatile var inputMoveY = 0f
    @Volatile var inputSprint = false
    @Volatile var inputJumpHeld = false
    @Volatile private var pendingJump = false
    @Volatile private var pendingUse = false
    @Volatile private var pendingPlace = false
    @Volatile private var pendingRewind = false

    private var lastFrameNs = System.nanoTime()
    private var fpsAccum = 0f
    private var fpsFrames = 0
    private var currentFps = 60
    private var hudTimer = 0f
    private var shotCounterTex = 0

    init {
        audio.muted = saveData.muted
        lighting.applyQuality(saveData.quality)
        lod.configure(saveData.quality)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        // Reset stale GL texture handle in case of EGL context loss/recreation
        shotCounterTex = 0

        litShader = ShaderProgram(context, "shaders/pbr_lit.vert", "shaders/pbr_lit.frag")
        skyShader = ShaderProgram(context, "shaders/sky_dome.vert", "shaders/sky_dome.frag")
        textures = ProceduralTextures()
        skyDome = SkyDome(skyShader)
        boxMesh = MeshFactory.createBox()
        quadMesh = MeshFactory.createQuad()
        cylMesh = MeshFactory.createCylinder(12)
        coneMesh = MeshFactory.createCone(8)
        sphereMesh = MeshFactory.createSphere(10, 14)

        loadStage(saveData.playerStage.coerceIn(0, 2))
        lastFrameNs = System.nanoTime()
        emitHud()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projM, 0, 64f, aspect, 0.1f, 260f)
    }

    private fun loadStage(stageId: Int) {
        val safeStage = stageId.coerceIn(0, 2)
        level = LevelBuilder.build(safeStage, textures)
        player.reset(level.spawn, level.spawnYaw)
        heldPhoto = null
        heldBatteryId = null
        placingMode = false
        cameraAiming = false
        elapsedSeconds = 0f
        photosSnapped = 0
        alignmentsDone = 0
        catBanner = null
        catBannerTimer = 0f
        weather.rainActive = false
        rewind.clear()
        clearInputLatches()
        if (level.tripods.isNotEmpty()) {
            replaceShotCounterTexture(level.tripods[0].shotsLeft)
        }
    }

    private fun clearInputLatches() {
        inputMoveX = 0f
        inputMoveY = 0f
        inputSprint = false
        inputJumpHeld = false
        pendingJump = false
        pendingUse = false
        pendingPlace = false
        pendingRewind = false
        synchronized(lookLock) {
            pendingYawDelta = 0f
            pendingPitchDelta = 0f
        }
    }

    private fun replaceShotCounterTexture(shots: Int) {
        if (shotCounterTex != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(shotCounterTex), 0)
        }
        shotCounterTex = textures.makeShotCounterTexture(shots)
    }

    // Thread-safe action entrypoints
    fun queueLookDelta(dyaw: Float, dpitch: Float) {
        synchronized(lookLock) {
            pendingYawDelta += dyaw
            pendingPitchDelta += dpitch
        }
    }
    fun triggerJump() { pendingJump = true }
    fun triggerUse() { pendingUse = true }
    fun triggerPlace() { pendingPlace = true }
    fun triggerRewind() { pendingRewind = true }

    fun getCurrentPhase(): GamePhase = phase

    fun pauseFromUiThread() {
        if (phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
            clearInputLatches()
            emitHud()
        }
    }

    fun setPhase(next: GamePhase) {
        phase = next
        if (next != GamePhase.PLAYING) {
            clearInputLatches()
            saveCurrentProgress()
        }
        emitHud()
    }

    fun startStage(stageId: Int) {
        loadStage(stageId)
        phase = GamePhase.PLAYING
        saveCurrentProgress()
        emitHud()
    }

    fun restartStage() {
        loadStage(level.stageId)
        phase = GamePhase.PLAYING
        emitHud()
    }

    fun toggleMute() {
        saveData = saveData.copy(muted = !saveData.muted)
        audio.muted = saveData.muted
        saveSystem.save(saveData)
        emitHud()
    }

    fun toggleQuality() {
        val next = if (saveData.quality == GraphicsQuality.HIGH) GraphicsQuality.BALANCED else GraphicsQuality.HIGH
        saveData = saveData.copy(quality = next)
        lighting.applyQuality(next)
        lod.configure(next)
        saveSystem.save(saveData)
        emitHud()
    }

    fun cycleFpsCap() {
        val next = when (saveData.fpsCap) {
            60 -> 90
            90 -> 120
            else -> 60
        }
        saveData = saveData.copy(fpsCap = next)
        saveSystem.save(saveData)
        emitHud()
    }

    private fun saveCurrentProgress() {
        if (!::level.isInitialized) return
        saveData = saveData.copy(
            playerX = player.pos.x,
            playerY = player.pos.y,
            playerZ = player.pos.z,
            playerStage = level.stageId
        )
        saveSystem.save(saveData)
    }

    override fun onDrawFrame(gl: GL10?) {
        val frameStartNs = System.nanoTime()
        val rawDt = (frameStartNs - lastFrameNs) / 1_000_000_000f
        lastFrameNs = frameStartNs
        val dt = MathUtils.clamp(rawDt, 0.001f, 0.05f)

        fpsAccum += rawDt
        fpsFrames++
        if (fpsAccum >= 0.5f) {
            currentFps = (fpsFrames / fpsAccum).toInt().coerceAtLeast(1)
            fpsAccum = 0f
            fpsFrames = 0
        }

        skyDome.update(dt)
        weather.update(dt, lighting.sunDir)
        particles.update(dt)
        level.teleporter.update(dt)
        level.cat?.update(dt)

        flashAlpha = (flashAlpha - dt * 2.2f).coerceAtLeast(0f)
        rewindTimer = (rewindTimer - dt).coerceAtLeast(0f)
        if (catBannerTimer > 0f) {
            catBannerTimer -= dt
            if (catBannerTimer <= 0f) catBanner = null
        }

        var alignScore = 0f
        var alignHint: String? = null

        if (phase == GamePhase.PLAYING) {
            elapsedSeconds += dt
            val dy: Float
            val dp: Float
            synchronized(lookLock) {
                dy = pendingYawDelta
                dp = pendingPitchDelta
                pendingYawDelta = 0f
                pendingPitchDelta = 0f
            }
            yawPitchScratch[0] = player.yaw + dy
            yawPitchScratch[1] = MathUtils.clamp(player.pitch + dp, -1.25f, 1.25f)
            player.yaw = yawPitchScratch[0]
            player.pitch = yawPitchScratch[1]

            if (pendingRewind) {
                pendingRewind = false
                performRewind()
            }
            if (pendingPlace) {
                pendingPlace = false
                handlePlace()
            }
            if (pendingUse) {
                pendingUse = false
                handleUse()
            }

            if (!cameraAiming) {
                val fwdX = -sin(player.yaw)
                val fwdZ = -cos(player.yaw)
                val rgtX = cos(player.yaw)
                val rgtZ = -sin(player.yaw)
                val moveX = fwdX * inputMoveY + rgtX * inputMoveX
                val moveZ = fwdZ * inputMoveY + rgtZ * inputMoveX
                val jumpJust = pendingJump
                pendingJump = false

                val (jumped, landed) = GameLogic.resolveMovement(
                    player.pos,
                    player.vel,
                    player.onGroundRef,
                    player.coyoteRef,
                    player.jumpBufRef,
                    moveX,
                    moveZ,
                    inputSprint,
                    jumpJust,
                    inputJumpHeld,
                    level.solids,
                    dt
                )
                if (jumped) audio.playJump()
                if (landed) audio.playLand()

                val speed = hypot(player.vel.x, player.vel.z)
                if (player.onGroundRef[0] && speed > 0.6f) {
                    player.headBobPhase += speed * dt * 1.9f
                    player.stepDistAccum += speed * dt
                    if (player.stepDistAccum > 1.85f) {
                        player.stepDistAccum = 0f
                        audio.playFootstep()
                    }
                }
                if (player.pos.y < -10f) {
                    player.reset(level.spawn, level.spawnYaw)
                    audio.playRewind()
                }
            }

            // Update carried battery
            heldBatteryId?.let { id ->
                level.batteries.find { it.id == id }?.let { b ->
                    b.pos.set(
                        player.pos.x - sin(player.yaw) * 1.15f,
                        player.pos.y + 0.9f,
                        player.pos.z - cos(player.yaw) * 1.15f
                    )
                }
            }

            // Check forced-perspective alignment puzzles
            val eye = Vec3(player.pos.x, player.pos.y + GameLogic.EYE_OFFSET, player.pos.z)
            val look = MathUtils.forwardFromYawPitch(player.yaw, player.pitch)
            for (p in level.puzzles) {
                if (p.solved) continue
                val res = GameLogic.computeAlignmentScore(eye, look, p.spot)
                if (res.score > alignScore) {
                    alignScore = res.score
                    alignHint = if (res.tooLow) "Climb higher" else p.label
                }
                if (res.aligned) {
                    p.solved = true
                    alignmentsDone++
                    for (it in level.drawItems) {
                        if (it.sliceGroup == p.id || it.hideOnSolveGroup == p.id) it.visible = false
                        if (it.revealGroup == p.id) it.visible = true
                    }
                    for (sid in p.disableSolidIds) {
                        level.solids.find { it.id == sid }?.active = false
                    }
                    for (sid in p.enableSolidIds) {
                        level.solids.find { it.id == sid }?.active = true
                    }
                    if (p.isTeleporterReveal) level.teleporter.visible = true
                    if (p.enableRain) weather.rainActive = true
                    audio.playAlignSnap()
                    flashAlpha = 0.72f
                    particles.spawnBurst(p.spot.pos, 28)
                }
            }

            recordTimer += dt
            if (recordTimer >= 0.35f) {
                recordTimer = 0f
                rewind.push(
                    RewindFrame(player.pos.x, player.pos.y, player.pos.z, player.yaw, player.pitch, heldPhoto, heldBatteryId, placingMode)
                )
            }
        }

        // Camera matrices
        val camPos = Vec3()
        val camFwd: Vec3
        if (phase == GamePhase.TITLE) {
            tourTime += dt
            val c = level.tourCenter
            val t = level.tourTarget
            camPos.set(c.x + sin(tourTime * 0.24f) * 3f, c.y + sin(tourTime * 0.16f) * 0.3f, c.z + cos(tourTime * 0.2f))
            Matrix.setLookAtM(viewM, 0, camPos.x, camPos.y, camPos.z, t.x, t.y, t.z, 0f, 1f, 0f)
            camFwd = Vec3(t.x - camPos.x, t.y - camPos.y, t.z - camPos.z).normalized()
        } else {
            val bob = sin(player.headBobPhase) * 0.04f
            camPos.set(player.pos.x, player.pos.y + GameLogic.EYE_OFFSET + bob, player.pos.z)
            camFwd = MathUtils.forwardFromYawPitch(player.yaw, player.pitch)
            Matrix.setLookAtM(viewM, 0, camPos.x, camPos.y, camPos.z, camPos.x + camFwd.x, camPos.y + camFwd.y, camPos.z + camFwd.z, 0f, 1f, 0f)
        }
        Matrix.multiplyMM(viewProjM, 0, projM, 0, viewM, 0)

        chunks.update(camPos)

        GLES30.glClearColor(lighting.fogR, lighting.fogG, lighting.fogB, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        // 1. Pastel Sunset Sky Dome
        skyDome.draw(viewProjM, camPos, lighting.sunDir)

        // 2. Lit world geometry with frustum culling & chunk streaming
        litShader.use()
        litShader.setMat4("uViewProj", viewProjM)
        litShader.setVec3("uCameraPos", camPos.x, camPos.y, camPos.z)
        litShader.setInt("uAlbedoTex", 0)
        lighting.bindTo(litShader)

        for (item in level.drawItems) {
            if (!item.visible) continue
            val isHorizon = item.id.startsWith("mtn_")
            if (!isHorizon && !chunks.isVisible(item.pos.x, item.pos.z)) continue
            val cullRadius = if (isHorizon) 38f else 6f
            if (lod.evaluate(camPos, camFwd, item.pos, cullRadius) == LodLevel.CULLED) continue
            val useTex = if (item.isCircuitPad && level.circuitPowered) textures.circuitOn else item.texId
            drawPrimitive(item.primitive, item.pos, item.rot, item.scale, item.colorR, item.colorG, item.colorB, item.roughness, useTex, item.uvX, item.uvY, item.unlit, item.alphaCutoff, item.emissiveR, item.emissiveG, item.emissiveB)
        }

        // 3. Entities (Teleporter Booth, Tripod Camera, Batteries, Tabby Cat, Particles, Rain)
        if (level.teleporter.visible) {
            val tp = level.teleporter.pos
            drawPrimitive(PrimitiveKind.CYLINDER, Vec3(tp.x, tp.y + 0.08f, tp.z), scale = Vec3(1.9f, 0.16f, 1.9f), r = 0.15f, g = 0.16f, b = 0.19f, roughness = 0.6f)
            val er = if (level.teleporter.powered) 0.2f else 0.75f
            val eg = if (level.teleporter.powered) 0.9f else 0.25f
            val eb = if (level.teleporter.powered) 0.8f else 0.2f
            drawPrimitive(PrimitiveKind.BOX, Vec3(tp.x, tp.y + 0.9f, tp.z - 0.55f), scale = Vec3(0.88f, 1.5f, 0.36f), r = 0.78f, g = 0.52f, b = 0.49f, roughness = 0.4f)
            val pulse = if (level.teleporter.powered) 0.4f + sin(level.teleporter.pulsePhase) * 0.15f else 0.25f
            drawPrimitive(PrimitiveKind.SPHERE, Vec3(tp.x, tp.y + 1.88f, tp.z - 0.44f), scale = Vec3(0.75f, 0.75f, 0.24f), r = er, g = eg, b = eb, emR = er * pulse, emG = eg * pulse, emB = eb * pulse)
        }

        for (t in level.tripods) {
            drawPrimitive(PrimitiveKind.CYLINDER, Vec3(t.pos.x, t.pos.y + 0.7f, t.pos.z), scale = Vec3(0.14f, 1.35f, 0.14f), r = 0.89f, g = 0.33f, b = 0.2f)
            drawPrimitive(PrimitiveKind.BOX, Vec3(t.pos.x, t.pos.y + 1.48f, t.pos.z), scale = Vec3(0.42f, 0.34f, 0.5f), r = 0.89f, g = 0.33f, b = 0.2f)
            drawPrimitive(PrimitiveKind.QUAD, Vec3(t.pos.x, t.pos.y + 1.48f, t.pos.z + 0.26f), scale = Vec3(0.19f, 0.19f, 1f), texId = shotCounterTex, unlit = true)
        }

        for (b in level.batteries) {
            if (!b.visible) continue
            val colR = if (b.isDuplicate) 0.58f else 0.78f
            val colG = if (b.isDuplicate) 0.6f else 0.25f
            val colB = if (b.isDuplicate) 0.62f else 0.23f
            drawPrimitive(PrimitiveKind.BOX, Vec3(b.pos.x, b.pos.y + 0.34f, b.pos.z), scale = Vec3(0.46f, 0.64f, 0.32f), r = colR, g = colG, b = colB)
            drawPrimitive(PrimitiveKind.BOX, Vec3(b.pos.x, b.pos.y + 0.68f, b.pos.z), scale = Vec3(0.5f, 0.09f, 0.36f), r = 0.25f, g = 0.26f, b = 0.29f)
        }

        level.cat?.let { c ->
            drawPrimitive(PrimitiveKind.SPHERE, Vec3(c.pos.x, c.pos.y + 0.2f, c.pos.z), scale = Vec3(0.48f, 0.36f, 0.66f), r = 0.73f, g = 0.62f, b = 0.54f)
            drawPrimitive(PrimitiveKind.SPHERE, Vec3(c.pos.x, c.pos.y + 0.36f, c.pos.z + 0.28f), scale = Vec3(0.32f, 0.3f, 0.32f), r = 0.73f, g = 0.62f, b = 0.54f)
            drawPrimitive(PrimitiveKind.BOX, Vec3(c.pos.x, c.pos.y + 0.24f, c.pos.z - 0.36f), rot = Vec3(0.4f, c.tailAngle, 0f), scale = Vec3(0.08f, 0.32f, 0.08f), r = 0.62f, g = 0.50f, b = 0.42f)
        }

        for (p in particles.particles) {
            if (!p.active) continue
            drawPrimitive(PrimitiveKind.BOX, Vec3(p.x, p.y, p.z), scale = Vec3(0.11f, 0.11f, 0.11f), r = 1f, g = 0.96f, b = 0.9f, unlit = true)
        }
        if (weather.rainActive) {
            for (d in weather.rainDrops) {
                drawPrimitive(PrimitiveKind.BOX, d, scale = Vec3(0.025f, 0.36f, 0.025f), r = 0.85f, g = 0.95f, b = 0.98f, unlit = true)
            }
        }

        hudTimer += dt
        if (hudTimer >= 0.08f) {
            hudTimer = 0f
            emitHud(alignScore, alignHint)
        }

        // Enforce selected FPS cap cleanly (60 / 90 / 120)
        val cap = saveData.fpsCap.coerceIn(30, 120)
        if (cap < 120) {
            val targetNs = 1_000_000_000L / cap
            val elapsedNs = System.nanoTime() - frameStartNs
            val remainMs = (targetNs - elapsedNs) / 1_000_000L
            if (remainMs > 1L) {
                try {
                    Thread.sleep(remainMs)
                } catch (_: InterruptedException) {
                    // Ignore
                }
            }
        }
    }

    private fun drawPrimitive(
        prim: PrimitiveKind,
        pos: Vec3,
        rot: Vec3 = Vec3(),
        scale: Vec3 = Vec3(1f, 1f, 1f),
        r: Float = 1f, g: Float = 1f, b: Float = 1f,
        roughness: Float = 0.78f,
        texId: Int = 0,
        uvX: Float = 1f, uvY: Float = 1f,
        unlit: Boolean = false,
        alphaCutoff: Float = 0.1f,
        emR: Float = 0f, emG: Float = 0f, emB: Float = 0f
    ) {
        MathUtils.setModelTRS(modelM, pos.x, pos.y, pos.z, rot.x, rot.y, rot.z, scale.x, scale.y, scale.z)
        MathUtils.extractNormalMatrix(modelM, normalM)
        litShader.setMat4("uModel", modelM)
        litShader.setMat3("uNormalMatrix", normalM)
        litShader.setVec3("uBaseColor", r, g, b)
        litShader.setVec3("uEmissive", emR, emG, emB)
        litShader.setFloat("uRoughness", roughness)
        litShader.setFloat("uUnlit", if (unlit) 1f else 0f)
        litShader.setFloat("uAlphaCutoff", alphaCutoff)
        litShader.setVec2("uUvScale", uvX, uvY)
        if (texId != 0) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
            litShader.setFloat("uUseTexture", 1f)
        } else {
            litShader.setFloat("uUseTexture", 0f)
        }
        when (prim) {
            PrimitiveKind.BOX -> boxMesh.draw()
            PrimitiveKind.QUAD -> quadMesh.draw()
            PrimitiveKind.CYLINDER -> cylMesh.draw()
            PrimitiveKind.CONE -> coneMesh.draw()
            PrimitiveKind.SPHERE -> sphereMesh.draw()
        }
    }

    private fun performRewind() {
        var target: RewindFrame? = null
        repeat(4) { rewind.pop()?.let { target = it } }
        target?.let { f ->
            player.pos.set(f.x, f.y, f.z)
            player.vel.set(0f, 0f, 0f)
            player.yaw = f.yaw
            player.pitch = f.pitch
            heldPhoto = f.heldPhoto
            heldBatteryId = f.heldBatteryId
            placingMode = f.placingMode
            rewindTimer = 0.42f
            flashAlpha = 0.25f
            audio.playRewind()
        }
    }

    private fun handlePlace() {
        val photo = heldPhoto ?: return
        if (!placingMode) {
            placingMode = true
            audio.playPickup()
            return
        }
        val placeCenter = Vec3(player.pos.x - sin(player.yaw) * 4.2f, player.pos.y + 1.4f, player.pos.z - cos(player.yaw) * 4.2f)
        if (photo.isCarve) {
            for (s in level.solids) {
                if (GameLogic.shouldCarveWall(s, placeCenter, 7.5f)) {
                    s.active = false
                    level.drawItems.filter { it.carveGroup == s.carveGroup }.forEach { it.visible = false }
                }
            }
            heldPhoto = null
            placingMode = false
            flashAlpha = 0.65f
            audio.playPhotoStamp()
            particles.spawnBurst(Vec3(0f, 1.8f, 2.5f), 32)
        } else if (photo.kind == PhotoKind.LEDGE_BRIDGE) {
            if (!level.bridgePlaced) {
                level.drawItems.add(DrawItem("stamped_bridge", PrimitiveKind.BOX, Vec3(2.2f, -0.22f, -5.0f), scale = Vec3(4.2f, 0.44f, 7.2f), colorR = 0.82f, colorG = 0.84f, colorB = 0.86f))
                level.solids.add(AABB("stamped_bridge_col", 0.1f, 4.3f, -0.45f, 0.01f, -8.6f, -1.5f, true))
                level.bridgePlaced = true
            }
            heldPhoto = null
            placingMode = false
            flashAlpha = 0.6f
            audio.playPhotoStamp()
            particles.spawnBurst(Vec3(2.2f, 0.5f, -5.0f), 26)
        } else if (photo.kind == PhotoKind.BATTERY_DUPE) {
            val spot = Vec3(-1.2f, 0f, 2.8f)
            val dupeId = "s3_bat_dupe_${level.batteries.size}"
            level.batteries.add(BatteryEntity(dupeId, spot, isDuplicate = true))
            heldPhoto = null
            placingMode = false
            flashAlpha = 0.72f
            audio.playPhotoStamp()
            particles.spawnBurst(spot, 24)
            checkCircuitPad()
        }
    }

    private fun handleUse() {
        if (cameraAiming) {
            val tripod = level.tripods.firstOrNull() ?: return
            if (tripod.shotsLeft > 0) {
                tripod.shotsLeft--
                replaceShotCounterTexture(tripod.shotsLeft)
                cameraAiming = false
                photosSnapped++
                flashAlpha = 0.85f
                audio.playShutter()
                val batOnBridge = level.batteries.any { !it.held && it.pos.z < -0.5f && it.pos.z > -9.2f }
                heldPhoto = if (batOnBridge && level.bridgePlaced) {
                    PhotoItem("bat_dupe", PhotoKind.BATTERY_DUPE, "Battery Capture", false, hasBattery = true)
                } else {
                    PhotoItem("ledge", PhotoKind.LEDGE_BRIDGE, "Chasm Bridge", false)
                }
                placingMode = true
            }
            return
        }
        heldBatteryId?.let { id ->
            level.batteries.find { it.id == id }?.let { b ->
                b.pos.set(player.pos.x - sin(player.yaw) * 1.1f, player.pos.y, player.pos.z - cos(player.yaw) * 1.1f)
                b.held = false
            }
            heldBatteryId = null
            audio.playPickup()
            checkCircuitPad()
            return
        }
        if (level.teleporter.visible && level.teleporter.powered && player.pos.horizDistanceTo(level.teleporter.pos) < 2.2f) {
            audio.playTeleport()
            saveData = saveData.copy(
                highestStage = maxOf(saveData.highestStage, (level.stageId + 1).coerceAtMost(2)),
                totalPhotos = saveData.totalPhotos + photosSnapped,
                totalAlignments = saveData.totalAlignments + alignmentsDone
            )
            saveSystem.save(saveData)
            phase = if (level.stageId == 2) GamePhase.COMPLETE else GamePhase.VICTORY
            clearInputLatches()
            emitHud()
            return
        }
        for (p in level.photoPickups) {
            if (!p.collected && player.pos.horizDistanceTo(p.pos) < 2.4f) {
                p.collected = true
                level.drawItems.find { it.id == "s2_photo_card" }?.visible = false
                heldPhoto = p.item
                placingMode = true
                audio.playPickup()
                return
            }
        }
        for (b in level.batteries) {
            if (b.visible && !b.held && player.pos.horizDistanceTo(b.pos) < 2.2f) {
                b.held = true
                heldBatteryId = b.id
                audio.playPickup()
                checkCircuitPad()
                return
            }
        }
        for (t in level.tripods) {
            if (t.shotsLeft > 0 && player.pos.horizDistanceTo(t.pos) < 2.2f) {
                cameraAiming = true
                player.yaw = 0f
                player.pitch = -0.06f
                audio.playPickup()
                return
            }
        }
        level.cat?.let { c ->
            if (player.pos.horizDistanceTo(c.pos) < 2.6f) {
                audio.playCatMeow()
                catBanner = "\"Be sure to catch my good side, alright?\""
                catBannerTimer = 2.6f
            }
        }
    }

    private fun checkCircuitPad() {
        val pad = level.circuitPad ?: return
        val (_, powered) = GameLogic.evaluateCircuitPad(pad, level.batteries.filter { !it.held }.map { it.pos })
        if (powered && !level.circuitPowered) {
            level.circuitPowered = true
            level.teleporter.powered = true
            audio.playCircuitPower()
            flashAlpha = 0.55f
            particles.spawnBurst(pad.center, 36)
        }
    }

    private fun emitHud(alignScore: Float = 0f, alignHint: String? = null) {
        if (!::level.isInitialized) return
        val meta = Stages.ALL[level.stageId]
        val done = if (level.stageId < 2) level.puzzles.count { it.solved }
        else (if (level.bridgePlaced) 1 else 0) + (if (level.batteries.size >= 2) 1 else 0) + (if (level.circuitPowered) 1 else 0)
        val label = if (level.stageId < 2) level.puzzles.firstOrNull { !it.solved }?.label ?: "Enter Teleporter"
        else if (!level.bridgePlaced) "Use camera to bridge gap"
        else if (level.batteries.size < 2) "Photograph battery on bridge"
        else if (!level.circuitPowered) "Place both batteries on pad"
        else "Enter Teleporter"

        val catPos = level.cat?.pos
        val prompt: Pair<String?, String?> = when {
            cameraAiming -> "USE" to "Capture Photo"
            heldBatteryId != null -> "USE" to "Drop Battery"
            heldPhoto != null -> "STAMP" to "Place ${heldPhoto!!.title}"
            level.teleporter.visible && player.pos.horizDistanceTo(level.teleporter.pos) < 2.2f ->
                if (level.teleporter.powered) "USE" to "Teleport" else null to "Needs 2 batteries"
            level.photoPickups.any { !it.collected && player.pos.horizDistanceTo(it.pos) < 2.4f } -> "USE" to "Pick up photo"
            level.batteries.any { !it.held && player.pos.horizDistanceTo(it.pos) < 2.2f } -> "USE" to "Pick up battery"
            level.tripods.any { it.shotsLeft > 0 && player.pos.horizDistanceTo(it.pos) < 2.2f } -> "USE" to "Use Camera"
            catPos != null && player.pos.horizDistanceTo(catPos) < 2.6f -> "USE" to "Pet Cat"
            else -> null to null
        }

        onHudUpdate(
            HudSnapshot(
                phase = phase,
                stageId = level.stageId,
                stageCode = meta.code,
                stageName = meta.name,
                objectiveLabel = label,
                objectivesDone = done,
                objectivesTotal = meta.objectiveTotal,
                promptKey = prompt.first,
                promptText = prompt.second,
                alignmentScore = alignScore,
                alignmentHint = alignHint,
                heldPhoto = heldPhoto,
                heldBattery = heldBatteryId != null,
                placingMode = placingMode,
                cameraAiming = cameraAiming,
                shotsLeft = level.tripods.firstOrNull()?.shotsLeft ?: 0,
                rewindActive = rewindTimer > 0f,
                flashAlpha = flashAlpha,
                catBanner = catBanner,
                elapsedSeconds = elapsedSeconds,
                photosSnapped = photosSnapped,
                alignmentsDone = alignmentsDone,
                fps = currentFps,
                quality = saveData.quality,
                fpsCap = saveData.fpsCap,
                muted = saveData.muted,
                playerYaw = player.yaw,
                highestStage = saveData.highestStage
            )
        )
    }

    fun dispose() {
        if (shotCounterTex != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(shotCounterTex), 0)
            shotCounterTex = 0
        }
        if (::textures.isInitialized) textures.dispose()
        if (::litShader.isInitialized) litShader.dispose()
        if (::skyShader.isInitialized) skyShader.dispose()
        if (::skyDome.isInitialized) skyDome.dispose()
        if (::boxMesh.isInitialized) boxMesh.dispose()
        if (::quadMesh.isInitialized) quadMesh.dispose()
        if (::cylMesh.isInitialized) cylMesh.dispose()
        if (::coneMesh.isInitialized) coneMesh.dispose()
        if (::sphereMesh.isInitialized) sphereMesh.dispose()
    }
}
