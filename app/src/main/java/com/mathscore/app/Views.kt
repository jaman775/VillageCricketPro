package com.mathscore.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** ওয়াগন হুইল: shots = (রান, কোণ) */
class WheelView(context: Context, private val shots: List<Pair<Int, Double>>, private val c: Palette, private val onPick: ((Double) -> Unit)? = null) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(cx, cy) - 2f
        paint.style = Paint.Style.FILL
        paint.color = c.fill
        canvas.drawCircle(cx, cy, r, paint)
        paint.color = c.surface
        canvas.drawRoundRect(cx - r * .07f, cy - r * .2f, cx + r * .07f, cy + r * .2f, 8f, 8f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = c.secondary
        canvas.drawCircle(cx, cy, r * .55f, paint)
        paint.strokeWidth = r * .02f
        paint.strokeCap = Paint.Cap.ROUND
        for ((runs, angle) in shots) {
            val len = r * if (runs >= 4) 1f else .3f + runs * .18f
            paint.color = when { runs >= 6 -> c.amber; runs >= 4 -> c.accent; else -> c.secondary }
            canvas.drawLine(cx, cy, cx + (cos(angle) * len).toFloat(), cy + (sin(angle) * len).toFloat(), paint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val pick = onPick ?: return false
        if (event.action == MotionEvent.ACTION_UP) pick(atan2((event.y - height / 2f).toDouble(), (event.x - width / 2f).toDouble()))
        return true
    }
}

/** দুই ইনিংসের রান বাড়ার রেখা */
class WormView(context: Context, private val series: List<List<Int>>, private val overs: Int, private val c: Palette) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val d = resources.displayMetrics.density
        val pad = 28 * d
        val top = maxOf(1, series.maxOf { it.last() })
        paint.textSize = 12 * d
        paint.strokeWidth = d / 2
        for (i in 0..4) {
            val y = 14 * d + (height - pad - 14 * d) * i / 4
            paint.color = c.line
            canvas.drawLine(pad, y, width.toFloat(), y, paint)
            paint.color = c.secondary
            canvas.drawText(bn(top * (4 - i) / 4), 0f, y + 4 * d, paint)
        }
        canvas.drawText(bn(overs), width - 18 * d, height - 4 * d, paint)
        paint.strokeWidth = 3 * d
        paint.strokeCap = Paint.Cap.ROUND
        series.forEachIndexed { n, runs ->
            paint.color = if (n == 0) c.accent else c.amber
            fun x(k: Int) = pad + (width - pad - 4 * d) * k / maxOf(1, overs)
            fun y(k: Int) = 14 * d + (height - pad - 14 * d) * (1f - runs[k].toFloat() / top)
            for (i in 1 until runs.size) canvas.drawLine(x(i - 1), y(i - 1), x(i), y(i), paint)
        }
    }
}
