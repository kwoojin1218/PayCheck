package com.example.paycheck

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SwitchCompat
import androidx.core.widget.doAfterTextChanged

/** ⑤ 근무처 관리 화면 (목록 + 추가/수정/삭제) */
class WorkplaceActivity : BaseActivity() {

    private var editingId = 0L // 0이면 새로 추가, 아니면 수정 중인 근무처 id

    private lateinit var listBox: LinearLayout
    private lateinit var tvFormTitle: TextView
    private lateinit var etName: EditText
    private lateinit var etWage: EditText
    private lateinit var tvWarn: TextView
    private lateinit var etPayDay: EditText
    private lateinit var rgDeduction: RadioGroup
    private lateinit var swFive: SwitchCompat
    private lateinit var btnSave: Button
    private lateinit var btnNew: Button
    private lateinit var btnDelete: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_workplace)

        listBox = findViewById(R.id.listBox)
        tvFormTitle = findViewById(R.id.tvFormTitle)
        etName = findViewById(R.id.etName)
        etWage = findViewById(R.id.etWage)
        tvWarn = findViewById(R.id.tvWarn)
        etPayDay = findViewById(R.id.etPayDay)
        rgDeduction = findViewById(R.id.rgDeduction)
        swFive = findViewById(R.id.swFive)
        btnSave = findViewById(R.id.btnSave)
        btnNew = findViewById(R.id.btnNew)
        btnDelete = findViewById(R.id.btnDelete)

        // 최저시급 미달이면 바로 경고 표시
        etWage.doAfterTextChanged { updateWarn() }

        btnSave.setOnClickListener { save() }
        btnNew.setOnClickListener { clearForm() }
        btnDelete.setOnClickListener { confirmDelete() }

        clearForm()
        refreshList()
    }

    private fun updateWarn() {
        val wage = etWage.text.toString().toIntOrNull()
        val min = db.getMinWage()
        if (wage != null && wage < min) {
            tvWarn.text = "⚠ 입력한 시급이 최저시급(${min.toLong().won()})보다 낮아요"
            tvWarn.visibility = View.VISIBLE
        } else {
            tvWarn.visibility = View.GONE
        }
    }

    private fun refreshList() {
        listBox.removeAllViews()
        val workplaces = db.getWorkplaces()
        if (workplaces.isEmpty()) {
            val tv = TextView(this)
            tv.text = "등록된 근무처가 없어요. 아래에서 추가해 주세요."
            tv.setPadding(0, dp(8), 0, dp(8))
            listBox.addView(tv)
            return
        }
        for (w in workplaces) {
            val tv = TextView(this)
            tv.text = "${w.name}\n시급 ${w.hourlyWage.toLong().won()} · 급여일 ${w.payDay}일 · ${deductionLabel(w.deductionType)}" +
                    if (w.fiveOrMore) " · 5인 이상" else ""
            tv.textSize = 15f
            tv.setPadding(0, dp(10), 0, dp(10))
            tv.setOnClickListener { startEdit(w) }
            listBox.addView(tv)
        }
    }

    private fun startEdit(w: Workplace) {
        editingId = w.id
        tvFormTitle.text = "근무처 수정"
        etName.setText(w.name)
        etWage.setText(w.hourlyWage.toString())
        etPayDay.setText(w.payDay.toString())
        when (w.deductionType) {
            "INSURANCE4" -> findViewById<RadioButton>(R.id.rbIns).isChecked = true
            "NONE" -> findViewById<RadioButton>(R.id.rbNone).isChecked = true
            else -> findViewById<RadioButton>(R.id.rbTax).isChecked = true
        }
        swFive.isChecked = w.fiveOrMore
        btnSave.text = "수정 저장"
        btnDelete.visibility = View.VISIBLE
        updateWarn()
    }

    private fun clearForm() {
        editingId = 0L
        tvFormTitle.text = "근무처 추가"
        etName.setText("")
        etWage.setText("")
        etPayDay.setText("")
        findViewById<RadioButton>(R.id.rbTax).isChecked = true
        swFive.isChecked = false
        btnSave.text = "저장"
        btnDelete.visibility = View.GONE
        tvWarn.visibility = View.GONE
    }

    private fun save() {
        val name = etName.text.toString().trim()
        val wage = etWage.text.toString().toIntOrNull()
        val payDay = etPayDay.text.toString().toIntOrNull()

        if (name.isEmpty()) {
            toast("근무처 이름을 입력해 주세요")
            return
        }
        if (wage == null || wage <= 0) {
            toast("시급을 올바르게 입력해 주세요")
            return
        }
        if (payDay == null || payDay !in 1..31) {
            toast("급여일은 1~31 사이로 입력해 주세요")
            return
        }
        val type = when (rgDeduction.checkedRadioButtonId) {
            R.id.rbIns -> "INSURANCE4"
            R.id.rbNone -> "NONE"
            else -> "TAX33"
        }
        db.saveWorkplace(Workplace(editingId, name, wage, payDay, type, swFive.isChecked))
        toast("저장했어요")
        clearForm()
        refreshList()
    }

    private fun confirmDelete() {
        if (editingId == 0L) return
        AlertDialog.Builder(this)
            .setMessage("이 근무처를 삭제할까요?\n근무 기록과 급여 결과도 함께 삭제돼요.")
            .setPositiveButton("삭제") { _, _ ->
                db.deleteWorkplace(editingId)
                clearForm()
                refreshList()
            }
            .setNegativeButton("취소", null)
            .show()
    }
}
