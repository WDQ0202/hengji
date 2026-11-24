package com.hengji.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hengji.app.ui.components.Badge
import com.hengji.app.ui.components.BadgeGrid
import com.hengji.app.ui.components.EmptyState
import com.hengji.app.ui.components.Heatmap
import com.hengji.app.ui.components.MetricCard
import com.hengji.app.ui.components.RateBar
import com.hengji.app.ui.components.SectionTitle
import com.hengji.app.ui.components.colorOf
import com.hengji.app.ui.theme.Clay
import com.hengji.app.ui.theme.Moss
import com.hengji.app.viewmodel.AppViewModel
import kotlin.math.roundToInt

@Composable
fun StatsScreen(vm: AppViewModel) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val checkIns by vm.checkIns.collectAsStateWithLifecycle()

    val active = habits.filter { !it.archived }
    val (totalDone, longest, weekRate) = vm.summary()
    val days = vm.heatmapDays(12)
    val values = vm.heatmapValues(12)

    val maxStreak = active.maxOfOrNull { vm.habitStreak(it) } ?: 0
    val badges = buildBadges(totalDone, longest, maxStreak, active.size, checkIns.count { it.valid })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Text("数据足迹", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "本地统计，不上传云端",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(
                label = "累计打卡",
                value = "$totalDone",
                unit = "次",
                accent = Moss,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "最长连续",
                value = "$longest",
                unit = "天",
                accent = Clay,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "本周完成",
                value = "${(weekRate * 100).roundToInt()}",
                unit = "%",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                    RoundedCornerShape(20.dp)
                )
                .padding(16.dp)
        ) {
            SectionTitle("近 12 周足迹", "颜色越深表示当天完成的习惯越多")
            Heatmap(days = days, values = values, weeks = 12)
        }

        Spacer(Modifier.height(18.dp))
        SectionTitle("各习惯完成率", "按近 30 天计算")
        if (active.isEmpty()) {
            EmptyState("📊", "还没有可统计的习惯", "创建习惯并打卡后，这里会出现完成率")
        }
        active.forEach { habit ->
            RateBar(
                title = habit.name,
                emoji = habit.emoji,
                rate = vm.habitRate(habit, 30),
                tint = colorOf(habit.category)
            )
        }

        Spacer(Modifier.height(18.dp))
        SectionTitle("勋章墙", "连续与累计里程碑自动解锁")
        BadgeGrid(badges)

        Spacer(Modifier.height(24.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Moss.copy(alpha = 0.07f), RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Text("场景洞察", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                buildInsight(active.map { it.placeName }.filter { it.isNotBlank() }, totalDone, maxStreak),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(100.dp))
    }
}

private fun buildBadges(
    total: Int,
    longest: Int,
    current: Int,
    habitCount: Int,
    validCheckIns: Int
): List<Badge> = listOf(
    Badge("🌱", "第一次打卡", if (total >= 1) "已解锁" else "完成 1 次", total >= 1),
    Badge("🔥", "连续 3 天", if (current >= 3) "已解锁" else "连续 3 天", current >= 3),
    Badge("🏅", "连续 7 天", if (longest >= 7) "已解锁" else "连续 7 天", longest >= 7),
    Badge("📚", "累计 30 次", if (validCheckIns >= 30) "已解锁" else "$validCheckIns/30", validCheckIns >= 30),
    Badge("🧭", "场景达人", if (habitCount >= 3) "已解锁" else "$habitCount/3 个习惯", habitCount >= 3),
    Badge("🌙", "坚持一月", if (longest >= 30) "已解锁" else "连续 30 天", longest >= 30)
)

private fun buildInsight(places: List<String>, total: Int, streak: Int): String {
    if (places.isEmpty()) {
        return "还没有绑定场景。给习惯绑定常去的地点，「到位才算」比单纯提醒更能推动行动。"
    }
    val top = places.groupingBy { it }.eachCount().maxByOrNull { it.value }
    val where = top?.key ?: places.first()
    return "你最常在「$where」完成打卡，累计 $total 次有效记录，当前最长连续 $streak 天。" +
        "把新的习惯绑定到同一个场景，更容易借用已有习惯的惯性。"
}
