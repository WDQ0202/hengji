package com.hengji.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * 本地数据层：SQLite 单文件库。
 *
 * 设计说明：提案里写的是 Room。本项目为了不在构建期引入 KSP 注解处理器
 * （离线环境里 KSP 与 Kotlin/AGP 的版本匹配很脆弱），用 SQLiteOpenHelper
 * 实现了与 Room DAO 等价的接口：HabitRepository 只依赖下面这几个方法，
 * 将来换成 Room 时只需替换本文件与仓库里的三条 SQL，界面与 ViewModel 无需改动。
 */
class HabitDb(context: Context) : SQLiteOpenHelper(context, "hengji.db", null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE habits (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                emoji TEXT NOT NULL,
                category TEXT NOT NULL,
                week_mask INTEGER NOT NULL,
                start_minute INTEGER NOT NULL,
                end_minute INTEGER NOT NULL,
                place_name TEXT NOT NULL,
                lat REAL NOT NULL,
                lon REAL NOT NULL,
                radius INTEGER NOT NULL,
                archived INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE checkins (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                habit_id INTEGER NOT NULL,
                epoch_day INTEGER NOT NULL,
                ts INTEGER NOT NULL,
                lat REAL NOT NULL,
                lon REAL NOT NULL,
                distance INTEGER NOT NULL,
                valid INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_checkins_habit_day ON checkins(habit_id, epoch_day)")
        db.execSQL("CREATE UNIQUE INDEX idx_checkins_once_a_day ON checkins(habit_id, epoch_day) WHERE valid = 1")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS checkins")
        db.execSQL("DROP TABLE IF EXISTS habits")
        onCreate(db)
    }

    fun readHabits(includeArchived: Boolean = false): List<Habit> {
        val where = if (includeArchived) null else "archived = 0"
        val out = mutableListOf<Habit>()
        readableDatabase.query("habits", null, where, null, null, null, "archived ASC, created_at ASC").use { c ->
            while (c.moveToNext()) out += c.toHabit()
        }
        return out
    }

    fun readHabit(id: Long): Habit? =
        readableDatabase.query("habits", null, "id = ?", arrayOf(id.toString()), null, null, null).use { c ->
            if (c.moveToFirst()) c.toHabit() else null
        }

    fun upsertHabit(habit: Habit): Long {
        val values = ContentValues().apply {
            put("name", habit.name)
            put("emoji", habit.emoji)
            put("category", habit.category)
            put("week_mask", habit.weekMask)
            put("start_minute", habit.startMinute)
            put("end_minute", habit.endMinute)
            put("place_name", habit.placeName)
            put("lat", habit.lat)
            put("lon", habit.lon)
            put("radius", habit.radius)
            put("archived", if (habit.archived) 1 else 0)
            put("created_at", habit.createdAt)
        }
        return if (habit.id == 0L) {
            writableDatabase.insert("habits", null, values)
        } else {
            writableDatabase.update("habits", values, "id = ?", arrayOf(habit.id.toString()))
            habit.id
        }
    }

    fun deleteHabit(id: Long) {
        writableDatabase.delete("checkins", "habit_id = ?", arrayOf(id.toString()))
        writableDatabase.delete("habits", "id = ?", arrayOf(id.toString()))
    }

    fun setArchived(id: Long, archived: Boolean) {
        val v = ContentValues().apply { put("archived", if (archived) 1 else 0) }
        writableDatabase.update("habits", v, "id = ?", arrayOf(id.toString()))
    }

    fun readCheckIns(): List<CheckIn> {
        val out = mutableListOf<CheckIn>()
        readableDatabase.query("checkins", null, null, null, null, null, "epoch_day ASC, ts ASC").use { c ->
            while (c.moveToNext()) out += c.toCheckIn()
        }
        return out
    }

    /** 返回 true 表示写入成功；唯一索引冲突（当天已打卡）时返回 false。 */
    fun insertCheckIn(checkIn: CheckIn): Boolean {
        val values = ContentValues().apply {
            put("habit_id", checkIn.habitId)
            put("epoch_day", checkIn.epochDay)
            put("ts", checkIn.timestamp)
            put("lat", checkIn.lat)
            put("lon", checkIn.lon)
            put("distance", checkIn.distance)
            put("valid", if (checkIn.valid) 1 else 0)
            put("note", checkIn.note)
        }
        return writableDatabase.insertWithOnConflict(
            "checkins", null, values, SQLiteDatabase.CONFLICT_IGNORE
        ) != -1L
    }

    fun deleteCheckIn(id: Long) = writableDatabase.delete("checkins", "id = ?", arrayOf(id.toString()))

    fun clearAll() {
        writableDatabase.delete("checkins", null, null)
        writableDatabase.delete("habits", null, null)
    }

    fun countHabits(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM habits", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }

    private fun Cursor.toHabit() = Habit(
        id = getLong(getColumnIndexOrThrow("id")),
        name = getString(getColumnIndexOrThrow("name")),
        emoji = getString(getColumnIndexOrThrow("emoji")),
        category = getString(getColumnIndexOrThrow("category")),
        weekMask = getInt(getColumnIndexOrThrow("week_mask")),
        startMinute = getInt(getColumnIndexOrThrow("start_minute")),
        endMinute = getInt(getColumnIndexOrThrow("end_minute")),
        placeName = getString(getColumnIndexOrThrow("place_name")),
        lat = getDouble(getColumnIndexOrThrow("lat")),
        lon = getDouble(getColumnIndexOrThrow("lon")),
        radius = getInt(getColumnIndexOrThrow("radius")),
        archived = getInt(getColumnIndexOrThrow("archived")) == 1,
        createdAt = getLong(getColumnIndexOrThrow("created_at"))
    )

    private fun Cursor.toCheckIn() = CheckIn(
        id = getLong(getColumnIndexOrThrow("id")),
        habitId = getLong(getColumnIndexOrThrow("habit_id")),
        epochDay = getLong(getColumnIndexOrThrow("epoch_day")),
        timestamp = getLong(getColumnIndexOrThrow("ts")),
        lat = getDouble(getColumnIndexOrThrow("lat")),
        lon = getDouble(getColumnIndexOrThrow("lon")),
        distance = getInt(getColumnIndexOrThrow("distance")),
        valid = getInt(getColumnIndexOrThrow("valid")) == 1,
        note = getString(getColumnIndexOrThrow("note"))
    )

    companion object {
        private const val DB_VERSION = 1
    }
}
