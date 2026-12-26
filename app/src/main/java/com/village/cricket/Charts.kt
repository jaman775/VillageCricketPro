package com.village.cricket

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// ওভার প্রতি রানের বার চার্ট
@Composable
fun RunChart(overs: List<Int>) {
    if (overs.isEmpty()) return
    val top = maxOf(overs.max(), 1)
    Text("ওভার প্রতি রান")
    Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        overs.forEachIndexed { i, runs ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$runs")
                Box(Modifier.width(24.dp).height((100 * runs / top).dp).background(MaterialTheme.colorScheme.primary))
                Text("${i + 1}")
            }
        }
    }
}

// দুই ইনিংসের মোট রানের তুলনা
@Composable
fun WormChart(first: List<Int>, second: List<Int>, overs: Int) {
    val a = first.runningFold(0, Int::plus)
    val b = second.runningFold(0, Int::plus)
    val top = maxOf(a.last(), b.last(), 1)
    val colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.error)
    Text("ওয়ার্ম চার্ট: সবুজ প্রথম ইনিংস, লাল দ্বিতীয় ইনিংস")
    Canvas(Modifier.fillMaxWidth().height(160.dp)) {
        listOf(a, b).forEachIndexed { side, totals ->
            fun point(i: Int) = Offset(size.width * i / overs, size.height * (1 - totals[i].toFloat() / top))
            for (i in 1 until totals.size) drawLine(colors[side], point(i - 1), point(i), strokeWidth = 6f)
        }
    }
}
