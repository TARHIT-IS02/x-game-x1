package com.sightline.game.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import com.sightline.game.core.GamePhase
import com.sightline.game.core.HudSnapshot
import com.sightline.game.input.ActionButtons
import com.sightline.game.input.ActionType
import com.sightline.game.input.CameraController
import com.sightline.game.input.VirtualJoystick
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-performance Canvas HUD & multi-touch input overlay (joystick + camera drag + action buttons + minimap).
 */
class HudOverlayView(
    context: Context,
    private val onMove: (Float, Float) -> Unit,
    private val onLookDelta: (Float, Float) -> Unit,
    private val onAction: (ActionType) -> Unit,
    private val onSprintChanged: (Boolean) -> Unit,
    private val onJumpHeldChanged: (Boolean) -> Unit
) : View(context) {

    val joystick = VirtualJoystick()
    val buttons = ActionButtons()
    val cameraCtrl = CameraController()
    var snapshot: HudSnapshot = HudSnapshot()
        set(value) {
            val prevPhase = field.phase
            field = value
            if (prevPhase == GamePhase.PLAYING && value.phase != GamePhase.PLAYING) {
                resetControls()
            }
            postInvalidateOnAnimation()
        }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tmpRect = RectF()
    private val arrowPath = Path()
    private val lookDeltaScratch = FloatArray(2)

    private fun resetControls() {
        joystick.reset()
        buttons.reset()
        cameraCtrl.reset()
        onMove(0f, 0f)
        onSprintChanged(false)
        onJumpHeldChanged(false)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val d = resources.displayMetrics.density
        joystick.layout(w.toFloat(), h.toFloat(), d)
        buttons.layout(w.toFloat(), h.toFloat(), d)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (snapshot.phase != GamePhase.PLAYING) return false
        val idx = event.actionIndex
        val pid = event.getPointerId(idx)
        val x = event.getX(idx)
        val y = event.getY(idx)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val act = buttons.onDown(pid, x, y, snapshot.heldPhoto != null)
                if (act != null) {
                    if (act == ActionType.SPRINT) onSprintChanged(true)
                    else if (act == ActionType.JUMP) {
                        onJumpHeldChanged(true)
                        onAction(act)
                    } else onAction(act)
                    return true
                }
                if (joystick.tryBegin(pid, x, y)) {
                    onMove(joystick.moveX, joystick.moveY)
                    return true
                }
                cameraCtrl.tryBegin(pid, x, y, width.toFloat())
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val pId = event.getPointerId(i)
                    if (pId == joystick.activePointerId) {
                        joystick.update(event.getX(i), event.getY(i))
                        onMove(joystick.moveX, joystick.moveY)
                    } else if (pId == cameraCtrl.activePointerId) {
                        cameraCtrl.move(event.getX(i), event.getY(i))
                        lookDeltaScratch[0] = 0f; lookDeltaScratch[1] = 0f
                        cameraCtrl.consume(lookDeltaScratch)
                        onLookDelta(lookDeltaScratch[0], lookDeltaScratch[1])
                    }
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                buttons.onUp(pid)
                onSprintChanged(buttons.sprintHeld)
                onJumpHeldChanged(buttons.jumpHeld)
                joystick.end(pid)
                onMove(joystick.moveX, joystick.moveY)
                cameraCtrl.end(pid)
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val snap = snapshot
        if (snap.phase != GamePhase.PLAYING) return
        val d = resources.displayMetrics.density

        // Flash overlay
        if (snap.flashAlpha > 0.02f) {
            bgPaint.color = Color.argb((snap.flashAlpha.coerceIn(0f, 0.9f) * 255).toInt(), 255, 248, 240)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        }

        // Top-left stage badge
        val badgeW = 228f * d
        val badgeH = 44f * d
        tmpRect.set(14f * d, 14f * d, 14f * d + badgeW, 14f * d + badgeH)
        bgPaint.color = Color.argb(215, 43, 32, 40)
        canvas.drawRoundRect(tmpRect, 6f * d, 6f * d, bgPaint)
        strokePaint.color = Color.argb(145, 247, 232, 222)
        strokePaint.strokeWidth = 1.5f * d
        canvas.drawRoundRect(tmpRect, 6f * d, 6f * d, strokePaint)

        textPaint.color = Color.rgb(248, 215, 190)
        textPaint.textSize = 18f * d
        textPaint.isFakeBoldText = true
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(snap.stageCode, 26f * d, 42f * d, textPaint)

        textPaint.color = Color.rgb(255, 246, 238)
        textPaint.textSize = 11f * d
        canvas.drawText("${snap.stageName}  (${snap.objectivesDone}/${snap.objectivesTotal})", 62f * d, 32f * d, textPaint)
        textPaint.color = Color.rgb(225, 200, 190)
        textPaint.textSize = 10f * d
        textPaint.isFakeBoldText = false
        canvas.drawText(snap.objectiveLabel, 62f * d, 48f * d, textPaint)

        // Top-right utility buttons + compact FPS pill
        drawSquareButton(canvas, buttons.rewindRect, "◄◄", d)
        drawSquareButton(canvas, buttons.muteRect, if (snap.muted) "×" else "♪", d)
        drawSquareButton(canvas, buttons.pauseRect, "❚❚", d)

        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.textSize = 9.5f * d
        textPaint.color = Color.argb(190, 255, 246, 238)
        textPaint.isFakeBoldText = false
        canvas.drawText("${snap.fps} FPS", buttons.pauseRect.right - 2f * d, buttons.pauseRect.bottom + 13f * d, textPaint)

        // Compact compass minimap (top-left below stage badge)
        val mapSize = 54f * d
        val mapX = 16f * d
        val mapY = 68f * d
        val mapCx = mapX + mapSize * 0.5f
        val mapCy = mapY + mapSize * 0.5f
        tmpRect.set(mapX, mapY, mapX + mapSize, mapY + mapSize)
        bgPaint.color = Color.argb(175, 36, 26, 36)
        canvas.drawRoundRect(tmpRect, 6f * d, 6f * d, bgPaint)
        strokePaint.color = Color.argb(135, 247, 232, 222)
        strokePaint.strokeWidth = 1.2f * d
        canvas.drawRoundRect(tmpRect, 6f * d, 6f * d, strokePaint)

        // Heading indicator rotated to match player yaw
        val fx = -sin(snap.playerYaw)
        val fz = -cos(snap.playerYaw)
        val px = -fz
        val pz = fx
        val tipLen = 12f * d
        val wingLen = 5f * d
        arrowPath.reset()
        arrowPath.moveTo(mapCx + fx * tipLen, mapCy + fz * tipLen)
        arrowPath.lineTo(mapCx - fx * 6f * d + px * wingLen, mapCy - fz * 6f * d + pz * wingLen)
        arrowPath.lineTo(mapCx - fx * 3f * d, mapCy - fz * 3f * d)
        arrowPath.lineTo(mapCx - fx * 6f * d - px * wingLen, mapCy - fz * 6f * d - pz * wingLen)
        arrowPath.close()
        bgPaint.color = Color.rgb(86, 245, 220)
        canvas.drawPath(arrowPath, bgPaint)

        // Center reticle / viewfinder
        val cx = width * 0.5f
        val cy = height * 0.5f
        if (snap.alignmentScore > 0.25f) {
            val s = 26f * d
            strokePaint.color = if (snap.alignmentScore > 0.72f) Color.rgb(86, 245, 220) else Color.rgb(255, 230, 199)
            strokePaint.strokeWidth = 2.6f * d
            canvas.drawRect(cx - s, cy - s, cx + s, cy + s, strokePaint)
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = 11f * d
            textPaint.color = Color.WHITE
            canvas.drawText("${(snap.alignmentScore * 100).toInt()}% · ${snap.alignmentHint ?: ""}", cx, cy + s + 16f * d, textPaint)
        } else {
            bgPaint.color = Color.WHITE
            canvas.drawCircle(cx, cy, 4f * d, bgPaint)
        }

        // Camera viewfinder border
        if (snap.cameraAiming) {
            strokePaint.color = Color.argb(210, 255, 244, 230)
            strokePaint.strokeWidth = 3f * d
            canvas.drawRect(44f * d, 34f * d, width - 44f * d, height - 34f * d, strokePaint)
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = 12f * d
            canvas.drawText("VIEWFINDER · ${snap.shotsLeft} SHOTS", cx, 56f * d, textPaint)
        }

        // Rewind banner & cat caption
        if (snap.rewindActive) {
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = 16f * d
            textPaint.color = Color.rgb(255, 246, 238)
            canvas.drawText("◄◄ REWIND", cx, 64f * d, textPaint)
        }
        snap.catBanner?.let { line ->
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = 14f * d
            textPaint.color = Color.rgb(255, 246, 238)
            canvas.drawText(line, cx, height - 74f * d, textPaint)
        }
        snap.promptText?.let { pt ->
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = 12f * d
            textPaint.isFakeBoldText = true
            textPaint.color = Color.rgb(255, 246, 238)
            val prefix = snap.promptKey?.let { "[$it] " } ?: ""
            canvas.drawText("$prefix$pt", cx, height - 40f * d, textPaint)
        }

        // Virtual joystick
        bgPaint.color = Color.argb(120, 43, 32, 40)
        canvas.drawCircle(joystick.centerX, joystick.centerY, joystick.radius, bgPaint)
        strokePaint.color = Color.argb(180, 255, 244, 234)
        strokePaint.strokeWidth = 2f * d
        canvas.drawCircle(joystick.centerX, joystick.centerY, joystick.radius, strokePaint)
        bgPaint.color = Color.argb(230, 255, 244, 234)
        canvas.drawCircle(joystick.knobX, joystick.knobY, joystick.radius * 0.42f, bgPaint)

        // Action buttons
        drawCircleBtn(canvas, buttons.useBtn.cx, buttons.useBtn.cy, buttons.useBtn.radius, "USE", Color.rgb(86, 245, 220), d)
        if (snap.heldPhoto != null) {
            drawCircleBtn(canvas, buttons.placeBtn.cx, buttons.placeBtn.cy, buttons.placeBtn.radius, "STAMP", Color.rgb(227, 84, 50), d)
        }
        drawCircleBtn(canvas, buttons.jumpBtn.cx, buttons.jumpBtn.cy, buttons.jumpBtn.radius, "JUMP", Color.rgb(255, 244, 234), d)
        drawCircleBtn(canvas, buttons.sprintBtn.cx, buttons.sprintBtn.cy, buttons.sprintBtn.radius, "RUN", if (buttons.sprintHeld) Color.rgb(86, 245, 220) else Color.rgb(220, 200, 194), d)
    }

    private fun drawSquareButton(canvas: Canvas, rect: RectF, label: String, d: Float) {
        bgPaint.color = Color.argb(215, 43, 32, 40)
        canvas.drawRoundRect(rect, 6f * d, 6f * d, bgPaint)
        strokePaint.color = Color.argb(150, 247, 232, 222)
        strokePaint.strokeWidth = 1.5f * d
        canvas.drawRoundRect(rect, 6f * d, 6f * d, strokePaint)
        textPaint.color = Color.rgb(255, 246, 238)
        textPaint.textSize = 13f * d
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.isFakeBoldText = true
        canvas.drawText(label, rect.centerX(), rect.centerY() + 4.5f * d, textPaint)
    }

    private fun drawCircleBtn(canvas: Canvas, cx: Float, cy: Float, r: Float, label: String, accent: Int, d: Float) {
        bgPaint.color = Color.argb(200, 43, 32, 40)
        canvas.drawCircle(cx, cy, r, bgPaint)
        strokePaint.color = accent
        strokePaint.strokeWidth = 2.2f * d
        canvas.drawCircle(cx, cy, r, strokePaint)
        textPaint.color = accent
        textPaint.textSize = 10f * d
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.isFakeBoldText = true
        canvas.drawText(label, cx, cy + 4f * d, textPaint)
    }
}
