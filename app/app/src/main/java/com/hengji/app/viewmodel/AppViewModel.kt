package com.hengji.app.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hengji.app.data.CheckIn
import com.hengji.app.data.CheckInOutcome
import com.hengji.app.data.Habit
import com.hengji.app.data.HabitDb
import com.hengji.app.data.HabitRepository
import com.hengji.app.data.distanceMeters
import com.hengji.app.domain.CheckInRules
import com.hengji.app.domain.GeoPoint
import com.hengji.app.domain.HabitStats
import com.hengji.app.location.LocationTracker
import com.hengji.app.reminder.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

/** 地图选点后回传给编辑页的位置。 */
data class PickedPlace(val name: String, val lat: Double, val lon: Double, val radius: Int)

/** 进入地图页时携带的初始位置（来自编辑页草稿）。 */
data class PickRequest(val name: String, val lat: Double, val lon: Double, val radius: Int)

/** 打卡成功后弹出的正反馈数据。 */
data class Celebration(
    val habitName: String,
    val emoji: String,
    val placeName: String,
    val streak: Int,
    val total: Int,
    val distance: Int
)

/** 今日列表里的一行，已把「是否完成 / 距离 / 时段」算好。 */
data class TodayItem(
    val habit: Habit,
    val done: Boolean,
    val distance: Int,
    val inWindow: Boolean,
    val scheduled: Boolean,
    val streak: Int,
    val minutesLeft: Int
) {
    val canCheckIn: Boolean get() = scheduled && !done
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val db = HabitDb(app)
    private val repo = HabitRepository(db)
    private val prefs = app.getSharedPreferences("hengji", Context.MODE_PRIVATE)

    val tracker = LocationTracker(app)

    val habits: StateFlow<List<Habit>> = repo.habits
    val checkIns: StateFlow<List<CheckIn>> = repo.checkIns
    val location = tracker.point
    val accuracy = tracker.accuracy
    val provider = tracker.provider
    val locationError = tracker.error

    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    private val _demoMode = MutableStateFlow(prefs.getBoolean(KEY_DEMO, false))
    val demoMode: StateFlow<Boolean> = _demoMode.asStateFlow()

    private val _reminder = MutableStateFlow(prefs.getBoolean(KEY_REMINDER, false))
    val reminder: StateFlow<Boolean> = _reminder.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _celebration = MutableStateFlow<Celebration?>(null)
    val celebration: StateFlow<Celebration?> = _celebration.asStateFlow()

    private val _pendingPlace = MutableStateFlow<PickedPlace?>(null)
    val pendingPlace: StateFlow<PickedPlace?> = _pendingPlace.asStateFlow()

    private val _pickRequest = MutableStateFlow(PickRequest("", 0.0, 0.0, 150))
    val pickRequest: StateFlow<PickRequest> = _pickRequest.asStateFlow()

    private val _lastOutcome = MutableStateFlow<CheckInOutcome?>(null)
    val lastOutcome: StateFlow<CheckInOutcome?> = _lastOutcome.asStateFlow()

    /** 当前位置离所有场景都超过 50 公里时置真：提示「要么开演示模式，要么把场景改到当前位置」。 */
    private val _farHint = MutableStateFlow(false)
    val farHint: StateFlow<Boolean> = _farHint.asStateFlow()
    private var farHintDismissed = false

    init {
        viewModelScope.launch { repo.seedIfEmpty() }
        viewModelScope.launch {
            combine(tracker.point, repo.habits, _demoMode) { p, hs, demo -> Triple(p, hs, demo) }
                .collect { (p, hs, demo) ->
                    val nearest = if (p == null) {
                        Int.MAX_VALUE
                    } else {
                        hs.filter { !it.archived }
                            .minOfOrNull { distanceMeters(p.lat, p.lon, it.lat, it.lon) }
                            ?: Int.MAX_VALUE
                    }
                    _farHint.value = !demo && !farHintDismissed && p != null && nearest > 50_000
                }
        }
    }

    fun dismissFarHint() {
        farHintDismissed = true
        _farHint.value = false
    }

    /** 首页横幅里的一键开启：演示时不必真的跑到场景也能看到完整打卡流程。 */
    fun enableDemoFromHint() {
        setDemoMode(true)
        dismissFarHint()
        notifyText("已开启演示模式：打卡跳过围栏校验，记录里会标注「演示」")
    }

    // ---------- 生命周期 ----------

    fun onEnter() {
        tracker.start()
        val now = LocalDate.now()
        if (_today.value != now) _today.value = now
    }

    fun onLeave() = tracker.stop()

    fun clearMessage() { _message.value = null }

    fun clearCelebration() { _celebration.value = null }

    fun clearOutcome() { _lastOutcome.value = null }

    // ---------- 查询 ----------

    fun todayItems(): List<TodayItem> {
        val day = _today.value
        val now = LocalTime.now()
        val point = location.value
        return habits.value
            .filter { !it.archived }
            .sortedBy { it.startMinute }
            .map { habit ->
                val days = repo.doneDays(habit.id)
                val done = days.contains(day.toEpochDay())
                val distance = point?.let { distanceMeters(it.lat, it.lon, habit.lat, habit.lon) } ?: -1
                val endOfWindow = day.atTime(habit.endMinute / 60, habit.endMinute % 60)
                val left = java.time.Duration.between(java.time.LocalDateTime.of(day, now), endOfWindow)
                    .toMinutes().toInt().coerceAtLeast(0)
                TodayItem(
                    habit = habit,
                    done = done,
                    distance = distance,
                    inWindow = habit.inWindow(now),
                    scheduled = habit.scheduledOn(day),
                    streak = HabitStats.currentStreak(habit, days, day),
                    minutesLeft = left
                )
            }
    }

    fun doneCountToday(): Int {
        val day = _today.value.toEpochDay()
        return habits.value.count { h ->
            repo.checkInsOf(h.id).any { it.valid && it.epochDay == day }
        }
    }

    // ---------- 打卡 ----------

    fun checkIn(habit: Habit) {
        viewModelScope.launch {
            val day = _today.value
            val already = repo.hasCheckedInToday(habit.id, day)
            val outcome = CheckInRules.evaluate(
                habit = habit,
                today = day,
                now = LocalTime.now(),
                point = location.value,
                alreadyDone = already,
                allowBypass = _demoMode.value
            )
            _lastOutcome.value = outcome
            if (!outcome.accepted) {
                if (!outcome.alreadyDone) {
                    // 失败的尝试也留痕，方便复盘「我到底离场景多远」
                    repo.recordCheckIn(
                        CheckIn(
                            habitId = habit.id,
                            epochDay = day.toEpochDay(),
                            lat = location.value?.lat ?: 0.0,
                            lon = location.value?.lon ?: 0.0,
                            distance = outcome.distance,
                            valid = false,
                            note = outcome.reason
                        )
                    )
                }
                _message.value = outcome.reason
                return@launch
            }
            val ok = repo.recordCheckIn(
                CheckIn(
                    habitId = habit.id,
                    epochDay = day.toEpochDay(),
                    lat = location.value?.lat ?: 0.0,
                    lon = location.value?.lon ?: 0.0,
                    distance = outcome.distance,
                    valid = true,
                    note = outcome.reason
                )
            )
            if (!ok) {
                _message.value = "今天已经打过卡了"
                return@launch
            }
            val days = repo.doneDays(habit.id)
            _celebration.value = Celebration(
                habitName = habit.name,
                emoji = habit.emoji,
                placeName = habit.placeName,
                streak = HabitStats.currentStreak(habit, days, day),
                total = days.size,
                distance = outcome.distance
            )
        }
    }

    // ---------- 习惯维护 ----------

    fun saveHabit(habit: Habit, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val name = habit.name.trim()
            if (name.isEmpty()) {
                _message.value = "给习惯起个名字吧"
                return@launch
            }
            repo.save(habit.copy(name = name))
            _message.value = if (habit.id == 0L) "习惯已创建" else "习惯已更新"
            onDone()
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            repo.delete(habit.id)
            _message.value = "已删除「${habit.name}」"
        }
    }

    fun setArchived(habit: Habit, archived: Boolean) {
        viewModelScope.launch {
            repo.setArchived(habit.id, archived)
            _message.value = if (archived) "已归档「${habit.name}」" else "已恢复「${habit.name}」"
        }
    }

    suspend fun loadHabit(id: Long): Habit? = repo.habit(id)

    // ---------- 选点 ----------

    fun setPickRequest(name: String, lat: Double, lon: Double, radius: Int) {
        _pickRequest.value = PickRequest(name, lat, lon, radius)
    }

    fun setPendingPlace(place: PickedPlace) { _pendingPlace.value = place }

    fun consumePendingPlace(): PickedPlace? = _pendingPlace.value.also { _pendingPlace.value = null }

    // ---------- 设置 ----------

    fun setDemoMode(enabled: Boolean) {
        _demoMode.value = enabled
        prefs.edit().putBoolean(KEY_DEMO, enabled).apply()
    }

    fun setReminder(enabled: Boolean) {
        _reminder.value = enabled
        prefs.edit().putBoolean(KEY_REMINDER, enabled).apply()
    }

    /** 开关变化后真正去设置/取消系统闹钟。 */
    fun applyReminder(enabled: Boolean) {
        val ctx = getApplication<Application>()
        if (enabled) ReminderScheduler.schedule(ctx) else ReminderScheduler.cancel(ctx)
    }

    fun clearAllData() {
        viewModelScope.launch {
            repo.clearAll()
            _message.value = "数据已清空"
        }
    }

    fun restoreSamples() {
        viewModelScope.launch {
            repo.seedIfEmpty()
            _message.value = "示例数据已恢复"
        }
    }

    fun notifyText(text: String) { _message.value = text }

    // ---------- 统计 ----------

    fun summary(): Triple<Int, Int, Float> {
        val all = checkIns.value
        val total = HabitStats.totalDone(all)
        val active = habits.value.filter { !it.archived }
        val today = _today.value
        val longest = active.maxOfOrNull { h ->
            HabitStats.longestStreak(h, repo.doneDays(h.id), today.minusDays(120), today)
        } ?: 0
        val rates = active.map { h -> HabitStats.completionRate(h, repo.doneDays(h.id), today, 7) }
        val week = if (rates.isEmpty()) 0f else rates.average().toFloat()
        return Triple(total, longest, week)
    }

    fun habitRate(habit: Habit, window: Int = 30): Float =
        HabitStats.completionRate(habit, repo.doneDays(habit.id), _today.value, window)

    fun habitStreak(habit: Habit): Int =
        HabitStats.currentStreak(habit, repo.doneDays(habit.id), _today.value)

    fun heatmapValues(weeks: Int = 12): Map<Long, Int> {
        val today = _today.value
        val days = HabitStats.heatmapDays(today, weeks)
        val perDay = checkIns.value.filter { it.valid }.groupingBy { it.epochDay }.eachCount()
        return days.associate { it.toEpochDay() to (perDay[it.toEpochDay()] ?: 0) }
    }

    fun heatmapDays(weeks: Int = 12): List<LocalDate> = HabitStats.heatmapDays(_today.value, weeks)

    companion object {
        private const val KEY_DEMO = "demo_mode"
        private const val KEY_REMINDER = "reminder"
    }
}
