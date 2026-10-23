package com.hengji.app.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** 一个习惯：名称、图标、重复周期、有效时段，以及绑定的打卡场景（围栏）。 */
data class Habit(
    val id: Long = 0L,
    val name: String,
    val emoji: String = "🌱",
    val category: String = CATEGORY_STUDY,
    val weekMask: Int = 0b1111111,
    val startMinute: Int = 0,
    val endMinute: Int = 24 * 60 - 1,
    val placeName: String = "",
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val radius: Int = 150,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun scheduledOn(date: LocalDate): Boolean = weekMask and (1 shl (date.dayOfWeek.value - 1)) != 0

    /** 有效时段判定，支持跨零点（start > end）。 */
    fun inWindow(time: LocalTime): Boolean {
        val m = time.hour * 60 + time.minute
        return if (startMinute <= endMinute) m in startMinute..endMinute else m >= startMinute || m <= endMinute
    }

    val windowText: String
        get() = if (startMinute == 0 && endMinute >= 24 * 60 - 1) "全天" else "${fmt(startMinute)}–${fmt(endMinute)}"

    val weekText: String
        get() = when (weekMask and 0b1111111) {
            0b1111111 -> "每天"
            0b0011111 -> "工作日"
            0b1100000 -> "周末"
            0 -> "未设定"
            else -> MENU_DAYS.filterIndexed { i, _ -> weekMask and (1 shl i) != 0 }.joinToString("") { it }
        }

    companion object {
        const val CATEGORY_STUDY = "学习"
        const val CATEGORY_SPORT = "运动"
        const val CATEGORY_SLEEP = "作息"
        const val CATEGORY_LIFE = "生活"
        val CATEGORIES = listOf(CATEGORY_STUDY, CATEGORY_SPORT, CATEGORY_SLEEP, CATEGORY_LIFE)
        val MENU_DAYS = listOf("一", "二", "三", "四", "五", "六", "日")
    }
}

private fun fmt(minute: Int): String {
    val m = minute.coerceIn(0, 24 * 60 - 1)
    return "%02d:%02d".format(m / 60, m % 60)
}

/** 一次打卡记录。valid=false 表示位置或时段校验未通过的尝试（只留痕，不计入统计）。 */
data class CheckIn(
    val id: Long = 0L,
    val habitId: Long,
    val epochDay: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val distance: Int = 0,
    val valid: Boolean = true,
    val note: String = ""
)

/** 打卡校验结果：三个维度分别给出原因，界面据此提示用户。 */
data class CheckInOutcome(
    val accepted: Boolean,
    val distance: Int,
    val reason: String,
    val withinFence: Boolean,
    val withinWindow: Boolean,
    val alreadyDone: Boolean
)

/** 场景预设：常用自律场景，选中后只需在地图上点一下位置。 */
data class ScenePreset(val name: String, val emoji: String, val category: String, val tip: String)

val SCENE_PRESETS = listOf(
    ScenePreset("图书馆", "📚", Habit.CATEGORY_STUDY, "安静、明亮，适合深度阅读与写作"),
    ScenePreset("自习室", "✏️", Habit.CATEGORY_STUDY, "固定座位，减少切换成本"),
    ScenePreset("健身房", "🏋️", Habit.CATEGORY_SPORT, "器械与课程齐全，到店即练"),
    ScenePreset("操场", "🏃", Habit.CATEGORY_SPORT, "户外跑步，适合晨跑与夜跑"),
    ScenePreset("食堂", "🍚", Habit.CATEGORY_LIFE, "三餐规律，避免错过饭点"),
    ScenePreset("宿舍", "🛏️", Habit.CATEGORY_SLEEP, "早睡早起，睡前不看手机"),
    ScenePreset("咖啡馆", "☕", Habit.CATEGORY_LIFE, "轻量任务与阅读"),
    ScenePreset("实验室", "🔬", Habit.CATEGORY_STUDY, "科研与项目推进")
)

/** 两点间地表距离（米），haversine 公式。 */
fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
    val r = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return (r * c).toInt()
}

/** 距离的可读文案：超过 1 公里用公里表示。 */
fun prettyDistance(meters: Int): String =
    if (meters >= 1000) "%.1f 公里".format(meters / 1000.0) else "$meters 米"

fun LocalDate.toEpochDayLong(): Long = this.toEpochDay()

fun Long.toLocalDate(): LocalDate = LocalDate.ofEpochDay(this)

fun LocalDateTime.toEpochDayLong(): Long = this.toLocalDate().toEpochDay()

/** 把周一记为第 0 位，便于用 Int 位图存重复周期。 */
fun DayOfWeek.index0(): Int = value - 1
