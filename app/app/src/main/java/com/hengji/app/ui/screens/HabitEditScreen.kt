package com.hengji.app.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hengji.app.data.Habit
import com.hengji.app.data.SCENE_PRESETS
import com.hengji.app.data.prettyDistance
import com.hengji.app.ui.components.SectionTitle
import com.hengji.app.ui.components.colorOf
import com.hengji.app.ui.theme.Moss
import com.hengji.app.viewmodel.AppViewModel
import kotlin.math.roundToInt

private val EMOJIS = listOf(
    "📖", "🔤", "✍️", "🧠", "💻", "🔬", "🏃", "🏋️", "🧘", "🚴", "🏊", "⚽",
    "🌙", "☀️", "😴", "🥗", "💧", "🧹", "🎸", "🎨", "📷", "🌱", "🍀", "🎯"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitEditScreen(
    vm: AppViewModel,
    habitId: Long,
    onBack: () -> Unit,
    onPickLocation: () -> Unit
) {
    val context = LocalContext.current
    val pending by vm.pendingPlace.collectAsStateWithLifecycle()
    val point by vm.location.collectAsStateWithLifecycle()

    // 用 rememberSaveable 保存草稿：跳去地图选点再返回时表单内容不丢
    var name by rememberSaveable { mutableStateOf("") }
    var emoji by rememberSaveable { mutableStateOf("🌱") }
    var category by rememberSaveable { mutableStateOf(Habit.CATEGORY_STUDY) }
    var weekMask by rememberSaveable { mutableStateOf(0b1111111) }
    var startMinute by rememberSaveable { mutableStateOf(7 * 60) }
    var endMinute by rememberSaveable { mutableStateOf(9 * 60) }
    var placeName by rememberSaveable { mutableStateOf("") }
    var lat by rememberSaveable { mutableStateOf(0.0) }
    var lon by rememberSaveable { mutableStateOf(0.0) }
    var radius by rememberSaveable { mutableStateOf(150) }
    var archived by rememberSaveable { mutableStateOf(false) }
    var createdAt by rememberSaveable { mutableStateOf(0L) }
    var initialized by rememberSaveable { mutableStateOf(habitId == 0L) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(habitId) {
        if (habitId != 0L && !initialized) {
            vm.loadHabit(habitId)?.let { h ->
                name = h.name
                emoji = h.emoji
                category = h.category
                weekMask = h.weekMask
                startMinute = h.startMinute
                endMinute = h.endMinute
                placeName = h.placeName
                lat = h.lat
                lon = h.lon
                radius = h.radius
                archived = h.archived
                createdAt = h.createdAt
                initialized = true
            }
        }
    }

    LaunchedEffect(pending) {
        pending?.let { p ->
            placeName = p.name
            lat = p.lat
            lon = p.lon
            radius = p.radius
            vm.consumePendingPlace()
        }
    }

    fun draft(): Habit = Habit(
        id = habitId,
        name = name,
        emoji = emoji,
        category = category,
        weekMask = weekMask,
        startMinute = startMinute,
        endMinute = endMinute,
        placeName = placeName.ifBlank { "未命名场景" },
        lat = lat,
        lon = lon,
        radius = radius,
        archived = archived,
        createdAt = if (createdAt == 0L) System.currentTimeMillis() else createdAt
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (habitId == 0L) "新建习惯" else "编辑习惯") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (habitId != 0L) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = "删除",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    IconButton(onClick = { vm.saveHabit(draft()) { onBack() } }) {
                        Icon(Icons.Filled.Check, contentDescription = "保存", tint = Moss)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(6.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("习惯名称") },
                placeholder = { Text("例如 晨间阅读 30 分钟") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(Modifier.height(18.dp))
            SectionTitle("图标", "选一个一眼能认出的符号")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EMOJIS.forEach { e ->
                    val selected = e == emoji
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(
                                if (selected) colorOf(category).copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surface,
                                RoundedCornerShape(14.dp)
                            )
                            .border(
                                1.dp,
                                if (selected) colorOf(category)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { emoji = e },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(e, fontSize = 20.sp)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionTitle("分类", "用于统计配色")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Habit.CATEGORIES.forEach { c ->
                    FilterChip(
                        selected = c == category,
                        onClick = { category = c },
                        label = { Text(c) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colorOf(c).copy(alpha = 0.16f),
                            selectedLabelColor = colorOf(c)
                        )
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionTitle(
                "重复周期",
                Habit.MENU_DAYS.mapIndexed { i, d -> if (weekMask and (1 shl i) != 0) d else "·" }
                    .joinToString("")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Habit.MENU_DAYS.forEachIndexed { index, label ->
                    val on = weekMask and (1 shl index) != 0
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                if (on) Moss else MaterialTheme.colorScheme.surface,
                                RoundedCornerShape(12.dp)
                            )
                            .border(
                                1.dp,
                                if (on) Moss else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { weekMask = weekMask xor (1 shl index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (on) Color.White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { weekMask = 0b1111111 }) { Text("每天") }
                TextButton(onClick = { weekMask = 0b0011111 }) { Text("工作日") }
                TextButton(onClick = { weekMask = 0b1100000 }) { Text("周末") }
            }

            Spacer(Modifier.height(10.dp))
            SectionTitle("有效时段", "只有在这个时间段到达场景，打卡才生效")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeField("开始", startMinute) { h, m -> startMinute = h * 60 + m }
                TimeField("结束", endMinute) { h, m -> endMinute = h * 60 + m }
            }

            Spacer(Modifier.height(18.dp))
            SectionTitle("打卡场景", "到达该地点周围半径内才能打卡")
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                SCENE_PRESETS.forEach { preset ->
                    val selected = placeName == preset.name
                    Box(
                        modifier = Modifier
                            .background(
                                if (selected) colorOf(preset.category).copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.surface,
                                RoundedCornerShape(50)
                            )
                            .border(
                                1.dp,
                                if (selected) colorOf(preset.category)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                RoundedCornerShape(50)
                            )
                            .clickable { placeName = preset.name }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            "${preset.emoji} ${preset.name}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        vm.setPickRequest(placeName, lat, lon, radius)
                        onPickLocation()
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = colorOf(category))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (placeName.isBlank()) "在地图上选择打卡地点" else placeName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (lat == 0.0) "点击进入地图，拖动准星选择位置"
                        else "%.5f, %.5f · 半径 %d 米".format(lat, lon, radius),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("去选点", style = MaterialTheme.typography.labelLarge, color = colorOf(category))
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("打卡半径", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                Text("$radius 米", style = MaterialTheme.typography.labelLarge, color = colorOf(category))
            }
            Slider(
                value = radius.toFloat(),
                onValueChange = { radius = (it / 10).roundToInt() * 10 },
                valueRange = 50f..500f,
                steps = 44
            )
            Text(
                "半径越大越容易进入，越小越能约束「真的到场」。校园场景建议 100–200 米。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (point != null && lat != 0.0) {
                Spacer(Modifier.height(8.dp))
                val d = com.hengji.app.data.distanceMeters(point!!.lat, point!!.lon, lat, lon)
                Text(
                    "当前定位距该场景约 ${prettyDistance(d)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (d <= radius) Moss else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(22.dp))
            Button(
                onClick = { vm.saveHabit(draft()) { onBack() } },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorOf(category))
            ) {
                Text("保存习惯", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(40.dp))
        }
    }

    if (confirmDelete && habitId != 0L) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除这个习惯？") },
            text = { Text("打卡记录会一起删除，无法恢复。如果只是暂时不想做，建议用「归档」。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteHabit(draft())
                    onBack()
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun TimeField(label: String, minuteOfDay: Int, onChange: (Int, Int) -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                RoundedCornerShape(14.dp)
            )
            .clickable {
                TimePickerDialog(
                    context,
                    { _, h, m -> onChange(h, m) },
                    minuteOfDay / 60,
                    minuteOfDay % 60,
                    true
                ).show()
            }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            "%02d:%02d".format(minuteOfDay / 60, minuteOfDay % 60),
            style = MaterialTheme.typography.titleMedium
        )
    }
}
