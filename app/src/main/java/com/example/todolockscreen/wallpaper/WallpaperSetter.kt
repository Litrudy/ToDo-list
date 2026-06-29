package com.example.todolockscreen.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import java.io.IOException

class WallpaperSetter(
    context: Context
) {
    private val appContext = context.applicationContext
    private val wallpaperManager = WallpaperManager.getInstance(appContext)

    fun setLockScreenWallpaper(bitmap: Bitmap): WallpaperSetResult {
        if (!wallpaperManager.isWallpaperSupported) {
            return WallpaperSetResult.Failure(
                reason = "当前设备或当前用户不支持通过 WallpaperManager 设置壁纸。"
            )
        }

        if (!wallpaperManager.isSetWallpaperAllowed) {
            return WallpaperSetResult.Failure(
                reason = "系统禁止当前应用设置壁纸，可能是设备策略、工作资料或厂商系统限制。"
            )
        }

        return try {
            val result = wallpaperManager.setBitmap(
                bitmap,
                null,
                true,
                WallpaperManager.FLAG_LOCK
            )
            val currentWallpaperId = wallpaperManager.getWallpaperId(WallpaperManager.FLAG_LOCK)
            WallpaperSetResult.Success(
                rawResult = currentWallpaperId.takeIf { it > 0 } ?: result
            )
        } catch (error: SecurityException) {
            WallpaperSetResult.Failure(
                reason = "缺少设置壁纸权限，或系统拒绝应用修改锁屏壁纸：${error.message.orEmpty()}",
                throwableClass = error::class.java.simpleName
            )
        } catch (error: IOException) {
            WallpaperSetResult.Failure(
                reason = "写入锁屏壁纸失败：${error.message.orEmpty()}",
                throwableClass = error::class.java.simpleName
            )
        } catch (error: IllegalArgumentException) {
            WallpaperSetResult.Failure(
                reason = "生成的壁纸参数不被系统接受：${error.message.orEmpty()}",
                throwableClass = error::class.java.simpleName
            )
        } catch (error: Throwable) {
            WallpaperSetResult.Failure(
                reason = "系统或厂商 ROM 拒绝设置锁屏壁纸：${error.message.orEmpty()}",
                throwableClass = error::class.java.simpleName
            )
        }
    }

    fun clearLockScreenWallpaper(): WallpaperSetResult {
        if (!wallpaperManager.isWallpaperSupported) {
            return WallpaperSetResult.Failure(
                reason = "当前设备或当前用户不支持通过 WallpaperManager 设置壁纸。"
            )
        }

        if (!wallpaperManager.isSetWallpaperAllowed) {
            return WallpaperSetResult.Failure(
                reason = "系统禁止当前应用设置壁纸，可能是设备策略、工作资料或厂商系统限制。"
            )
        }

        return try {
            wallpaperManager.clear(WallpaperManager.FLAG_LOCK)
            WallpaperSetResult.Success(rawResult = 0)
        } catch (error: SecurityException) {
            WallpaperSetResult.Failure(
                reason = "缺少设置壁纸权限，或系统拒绝应用还原锁屏壁纸：${error.message.orEmpty()}",
                throwableClass = error::class.java.simpleName
            )
        } catch (error: IOException) {
            WallpaperSetResult.Failure(
                reason = "还原锁屏壁纸失败：${error.message.orEmpty()}",
                throwableClass = error::class.java.simpleName
            )
        } catch (error: IllegalArgumentException) {
            WallpaperSetResult.Failure(
                reason = "系统不接受锁屏壁纸还原请求：${error.message.orEmpty()}",
                throwableClass = error::class.java.simpleName
            )
        } catch (error: Throwable) {
            WallpaperSetResult.Failure(
                reason = "系统或厂商 ROM 拒绝还原锁屏壁纸：${error.message.orEmpty()}",
                throwableClass = error::class.java.simpleName
            )
        }
    }
}
