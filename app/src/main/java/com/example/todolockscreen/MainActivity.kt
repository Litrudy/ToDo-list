package com.example.todolockscreen

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.example.todolockscreen.ui.TodoLockTheme
import com.example.todolockscreen.ui.TodoScreen
import com.example.todolockscreen.ui.TodoViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: TodoViewModel by viewModels {
        TodoViewModel.factory(application)
    }
    private val wallpaperPicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let(viewModel::useCustomWallpaper)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            TodoLockTheme {
                TodoScreen(
                    viewModel = viewModel,
                    onPickCustomWallpaper = { wallpaperPicker.launch("image/*") },
                    onOpenExactAlarmSettings = ::openExactAlarmSettings,
                    onOpenBatteryOptimizationSettings = ::openBatteryOptimizationSettings
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            startFirstAvailable(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                },
                appDetailsIntent()
            )
        } else {
            viewModel.showMessage("当前 Android 版本不需要额外开启精确闹钟权限。")
        }
    }

    private fun openBatteryOptimizationSettings() {
        startFirstAvailable(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            appDetailsIntent()
        )
    }

    private fun appDetailsIntent(): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
        }
    }

    private fun startFirstAvailable(vararg intents: Intent) {
        for (intent in intents) {
            try {
                startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }
        viewModel.showMessage("无法打开对应系统设置页，请在系统设置中手动找到本应用。")
    }
}
