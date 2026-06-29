package com.example.todolockscreen.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.todolockscreen.data.TodoEntity
import com.example.todolockscreen.data.ScheduleDayType
import com.example.todolockscreen.data.ScheduleEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodoScreen(
    viewModel: TodoViewModel,
    onPickCustomWallpaper: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatteryOptimizationSettings: () -> Unit
) {
    val todos by viewModel.todos.collectAsState()
    val weekdaySchedule by viewModel.weekdaySchedule.collectAsState()
    val weekendSchedule by viewModel.weekendSchedule.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    TodoScreenContent(
        todos = todos,
        weekdaySchedule = weekdaySchedule,
        weekendSchedule = weekendSchedule,
        uiState = uiState,
        onAddTodo = viewModel::addTodo,
        onUpdateTodo = viewModel::updateTodoTitle,
        onDeleteTodo = viewModel::deleteTodo,
        onSetTodoDone = viewModel::setTodoDone,
        onSaveSchedule = viewModel::saveScheduleItem,
        onDeleteSchedule = viewModel::deleteScheduleItem,
        onImportSchedule = viewModel::importSchedule,
        onSelectWallpaperTheme = viewModel::selectWallpaperTheme,
        onPickCustomWallpaper = onPickCustomWallpaper,
        onApplyWallpaper = viewModel::applyCurrentWallpaperManually,
        onRestoreWallpaper = viewModel::restoreSystemWallpaper,
        onOpenExactAlarmSettings = onOpenExactAlarmSettings,
        onOpenBatteryOptimizationSettings = onOpenBatteryOptimizationSettings
    )
}

@Composable
private fun TodoScreenContent(
    todos: List<TodoEntity>,
    weekdaySchedule: List<ScheduleEntity>,
    weekendSchedule: List<ScheduleEntity>,
    uiState: TodoUiState,
    onAddTodo: (String) -> Unit,
    onUpdateTodo: (TodoEntity, String) -> Unit,
    onDeleteTodo: (TodoEntity) -> Unit,
    onSetTodoDone: (TodoEntity, Boolean) -> Unit,
    onSaveSchedule: (
        ScheduleEntity?,
        ScheduleDayType,
        String,
        String,
        String,
        (Boolean) -> Unit
    ) -> Unit,
    onDeleteSchedule: (ScheduleEntity) -> Unit,
    onImportSchedule: (ScheduleDayType, String, (Boolean) -> Unit) -> Unit,
    onSelectWallpaperTheme: (com.example.todolockscreen.wallpaper.WallpaperTheme) -> Unit,
    onPickCustomWallpaper: () -> Unit,
    onApplyWallpaper: () -> Unit,
    onRestoreWallpaper: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatteryOptimizationSettings: () -> Unit
) {
    var newTodoText by rememberSaveable { mutableStateOf("") }
    var editingTodo by remember { mutableStateOf<TodoEntity?>(null) }
    var editText by rememberSaveable { mutableStateOf("") }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold { innerPadding ->
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Header(date = uiState.currentDate)

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("ToDo") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Schedule") }
                    )
                }

                PermissionWarnings(
                    uiState = uiState,
                    onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                    onOpenBatteryOptimizationSettings = onOpenBatteryOptimizationSettings
                )

                if (selectedTab == 0) {
                    AddTodoRow(
                        text = newTodoText,
                        onTextChange = { newTodoText = it },
                        onAdd = {
                            onAddTodo(newTodoText)
                            newTodoText = ""
                        }
                    )

                    TodoList(
                        todos = todos,
                        onCheckedChange = onSetTodoDone,
                        onEdit = { todo ->
                            editingTodo = todo
                            editText = todo.title
                        },
                        onDelete = onDeleteTodo
                    )
                } else {
                    ScheduleSection(
                        weekdayItems = weekdaySchedule,
                        weekendItems = weekendSchedule,
                        uiState = uiState,
                        onSave = onSaveSchedule,
                        onDelete = onDeleteSchedule,
                        onImport = onImportSchedule,
                        onSelectWallpaperTheme = onSelectWallpaperTheme,
                        onPickCustomWallpaper = onPickCustomWallpaper,
                        onApplyWallpaper = onApplyWallpaper,
                        onRestoreWallpaper = onRestoreWallpaper
                    )
                }

                uiState.lastMessage?.let { message ->
                    MessageCard(message = message)
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    editingTodo?.let { todo ->
        AlertDialog(
            onDismissRequest = { editingTodo = null },
            title = { Text("编辑 ToDo") },
            text = {
                OutlinedTextField(
                    value = editText,
                    onValueChange = { editText = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            onUpdateTodo(todo, editText)
                            editingTodo = null
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateTodo(todo, editText)
                        editingTodo = null
                    }
                ) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTodo = null }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun Header(date: LocalDate) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "ToDo Schedule Wallpaper",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = todayLabel(date),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.66f)
        )
    }
}

@Composable
private fun AddTodoRow(
    text: String,
    onTextChange: (String) -> Unit,
    onAdd: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = { Text("新增今天的 ToDo") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onAdd() }),
                modifier = Modifier.weight(1f)
            )
            Button(onClick = onAdd) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("添加")
            }
        }
    }
}

@Composable
private fun TodoList(
    todos: List<TodoEntity>,
    onCheckedChange: (TodoEntity, Boolean) -> Unit,
    onEdit: (TodoEntity) -> Unit,
    onDelete: (TodoEntity) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "今日任务",
            style = MaterialTheme.typography.titleMedium
        )
        if (todos.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "还没有任务。添加后会同步显示在当前 Schedule 锁屏壁纸上。",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            todos.forEach { todo ->
                TodoRow(
                    todo = todo,
                    onCheckedChange = { checked -> onCheckedChange(todo, checked) },
                    onEdit = { onEdit(todo) },
                    onDelete = { onDelete(todo) }
                )
            }
        }
    }
}

@Composable
private fun TodoRow(
    todo: TodoEntity,
    onCheckedChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (todo.isDone) Color(0xFFF1F5F9) else MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = todo.isDone,
                onCheckedChange = onCheckedChange
            )
            Text(
                text = todo.title,
                style = TextStyle(
                    color = if (todo.isDone) Color(0xFF64748B) else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (todo.isDone) TextDecoration.LineThrough else TextDecoration.None
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "编辑"
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "删除"
                )
            }
        }
    }
}

@Composable
private fun MessageCard(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF1E3A8A),
            modifier = Modifier.padding(14.dp)
        )
    }
}

private fun todayLabel(date: LocalDate): String {
    return date.format(
        DateTimeFormatter.ofPattern("yyyy年M月d日 EEEE", Locale.CHINA)
    )
}
