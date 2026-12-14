package com.sonara.app

import android.app.Application
import com.sonara.app.innertube.InnerTubeXResolver
import com.sonara.app.innertube.potoken.PoTokenGenerator
import com.sonara.app.innertube.potoken.PoTokenWebView
import com.sonara.app.playback.PlayerController
import com.sonara.app.playlist.PlaylistStore
import java.io.File

class App : Application() {
    val player by lazy { PlayerController(this) }
    val playlists by lazy { PlaylistStore(File(filesDir, "playlists.json")) }

    override fun onCreate() {
        super.onCreate()
        val prefs = getSharedPreferences("innertube", MODE_PRIVATE)
        InnerTubeXResolver.init(filesDir, object : InnerTubeXResolver.ConfigStore {
            override fun getString(key: String) = prefs.getString(key, null)
            override fun getLong(key: String) = if (prefs.contains(key)) prefs.getLong(key, 0L) else null
            override fun putString(key: String, value: String) { prefs.edit().putString(key, value).apply() }
            override fun putLong(key: String, value: Long) { prefs.edit().putLong(key, value).apply() }
        }, PoTokenGenerator(createMinter = { PoTokenWebView.getNewPoTokenGenerator(this) }).asTokenProvider())
    }
}
