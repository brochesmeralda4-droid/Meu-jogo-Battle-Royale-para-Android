package com.nexusbattle

import android.app.Activity
import android.os.Bundle
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout

class MainActivity : Activity() {

    private lateinit var gameView: NexusGameView
    private lateinit var hud: GameHudView

    private val profile by lazy {
        getSharedPreferences("nexus_profile", MODE_PRIVATE)
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestWindowFeature(Window.FEATURE_NO_TITLE)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )

        val root = FrameLayout(this)

        gameView = NexusGameView(this)

        gameView.gameRenderer.loadProfile(
            profile.getInt("kills", 0),
            profile.getInt("wins", 0),
            profile.getInt("matches", 0),
            profile.getInt("losses", 0),
            profile.getString("quality", "LEVE") ?: "LEVE",
            profile.getString("character", "NOVA") ?: "NOVA"
        )

        hud = GameHudView(this, gameView)

        root.addView(
            gameView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        root.addView(
            hud,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        setContentView(root)
    }

    private fun saveProfile() {
        if (!::gameView.isInitialized) return

        val r = gameView.gameRenderer

        profile.edit()
            .putInt("kills", r.totalKills)
            .putInt("wins", r.totalWins)
            .putInt("matches", r.totalMatches)
            .putInt("losses", r.totalLosses)
            .putString("quality", r.graphicsQuality)
            .putString("character", r.selectedCharacter)
            .apply()
    }

    override fun onPause() {
        saveProfile()
        super.onPause()

        if (::gameView.isInitialized) {
            gameView.onPause()
        }
    }

    override fun onResume() {
        super.onResume()

        if (::gameView.isInitialized) {
            gameView.onResume()
        }
    }

    override fun onDestroy() {
        saveProfile()
        super.onDestroy()
    }
}
