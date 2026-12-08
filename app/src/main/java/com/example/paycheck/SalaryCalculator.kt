package com.example.paycheck

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/** 급여 계산 로직 (화면과 DB에 의존하지 않는 순수 계산) */
object SalaryCalculator {

    /** 4대보험 요율(%) - 근로자 부담분 */
    data class Rates(
        val pension: Double,  // 국민연금
        val health: Double,   // 건강보험
        val care: Double,     // 장기요양 (건강보험료 대비 %)
        val employ: Double    // 고용보험
    ) {
        /** 급여 대비 총 공제율(%) */
        val insuranceTotalPercent: Double
            get() = pension + health * (1 + care / 100.0) + employ
    }

    data class Result(
        val workHours: Double,
        val basePay: Long,
        val weeklyHolidayPay: Long,
        val extraPay: Long,
        val deduction: Long,
        val netPay: Long
    ) {
        /** 공제 전 합계 */
        val gross: Long get() = basePay + weeklyHolidayPay + extraPay
    }

    /** 출근~퇴근 사이 분 (퇴근이 더 이르면 다음 날로 계산) */
    fun spanMinutes(s: LocalTime, e: LocalTime): Int {
        var m = Duration.between(s, e).toMinutes().toInt()
        if (m <= 0) m += 24 * 60
        return m
    }

    fun spanMinutes(r: WorkRecord): Int =
        spanMinutes(LocalTime.parse(r.startTime), LocalTime.parse(r.endTime))

    /** 실근무 분 (휴게시간 제외) */
    fun netMinutes(r: WorkRecord): Int = maxOf(0, spanMinutes(r) - r.breakMin)

    /** 야간(22:00~06:00) 근무 분 */
    fun nightMinutes(r: WorkRecord): Int {
        val s = LocalTime.parse(r.startTime)
        val startMin = s.hour * 60 + s.minute
        val span = spanMinutes(r)
        var count = 0
        for (i in 0 until span) {
            val t = (startMin + i) % (24 * 60)
            if (t >= 22 * 60 || t < 6 * 60) count++
        }
        return count
    }

    /**
     * 한 근무처의 한 달 급여 계산
     * - 기본급 = 시급 x 실근무시간
     * - 주휴수당 = (주 근로시간(최대 40) / 40) x 8 x 시급, 주 15시간 이상인 주만 (개근 가정)
     * - 가산수당 = 시급 x 0.5 x (일 8시간 초과 + 야간 시간), 5인 이상 사업장만
     * - 공제 = 선택한 방식(없음 / 3.3% / 4대보험)
     */
    fun calculate(w: Workplace, records: List<WorkRecord>, rates: Rates): Result {
        var totalNet = 0
        var extraMin = 0
        val weekly = HashMap<LocalDate, Int>()

        for (r in records) {
            val net = netMinutes(r)
            totalNet += net
            val overtime = maxOf(0, net - 8 * 60)
            val night = minOf(nightMinutes(r), net)
            extraMin += overtime + night

            val date = LocalDate.parse(r.workDate)
            val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            weekly[monday] = (weekly[monday] ?: 0) + net
        }

        val wage = w.hourlyWage.toDouble()
        val base = Math.round(wage * totalNet / 60.0)

        var holiday = 0L
        for (mins in weekly.values) {
            val h = mins / 60.0
            if (h >= 15.0) {
                holiday += Math.round(minOf(h, 40.0) / 40.0 * 8.0 * wage)
            }
        }

        val extra = if (w.fiveOrMore) Math.round(wage * 0.5 * extraMin / 60.0) else 0L
        val gross = base + holiday + extra

        val deduction = when (w.deductionType) {
            "TAX33" -> Math.round(gross * 0.033)
            "INSURANCE4" -> Math.round(gross * rates.insuranceTotalPercent / 100.0)
            else -> 0L
        }

        return Result(totalNet / 60.0, base, holiday, extra, deduction, gross - deduction)
    }
}
