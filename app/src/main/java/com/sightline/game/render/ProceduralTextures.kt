package com.sightline.game.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.opengl.GLES30
import android.opengl.GLUtils

class ProceduralTextures {
    val terracottaTile: Int
    val cedarWood: Int
    val shrineRoof: Int
    val brickPath: Int
    val ironGate: Int
    val circuitOff: Int
    val circuitOn: Int
    val stickyNote: Int
    val sliceShrine: Int
    val sliceBridge: Int
    val sliceTeleporter: Int
    val sliceMountain: Int
    val sliceGardenEasel: Int
    val sliceGardenTp: Int

    private val allIds = ArrayList<Int>()

    init {
        terracottaTile = uploadBitmap(drawTerracottaTile())
        cedarWood = uploadBitmap(drawCedarWood())
        shrineRoof = uploadBitmap(drawShrineRoof())
        brickPath = uploadBitmap(drawBrickPath())
        ironGate = uploadBitmap(drawIronGate(), clamp = true)
        circuitOff = uploadBitmap(drawCircuitPad(false))
        circuitOn = uploadBitmap(drawCircuitPad(true))
        stickyNote = uploadBitmap(drawStickyNote(), clamp = true)
        sliceShrine = uploadBitmap(drawShrinePhoto(), clamp = true)
        sliceBridge = uploadBitmap(drawCherryBridgePhoto(), clamp = true)
        sliceTeleporter = uploadBitmap(drawTeleporterPhoto(), clamp = true)
        sliceMountain = uploadBitmap(drawMountainPhoto(), clamp = true)
        sliceGardenEasel = uploadBitmap(drawGardenEaselPhoto(), clamp = true)
        sliceGardenTp = uploadBitmap(drawGardenTpPhoto(), clamp = true)
    }

    private fun uploadBitmap(bmp: Bitmap, clamp: Boolean = false, track: Boolean = true): Int {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
        val wrap = if (clamp) GLES30.GL_CLAMP_TO_EDGE else GLES30.GL_REPEAT
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        bmp.recycle()
        if (track) allIds.add(id)
        return id
    }

    fun makeShotCounterTexture(shots: Int): Int {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(24, 20, 20))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (shots > 0) Color.rgb(255, 188, 66) else Color.rgb(255, 76, 59)
            textSize = 84f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        c.drawText(shots.toString(), 64f, 94f, p)
        return uploadBitmap(bmp, clamp = true, track = false)
    }

    private fun drawTerracottaTile(): Bitmap {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(Color.rgb(186, 131, 114))
        val p = Paint()
        for (ty in 0 until 4) {
            for (tx in 0 until 4) {
                val j = ((tx * 7 + ty * 13) % 15) - 7
                p.color = Color.rgb(196 + j, 142 + j / 2, 126 + j / 2)
                c.drawRect(tx * 64f + 3f, ty * 64f + 3f, (tx + 1) * 64f - 3f, (ty + 1) * 64f - 3f, p)
            }
        }
        return b
    }

    private fun drawCedarWood(): Bitmap {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint()
        val pw = 256f / 10f
        for (i in 0 until 10) {
            val j = ((i * 11) % 17) - 8
            p.color = Color.rgb(138 + j, 86 + j / 2, 72 + j / 2)
            c.drawRect(i * pw, 0f, (i + 1) * pw - 2f, 256f, p)
            p.color = Color.rgb(71, 40, 34)
            c.drawRect((i + 1) * pw - 2f, 0f, (i + 1) * pw, 256f, p)
        }
        return b
    }

    private fun drawShrineRoof(): Bitmap {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint()
        for (i in 0 until 12) {
            val x = i * (256f / 12f)
            p.shader = LinearGradient(x, 0f, x + 21f, 0f, Color.rgb(42, 61, 61), Color.rgb(82, 111, 110), Shader.TileMode.CLAMP)
            c.drawRect(x, 0f, x + 22f, 256f, p)
        }
        return b
    }

    private fun drawBrickPath(): Bitmap {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(Color.rgb(63, 94, 57))
        val p = Paint()
        for (r in 0 until 8) {
            val off = if (r % 2 == 1) 32f else 0f
            for (col in -1..4) {
                val x = col * 64f + off
                val y = r * 32f
                p.color = Color.rgb(132 + ((col + r) % 3) * 6, 90, 76)
                c.drawRect(x + 3f, y + 3f, x + 61f, y + 29f, p)
            }
        }
        return b
    }

    private fun drawIronGate(): Bitmap {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(59, 45, 43)
            style = Paint.Style.STROKE
            strokeWidth = 9f
        }
        c.drawRect(4f, 4f, 252f, 252f, p)
        c.drawLine(0f, 128f, 256f, 128f, p)
        for (i in 1..3) c.drawLine(i * 64f, 0f, i * 64f, 256f, p)
        for (cy in listOf(64f, 192f)) {
            for (cx in listOf(64f, 128f, 192f)) {
                c.drawCircle(cx, cy, 42f, p)
            }
        }
        return b
    }

    private fun drawCircuitPad(powered: Boolean): Bitmap {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(if (powered) Color.rgb(12, 35, 41) else Color.rgb(24, 26, 31))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (powered) Color.rgb(52, 245, 210) else Color.rgb(79, 163, 165)
            strokeWidth = if (powered) 5f else 3f
            style = Paint.Style.STROKE
        }
        for (i in 0 until 12) {
            val y = 18f + i * 20f
            c.drawLine(10f, y, 246f, y, p)
        }
        p.color = if (powered) Color.rgb(56, 255, 216) else Color.rgb(224, 83, 60)
        p.strokeWidth = 14f
        c.drawRect(7f, 7f, 249f, 249f, p)
        return b
    }

    private fun drawStickyNote(): Bitmap {
        val b = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(Color.rgb(200, 217, 91))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(45, 53, 32)
            textSize = 16f
            isFakeBoldText = true
        }
        c.drawText("LINE UP", 18f, 52f, p)
        c.drawText("THE FRAME", 18f, 76f, p)
        return b
    }

    private fun drawShrinePhoto(): Bitmap {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(160, 202, 206))
        p.color = Color.rgb(80, 138, 82); c.drawRect(0f, 168f, 256f, 256f, p)
        p.color = Color.rgb(60, 84, 84); c.drawRect(46f, 84f, 210f, 194f, p)
        p.color = Color.rgb(43, 62, 63); c.drawRect(64f, 102f, 192f, 190f, p)
        val roof = Path().apply { moveTo(18f, 88f); lineTo(62f, 44f); lineTo(194f, 44f); lineTo(238f, 88f); close() }
        p.color = Color.rgb(79, 109, 108); c.drawPath(roof, p)
        p.color = Color.rgb(239, 232, 224); p.style = Paint.Style.STROKE; p.strokeWidth = 8f; c.drawRect(4f, 4f, 252f, 252f, p)
        return b
    }

    private fun drawCherryBridgePhoto(): Bitmap {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(152, 208, 214))
        p.color = Color.rgb(126, 89, 77); c.drawRect(70f, 162f, 186f, 256f, p)
        p.color = Color.rgb(78, 59, 56); c.drawRect(120f, 106f, 136f, 178f, p)
        p.color = Color.rgb(165, 109, 179); c.drawCircle(128f, 80f, 48f, p)
        p.color = Color.rgb(198, 146, 208); c.drawCircle(98f, 92f, 32f, p)
        p.color = Color.rgb(239, 232, 224); p.style = Paint.Style.STROKE; p.strokeWidth = 8f; c.drawRect(4f, 4f, 252f, 252f, p)
        return b
    }

    private fun drawTeleporterPhoto(): Bitmap {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(141, 111, 102))
        p.color = Color.rgb(77, 140, 77); c.drawRect(0f, 0f, 64f, 180f, p); c.drawRect(192f, 0f, 256f, 180f, p)
        p.color = Color.rgb(200, 128, 120); c.drawRect(82f, 48f, 174f, 190f, p)
        p.color = Color.rgb(141, 160, 168); c.drawCircle(128f, 70f, 30f, p)
        p.color = Color.rgb(37, 38, 45); c.drawOval(64f, 180f, 192f, 232f, p)
        p.color = Color.rgb(239, 232, 224); p.style = Paint.Style.STROKE; p.strokeWidth = 8f; c.drawRect(4f, 4f, 252f, 252f, p)
        return b
    }

    private fun drawMountainPhoto(): Bitmap {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(228, 230, 234))
        val m = Path().apply { moveTo(0f, 206f); lineTo(72f, 118f); lineTo(120f, 148f); lineTo(168f, 88f); lineTo(256f, 168f); lineTo(256f, 256f); lineTo(0f, 256f); close() }
        p.color = Color.rgb(148, 154, 162); c.drawPath(m, p)
        p.color = Color.WHITE; p.style = Paint.Style.STROKE; p.strokeWidth = 10f; c.drawRect(5f, 5f, 251f, 251f, p)
        return b
    }

    private fun drawGardenEaselPhoto(): Bitmap {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(145, 206, 218))
        p.color = Color.rgb(78, 145, 74); c.drawRect(0f, 154f, 256f, 256f, p)
        p.color = Color.rgb(110, 78, 68); c.drawRect(56f, 108f, 72f, 174f, p)
        p.color = Color.rgb(73, 152, 72); c.drawCircle(64f, 78f, 44f, p)
        p.color = Color.rgb(139, 110, 88); p.style = Paint.Style.STROKE; p.strokeWidth = 10f; c.drawRect(5f, 5f, 251f, 251f, p)
        return b
    }

    private fun drawGardenTpPhoto(): Bitmap {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(122, 186, 204))
        p.color = Color.rgb(90, 143, 73); c.drawRect(0f, 158f, 256f, 256f, p)
        p.color = Color.rgb(200, 128, 120); c.drawRect(108f, 96f, 148f, 176f, p)
        p.color = Color.rgb(159, 216, 223); c.drawCircle(128f, 116f, 18f, p)
        p.color = Color.rgb(71, 79, 82); p.style = Paint.Style.STROKE; p.strokeWidth = 10f; c.drawRect(5f, 5f, 251f, 251f, p)
        return b
    }

    fun dispose() {
        val arr = allIds.toIntArray()
        GLES30.glDeleteTextures(arr.size, arr, 0)
    }
}
