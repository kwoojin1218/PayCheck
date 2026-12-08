package com.example.paycheck

/** workplace 테이블 한 줄 (id가 0이면 아직 저장되지 않은 새 근무처) */
data class Workplace(
    val id: Long,
    val name: String,
    val hourlyWage: Int,
    val payDay: Int,
    val deductionType: String, // NONE / TAX33 / INSURANCE4
    val fiveOrMore: Boolean
)

/** work_record 테이블 한 줄 */
data class WorkRecord(
    val id: Long,
    val workplaceId: Long,
    val workDate: String,  // yyyy-MM-dd
    val startTime: String, // HH:mm
    val endTime: String,   // HH:mm
    val breakMin: Int,
    val memo: String
)
