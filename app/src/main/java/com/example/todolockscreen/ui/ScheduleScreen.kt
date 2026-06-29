package com.example.todolockscreen.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.todolockscreen.data.ScheduleDayType
import com.example.todolockscreen.data.ScheduleEntity
import com.example.todolockscreen.wallpaper.WallpaperTheme

@Composable
fun ScheduleSection(
    weekdayItems: List<ScheduleEntity>,
    weekendItems: List<ScheduleEntity>,
    uiState: TodoUiState,
    onSave: (
        ScheduleEntity?,
        ScheduleDayType,
        String,
        String,
        String,
        (Boolean) -> Unit
    ) -> Unit,
    onDelete: (ScheduleEntity) -> Unit,
    onImport: (ScheduleDayType, String, (Boolean) -> Unit) -> Unit,
    onSelectWallpaperTheme: (WallpaperTheme) -> Unit,
    onPickCustomWallpaper: () -> Unit,
    onApplyWallpaper: () -> Unit,
    onRestoreWallpaper: () -> Unit
) {
    var selectedTypeName by rememberSaveable { mutableStateOf(ScheduleDayType.WEEKDAY.name) }
    val selectedType = ScheduleDayType.valueOf(selectedTypeName)
    val items = if (selectedType == ScheduleDayType.WEEKDAY) weekdayItems else weekendItems
    var editingItem by remember { mutableStateOf<ScheduleEntity?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        CurrentScheduleCard(
            uiState = uiState,
            onApplyWallpaper = onApplyWallpaper,
            onRestoreWallpaper = onRestoreWallpaper
        )

        WallpaperThemeSelector(
            selectedTheme = uiState.selectedWallpaperTheme,
            hasCustomWallpaper = uiState.hasCustomWallpaper,
            onSelectTheme = onSelectWallpaperTheme,
            onPickCustomWallpaper = onPickCustomWallpaper
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ScheduleDayType.entries.forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedTypeName = type.name },
                    label = { Text(type.displayName) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = {
                    editingItem = null
                    showEditDialog = true
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("新增时间段")
            }
            OutlinedButton(
                onClick = { showImportDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("批量导入")
            }
        }

        Text(
            text = "${selectedType.displayName} Schedule",
            style = MaterialTheme.typography.titleMedium
        )

        if (items.isEmpty()) {
            Text(
                text = "还没有时间段。可以逐条新增，或批量导入整天计划。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f),
                modifier = Modifier.padding(vertical = 18.dp)
            )
        } else {
            items.forEach { item ->
                ScheduleRow(
                    item = item,
                    onEdit = {
                        editingItem = item
                        showEditDialog = true
                    },
                    onDelete = { onDelete(item) }
                )
            }
        }
    }

    if (showEditDialog) {
        ScheduleEditDialog(
            item = editingItem,
            type = selectedType,
            onDismiss = { showEditDialog = false },
            onSave = { title, start, end, onComplete ->
                onSave(editingItem, selectedType, title, start, end, onComplete)
            }
        )
    }

    if (showImportDialog) {
        ScheduleImportDialog(
            type = selectedType,
            onDismiss = { showImportDialog = false },
            onImport = { text, onComplete ->
                onImport(selectedType, text, onComplete)
            }
        )
    }
}

@Composable
private fun WallpaperThemeSelector(
    selectedTheme: WallpaperTheme,
    hasCustomWallpaper: Boolean,
    onSelectTheme: (WallpaperTheme) -> Unit,
    onPickCustomWallpaper: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(
            text = "壁纸风格",
            style = MaterialTheme.typography.titleMedium
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            WallpaperTheme.entries
                .filter { it != WallpaperTheme.CUSTOM }
                .forEach { theme ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .width(104.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectTheme(theme) }
                            .padding(4.dp)
                    ) {
                        Image(
                            painter = painterResource(requireNotNull(theme.drawableRes)),
                            contentDescription = theme.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.72f)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Text(
                            text = theme.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selectedTheme == theme) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            fontWeight = if (selectedTheme == theme) {
                                FontWeight.Bold
                            } else {
                                FontWeight.Normal
                            }
                        )
                    }
                }
        }

        OutlinedButton(
            onClick = onPickCustomWallpaper,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.PhotoLibrary,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                if (hasCustomWallpaper) {
                    if (selectedTheme == WallpaperTheme.CUSTOM) "更换自定义图片" else "选择自定义图片"
                } else {
                    "选择本地图片"
                }
            )
        }

        if (hasCustomWallpaper && selectedTheme != WallpaperTheme.CUSTOM) {
            TextButton(
                onClick = { onSelectTheme(WallpaperTheme.CUSTOM) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("使用已保存的自定义图片")
            }
        }
    }
}

@Composable
private fun CurrentScheduleCard(
    uiState: TodoUiState,
    onApplyWallpaper: () -> Unit,
    onRestoreWallpaper: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "当前壁纸事件",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF1E3A8A)
            )
            Text(
                text = uiState.currentScheduleTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF172554)
            )
            uiState.currentScheduleTime?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF1E40AF)
                )
            }
            Text(
                text = if (uiState.isWallpaperActive) {
                    uiState.nextBoundaryLabel?.let { "下次计划更新：$it" }
                        ?: "没有可安排的下一个时间段"
                } else {
                    "壁纸自动更新已暂停，点击“立即应用”可重新开启"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF1E3A8A)
            )
            Button(
                onClick = onApplyWallpaper,
                enabled = !uiState.isApplyingWallpaper,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(7.dp))
                Text(if (uiState.isApplyingWallpaper) "正在应用..." else "立即应用当前壁纸")
            }
            OutlinedButton(
                onClick = onRestoreWallpaper,
                enabled = !uiState.isApplyingWallpaper,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(7.dp))
                Text("还原系统壁纸")
            }
        }
    }
}

@Composable
private fun ScheduleRow(
    item: ScheduleEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.timeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "编辑")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "删除")
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    }
}

@Composable
private fun ScheduleEditDialog(
    item: ScheduleEntity?,
    type: ScheduleDayType,
    onDismiss: () -> Unit,
    onSave: (String, String, String, (Boolean) -> Unit) -> Unit
) {
    var title by remember(item) { mutableStateOf(item?.title.orEmpty()) }
    var start by remember(item) {
        mutableStateOf(item?.let { ScheduleEntity.minutesLabel(it.startMinutes) } ?: "08:00")
    }
    var end by remember(item) {
        mutableStateOf(item?.let { ScheduleEntity.minutesLabel(it.endMinutes) } ?: "09:00")
    }
    var isSubmitting by remember(item) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (item == null) "新增${type.displayName}时间段" else "编辑时间段") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("事件") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = start,
                        onValueChange = { start = it },
                        label = { Text("开始") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = end,
                        onValueChange = { end = it },
                        label = { Text("结束") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    isSubmitting = true
                    onSave(title, start, end) { success ->
                        isSubmitting = false
                        if (success) onDismiss()
                    }
                }
            ) {
                Text(if (isSubmitting) "保存中..." else "保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
private fun ScheduleImportDialog(
    type: ScheduleDayType,
    onDismiss: () -> Unit,
    onImport: (String, (Boolean) -> Unit) -> Unit
) {
    var text by rememberSaveable {
        mutableStateOf(
            "08:00-09:00 早餐与准备\n" +
                "09:00-12:00 专注工作\n" +
                "12:00-13:30 午餐与休息"
        )
    }
    var isImporting by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("导入${type.displayName} Schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "每行格式：开始-结束 事件。导入会替换当前${type.displayName}计划。",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    minLines = 8,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isImporting,
                onClick = {
                    isImporting = true
                    onImport(text) { success ->
                        isImporting = false
                        if (success) onDismiss()
                    }
                }
            ) {
                Text(if (isImporting) "正在导入..." else "导入并替换")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
