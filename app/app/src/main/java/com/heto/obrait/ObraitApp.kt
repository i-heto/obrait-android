package com.heto.obrait

import android.app.Application
import android.net.Uri
import com.heto.obrait.net.Api
import com.heto.obrait.player.PlayerBus

class ObraitApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Give the player a way to resolve URLs without holding a Context of its own.
        val api = Api(this)
        PlayerBus.urlResolver = { t -> api.streamUrl(t) }
        PlayerBus.artResolver = { t -> api.coverUrl(t)?.let { Uri.parse(it) } }
    }
}
