package com.example.paycheck

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.content.ContextCompat

/** 월별 급여를 보여주는 간단한 막대그래프 (Canvas로 직접 그림) */
class BarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var labels: List<String> = emptyList()
    private var values: List<Long> = emptyList()

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4C7BD9.toInt() }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14f, resources.displayMetrics)
        color = themeTextColor()
    }
    private val rect = RectF()

    fun setData(labels: List<String>, values: List<Long>) {
        this.labels = labels
        this.values = values
        invalidate()
    }

    private fun themeTextColor(): Int {
        val tv = TypedValue()
        context.theme.resolveAttribute(android.R.attr.textColorPrimary, tv, true)
        return if (tv.resourceId != 0) ContextCompat.getColor(context, tv.resourceId) else tv.data
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.isEmpty()) return

        val n = values.size
        val labelH = textPaint.textSize * 1.6f   // 아래 월 라벨 영역
        val valueH = textPaint.textSize * 1.6f   // 위 금액 라벨 영역
        val chartH = height - labelH - valueH
        val slot = width.toFloat() / n
        val barW = slot * 0.55f
        val maxV = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)

        for (i in 0 until n) {
            val cx = slot * i + slot / 2
            val h = chartH * values[i] / maxV
            val top = valueH + (chartH - h)
            rect.set(cx - barW / 2, top, cx + barW / 2, valueH + chartH)
            canvas.drawRoundRect(rect, 8f, 8f, barPaint)

            // 만원 단위로 줄여서 표시
            val man = values[i] / 10000.0
            val valueText = if (values[i] == 0L) "0" else String.format("%.1f만", man)
            canvas.drawText(valueText, cx, top - textPaint.textSize * 0.4f, textPaint)
            canvas.drawText(labels[i], cx, height - textPaint.textSize * 0.4f, textPaint)
        }
    }
}
