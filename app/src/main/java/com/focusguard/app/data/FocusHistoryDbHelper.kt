package com.focusguard.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.focusguard.app.logic.StreakStatus

data class BedtimeStreakRecord(
    val date: String,
    val status: StreakStatus,
    val nightUsageMs: Long
)

class FocusHistoryDbHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_DAILY_USAGE (
                $COL_DATE TEXT NOT NULL,
                $COL_PACKAGE TEXT NOT NULL,
                $COL_LABEL TEXT NOT NULL,
                $COL_TOTAL_MS INTEGER NOT NULL,
                PRIMARY KEY ($COL_DATE, $COL_PACKAGE)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_BEDTIME_STREAKS (
                $COL_DATE TEXT PRIMARY KEY,
                $COL_STATUS TEXT NOT NULL,
                $COL_NIGHT_USAGE_MS INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    fun upsertDailyUsage(date: String, items: List<AppUsageItem>) {
        if (items.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues()
            for (item in items) {
                values.clear()
                values.put(COL_DATE, date)
                values.put(COL_PACKAGE, item.packageName)
                values.put(COL_LABEL, item.appName)
                values.put(COL_TOTAL_MS, item.durationMs)
                db.insertWithOnConflict(
                    TABLE_DAILY_USAGE,
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getUsageForDate(date: String): List<AppUsageItem> {
        val db = readableDatabase
        val result = mutableListOf<AppUsageItem>()
        db.rawQuery(
            """
            SELECT $COL_PACKAGE, $COL_LABEL, $COL_TOTAL_MS
            FROM $TABLE_DAILY_USAGE
            WHERE $COL_DATE = ?
            ORDER BY $COL_TOTAL_MS DESC
            """.trimIndent(),
            arrayOf(date)
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    AppUsageItem(
                        packageName = cursor.getString(0),
                        appName = cursor.getString(1),
                        durationMs = cursor.getLong(2)
                    )
                )
            }
        }
        return result
    }

    fun getDailyTotalsInRange(startDate: String, endDate: String): Map<String, Long> {
        val db = readableDatabase
        val totals = mutableMapOf<String, Long>()
        db.rawQuery(
            """
            SELECT $COL_DATE, SUM($COL_TOTAL_MS)
            FROM $TABLE_DAILY_USAGE
            WHERE $COL_DATE >= ? AND $COL_DATE <= ?
            GROUP BY $COL_DATE
            """.trimIndent(),
            arrayOf(startDate, endDate)
        ).use { cursor ->
            while (cursor.moveToNext()) {
                totals[cursor.getString(0)] = cursor.getLong(1)
            }
        }
        return totals
    }

    fun upsertBedtimeStreak(date: String, status: StreakStatus, nightUsageMs: Long) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_DATE, date)
            put(COL_STATUS, status.name)
            put(COL_NIGHT_USAGE_MS, nightUsageMs)
        }
        db.insertWithOnConflict(
            TABLE_BEDTIME_STREAKS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getAllBedtimeStreaks(): Map<String, BedtimeStreakRecord> {
        val db = readableDatabase
        val map = linkedMapOf<String, BedtimeStreakRecord>()
        db.rawQuery(
            """
            SELECT $COL_DATE, $COL_STATUS, $COL_NIGHT_USAGE_MS
            FROM $TABLE_BEDTIME_STREAKS
            ORDER BY $COL_DATE ASC
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val date = cursor.getString(0)
                val statusStr = cursor.getString(1)
                val status = if (statusStr == StreakStatus.RED.name) {
                    StreakStatus.RED
                } else {
                    StreakStatus.BLUE
                }
                map[date] = BedtimeStreakRecord(
                    date = date,
                    status = status,
                    nightUsageMs = cursor.getLong(2)
                )
            }
        }
        return map
    }

    fun pruneOlderThan(cutoffDate: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_DAILY_USAGE, "$COL_DATE < ?", arrayOf(cutoffDate))
            db.delete(TABLE_BEDTIME_STREAKS, "$COL_DATE < ?", arrayOf(cutoffDate))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        private const val DATABASE_NAME = "focusguard_history.db"
        private const val DATABASE_VERSION = 1

        private const val TABLE_DAILY_USAGE = "daily_app_usage"
        private const val TABLE_BEDTIME_STREAKS = "bedtime_streaks"

        private const val COL_DATE = "date"
        private const val COL_PACKAGE = "package_name"
        private const val COL_LABEL = "app_label"
        private const val COL_TOTAL_MS = "total_ms"
        private const val COL_STATUS = "status"
        private const val COL_NIGHT_USAGE_MS = "night_usage_ms"
    }
}
