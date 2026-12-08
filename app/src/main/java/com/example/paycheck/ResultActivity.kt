package com.example.paycheck

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.time.YearMonth

/** ③ 급여 결과 화면 (월별, 근무처별) */
class ResultActivity : BaseActivity() {

    private var ym: YearMonth = YearMonth.now()
    private var shareText = ""

    private lateinit var tvMonth: TextView
    private lateinit var tvTotal: TextView
    private lateinit var box: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_result)

        tvMonth = findViewById(R.id.tvMonth)
        tvTotal = findViewById(R.id.tvTotal)
        box = findViewById(R.id.box)

        findViewById<Button>(R.id.btnPrev).setOnClickListener {
            ym = ym.minusMonths(1)
            refresh()
        }
        findViewById<Button>(R.id.btnNext).setOnClickListener {
            ym = ym.plusMonths(1)
            refresh()
        }
        findViewById<Button>(R.id.btnShare).setOnClickListener {
            val intent = Intent(Intent.ACTION_SEND)
            intent.type = "text/plain"
            intent.putExtra(Intent.EXTRA_TEXT, shareText)
            startActivity(Intent.createChooser(intent, "급여 결과 공유"))
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        tvMonth.text = ym.label()
        box.removeAllViews()

        val rates = db.getRates()
        val minWage = db.getMinWage()
        var total = 0L
        var count = 0
        val sb = StringBuilder("[PayCheck] ${ym.label()} 급여\n")

        for (w in db.getWorkplaces()) {
            val records = db.getRecords(w.id, ym.toString())
            if (records.isEmpty()) continue
            count++

            val r = SalaryCalculator.calculate(w, records, rates)
            db.saveResult(w.id, ym.toString(), r) // salary_result 테이블에 저장
            total += r.netPay

            val title = TextView(this)
            title.text = "${w.name}  (시급 ${w.hourlyWage.toLong().won()})"
            title.textSize = 18f
            title.setTypeface(null, Typeface.BOLD)
            title.setPadding(0, dp(12), 0, dp(4))
            box.addView(title)

            val body = TextView(this)
            var text = "근무시간  ${r.workHours.hoursText()}\n" +
                    "기본급  ${r.basePay.won()}\n" +
                    "주휴수당  ${r.weeklyHolidayPay.won()}\n" +
                    "가산수당  ${r.extraPay.won()}\n" +
                    "${deductionLabel(w.deductionType)}  -${r.deduction.won()}\n" +
                    "실수령액  ${r.netPay.won()}"
            if (w.hourlyWage < minWage) {
                text += "\n⚠ 시급이 최저시급(${minWage.toLong().won()})보다 낮아요"
            }
            body.text = text
            body.textSize = 16f
            body.setLineSpacing(0f, 1.2f)
            box.addView(body)

            val line = View(this)
            line.setBackgroundColor(0x33888888)
            line.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 2).also {
                it.topMargin = dp(12)
            }
            box.addView(line)

            sb.append("\n${w.name}: ${r.netPay.won()} (기본급 ${r.basePay.won()}, 주휴 ${r.weeklyHolidayPay.won()}, 가산 ${r.extraPay.won()}, 공제 ${r.deduction.won()})")
        }

        if (count == 0) {
            val tv = TextView(this)
            tv.text = "이 달의 근무 기록이 없어요"
            tv.setPadding(0, dp(16), 0, dp(16))
            box.addView(tv)
        }

        tvTotal.text = total.won()
        sb.append("\n\n실수령 합계: ${total.won()}")
        shareText = sb.toString()
    }
}
