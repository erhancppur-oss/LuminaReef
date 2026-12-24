package com.maximasoft.luminareef

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class LuminaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        com.maximasoft.luminareef.ui.ArtThumbs.init(this)
    }
}
