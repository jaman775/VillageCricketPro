package com.para.scorebook

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

class Series(val name: String, val color: Int, val values: List<Float>, val wickets: List<Int> = emptyList())

/** Per-over chart: grouped bars (Manhattan) or lines (worm, run rate). Dots mark overs with wickets. */
class ChartView(context: Context, private val series: List<Series>, private val bars: Boolean) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), context.dp(220))
    }

    override fun onDraw(canvas: Canvas) {
        val n = series.maxOfOrNull { it.values.size } ?: 0
        if (n == 0) return
        val max = maxOf(1f, series.maxOf { s -> s.values.maxOrNull() ?: 0f })
        val left = context.dp(32).toFloat()
        val bottom = height - context.dp(20).toFloat()
        val top = context.dp(14).toFloat()
        val slot = (width - left) / n
        paint.textSize = context.dp(11).toFloat()
        paint.strokeWidth = context.dp(1).toFloat()
        for (g in 0..4) {
            val y = bottom - (bottom - top) * g / 4
            paint.color = PAPER
            canvas.drawLine(left, y, width.toFloat(), y, paint)
            paint.color = MUTED
            canvas.drawText("%.0f".format(max * g / 4), 0f, y + context.dp(4), paint)
        }
        val step = maxOf(1, n / 10)
        for (i in 0 until n step step) {
            paint.color = MUTED
            canvas.drawText("${i + 1}", left + slot * i + slot / 3, height - context.dp(4).toFloat(), paint)
        }
        series.forEachIndexed { k, s ->
            var lastX = left
            var lastY = bottom
            s.values.forEachIndexed { i, v ->
                paint.color = s.color
                val y = bottom - (bottom - top) * v / max
                val x: Float
                if (bars) {
                    val w = slot * 0.8f / series.size
                    val start = left + slot * i + slot * 0.1f + w * k
                    canvas.drawRect(start, y, start + w, bottom, paint)
                    x = start + w / 2
                } else {
                    x = left + slot * i + slot / 2
                    paint.strokeWidth = context.dp(3).toFloat()
                    if (i > 0) canvas.drawLine(lastX, lastY, x, y, paint)
                    canvas.drawCircle(x, y, context.dp(2).toFloat(), paint)
                }
                if (s.wickets.getOrElse(i) { 0 } > 0) {
                    paint.color = BALL
                    canvas.drawCircle(x, y - context.dp(6), context.dp(4).toFloat(), paint)
                }
                lastX = x
                lastY = y
            }
        }
    }
}
