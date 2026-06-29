package com.example.todolockscreen.alarm

import android.content.Context

class WallpaperUpdatePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "wallpaper_update_preferences",
        Context.MODE_PRIVATE
    )

    fun lastSignature(): String? = prefs.getString(KEY_SIGNATURE, null)

    fun lastWallpaperId(): Int = prefs.getInt(KEY_WALLPAPER_ID, 0)

    fun automaticUpdatesEnabled(): Boolean = prefs.getBoolean(KEY_AUTOMATIC_UPDATES, false)

    fun initializeAutomaticUpdatesIfNeeded() {
        if (!prefs.contains(KEY_AUTOMATIC_UPDATES)) {
            prefs.edit()
                .putBoolean(KEY_AUTOMATIC_UPDATES, true)
                .apply()
        }
    }

    fun setAutomaticUpdatesEnabled(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_AUTOMATIC_UPDATES, enabled)
            .apply()
    }

    fun saveSuccess(signature: String, result: String, wallpaperId: Int) {
        prefs.edit()
            .putString(KEY_SIGNATURE, signature)
            .putString(KEY_RESULT, result)
            .putInt(KEY_WALLPAPER_ID, wallpaperId)
            .apply()
    }

    fun saveResult(result: String) {
        prefs.edit()
            .putString(KEY_RESULT, result)
            .apply()
    }

    fun lastResult(): String? = prefs.getString(KEY_RESULT, null)

    fun clearSignatureAndSaveResult(result: String) {
        prefs.edit()
            .remove(KEY_SIGNATURE)
            .remove(KEY_WALLPAPER_ID)
            .putString(KEY_RESULT, result)
            .apply()
    }

    companion object {
        private const val KEY_SIGNATURE = "last_signature"
        private const val KEY_RESULT = "last_result"
        private const val KEY_WALLPAPER_ID = "last_wallpaper_id"
        private const val KEY_AUTOMATIC_UPDATES = "automatic_updates_enabled"
    }
}
