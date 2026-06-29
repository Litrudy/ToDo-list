package com.example.todolockscreen

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.example.todolockscreen.alarm.WallpaperChangedReceiver

@Suppress("DEPRECATION")
class TodoApplication : Application() {
    private val wallpaperChangedReceiver = WallpaperChangedReceiver()

    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(
            this,
            wallpaperChangedReceiver,
            IntentFilter(Intent.ACTION_WALLPAPER_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )
    }
}
