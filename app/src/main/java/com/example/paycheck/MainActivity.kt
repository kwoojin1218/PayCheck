package com.example.paycheck

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** ① 홈(메인) 화면 */
class MainActivity : BaseActivity() {

    private lateinit var tvMonth: TextView
    private lateinit var tvNet: TextView
    private lateinit var tvSummary: TextView
    private lateinit var tvPayDay: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvMonth = findViewById(R.id.tvMonth)
        tvNet = findViewById(R.id.tvNet)
        tvSummary = findViewById(R.id.tvSummary)
        tvPayDay = findViewById(R.id.tvPayDay)

        findViewById<Button>(R.id.btnRecord).setOnClickListener {
            startActivity(Intent(this, RecordActivity::class.java))
        }
        findViewById<Button>(R.id.btnResult).setOnClickListener {
            startActivity(Intent(this, ResultActivity::class.java))
        }
        findViewById<Button>(R.id.btnStats).setOnClickListener {
            startActivity(Intent(this, StatsActivity::class.java))
        }
        findViewById<Button>(R.id.btnWorkplace).setOnClickListener {
            startActivity(Intent(this, WorkplaceActivity::class.java))
        }
        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    // 다른 화면에서 돌아올 때마다 최신 값으로 갱신
    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val ym = YearMonth.now()
        val rates = db.getRates()
        val workplaces = db.getWorkplaces()

        var net = 0L
        var hours = 0.0
        val days = HashSet<String>()
        for (w in workplaces) {
            val records = db.getRecords(w.id, ym.toString())
            val result = SalaryCalculator.calculate(w, records, rates)
            net += result.netPay
            hours += result.workHours
            for (r in records) days.add(r.workDate)
        }

        tvMonth.text = ym.label()
        tvNet.text = net.won()
        tvSummary.text = "근무 ${days.size}일 / ${hours.hoursText()}"

        val next = nearestPayDay(workplaces)
        if (next == null) {
            tvPayDay.text = "근무처를 등록하면 급여일을 알려드려요"
        } else {
            val (w, date, diff) = next
            val dText = if (diff == 0L) "D-DAY" else "D-$diff"
            tvPayDay.text = "급여일 $dText · ${w.name} (${date.monthValue}/${date.dayOfMonth})"
            maybeNotify(w, diff)
        }
    }

    /** 오늘 이후 가장 가까운 급여일 (근무처, 날짜, 남은 일수) */
    private fun nearestPayDay(workplaces: List<Workplace>): Triple<Workplace, LocalDate, Long>? {
        val today = LocalDate.now()
        var best: Triple<Workplace, LocalDate, Long>? = null
        for (w in workplaces) {
            var ym = YearMonth.now()
            var date = ym.atDay(minOf(w.payDay, ym.lengthOfMonth()))
            if (date.isBefore(today)) {
                ym = ym.plusMonths(1)
                date = ym.atDay(minOf(w.payDay, ym.lengthOfMonth()))
            }
            val diff = ChronoUnit.DAYS.between(today, date)
            val current = best
            if (current == null || diff < current.third) {
                best = Triple(w, date, diff)
            }
        }
        return best
    }

    /** 급여일 당일/하루 전이면 알림 (설정에서 켠 경우, 하루 한 번) */
    private fun maybeNotify(w: Workplace, diff: Long) {
        if (diff > 1) return
        if (db.getSetting("notify_payday", "0") != "1") return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val today = LocalDate.now().toString()
        if (db.getSetting("last_notified", "") == today) return

        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("payday", "급여일 알림", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val text = if (diff == 0L) "오늘은 ${w.name} 급여일이에요!" else "내일은 ${w.name} 급여일이에요."
        val notification = NotificationCompat.Builder(this, "payday")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("PayCheck 급여일 알림")
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        nm.notify(1, notification)
        db.setSetting("last_notified", today)
    }
}
