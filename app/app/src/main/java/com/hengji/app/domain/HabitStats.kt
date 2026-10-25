package com.hengji.app.domain

import com.hengji.app.data.CheckIn
import com.hengji.app.data.CheckInOutcome
import com.hengji.app.data.Habit
import com.hengji.app.data.distanceMeters
import com.hengji.app.data.prettyDistance
import java.time.LocalDate
import java.time.LocalTime

data class GeoPoint(val lat: Double, val lon: Double)

/** 一次打卡的判定规则：围栏半径 + 有效时段 + 当天未重复。 */
object CheckInRules {

    fun evaluate(
        habit: Habit,
        today: LocalDate,
        now: LocalTime,
        point: GeoPoint?,
        alreadyDone: Boolean,
        allowBypass: Boolean = false
    ): CheckInOutcome {
        if (alreadyDone) {
            return CheckInOutcome(false, 0, "今天已经打过卡了", true, true, true)
        }
        if (!habit.scheduledOn(today)) {
            return CheckInOutcome(false, 0, "今天不是「${habit.name}」的计划日", false, habit.inWindow(now), false)
        }
        val inWindow = habit.inWindow(now)
        if (!inWindow && !allowBypass) {
            return CheckInOutcome(
                false, 0,
                "现在不在有效时段（${habit.windowText}）", false, false, false
            )
        }
        if (point == null) {
            return CheckInOutcome(false, 0, "还没拿到定位，请稍候或到空旷处重试", false, inWindow, false)
        }
        val distance = distanceMeters(point.lat, point.lon, habit.lat, habit.lon)
        val inside = distance <= habit.radius
        return when {
            inside -> CheckInOutcome(true, distance, "已进入「${habit.placeName}」围栏", true, inWindow, false)
            allowBypass -> CheckInOutcome(
                true, distance,
                "演示模式：距「${habit.placeName}」${prettyDistance(distance)}，按已到场处理", false, inWindow, false
            )
            else -> CheckInOutcome(
                false, distance,
                "距离「${habit.placeName}」还有 ${prettyDistance(distance - habit.radius)}，到现场才能打卡", false, inWindow, false
            )
        }
    }
}

/** 连续天数、完成率与热力图的纯计算逻辑，便于单元测试。 */
object HabitStats {

    fun validDays(checkIns: List<CheckIn>): Set<Long> =
        checkIns.filter { it.valid }.map { it.epochDay }.toSet()

    /**
     * 当前连续天数：从今天（或今天尚未打卡时的昨天）沿计划日往前数，
     * 非计划日直接跳过，不打断连续。
     */
    fun currentStreak(habit: Habit, days: Set<Long>, today: LocalDate): Int {
        var cursor = today
        if (!days.contains(cursor.toEpochDay()) || !habit.scheduledOn(cursor)) {
            cursor = cursor.minusDays(1)
        }
        var streak = 0
        var guard = 0
        while (guard++ < 400) {
            if (habit.scheduledOn(cursor)) {
                if (days.contains(cursor.toEpochDay())) streak++ else break
            }
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun longestStreak(habit: Habit, days: Set<Long>, from: LocalDate, today: LocalDate): Int {
        var best = 0
        var run = 0
        var cursor = from
        while (!cursor.isAfter(today)) {
            if (habit.scheduledOn(cursor)) {
                if (days.contains(cursor.toEpochDay())) {
                    run++
                    if (run > best) best = run
                } else run = 0
            }
            cursor = cursor.plusDays(1)
        }
        return best
    }

    /** 最近 [window] 天内计划日的完成率，0f..1f。 */
    fun completionRate(habit: Habit, days: Set<Long>, today: LocalDate, window: Int): Float {
        var planned = 0
        var done = 0
        for (i in 0 until window) {
            val d = today.minusDays(i.toLong())
            if (habit.scheduledOn(d)) {
                planned++
                if (days.contains(d.toEpochDay())) done++
            }
        }
        return if (planned == 0) 0f else done.toFloat() / planned
    }

    /** 热力图：最近 weeks*7 天，按周切分的格子（周一为每行第一格）。 */
    fun heatmapDays(today: LocalDate, weeks: Int): List<LocalDate> {
        val endOfThisWeek = today.plusDays((7 - today.dayOfWeek.value).toLong())
        val start = endOfThisWeek.minusDays((weeks * 7 - 1).toLong())
        return (0 until weeks * 7).map { start.plusDays(it.toLong()) }
    }

    fun totalDone(checkIns: List<CheckIn>): Int = checkIns.count { it.valid }
}
