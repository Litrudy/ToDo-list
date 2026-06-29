package com.example.todolockscreen.alarm

import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

@Suppress("DEPRECATION")
class WallpaperChangedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_WALLPAPER_CHANGED) return

        val appContext = context.applicationContext
        val preferences = WallpaperUpdatePreferences(appContext)
        if (!preferences.automaticUpdatesEnabled()) return
        if (isManagedWallpaperCurrent(appContext, preferences)) return
        if (!updatePending.compareAndSet(false, true)) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // Theme stores often update the home and lock screens in several passes.
                delay(REAPPLY_DELAY_MILLIS)
                if (!preferences.automaticUpdatesEnabled()) return@launch
                if (isManagedWallpaperCurrent(appContext, preferences)) return@launch
                ScheduleWallpaperUpdater.update(appContext, force = true)
            } finally {
                updatePending.set(false)
                pendingResult.finish()
            }
        }
    }

    private fun isManagedWallpaperCurrent(
        context: Context,
        preferences: WallpaperUpdatePreferences
    ): Boolean {
        val managedWallpaperId = preferences.lastWallpaperId()
        if (managedWallpaperId <= 0) return false
        val currentWallpaperId = runCatching {
            WallpaperManager.getInstance(context).getWallpaperId(WallpaperManager.FLAG_LOCK)
        }.getOrDefault(0)
        return currentWallpaperId > 0 && currentWallpaperId == managedWallpaperId
    }

    companion object {
        private const val REAPPLY_DELAY_MILLIS = 1_200L
        private val updatePending = AtomicBoolean(false)
    }
}
