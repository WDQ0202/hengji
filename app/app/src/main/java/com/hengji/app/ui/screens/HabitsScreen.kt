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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.hengji.app.data.Habit
import com.hengji.app.ui.components.EmojiAvatar
import com.hengji.app.ui.components.EmptyState
import com.hengji.app.ui.components.SectionTitle
import com.hengji.app.ui.components.StatusChip
import com.hengji.app.ui.components.colorOf
import com.hengji.app.viewmodel.AppViewModel

@Composable
fun HabitsScreen(vm: AppViewModel, onEditHabit: (Long) -> Unit) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val checkIns by vm.checkIns.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<Habit?>(null) }

    val active = habits.filter { !it.archived }
    val archived = habits.filter { it.archived }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Text("习惯库", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "为每个习惯绑定一个场景，到达现场才算数",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))

        SectionTitle("进行中", "${active.size} 个")
        if (active.isEmpty()) {
            EmptyState("🌤", "还没有进行中的习惯", "点右下角 + 创建你的第一个场景习惯")
        }
        active.forEach { habit ->
            HabitRow(
                habit = habit,
                streak = vm.habitStreak(habit),
                rate = vm.habitRate(habit, 14),
                onClick = { onEditHabit(habit.id) },
                onArchive = { vm.setArchived(habit, true) },
                onDelete = { pendingDelete = habit }
            )
            Spacer(Modifier.height(10.dp))
        }

        if (archived.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            SectionTitle("已归档", "${archived.size} 个 · 不参与统计")
            archived.forEach { habit ->
                HabitRow(
                    habit = habit,
                    streak = 0,
                    rate = 0f,
                    dimmed = true,
                    onClick = { onEditHabit(habit.id) },
                    onArchive = { vm.setArchived(habit, false) },
                    onDelete = { pendingDelete = habit }
                )
                Spacer(Modifier.height(10.dp))
            }
        }
        Spacer(Modifier.height(100.dp))
    }

    pendingDelete?.let { habit ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除「${habit.name}」？") },
            text = { Text("该习惯的打卡记录会一并删除，且无法恢复。如果只是暂时不想做，可以用「归档」。") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteHabit(habit)
                    pendingDelete = null
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun HabitRow(
    habit: Habit,
    streak: Int,
    rate: Float,
    dimmed: Boolean = false,
    onClick: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val tint = colorOf(habit.category)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EmojiAvatar(habit.emoji, tint, size = 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(habit.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Spacer(Modifier.width(8.dp))
                StatusChip(habit.category, tint)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "${habit.weekText} · ${habit.windowText} · ${habit.placeName.ifEmpty { "未绑定" }} ±${habit.radius} 米",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (dimmed) "已归档" else "连续 $streak 天 · 近 14 天完成 ${(rate * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = if (dimmed) MaterialTheme.colorScheme.onSurfaceVariant else tint
            )
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(
                    Icons.Filled.MoreVert,
                    contentDescription = "更多操作",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("编辑") }, onClick = {
                    menu = false
                    onClick()
                })
                DropdownMenuItem(text = { Text(if (dimmed) "恢复" else "归档") }, onClick = {
                    menu = false
                    onArchive()
                })
                DropdownMenuItem(text = { Text("删除") }, onClick = {
                    menu = false
                    onDelete()
                })
            }
        }
    }
}
