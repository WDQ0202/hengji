package com.hengji.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hengji.app.data.prettyDistance
import com.hengji.app.ui.components.EmojiAvatar
import com.hengji.app.ui.components.EmptyState
import com.hengji.app.ui.components.HintBar
import com.hengji.app.ui.components.ProgressRing
import com.hengji.app.ui.components.SectionTitle
import com.hengji.app.ui.components.StatusChip
import com.hengji.app.ui.components.StreakBadge
import com.hengji.app.ui.components.colorOf
import com.hengji.app.ui.theme.Clay
import com.hengji.app.ui.theme.Moss
import com.hengji.app.viewmodel.AppViewModel
import com.hengji.app.viewmodel.TodayItem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    vm: AppViewModel,
    onEditHabit: (Long) -> Unit,
    onAddHabit: () -> Unit
) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val checkIns by vm.checkIns.collectAsStateWithLifecycle()
    val point by vm.location.collectAsStateWithLifecycle()
    val accuracy by vm.accuracy.collectAsStateWithLifecycle()
    val provider by vm.provider.collectAsStateWithLifecycle()
    val error by vm.locationError.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val farHint by vm.farHint.collectAsStateWithLifecycle()

    // checkIns 变化时重算列表，保证打卡后卡片状态立刻更新
    val items = remember(habits, checkIns, point, today) { vm.todayItems() }
    val doneCount = items.count { it.done }
    val maxStreak = items.maxOfOrNull { it.streak } ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        DayHeader(today)
        Spacer(Modifier.height(16.dp))

        HeroCard(
            done = doneCount,
            total = items.size,
            streak = maxStreak,
            locationHint = when {
                error.isNotEmpty() -> error
                point == null -> "正在获取定位…到达绑定场景后才能打卡"
                else -> {
                    val nearest = items.minByOrNull { if (it.distance >= 0) it.distance else Int.MAX_VALUE }
                    if (nearest == null) {
                        "已定位（${provider}${if (accuracy > 0) " · 精度 ${accuracy.toInt()} 米" else ""}）"
                    } else if (nearest.distance <= nearest.habit.radius) {
                        "你已在「${nearest.habit.placeName}」的打卡范围内"
                    } else {
                        "距最近的「${nearest.habit.placeName}」约 ${prettyDistance(nearest.distance)}"
                    }
                }
            }
        )

        if (farHint) {
            Spacer(Modifier.height(12.dp))
            FarAwayBanner(
                onEnableDemo = { vm.enableDemoFromHint() },
                onDismiss = { vm.dismissFarHint() }
            )
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle("今天的场景", "${items.size} 个习惯 · 按开始时间排序")
        if (items.isEmpty()) {
            EmptyState("🌱", "还没有习惯", "点右上角的 + 创建第一个场景化习惯")
        }
        items.forEach { item ->
            HabitCard(
                item = item,
                onClick = { onEditHabit(item.habit.id) },
                onCheckIn = { vm.checkIn(item.habit) }
            )
            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.height(4.dp))
        OutlinedAddButton(onClick = onAddHabit)
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun DayHeader(today: LocalDate) {
    val dateText = today.format(DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA))
    Column {
        Text(
            dateText,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text("留下今天的痕迹", style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun HeroCard(done: Int, total: Int, streak: Int, locationHint: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                RoundedCornerShape(24.dp)
            )
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(done = done, total = total)
            Spacer(Modifier.width(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("今日进度", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        total == 0 -> "先建一个习惯"
                        done == total -> "全部完成，漂亮"
                        done == 0 -> "从一个小场景开始"
                        else -> "还差 ${total - done} 个就满格"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(10.dp))
                if (streak > 0) StreakBadge(streak)
            }
        }
        Spacer(Modifier.height(14.dp))
        HintBar(locationHint)
    }
}

@Composable
private fun HabitCard(item: TodayItem, onClick: () -> Unit, onCheckIn: () -> Unit) {
    val habit = item.habit
    val tint = colorOf(habit.category)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
            .border(
                1.dp,
                if (item.done) tint.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiAvatar(habit.emoji, tint)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.streak > 0) {
                        Spacer(Modifier.width(8.dp))
                        StatusChip("🔥 ${item.streak}", Clay)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        habit.placeName.ifEmpty { "未绑定场景" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        habit.windowText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            CheckInAction(item, tint, onCheckIn)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            statusText(item),
            style = MaterialTheme.typography.bodyMedium,
            color = when {
                item.done -> tint
                !item.scheduled -> MaterialTheme.colorScheme.onSurfaceVariant
                item.inWindow && item.distance in 0..habit.radius -> Moss
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
private fun CheckInAction(item: TodayItem, tint: Color, onCheckIn: () -> Unit) {
    when {
        item.done -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CheckCircle, contentDescription = "已完成", tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(4.dp))
            Text("已完成", style = MaterialTheme.typography.labelSmall, color = tint)
        }
        !item.scheduled -> Text(
            "休息日",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        else -> Button(
            onClick = onCheckIn,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (item.inWindow) tint else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (item.inWindow) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(if (item.inWindow) "打卡" else "时段外", style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun statusText(item: TodayItem): String {
    val habit = item.habit
    return when {
        item.done -> "已在「${habit.placeName}」完成 · 连续 ${item.streak} 天"
        !item.scheduled -> "今天不是计划日 · 下一次 ${habit.weekText}"
        !item.inWindow -> "等待开放 · 有效时段 ${habit.windowText}"
        item.distance < 0 -> "正在定位…到「${habit.placeName}」±${habit.radius} 米内即可打卡"
        item.distance <= habit.radius -> "已在围栏内（${item.distance} 米）· 剩余 ${item.minutesLeft} 分钟"
        else -> "距「${habit.placeName}」还有 ${prettyDistance(item.distance - habit.radius)}"
    }
}

@Composable
private fun FarAwayBanner(onEnableDemo: () -> Unit, onDismiss: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Clay.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            "现在的位置离所有场景都很远",
            style = MaterialTheme.typography.titleSmall,
            color = Clay
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "演示时不必真跑过去：开启「演示模式」即可直接打卡（记录里会标注），或者在新建习惯时点「我的位置」，把场景绑到你所在的地方。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = onEnableDemo) {
                Text("开启演示模式", color = Clay, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onDismiss) {
                Text("知道了", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun OutlinedAddButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Outlined.AddCircleOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            "新建场景化习惯",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

