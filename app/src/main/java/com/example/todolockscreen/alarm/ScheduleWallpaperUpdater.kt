package com.example.todolockscreen.alarm

import android.content.Context
import com.example.todolockscreen.data.AppDatabase
import com.example.todolockscreen.data.ScheduleDayType
import com.example.todolockscreen.data.ScheduleRepository
import com.example.todolockscreen.data.TodoRepository
import com.example.todolockscreen.wallpaper.TodoWallpaperRenderer
import com.example.todolockscreen.wallpaper.WallpaperAppearancePreferences
import com.example.todolockscreen.wallpaper.WallpaperSetResult
import com.example.todolockscreen.wallpaper.WallpaperSetter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter

data class ScheduleWallpaperUpdateResult(
    val changed: Boolean,
    val message: String,
    val resolution: ScheduleResolution
)

object ScheduleWallpaperUpdater {
    suspend fun update(
        context: Context,
        force: Boolean = false
    ): ScheduleWallpaperUpdateResult = withContext(Dispatchers.IO) {
        WallpaperOperationCoordinator.mutex.withLock {
            val appContext = context.applicationContext
            val database = AppDatabase.get(appContext)
            val scheduleRepository = ScheduleRepository(database.scheduleDao())
            val todoRepository = TodoRepository(database.todoDao())
            val weekday = scheduleRepository.get(ScheduleDayType.WEEKDAY)
            val weekend = scheduleRepository.get(ScheduleDayType.WEEKEND)
            val resolution = ScheduleResolver.resolve(weekday, weekend)
            val preferences = WallpaperUpdatePreferences(appContext)

            if (!preferences.automaticUpdatesEnabled()) {
                return@withLock ScheduleWallpaperUpdateResult(
                    changed = false,
                    message = "壁纸自动更新已暂停。",
                    resolution = resolution
                )
            }

            val todos = todoRepository.getTodayTodos()
            val appearance = WallpaperAppearancePreferences(appContext)
            val signature = buildSignature(resolution, todos, appearance.signature())

            ScheduleAlarmScheduler(appContext).schedule(resolution.nextBoundaryMillis)

            if (!force && preferences.lastSignature() == signature) {
                return@withLock ScheduleWallpaperUpdateResult(
                    changed = false,
                    message = preferences.lastResult() ?: "当前时间段壁纸已是最新。",
                    resolution = resolution
                )
            }

            val bitmap = TodoWallpaperRenderer(appContext).render(
                todos = todos,
                schedule = resolution
            )
            val result = WallpaperSetter(appContext).setLockScreenWallpaper(bitmap)
            val message = when (result) {
                is WallpaperSetResult.Success -> {
                    val event = resolution.current?.title ?: "空闲时间"
                    "锁屏壁纸已更新：$event"
                }

                is WallpaperSetResult.Failure -> {
                    "锁屏壁纸更新失败：${result.reason}"
                }
            }
            if (result is WallpaperSetResult.Success) {
                preferences.saveSuccess(signature, message, result.rawResult)
            } else {
                preferences.saveResult(message)
            }

            ScheduleWallpaperUpdateResult(
                changed = result is WallpaperSetResult.Success,
                message = message,
                resolution = resolution
            )
        }
    }

    private fun buildSignature(
        resolution: ScheduleResolution,
        todos: List<com.example.todolockscreen.data.TodoEntity>,
        appearanceSignature: String
    ): String {
        val minuteBucket = if (resolution.current == null) {
            "${resolution.nextDate}:${resolution.next?.id ?: 0}"
        } else {
            "${resolution.current.id}:${resolution.current.startMinutes}:${resolution.current.endMinutes}"
        }
        val todoSignature = todos.joinToString("|") { "${it.id}:${it.title}:${it.isDone}" }
        return "${resolution.date}|${resolution.dayType}|$minuteBucket|$todoSignature|$appearanceSignature"
    }

    fun formatBoundary(millis: Long?): String? {
        if (millis == null) return null
        return java.time.Instant.ofEpochMilli(millis)
            .atZone(java.time.ZoneId.systemDefault())
            .toLocalDateTime()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    }
}
