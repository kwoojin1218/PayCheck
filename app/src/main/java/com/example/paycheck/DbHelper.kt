package com.example.paycheck

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** SQLite DB: workplace / work_record / salary_result / setting 4개 테이블 */
class DbHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "paycheck.db", null, 1) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true) // 근무처 삭제 시 기록도 함께 삭제(CASCADE)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE workplace (
                workplace_id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                hourly_wage INTEGER NOT NULL,
                pay_day INTEGER NOT NULL,
                deduction_type TEXT NOT NULL,
                five_or_more INTEGER NOT NULL DEFAULT 0
            )"""
        )
        db.execSQL(
            """CREATE TABLE work_record (
                record_id INTEGER PRIMARY KEY AUTOINCREMENT,
                workplace_id INTEGER NOT NULL,
                work_date TEXT NOT NULL,
                start_time TEXT NOT NULL,
                end_time TEXT NOT NULL,
                break_min INTEGER NOT NULL DEFAULT 0,
                memo TEXT,
                FOREIGN KEY (workplace_id) REFERENCES workplace(workplace_id) ON DELETE CASCADE
            )"""
        )
        db.execSQL(
            """CREATE TABLE salary_result (
                result_id INTEGER PRIMARY KEY AUTOINCREMENT,
                workplace_id INTEGER NOT NULL,
                year_month TEXT NOT NULL,
                work_hours REAL,
                base_pay INTEGER,
                weekly_holiday_pay INTEGER,
                extra_pay INTEGER,
                deduction INTEGER,
                net_pay INTEGER,
                UNIQUE (workplace_id, year_month),
                FOREIGN KEY (workplace_id) REFERENCES workplace(workplace_id) ON DELETE CASCADE
            )"""
        )
        db.execSQL(
            """CREATE TABLE setting (
                setting_key TEXT PRIMARY KEY,
                setting_value TEXT
            )"""
        )
        // 기본 설정값 (설정 화면에서 바꿀 수 있음)
        val defaults = mapOf(
            "min_wage" to "10320",
            "pension_rate" to "4.75",
            "health_rate" to "3.595",
            "care_rate" to "13.14",
            "employ_rate" to "0.9",
            "notify_payday" to "0"
        )
        for ((k, v) in defaults) {
            val cv = ContentValues()
            cv.put("setting_key", k)
            cv.put("setting_value", v)
            db.insert("setting", null, cv)
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // 버전 1만 있으므로 처리할 내용 없음
    }

    // ---------------- workplace ----------------

    fun getWorkplaces(): List<Workplace> {
        val list = mutableListOf<Workplace>()
        readableDatabase.rawQuery(
            "SELECT workplace_id, name, hourly_wage, pay_day, deduction_type, five_or_more " +
                    "FROM workplace ORDER BY workplace_id", null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    Workplace(c.getLong(0), c.getString(1), c.getInt(2), c.getInt(3), c.getString(4), c.getInt(5) == 1)
                )
            }
        }
        return list
    }

    /** id가 0이면 추가, 아니면 수정 */
    fun saveWorkplace(w: Workplace) {
        val cv = ContentValues()
        cv.put("name", w.name)
        cv.put("hourly_wage", w.hourlyWage)
        cv.put("pay_day", w.payDay)
        cv.put("deduction_type", w.deductionType)
        cv.put("five_or_more", if (w.fiveOrMore) 1 else 0)
        if (w.id == 0L) {
            writableDatabase.insert("workplace", null, cv)
        } else {
            writableDatabase.update("workplace", cv, "workplace_id = ?", arrayOf(w.id.toString()))
        }
    }

    fun deleteWorkplace(id: Long) {
        writableDatabase.delete("workplace", "workplace_id = ?", arrayOf(id.toString()))
    }

    // ---------------- work_record ----------------

    fun insertRecord(r: WorkRecord) {
        val cv = ContentValues()
        cv.put("workplace_id", r.workplaceId)
        cv.put("work_date", r.workDate)
        cv.put("start_time", r.startTime)
        cv.put("end_time", r.endTime)
        cv.put("break_min", r.breakMin)
        cv.put("memo", r.memo)
        writableDatabase.insert("work_record", null, cv)
    }

    fun deleteRecord(id: Long) {
        writableDatabase.delete("work_record", "record_id = ?", arrayOf(id.toString()))
    }

    /** yearMonth 예: "2026-11" */
    fun getRecords(workplaceId: Long, yearMonth: String): List<WorkRecord> {
        return queryRecords(
            "workplace_id = ? AND work_date LIKE ?",
            arrayOf(workplaceId.toString(), "$yearMonth-%")
        )
    }

    fun getAllRecords(): List<WorkRecord> = queryRecords(null, null)

    private fun queryRecords(where: String?, args: Array<String>?): List<WorkRecord> {
        val list = mutableListOf<WorkRecord>()
        val sql = "SELECT record_id, workplace_id, work_date, start_time, end_time, break_min, memo " +
                "FROM work_record " + (if (where != null) "WHERE $where " else "") +
                "ORDER BY work_date, start_time"
        readableDatabase.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                list.add(
                    WorkRecord(
                        c.getLong(0), c.getLong(1), c.getString(2), c.getString(3),
                        c.getString(4), c.getInt(5), c.getString(6) ?: ""
                    )
                )
            }
        }
        return list
    }

    // ---------------- salary_result ----------------

    /** 월별 급여 결과 저장 (같은 근무처·같은 달이면 덮어씀) */
    fun saveResult(workplaceId: Long, yearMonth: String, r: SalaryCalculator.Result) {
        val cv = ContentValues()
        cv.put("workplace_id", workplaceId)
        cv.put("year_month", yearMonth)
        cv.put("work_hours", r.workHours)
        cv.put("base_pay", r.basePay)
        cv.put("weekly_holiday_pay", r.weeklyHolidayPay)
        cv.put("extra_pay", r.extraPay)
        cv.put("deduction", r.deduction)
        cv.put("net_pay", r.netPay)
        writableDatabase.insertWithOnConflict("salary_result", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // ---------------- setting ----------------

    fun getSetting(key: String, default: String): String {
        readableDatabase.rawQuery(
            "SELECT setting_value FROM setting WHERE setting_key = ?", arrayOf(key)
        ).use { c ->
            if (c.moveToFirst()) return c.getString(0) ?: default
        }
        return default
    }

    fun setSetting(key: String, value: String) {
        val cv = ContentValues()
        cv.put("setting_key", key)
        cv.put("setting_value", value)
        writableDatabase.insertWithOnConflict("setting", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getRates(): SalaryCalculator.Rates = SalaryCalculator.Rates(
        getSetting("pension_rate", "4.75").toDoubleOrNull() ?: 4.75,
        getSetting("health_rate", "3.595").toDoubleOrNull() ?: 3.595,
        getSetting("care_rate", "13.14").toDoubleOrNull() ?: 13.14,
        getSetting("employ_rate", "0.9").toDoubleOrNull() ?: 0.9
    )

    fun getMinWage(): Int = getSetting("min_wage", "10320").toIntOrNull() ?: 10320

    /** 근무처·근무 기록·급여 결과 전부 삭제 (설정값은 유지) */
    fun resetAll() {
        val d = writableDatabase
        d.delete("salary_result", null, null)
        d.delete("work_record", null, null)
        d.delete("workplace", null, null)
    }
}
