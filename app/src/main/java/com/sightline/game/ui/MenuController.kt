package com.sightline.game.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.sightline.game.core.GameLogic
import com.sightline.game.core.GamePhase
import com.sightline.game.core.HudSnapshot

class MenuController(
    context: Context,
    private val onPlay: (Int) -> Unit,
    private val onResume: () -> Unit,
    private val onRestart: () -> Unit,
    private val onToggleQuality: () -> Unit,
    private val onCycleFps: () -> Unit,
    private val onToggleMute: () -> Unit,
    private val onTitle: () -> Unit
) {
    private val density = context.resources.displayMetrics.density

    private fun dp(v: Int): Int = (v * density).toInt()

    private fun makePill(bgColor: Int, strokeColor: Int, radiusDp: Float = 8f): GradientDrawable =
        GradientDrawable().apply {
            setColor(bgColor)
            cornerRadius = radiusDp * density
            setStroke(dp(1), strokeColor)
        }

    private fun styleButton(btn: Button, primary: Boolean = false) {
        btn.isAllCaps = true
        btn.textSize = if (primary) 15f else 12f
        btn.setTextColor(Color.rgb(255, 246, 238))
        btn.setPadding(dp(20), dp(10), dp(20), dp(10))
        btn.background = if (primary) {
            makePill(Color.rgb(227, 84, 50), Color.rgb(255, 210, 185), 10f)
        } else {
            makePill(Color.argb(215, 58, 44, 54), Color.argb(165, 247, 232, 222), 8f)
        }
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(dp(6), dp(4), dp(6), dp(4))
        btn.layoutParams = lp
    }

    val root = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(Color.argb(150, 35, 25, 36))
        visibility = View.VISIBLE
        isClickable = true
        isFocusable = true
    }

    private val titleText = TextView(context).apply {
        text = "SIGHTLINE"
        textSize = 40f
        setTextColor(Color.rgb(255, 246, 238))
        gravity = Gravity.CENTER
        letterSpacing = 0.22f
    }

    private val subText = TextView(context).apply {
        text = "3D Perspective & Instant Photo Puzzle"
        textSize = 14f
        setTextColor(Color.rgb(245, 222, 210))
        gravity = Gravity.CENTER
        setPadding(0, dp(6), 0, dp(22))
    }

    private val primaryBtn = Button(context).apply {
        text = "PLAY"
        styleButton(this, primary = true)
    }

    private val secondaryRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(0, dp(14), 0, 0)
    }

    private val tertiaryRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(0, dp(6), 0, 0)
    }

    private val btnA = Button(context).apply { styleButton(this) }
    private val btnB = Button(context).apply { styleButton(this) }
    private val btnC = Button(context).apply { styleButton(this) }

    private val btnD = Button(context).apply { styleButton(this) }
    private val btnE = Button(context).apply { styleButton(this) }

    init {
        secondaryRow.addView(btnA)
        secondaryRow.addView(btnB)
        secondaryRow.addView(btnC)
        tertiaryRow.addView(btnD)
        tertiaryRow.addView(btnE)
        root.addView(titleText)
        root.addView(subText)
        root.addView(primaryBtn)
        root.addView(secondaryRow)
        root.addView(tertiaryRow)
    }

    fun update(snap: HudSnapshot) {
        when (snap.phase) {
            GamePhase.PLAYING -> {
                root.visibility = View.GONE
            }
            GamePhase.TITLE -> {
                root.visibility = View.VISIBLE
                root.setBackgroundColor(Color.argb(105, 43, 32, 40))
                titleText.text = "SIGHTLINE"
                subText.text = "01 Courtyard · 02 Reveal · 03 Duplicate"
                primaryBtn.text = "PLAY"
                primaryBtn.setOnClickListener { onPlay(snap.stageId) }
                btnA.text = "01 COURTYARD"; btnA.setOnClickListener { onPlay(0) }
                btnB.text = "02 REVEAL"; btnB.setOnClickListener { onPlay(1) }
                btnC.text = "03 DUPLICATE"; btnC.setOnClickListener { onPlay(2) }
                tertiaryRow.visibility = View.GONE
            }
            GamePhase.PAUSED -> {
                root.visibility = View.VISIBLE
                root.setBackgroundColor(Color.argb(180, 35, 25, 36))
                titleText.text = "PAUSED"
                subText.text = "${snap.stageCode} · ${snap.stageName}  |  ${snap.fps} FPS  |  OFFLINE"
                primaryBtn.text = "RESUME"
                primaryBtn.setOnClickListener { onResume() }
                btnA.text = "Quality: ${snap.quality.name}"; btnA.setOnClickListener { onToggleQuality() }
                btnB.text = "Cap: ${snap.fpsCap}"; btnB.setOnClickListener { onCycleFps() }
                btnC.text = if (snap.muted) "Audio: OFF" else "Audio: ON"; btnC.setOnClickListener { onToggleMute() }
                tertiaryRow.visibility = View.VISIBLE
                btnD.text = "RESTART STAGE"; btnD.setOnClickListener { onRestart() }
                btnE.text = "MAIN MENU"; btnE.setOnClickListener { onTitle() }
            }
            GamePhase.VICTORY, GamePhase.COMPLETE -> {
                root.visibility = View.VISIBLE
                root.setBackgroundColor(Color.argb(185, 35, 25, 36))
                val isFinal = snap.phase == GamePhase.COMPLETE
                titleText.text = if (isFinal) "COMPLETE" else "FRAME LOCKED"
                subText.text = "Time ${GameLogic.formatClock(snap.elapsedSeconds)} · Aligned ${snap.alignmentsDone} · Photos ${snap.photosSnapped}"
                primaryBtn.text = if (isFinal) "PLAY AGAIN" else "NEXT STAGE"
                primaryBtn.setOnClickListener { onPlay(if (isFinal) 0 else (snap.stageId + 1).coerceAtMost(2)) }
                btnA.text = "RESTART"; btnA.setOnClickListener { onRestart() }
                btnB.text = "TITLE"; btnB.setOnClickListener { onTitle() }
                btnC.text = if (snap.muted) "Audio: OFF" else "Audio: ON"; btnC.setOnClickListener { onToggleMute() }
                tertiaryRow.visibility = View.GONE
            }
        }
    }
}
