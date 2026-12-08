package com.example.paycheck

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import android.widget.LinearLayout

/** ② 근무 기록 입력 화면 */
class RecordActivity : BaseActivity() {

    private var workplaces: List<Workplace> = emptyList()
    private var date: LocalDate = LocalDate.now()
    private var start: LocalTime = LocalTime.of(18, 0)
    private var end: LocalTime = LocalTime.of(22, 0)
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    private lateinit var spWorkplace: Spinner
    private lateinit var btnDate: Button
    private lateinit var btnStart: Button
    private lateinit var btnEnd: Button
    private lateinit var etBreak: EditText
    private lateinit var etMemo: EditText
    private lateinit var btnSave: Button
    private lateinit var tvEmpty: TextView
    private lateinit var tvListTitle: TextView
    private lateinit var listBox: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_record)

        spWorkplace = findViewById(R.id.spWorkplace)
        btnDate = findViewById(R.id.btnDate)
        btnStart = findViewById(R.id.btnStart)
        btnEnd = findViewById(R.id.btnEnd)
        etBreak = findViewById(R.id.etBreak)
        etMemo = findViewById(R.id.etMemo)
        btnSave = findViewById(R.id.btnSave)
        tvEmpty = findViewById(R.id.tvEmpty)
        tvListTitle = findViewById(R.id.tvListTitle)
        listBox = findViewById(R.id.listBox)

        spWorkplace.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                refreshList()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, y, m, d ->
                    date = LocalDate.of(y, m + 1, d)
                    updateButtons()
                    refreshList()
                },
                date.year, date.monthValue - 1, date.dayOfMonth
            ).show()
        }
        btnStart.setOnClickListener {
            TimePickerDialog(this, { _, h, m ->
                start = LocalTime.of(h, m)
                updateButtons()
            }, start.hour, start.minute, true).show()
        }
        btnEnd.setOnClickListener {
            TimePickerDialog(this, { _, h, m ->
                end = LocalTime.of(h, m)
                updateButtons()
            }, end.hour, end.minute, true).show()
        }
        btnSave.setOnClickListener { save() }

        updateButtons()
    }

    // 근무처 관리에서 돌아왔을 때 목록이 바뀌었을 수 있으니 다시 읽기
    override fun onResume() {
        super.onResume()
        loadWorkplaces()
    }

    private fun updateButtons() {
        btnDate.text = "날짜  ${date.year}.${date.monthValue}.${date.dayOfMonth}"
        btnStart.text = "출근  ${start.format(timeFmt)}"
        btnEnd.text = "퇴근  ${end.format(timeFmt)}"
    }

    private fun loadWorkplaces() {
        val selectedId = workplaces.getOrNull(spWorkplace.selectedItemPosition)?.id
        workplaces = db.getWorkplaces()

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, workplaces.map { it.name })
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spWorkplace.adapter = adapter
        val idx = workplaces.indexOfFirst { it.id == selectedId }
        if (idx >= 0) spWorkplace.setSelection(idx)

        val has = workplaces.isNotEmpty()
        tvEmpty.visibility = if (has) View.GONE else View.VISIBLE
        btnSave.isEnabled = has
        refreshList()
    }

    private fun save() {
        val w = workplaces.getOrNull(spWorkplace.selectedItemPosition) ?: return
        if (start == end) {
            toast("출근 시간과 퇴근 시간이 같아요")
            return
        }
        val breakMin = etBreak.text.toString().toIntOrNull() ?: 0
        if (breakMin < 0 || breakMin >= SalaryCalculator.spanMinutes(start, end)) {
            toast("휴게시간이 근무시간보다 길거나 같아요")
            return
        }
        if (isOverlapping(w.id)) {
            toast("같은 날 겹치는 근무 기록이 이미 있어요")
            return
        }
        db.insertRecord(
            WorkRecord(
                0, w.id, date.toString(), start.format(timeFmt), end.format(timeFmt),
                breakMin, etMemo.text.toString().trim()
            )
        )
        toast("저장했어요")
        etMemo.setText("")
        refreshList()
    }

    /** 같은 근무처·같은 날짜에 시간이 겹치는 기록이 있는지 (분 단위 구간 비교) */
    private fun isOverlapping(workplaceId: Long): Boolean {
        val newStart = start.hour * 60 + start.minute
        val newEnd = newStart + SalaryCalculator.spanMinutes(start, end)
        val ym = YearMonth.from(date).toString()
        for (r in db.getRecords(workplaceId, ym)) {
            if (r.workDate != date.toString()) continue
            val s = LocalTime.parse(r.startTime)
            val oldStart = s.hour * 60 + s.minute
            val oldEnd = oldStart + SalaryCalculator.spanMinutes(r)
            if (newStart < oldEnd && oldStart < newEnd) return true
        }
        return false
    }

    private fun refreshList() {
        listBox.removeAllViews()
        val w = workplaces.getOrNull(spWorkplace.selectedItemPosition)
        if (w == null) {
            tvListTitle.text = ""
            return
        }
        val ym = YearMonth.from(date)
        tvListTitle.text = "${ym.label()} ${w.name} 근무 기록 (길게 누르면 삭제)"

        val records = db.getRecords(w.id, ym.toString())
        if (records.isEmpty()) {
            val tv = TextView(this)
            tv.text = "아직 기록이 없어요"
            tv.setPadding(0, dp(8), 0, dp(8))
            listBox.addView(tv)
            return
        }
        for (r in records) {
            val hours = SalaryCalculator.netMinutes(r) / 60.0
            val tv = TextView(this)
            var text = "${r.workDate}  ${r.startTime}~${r.endTime}  (휴게 ${r.breakMin}분, ${hours.hoursText()})"
            if (r.memo.isNotBlank()) text += "\n${r.memo}"
            tv.text = text
            tv.textSize = 15f
            tv.setPadding(0, dp(8), 0, dp(8))
            tv.setOnLongClickListener {
                AlertDialog.Builder(this)
                    .setMessage("이 근무 기록을 삭제할까요?")
                    .setPositiveButton("삭제") { _, _ ->
                        db.deleteRecord(r.id)
                        refreshList()
                    }
                    .setNegativeButton("취소", null)
                    .show()
                true
            }
            listBox.addView(tv)
        }
    }
}
