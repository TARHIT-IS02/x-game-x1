package com.sightline.game

import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.sightline.game.audio.SoundSynthesizer
import com.sightline.game.core.GamePhase
import com.sightline.game.core.SaveSystem
import com.sightline.game.input.ActionType
import com.sightline.game.render.SceneRenderer
import com.sightline.game.ui.HudOverlayView
import com.sightline.game.ui.MenuController

class MainActivity : AppCompatActivity() {
    private lateinit var glView: GLSurfaceView
    private lateinit var renderer: SceneRenderer
    private lateinit var hudView: HudOverlayView
    private lateinit var menu: MenuController
    private lateinit var audio: SoundSynthesizer
    private lateinit var saveSystem: SaveSystem

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveFullscreen()
        requestMaxRefreshRate()

        saveSystem = SaveSystem(applicationContext)
        audio = SoundSynthesizer()

        val root = FrameLayout(this)

        glView = GLSurfaceView(this).apply {
            setEGLContextClientVersion(3)
            preserveEGLContextOnPause = true
        }

        renderer = SceneRenderer(applicationContext, saveSystem, audio) { snap ->
            runOnUiThread {
                if (::hudView.isInitialized && ::menu.isInitialized) {
                    hudView.snapshot = snap
                    menu.update(snap)
                }
            }
        }
        glView.setRenderer(renderer)
        glView.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY

        hudView = HudOverlayView(
            context = this,
            onMove = { mx, my ->
                renderer.inputMoveX = mx
                renderer.inputMoveY = my
            },
            onLookDelta = { dyaw, dpitch ->
                renderer.queueLookDelta(dyaw, dpitch)
            },
            onAction = { action ->
                when (action) {
                    ActionType.USE -> renderer.triggerUse()
                    ActionType.PLACE -> renderer.triggerPlace()
                    ActionType.JUMP -> renderer.triggerJump()
                    ActionType.REWIND -> renderer.triggerRewind()
                    ActionType.MUTE -> glView.queueEvent { renderer.toggleMute() }
                    ActionType.PAUSE -> glView.queueEvent { renderer.setPhase(GamePhase.PAUSED) }
                    ActionType.SPRINT -> Unit
                }
            },
            onSprintChanged = { held -> renderer.inputSprint = held },
            onJumpHeldChanged = { held -> renderer.inputJumpHeld = held }
        )

        menu = MenuController(
            context = this,
            onPlay = { stage -> glView.queueEvent { renderer.startStage(stage) } },
            onResume = { glView.queueEvent { renderer.setPhase(GamePhase.PLAYING) } },
            onRestart = { glView.queueEvent { renderer.restartStage() } },
            onToggleQuality = { glView.queueEvent { renderer.toggleQuality() } },
            onCycleFps = { glView.queueEvent { renderer.cycleFpsCap() } },
            onToggleMute = { glView.queueEvent { renderer.toggleMute() } },
            onTitle = { glView.queueEvent { renderer.setPhase(GamePhase.TITLE) } }
        )

        root.addView(glView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        root.addView(hudView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        root.addView(menu.root, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        setContentView(root)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when (renderer.getCurrentPhase()) {
                    GamePhase.PLAYING -> glView.queueEvent { renderer.setPhase(GamePhase.PAUSED) }
                    GamePhase.PAUSED -> glView.queueEvent { renderer.setPhase(GamePhase.PLAYING) }
                    GamePhase.VICTORY, GamePhase.COMPLETE -> glView.queueEvent { renderer.setPhase(GamePhase.TITLE) }
                    GamePhase.TITLE -> finish()
                }
            }
        })
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableImmersiveFullscreen()
        }
    }

    private fun enableImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun requestMaxRefreshRate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val disp = display ?: return
            val bestMode = disp.supportedModes.maxByOrNull { it.refreshRate } ?: return
            val lp: WindowManager.LayoutParams = window.attributes
            lp.preferredDisplayModeId = bestMode.modeId
            window.attributes = lp
        }
    }

    override fun onResume() {
        super.onResume()
        glView.onResume()
    }

    override fun onPause() {
        if (::renderer.isInitialized) {
            renderer.pauseFromUiThread()
        }
        glView.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        if (::renderer.isInitialized) {
            glView.queueEvent { renderer.dispose() }
        }
        audio.dispose()
        super.onDestroy()
    }
}
