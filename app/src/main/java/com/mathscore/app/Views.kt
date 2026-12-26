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
class WheelView(context: Context, private val shots: List<Pair<Int, Double>>, private val onPick: ((Double) -> Unit)? = null) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(cx, cy)
        paint.color = 0xFF5C9C6E.toInt()
        canvas.drawCircle(cx, cy, r, paint)
        paint.color = 0xFFD9C08C.toInt()
        canvas.drawRect(cx - r * .07f, cy - r * .2f, cx + r * .07f, cy + r * .2f, paint)
        paint.strokeWidth = r * .02f
        for ((runs, angle) in shots) {
            val len = r * if (runs >= 4) 1f else .3f + runs * .18f
            paint.color = when (runs) { 6 -> 0xFFFFC53D.toInt(); 4 -> 0xFF071A33.toInt(); else -> -1 }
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
class WormView(context: Context, private val series: List<List<Int>>, private val overs: Int) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val pad = 40f
        val top = maxOf(1, series.maxOf { it.last() })
        paint.strokeWidth = 2f
        paint.color = 0xFF999999.toInt()
        canvas.drawLine(pad, height - pad, width.toFloat(), height - pad, paint)
        canvas.drawLine(pad, 0f, pad, height - pad, paint)
        paint.textSize = 28f
        canvas.drawText(bn(top), 0f, 30f, paint)
        canvas.drawText(bn(overs), width - 40f, height - 6f, paint)
        paint.strokeWidth = 6f
        series.forEachIndexed { n, runs ->
            paint.color = if (n == 0) 0xFF00836A.toInt() else 0xFFD32F22.toInt()
            for (i in 1 until runs.size) {
                fun x(k: Int) = pad + (width - pad) * k / maxOf(1, overs)
                fun y(k: Int) = (height - pad) * (1f - runs[k].toFloat() / top) + 4f
                canvas.drawLine(x(i - 1), y(i - 1), x(i), y(i), paint)
            }
        }
    }
}
