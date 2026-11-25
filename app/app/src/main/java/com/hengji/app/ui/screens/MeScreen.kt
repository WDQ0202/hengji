package com.hengji.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hengji.app.ui.components.SectionTitle
import com.hengji.app.ui.components.StatusChip
import com.hengji.app.ui.theme.Clay
import com.hengji.app.ui.theme.Moss
import com.hengji.app.viewmodel.AppViewModel

@Composable
fun MeScreen(
    vm: AppViewModel,
    locationGranted: Boolean,
    notificationGranted: Boolean,
    onRequestLocation: () -> Unit,
    onRequestNotification: () -> Unit
) {
    val point by vm.location.collectAsStateWithLifecycle()
    val accuracy by vm.accuracy.collectAsStateWithLifecycle()
    val provider by vm.provider.collectAsStateWithLifecycle()
    val error by vm.locationError.collectAsStateWithLifecycle()
    val demo by vm.demoMode.collectAsStateWithLifecycle()
    val reminder by vm.reminder.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val checkIns by vm.checkIns.collectAsStateWithLifecycle()

    var confirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Text("我的", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "权限、提醒与本地数据都在这里管理",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(18.dp))
        SectionTitle("定位状态", "打卡判定完全依赖它")
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusChip(
                    if (locationGranted) "已授权" else "未授权",
                    if (locationGranted) Moss else Clay
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (locationGranted) "实时定位开启" else "点击右侧按钮授权",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            val text = when {
                error.isNotEmpty() -> error
                point == null -> "正在获取定位…"
                else -> "纬度 %.5f · 经度 %.5f".format(point!!.lat, point!!.lon)
            }
            Text(text, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                "来源：${provider.ifEmpty { "—" }}${if (accuracy > 0) " · 精度 ${accuracy.toInt()} 米" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = { vm.tracker.start() }) { Text("重新定位") }
                TextButton(onClick = onRequestLocation) { Text("权限设置") }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionTitle("提醒与演示")
        Card {
            SwitchRow(
                title = "每日打卡提醒",
                subtitle = "每天 21:00 提醒一次，缺少通知权限时无法送达",
                checked = reminder,
                onCheckedChange = { on ->
                    if (on && !notificationGranted) {
                        onRequestNotification()
                        vm.notifyText("请先允许通知权限，再开启提醒")
                    } else {
                        vm.setReminder(on)
                        vm.applyReminder(on)
                    }
                }
            )
            Spacer(Modifier.height(6.dp))
            SwitchRow(
                title = "演示模式",
                subtitle = "录制演示视频时跳过围栏校验（会在打卡记录里标注）",
                checked = demo,
                onCheckedChange = { vm.setDemoMode(it) }
            )
        }

        Spacer(Modifier.height(18.dp))
        SectionTitle("本地数据", "全部存储在设备 SQLite 中")
        Card {
            Text(
                "当前 ${habits.size} 个习惯、${checkIns.size} 条打卡记录（含离线尝试）",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = { vm.restoreSamples() }) { Text("恢复示例数据") }
                TextButton(onClick = { confirmClear = true }) { Text("清空全部数据") }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionTitle("关于")
        Card {
            Text("恒迹 · 场景化习惯打卡", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "版本 1.0.0 · Kotlin + Jetpack Compose\n" +
                    "架构：MVVM + Repository，SQLite 本地存储，osmdroid + 高德瓦片地图\n" +
                    "定位与打卡数据仅保存在本机，不上传服务器",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(100.dp))
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清空全部数据？") },
            text = { Text("所有习惯与打卡记录都会被删除，且无法恢复。演示前建议先导出截图。") },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearAllData()
                    confirmClear = false
                }) { Text("清空") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                RoundedCornerShape(18.dp)
            )
            .padding(16.dp)
    ) { content() }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
