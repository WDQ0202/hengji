package com.hengji.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * 仓库层：唯一的数据入口。界面只观察 StateFlow，任何写操作完成后自动刷新，
 * 上层因此不需要知道数据来自 SQLite、文件还是将来的云端同步。
 */
class HabitRepository(private val db: HabitDb) {

    private val _habits = MutableStateFlow<List<Habit>>(emptyList())
    val habits: StateFlow<List<Habit>> = _habits.asStateFlow()

    private val _checkIns = MutableStateFlow<List<CheckIn>>(emptyList())
    val checkIns: StateFlow<List<CheckIn>> = _checkIns.asStateFlow()

    suspend fun refresh() = withContext(Dispatchers.IO) {
        _habits.value = db.readHabits()
        _checkIns.value = db.readCheckIns()
    }

    suspend fun habit(id: Long): Habit? = withContext(Dispatchers.IO) { db.readHabit(id) }

    suspend fun save(habit: Habit): Long = withContext(Dispatchers.IO) {
        val id = db.upsertHabit(habit)
        refresh()
        id
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        db.deleteHabit(id)
        refresh()
    }

    suspend fun setArchived(id: Long, archived: Boolean) = withContext(Dispatchers.IO) {
        db.setArchived(id, archived)
        refresh()
    }

    /** 写入一次打卡；返回 false 表示当天已有有效打卡（唯一索引拦下）。 */
    suspend fun recordCheckIn(checkIn: CheckIn): Boolean = withContext(Dispatchers.IO) {
        val ok = db.insertCheckIn(checkIn)
        refresh()
        ok
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        db.clearAll()
        refresh()
    }

    fun checkInsOf(habitId: Long): List<CheckIn> = _checkIns.value.filter { it.habitId == habitId }

    fun doneDays(habitId: Long): Set<Long> =
        _checkIns.value.filter { it.habitId == habitId && it.valid }.map { it.epochDay }.toSet()

    fun hasCheckedInToday(habitId: Long, today: LocalDate = LocalDate.now()): Boolean =
        doneDays(habitId).contains(today.toEpochDay())

    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        if (db.countHabits() > 0) {
            refresh()
            return@withContext
        }
        val now = System.currentTimeMillis()
        val seeds = listOf(
            Habit(
                name = "晨间阅读 30 分钟", emoji = "📖", category = Habit.CATEGORY_STUDY,
                weekMask = 0b1111111, startMinute = 6 * 60, endMinute = 9 * 60 + 30,
                placeName = "国家图书馆", lat = 39.9453, lon = 116.3254, radius = 400,
                createdAt = now - 30_000
            ),
            Habit(
                name = "夜跑 5 公里", emoji = "🏃", category = Habit.CATEGORY_SPORT,
                weekMask = 0b1010101, startMinute = 19 * 60, endMinute = 22 * 60 + 30,
                placeName = "天安门广场", lat = 39.9087, lon = 116.3975, radius = 300,
                createdAt = now - 20_000
            ),
            Habit(
                name = "背单词 30 个", emoji = "🔤", category = Habit.CATEGORY_STUDY,
                weekMask = 0b1111111, startMinute = 0, endMinute = 24 * 60 - 1,
                placeName = "宿舍书桌", lat = 39.9087, lon = 116.3975, radius = 120,
                createdAt = now - 10_000
            )
        )
        val ids = seeds.map { db.upsertHabit(it) }

        // 给演示数据铺一段历史，热力图与连续天数才有内容可看
        val today = LocalDate.now()
        ids.forEachIndexed { index, id ->
            val pattern = when (index) {
                0 -> listOf(1, 1, 1, 0, 1, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 1, 1, 1, 0, 1, 1)
                1 -> listOf(0, 1, 0, 1, 0, 1, 1, 0, 1, 0, 1, 1, 0, 1, 0, 1, 1, 0, 1, 1, 1)
                else -> listOf(1, 1, 1, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 1, 1, 1, 0, 1, 1, 1, 1)
            }
            pattern.forEachIndexed { offset, hit ->
                // 最后一天（今天）故意不给「背单词」写记录，留一条待打卡的习惯用于演示与截图
                val keepTodayFree = index == 2 && offset == pattern.size - 1
                if (hit == 1 && !keepTodayFree) {
                    val day = today.minusDays((pattern.size - 1 - offset).toLong())
                    db.insertCheckIn(
                        CheckIn(
                            habitId = id,
                            epochDay = day.toEpochDay(),
                            timestamp = System.currentTimeMillis() - offset * 86_400_000L,
                            lat = seeds[index].lat,
                            lon = seeds[index].lon,
                            distance = 35 + offset * 3,
                            valid = true,
                            note = "示例数据"
                        )
                    )
                }
            }
        }
        refresh()
    }
}
