package com.example.todolockscreen.alarm

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters

class ScheduleWallpaperWorker(
    appContext: Context,
    workerParameters: WorkerParameters
) : CoroutineWorker(appContext, workerParameters) {
    override suspend fun doWork(): Result {
        if (!WallpaperRuntimeManager.isActive(applicationContext)) {
            return Result.success()
        }

        return try {
            ScheduleWallpaperUpdater.update(applicationContext, force = true)
            Result.success()
        } catch (_: Exception) {
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    private companion object {
        const val MAX_RETRIES = 3
    }
}

object ScheduleWallpaperWork {
    private const val UNIQUE_WORK_NAME = "schedule-wallpaper-update"

    fun enqueue(context: Context) {
        val request = OneTimeWorkRequestBuilder<ScheduleWallpaperWorker>().build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
