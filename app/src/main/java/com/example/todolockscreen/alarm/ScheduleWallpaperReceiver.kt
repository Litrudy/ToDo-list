package com.example.todolockscreen.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ScheduleWallpaperReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ScheduleAlarmScheduler.ACTION_UPDATE_SCHEDULE_WALLPAPER) return
        if (!WallpaperRuntimeManager.isActive(context)) return

        ScheduleWallpaperWork.enqueue(context)
    }
}
