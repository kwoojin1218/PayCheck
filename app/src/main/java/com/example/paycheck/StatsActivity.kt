package com.example.paycheck

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import java.time.YearMonth

/** ④ 월별 통계 화면 (최근 6개월) */
class StatsActivity : BaseActivity() {

    private lateinit var chart: BarChartView
    private lateinit var tvSummary: TextView
    private lateinit var listBox: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stats)
        chart = findViewById(R.id.chart)
        tvSummary = findViewById(R.id.tvSummary)
        listBox = findViewById(R.id.listBox)
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        val now = YearMonth.now()
        val rates = db.getRates()
        val workplaces = db.getWorkplaces()

        val labels = mutableListOf<String>()
        val values = mutableListOf<Long>()
        listBox.removeAllViews()

        for (i in 5 downTo 0) {
            val ym = now.minusMonths(i.toLong())
            var net = 0L
            var hours = 0.0
            for (w in workplaces) {
                val r = SalaryCalculator.calculate(w, db.getRecords(w.id, ym.toString()), rates)
                net += r.netPay
                hours += r.workHours
            }
            labels.add("${ym.monthValue}월")
            values.add(net)

            val tv = TextView(this)
            tv.text = "${ym.label()}   ${hours.hoursText()}   ${net.won()}"
            tv.textSize = 15f
            tv.setPadding(0, dp(6), 0, dp(6))
            listBox.addView(tv)
        }

        chart.setData(labels, values)

        val total = values.sum()
        val workedMonths = values.count { it > 0 }
        val avg = if (workedMonths > 0) total / workedMonths else 0L
        tvSummary.text = "최근 6개월 총 급여  ${total.won()}\n월 평균 급여  ${avg.won()}  (근무한 달 기준)"
    }
}
