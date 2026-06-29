package com.example.todolockscreen.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

sealed interface ScheduleAlarmResult {
    data class Scheduled(val triggerAtMillis: Long) : ScheduleAlarmResult
    data object NothingToSchedule : ScheduleAlarmResult
    data object MissingPermission : ScheduleAlarmResult
    data class Failed(val reason: String) : ScheduleAlarmResult
}

class ScheduleAlarmScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    fun canScheduleExactAlarms(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
    }

    fun schedule(triggerAtMillis: Long?): ScheduleAlarmResult {
        cancel()
        if (triggerAtMillis == null) return ScheduleAlarmResult.NothingToSchedule
        if (!canScheduleExactAlarms()) return ScheduleAlarmResult.MissingPermission

        return try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent(PendingIntent.FLAG_UPDATE_CURRENT)
                    ?: return ScheduleAlarmResult.Failed("创建壁纸更新任务失败。")
            )
            ScheduleAlarmResult.Scheduled(triggerAtMillis)
        } catch (error: SecurityException) {
            ScheduleAlarmResult.Failed("系统拒绝安排壁纸更新：${error.message.orEmpty()}")
        } catch (error: RuntimeException) {
            ScheduleAlarmResult.Failed("安排壁纸更新失败：${error.message.orEmpty()}")
        }
    }

    fun cancel() {
        pendingIntent(PendingIntent.FLAG_NO_CREATE)?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    private fun pendingIntent(flag: Int): PendingIntent? {
        val intent = Intent(appContext, ScheduleWallpaperReceiver::class.java)
            .setAction(ACTION_UPDATE_SCHEDULE_WALLPAPER)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        return PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE,
            intent,
            flag or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_UPDATE_SCHEDULE_WALLPAPER =
            "com.example.todolockscreen.UPDATE_SCHEDULE_WALLPAPER"
        private const val REQUEST_CODE = 3101
    }
}
