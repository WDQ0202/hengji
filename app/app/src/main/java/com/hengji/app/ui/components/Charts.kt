package com.hengji.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hengji.app.ui.theme.Moss
import java.time.LocalDate

/** 环形进度：今日完成度。 */
@Composable
fun ProgressRing(
    done: Int,
    total: Int,
    modifier: Modifier = Modifier,
    ringSize: Dp = 108.dp,
    trackColor: Color = Color(0xFFDFE9E4),
    progressColor: Color = Moss
) {
    val fraction = if (total == 0) 0f else done.toFloat() / total
    Box(modifier = modifier.size(ringSize), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(modifier = Modifier.size(ringSize)) {
            val stroke = size.minDimension * 0.085f
            val inset = stroke / 2f
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (fraction > 0f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "$done/$total",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "今日完成",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 打卡热力图：列=周，行=周一…周日，颜色深浅表示当天完成的习惯数。
 * 用 Rows/Boxes 直接画，避免额外图表依赖，也方便点击查看日期。
 */
@Composable
fun Heatmap(
    days: List<LocalDate>,
    values: Map<Long, Int>,
    weeks: Int = 12,
    accent: Color = Moss,
    onDayClick: (LocalDate) -> Unit = {}
) {
    val cell = 18.dp
    val gap = 4.dp
    Column(modifier = Modifier.fillMaxWidth()) {
        Row {
            Column(modifier = Modifier.width(18.dp)) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { d ->
                    Box(modifier = Modifier.height(cell + gap), contentAlignment = Alignment.Center) {
                        Text(
                            d,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (w in 0 until weeks) {
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        for (d in 0 until 7) {
                            val index = w * 7 + d
                            val date = days.getOrNull(index)
                            val count = date?.let { values[it.toEpochDay()] ?: 0 } ?: 0
                            val future = date != null && date.isAfter(LocalDate.now())
                            val bg = when {
                                date == null -> Color.Transparent
                                future -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                count == 0 -> MaterialTheme.colorScheme.surfaceVariant
                                count == 1 -> accent.copy(alpha = 0.35f)
                                count == 2 -> accent.copy(alpha = 0.62f)
                                else -> accent
                            }
                            Box(
                                modifier = Modifier
                                    .size(cell)
                                    .background(bg, RoundedCornerShape(5.dp))
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "少",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(6.dp))
            listOf(0f, 0.35f, 0.62f, 1f).forEach {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(
                            if (it == 0f) MaterialTheme.colorScheme.surfaceVariant else accent.copy(alpha = it),
                            RoundedCornerShape(3.dp)
                        )
                )
                Spacer(Modifier.width(4.dp))
            }
            Spacer(Modifier.width(4.dp))
            Text(
                "多",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

data class Badge(val emoji: String, val name: String, val desc: String, val unlocked: Boolean)

@Composable
fun BadgeGrid(badges: List<Badge>) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        badges.take(3).forEach { b -> BadgeCell(b, Modifier.weight(1f)) }
        if (badges.size < 3) repeat(3 - badges.size) { Spacer(Modifier.weight(1f)) }
    }
    if (badges.size > 3) {
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            badges.drop(3).take(3).forEach { b -> BadgeCell(b, Modifier.weight(1f)) }
            if (badges.size < 6) repeat(6 - badges.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun BadgeCell(badge: Badge, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(
                if (badge.unlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                RoundedCornerShape(16.dp)
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(badge.emoji, fontSize = 26.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            badge.name,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            color = if (badge.unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            badge.desc,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
