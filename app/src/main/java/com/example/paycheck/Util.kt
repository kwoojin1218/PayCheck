package com.example.paycheck

import android.content.Context
import java.time.YearMonth
import java.util.Locale

/** 12345 -> "12,345원" */
fun Long.won(): String = String.format(Locale.KOREA, "%,d원", this)

/** 8.5 -> "8.5시간" */
fun Double.hoursText(): String = String.format(Locale.KOREA, "%.1f시간", this)

/** 2026-11 -> "2026년 11월" */
fun YearMonth.label(): String = "${year}년 ${monthValue}월"

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

fun deductionLabel(type: String): String = when (type) {
    "TAX33" -> "3.3% 공제"
    "INSURANCE4" -> "4대보험 공제"
    else -> "공제 없음"
}
