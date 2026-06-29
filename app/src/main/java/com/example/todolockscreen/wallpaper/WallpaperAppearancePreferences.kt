package com.example.todolockscreen.wallpaper

import android.content.Context
import android.net.Uri
import androidx.annotation.DrawableRes
import com.example.todolockscreen.R
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

enum class WallpaperTheme(
    val id: String,
    val displayName: String,
    @DrawableRes val drawableRes: Int?
) {
    MIDNIGHT(
        id = "midnight",
        displayName = "午夜曲线",
        drawableRes = R.drawable.wallpaper_midnight_curve
    ),
    MOUNTAIN(
        id = "mountain",
        displayName = "雾山晨光",
        drawableRes = R.drawable.wallpaper_misty_mountain
    ),
    NEON(
        id = "neon",
        displayName = "霓虹流光",
        drawableRes = R.drawable.wallpaper_neon_flow
    ),
    MOONLIT_OCEAN(
        id = "moonlit_ocean",
        displayName = "月海静蓝",
        drawableRes = R.drawable.wallpaper_moonlit_ocean
    ),
    SAKURA_DAWN(
        id = "sakura_dawn",
        displayName = "樱花晨曦",
        drawableRes = R.drawable.wallpaper_sakura_dawn
    ),
    SANDSTONE_ARCH(
        id = "sandstone_arch",
        displayName = "赤沙拱门",
        drawableRes = R.drawable.wallpaper_sandstone_arch
    ),
    CUSTOM(
        id = "custom",
        displayName = "我的图片",
        drawableRes = null
    );

    companion object {
        fun fromId(id: String?): WallpaperTheme {
            return entries.firstOrNull { it.id == id } ?: MIDNIGHT
        }
    }
}

class WallpaperAppearancePreferences(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(
        "wallpaper_appearance_preferences",
        Context.MODE_PRIVATE
    )
    private val customImageFile = File(appContext.filesDir, CUSTOM_IMAGE_FILE)

    fun selectedTheme(): WallpaperTheme {
        val selected = WallpaperTheme.fromId(prefs.getString(KEY_THEME, null))
        return if (selected == WallpaperTheme.CUSTOM && !customImageFile.exists()) {
            WallpaperTheme.MIDNIGHT
        } else {
            selected
        }
    }

    fun setTheme(theme: WallpaperTheme) {
        if (theme == WallpaperTheme.CUSTOM && !customImageFile.exists()) return
        prefs.edit().putString(KEY_THEME, theme.id).apply()
    }

    fun saveCustomImage(uri: Uri): Boolean {
        val temporaryFile = File(appContext.filesDir, "$CUSTOM_IMAGE_FILE.tmp")
        return try {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                temporaryFile.outputStream().use { output ->
                    input.copyTo(output)
                    output.fd.sync()
                }
            } ?: return false
            if (temporaryFile.length() == 0L) return false

            Files.move(
                temporaryFile.toPath(),
                customImageFile.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            )
            prefs.edit().putString(KEY_THEME, WallpaperTheme.CUSTOM.id).apply()
            true
        } catch (_: Exception) {
            false
        } finally {
            temporaryFile.delete()
        }
    }

    fun customImage(): File? = customImageFile.takeIf { it.exists() }

    fun hasCustomImage(): Boolean = customImageFile.exists()

    fun signature(): String {
        val theme = selectedTheme()
        val customVersion = if (theme == WallpaperTheme.CUSTOM) {
            "${customImageFile.length()}:${customImageFile.lastModified()}"
        } else {
            ""
        }
        return "${theme.id}:$customVersion"
    }

    companion object {
        private const val KEY_THEME = "selected_theme"
        private const val CUSTOM_IMAGE_FILE = "custom_wallpaper_source"
    }
}
