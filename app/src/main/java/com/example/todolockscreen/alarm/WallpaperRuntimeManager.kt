package com.example.todolockscreen.alarm

import android.content.Context
import com.example.todolockscreen.wallpaper.WallpaperSetResult
import com.example.todolockscreen.wallpaper.WallpaperSetter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class WallpaperRestoreResult(
    val restored: Boolean,
    val message: String
)

internal object WallpaperOperationCoordinator {
    val mutex = Mutex()
}

object WallpaperRuntimeManager {
    fun activate(context: Context) {
        WallpaperUpdatePreferences(context).setAutomaticUpdatesEnabled(true)
    }

    fun isActive(context: Context): Boolean {
        return WallpaperUpdatePreferences(context).automaticUpdatesEnabled()
    }

    suspend fun restoreSystemWallpaper(context: Context): WallpaperRestoreResult =
        withContext(Dispatchers.IO) {
            WallpaperOperationCoordinator.mutex.withLock {
                restoreSystemWallpaperUnlocked(context.applicationContext)
            }
        }

    private fun restoreSystemWallpaperUnlocked(context: Context): WallpaperRestoreResult {
        val preferences = WallpaperUpdatePreferences(context)
        preferences.setAutomaticUpdatesEnabled(false)
        ScheduleAlarmScheduler(context).cancel()

        val result = WallpaperSetter(context).clearLockScreenWallpaper()
        val message = when (result) {
            is WallpaperSetResult.Success -> "锁屏壁纸已还原为系统设置。"
            is WallpaperSetResult.Failure -> "锁屏壁纸还原失败：${result.reason}"
        }
        preferences.clearSignatureAndSaveResult(message)

        return WallpaperRestoreResult(
            restored = result is WallpaperSetResult.Success,
            message = message
        )
    }
}
