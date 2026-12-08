package com.example.paycheck

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat

/** ⑥ 설정 화면 */
class SettingsActivity : BaseActivity() {

    private lateinit var etMinWage: EditText
    private lateinit var etPension: EditText
    private lateinit var etHealth: EditText
    private lateinit var etCare: EditText
    private lateinit var etEmploy: EditText
    private lateinit var swNotify: SwitchCompat

    // 알림 권한 요청 (Android 13 이상)
    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                swNotify.isChecked = false // 아래 리스너가 notify_payday 를 "0" 으로 저장
                toast("알림 권한이 없어서 알림을 켤 수 없어요")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        etMinWage = findViewById(R.id.etMinWage)
        etPension = findViewById(R.id.etPension)
        etHealth = findViewById(R.id.etHealth)
        etCare = findViewById(R.id.etCare)
        etEmploy = findViewById(R.id.etEmploy)
        swNotify = findViewById(R.id.swNotify)

        // 저장된 값 불러오기
        etMinWage.setText(db.getSetting("min_wage", "10320"))
        etPension.setText(db.getSetting("pension_rate", "4.75"))
        etHealth.setText(db.getSetting("health_rate", "3.595"))
        etCare.setText(db.getSetting("care_rate", "13.14"))
        etEmploy.setText(db.getSetting("employ_rate", "0.9"))
        swNotify.isChecked = db.getSetting("notify_payday", "0") == "1"

        // 스위치는 누르는 즉시 저장 (저장 버튼을 안 눌러도 반영)
        swNotify.setOnCheckedChangeListener { _, checked ->
            db.setSetting("notify_payday", if (checked) "1" else "0")
            if (checked && Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        findViewById<Button>(R.id.btnSaveSettings).setOnClickListener { saveSettings() }
        findViewById<Button>(R.id.btnExport).setOnClickListener { exportRecords() }
        findViewById<Button>(R.id.btnReset).setOnClickListener { confirmReset() }
    }

    private fun saveSettings() {
        val minWage = etMinWage.text.toString().toIntOrNull()
        val pension = etPension.text.toString().toDoubleOrNull()
        val health = etHealth.text.toString().toDoubleOrNull()
        val care = etCare.text.toString().toDoubleOrNull()
        val employ = etEmploy.text.toString().toDoubleOrNull()

        if (minWage == null || minWage <= 0 || pension == null || health == null || care == null || employ == null) {
            toast("숫자를 올바르게 입력해 주세요")
            return
        }
        db.setSetting("min_wage", minWage.toString())
        db.setSetting("pension_rate", pension.toString())
        db.setSetting("health_rate", health.toString())
        db.setSetting("care_rate", care.toString())
        db.setSetting("employ_rate", employ.toString())
        db.setSetting("notify_payday", if (swNotify.isChecked) "1" else "0")
        toast("설정을 저장했어요")
    }

    /** 근무 기록을 CSV 글자로 만들어 공유(메모, 메일 등으로 보내서 백업) */
    private fun exportRecords() {
        val names = db.getWorkplaces().associate { it.id to it.name }
        val sb = StringBuilder("근무처,날짜,출근,퇴근,휴게(분),메모\n")
        val all = db.getAllRecords()
        for (r in all) {
            sb.append("${names[r.workplaceId] ?: ""},${r.workDate},${r.startTime},${r.endTime},${r.breakMin},${r.memo.replace(",", " ")}\n")
        }
        if (all.isEmpty()) {
            toast("내보낼 근무 기록이 없어요")
            return
        }
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_TEXT, sb.toString())
        startActivity(Intent.createChooser(intent, "근무 기록 내보내기"))
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle("데이터 초기화")
            .setMessage("근무처, 근무 기록, 급여 결과가 모두 삭제돼요. 계속할까요?")
            .setPositiveButton("초기화") { _, _ ->
                db.resetAll()
                toast("초기화했어요")
            }
            .setNegativeButton("취소", null)
            .show()
    }
}
