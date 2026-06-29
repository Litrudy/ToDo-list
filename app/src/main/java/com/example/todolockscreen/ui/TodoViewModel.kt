package com.example.todolockscreen.ui

import android.app.Application
import android.net.Uri
import android.os.PowerManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.todolockscreen.alarm.ScheduleAlarmScheduler
import com.example.todolockscreen.alarm.ScheduleWallpaperUpdater
import com.example.todolockscreen.alarm.WallpaperRuntimeManager
import com.example.todolockscreen.alarm.WallpaperUpdatePreferences
import com.example.todolockscreen.data.AppDatabase
import com.example.todolockscreen.data.ScheduleDayType
import com.example.todolockscreen.data.ScheduleEntity
import com.example.todolockscreen.data.ScheduleImportParser
import com.example.todolockscreen.data.ScheduleRepository
import com.example.todolockscreen.data.TodoEntity
import com.example.todolockscreen.data.TodoRepository
import com.example.todolockscreen.wallpaper.WallpaperAppearancePreferences
import com.example.todolockscreen.wallpaper.WallpaperTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

data class TodoUiState(
    val currentDate: LocalDate = LocalDate.now(),
    val canScheduleExactAlarms: Boolean = true,
    val ignoringBatteryOptimizations: Boolean = true,
    val isApplyingWallpaper: Boolean = false,
    val isWallpaperActive: Boolean = false,
    val currentScheduleTitle: String = "空闲时间",
    val currentScheduleTime: String? = null,
    val nextBoundaryLabel: String? = null,
    val selectedWallpaperTheme: WallpaperTheme = WallpaperTheme.MIDNIGHT,
    val hasCustomWallpaper: Boolean = false,
    val lastWallpaperResult: String? = null,
    val lastMessage: String? = null
)

class TodoViewModel(
    application: Application
) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val database = AppDatabase.get(appContext)
    private val todoRepository = TodoRepository(database.todoDao())
    private val scheduleRepository = ScheduleRepository(database.scheduleDao())
    private val alarmScheduler = ScheduleAlarmScheduler(appContext)
    private val appearancePreferences = WallpaperAppearancePreferences(appContext)
    private val wallpaperUpdateMutex = Mutex()
    private val currentDate = MutableStateFlow(LocalDate.now())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val todos: StateFlow<List<TodoEntity>> = currentDate
        .flatMapLatest(todoRepository::observe)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val weekdaySchedule: StateFlow<List<ScheduleEntity>> =
        scheduleRepository.observe(ScheduleDayType.WEEKDAY)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val weekendSchedule: StateFlow<List<ScheduleEntity>> =
        scheduleRepository.observe(ScheduleDayType.WEEKEND)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _uiState = MutableStateFlow(TodoUiState())
    val uiState: StateFlow<TodoUiState> = _uiState.asStateFlow()

    init {
        WallpaperUpdatePreferences(appContext).initializeAutomaticUpdatesIfNeeded()
        refreshSystemState()
        applyCurrentWallpaper(force = false, showProgress = false)
        viewModelScope.launch {
            refreshDateAtMidnight()
        }
    }

    fun onAppResumed() {
        refreshCurrentDate()
        refreshSystemState()
        applyCurrentWallpaper(force = false, showProgress = false)
    }

    fun refreshSystemState() {
        val wallpaperUpdatePreferences = WallpaperUpdatePreferences(appContext)
        _uiState.update {
            it.copy(
                canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms(),
                ignoringBatteryOptimizations = ignoringBatteryOptimizations(),
                isWallpaperActive = wallpaperUpdatePreferences.automaticUpdatesEnabled(),
                selectedWallpaperTheme = appearancePreferences.selectedTheme(),
                hasCustomWallpaper = appearancePreferences.hasCustomImage(),
                lastWallpaperResult = wallpaperUpdatePreferences.lastResult()
            )
        }
    }

    fun addTodo(title: String) {
        viewModelScope.launch(Dispatchers.IO) {
            todoRepository.add(title)
            applyCurrentWallpaper(force = true, showProgress = false)
        }
    }

    fun updateTodoTitle(todo: TodoEntity, title: String) {
        viewModelScope.launch(Dispatchers.IO) {
            todoRepository.updateTitle(todo.id, title)
            applyCurrentWallpaper(force = true, showProgress = false)
        }
    }

    fun setTodoDone(todo: TodoEntity, done: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            todoRepository.setDone(todo.id, done)
            applyCurrentWallpaper(force = true, showProgress = false)
        }
    }

    fun deleteTodo(todo: TodoEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            todoRepository.delete(todo)
            applyCurrentWallpaper(force = true, showProgress = false)
        }
    }

    fun saveScheduleItem(
        existing: ScheduleEntity?,
        type: ScheduleDayType,
        title: String,
        startText: String,
        endText: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val start = parseTime(startText)
            val end = parseTime(endText, allowEndOfDay = true)
            if (start == null || end == null) {
                showMessage("时间格式无效，请使用 08:30 这样的 24 小时格式。")
                onComplete(false)
                return@launch
            }

            val error = withContext(Dispatchers.IO) {
                val overlapping = scheduleRepository.get(type).any {
                    it.id != existing?.id && start < it.endMinutes && end > it.startMinutes
                }
                if (overlapping) {
                    "这个时间段与已有事件重叠。"
                } else {
                    runCatching {
                        scheduleRepository.save(existing, type, title, start, end)
                    }.exceptionOrNull()?.message
                }
            }

            if (error != null) {
                showMessage(error)
                onComplete(false)
            } else {
                showMessage("${type.displayName} Schedule 已保存。")
                onComplete(true)
                applyCurrentWallpaper(force = true)
            }
        }
    }

    fun deleteScheduleItem(item: ScheduleEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            scheduleRepository.delete(item)
            applyCurrentWallpaper(force = true, showProgress = false)
        }
    }

    fun importSchedule(
        type: ScheduleDayType,
        text: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val parsed = ScheduleImportParser.parse(text, type)
        if (parsed.errors.isNotEmpty()) {
            showMessage(parsed.errors.take(3).joinToString("\n"))
            onComplete(false)
            return
        }
        if (parsed.items.isEmpty()) {
            showMessage("没有识别到可导入的 Schedule。")
            onComplete(false)
            return
        }

        viewModelScope.launch {
            val error = runCatching {
                withContext(Dispatchers.IO) {
                    scheduleRepository.replace(type, parsed.items)
                }
            }.exceptionOrNull()
            if (error != null) {
                showMessage("导入失败：${error.message.orEmpty()}")
                onComplete(false)
            } else {
                showMessage("已导入 ${parsed.items.size} 个${type.displayName}时间段。")
                onComplete(true)
                applyCurrentWallpaper(force = true, showProgress = false)
            }
        }
    }

    fun selectWallpaperTheme(theme: WallpaperTheme) {
        if (theme == WallpaperTheme.CUSTOM && !appearancePreferences.hasCustomImage()) {
            showMessage("请先选择一张本地图片。")
            return
        }
        appearancePreferences.setTheme(theme)
        WallpaperRuntimeManager.activate(appContext)
        refreshSystemState()
        applyCurrentWallpaper(force = true)
    }

    fun useCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isApplyingWallpaper = true) }
            val saved = withContext(Dispatchers.IO) {
                appearancePreferences.saveCustomImage(uri)
            }
            if (!saved) {
                _uiState.update {
                    it.copy(
                        isApplyingWallpaper = false,
                        lastMessage = "读取所选图片失败，请换一张图片重试。"
                    )
                }
                return@launch
            }
            WallpaperRuntimeManager.activate(appContext)
            refreshSystemState()
            _uiState.update { it.copy(isApplyingWallpaper = false) }
            applyCurrentWallpaper(force = true)
        }
    }

    fun applyCurrentWallpaperManually() {
        WallpaperRuntimeManager.activate(appContext)
        applyCurrentWallpaper(force = true)
    }

    fun restoreSystemWallpaper() {
        viewModelScope.launch {
            wallpaperUpdateMutex.withLock {
                _uiState.update { it.copy(isApplyingWallpaper = true) }
                val result = WallpaperRuntimeManager.restoreSystemWallpaper(appContext)
                _uiState.update {
                    it.copy(
                        isApplyingWallpaper = false,
                        isWallpaperActive = false,
                        lastWallpaperResult = result.message,
                        lastMessage = result.message
                    )
                }
            }
        }
    }

    fun applyCurrentWallpaper(
        force: Boolean = true,
        showProgress: Boolean = true
    ) {
        viewModelScope.launch {
            wallpaperUpdateMutex.withLock {
                if (showProgress) {
                    _uiState.update { it.copy(isApplyingWallpaper = true) }
                }

                val result = runCatching {
                    ScheduleWallpaperUpdater.update(appContext, force)
                }.getOrElse { error ->
                    _uiState.update {
                        it.copy(
                            isApplyingWallpaper = false,
                            lastMessage = "更新壁纸失败：${error.message.orEmpty()}"
                        )
                    }
                    return@withLock
                }

                _uiState.update {
                    it.copy(
                        isApplyingWallpaper = false,
                        currentScheduleTitle = result.resolution.current?.title ?: "空闲时间",
                        currentScheduleTime = result.resolution.current?.timeLabel,
                        nextBoundaryLabel = ScheduleWallpaperUpdater.formatBoundary(
                            result.resolution.nextBoundaryMillis
                        ),
                        lastWallpaperResult = result.message,
                        lastMessage = if (showProgress) result.message else it.lastMessage
                    )
                }
                refreshSystemState()
            }
        }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(lastMessage = message) }
    }

    private fun parseTime(text: String, allowEndOfDay: Boolean = false): Int? {
        val parts = text.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (allowEndOfDay && hour == 24 && minute == 0) return 1440
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    private fun ignoringBatteryOptimizations(): Boolean {
        val powerManager = appContext.getSystemService(PowerManager::class.java)
        return powerManager?.isIgnoringBatteryOptimizations(appContext.packageName) == true
    }

    private fun refreshCurrentDate() {
        val today = LocalDate.now()
        currentDate.value = today
        _uiState.update { it.copy(currentDate = today) }
    }

    private suspend fun refreshDateAtMidnight() {
        while (true) {
            val now = ZonedDateTime.now()
            val nextDay = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            val waitMillis = Duration.between(now, nextDay)
                .toMillis()
                .coerceAtLeast(1_000L)
            delay(waitMillis + 1_000L)
            refreshCurrentDate()
        }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TodoViewModel(application) as T
                }
            }
        }
    }
}
