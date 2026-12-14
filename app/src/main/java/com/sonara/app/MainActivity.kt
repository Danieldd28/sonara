package com.sonara.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.sonara.app.localfiles.LocalAudio
import com.sonara.app.ui.SonaraApp
import com.sonara.app.ui.UiEnv

class MainActivity : ComponentActivity() {
    private lateinit var env: UiEnv

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as App
        env = UiEnv(app.player, app.playlists)
        setContent { SonaraApp(env) }
        playViewedFile(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        playViewedFile(intent)
    }

    private fun playViewedFile(intent: Intent) {
        if (intent.action != Intent.ACTION_VIEW) return
        val song = intent.data?.let { LocalAudio.read(this, it) } ?: return
        env.queue.playNow(listOf(song))
    }
}
