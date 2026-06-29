package com.example.todolockscreen.wallpaper

sealed interface WallpaperSetResult {
    data class Success(
        val rawResult: Int
    ) : WallpaperSetResult

    data class Failure(
        val reason: String,
        val throwableClass: String? = null
    ) : WallpaperSetResult
}
