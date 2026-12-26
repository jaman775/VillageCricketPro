package com.village.cricket

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

fun mark(b: Ball) = (if (b.extra == "") "" else b.extra) +
    (if (b.out != "") "W" + (if (b.runs > 0) "+${b.runs}" else "") else "${b.total}")

// ওভারভিত্তিক বল, ধারাবিবরণী ও রান রেট গ্রাফ
@Composable
fun BallLog(balls: List<Ball>, inn: Innings, bat: List<String>, field: List<String>, per: Int) {
    var show by remember { mutableStateOf(false) }
    TextButton({ show = !show }) { Text(if (show) "বিশ্লেষণ লুকান" else "ওভার ও ধারাবিবরণী দেখুন") }
    if (!show) return
    var legal = 0
    val rows = balls.mapIndexedNotNull { i, b ->
        if (!b.delivery) null else {
            val at = Triple(i, legal / per, legal % per + 1)
            if (b.legal) legal++
            at
        }
    }
    rows.groupBy { it.second }.forEach { (over, list) ->
        val bowlers = list.mapNotNull { field.getOrNull(balls[it.first].bowler) }.distinct().joinToString()
        Text("ওভার ${over + 1} ($bowlers): " + list.joinToString("  ") { mark(balls[it.first]) })
    }
    Text("ধারাবিবরণী", style = MaterialTheme.typography.titleMedium)
    rows.takeLast(12).reversed().forEach { (i, over, n) ->
        val b = balls[i]
        val before = Innings(balls.take(i), inn.players, 1000, null, per)
        val what = if (b.out != "") b.out.removeSuffix("*") + ", উইকেট" else "${b.total} রান"
        Text("$over.$n ${field.getOrNull(b.bowler) ?: ""} থেকে ${bat[before.striker]}: $what ${if (b.extra == "") "" else "(${b.extra})"}")
    }
    if (inn.legal == 0) return
    val rates = inn.overRuns.runningFold(0, Int::plus).drop(1)
        .mapIndexed { i, total -> total * per.toFloat() / minOf((i + 1) * per, inn.legal).coerceAtLeast(1) }
    val top = maxOf(rates.maxOrNull() ?: 1f, 1f)
    val color = MaterialTheme.colorScheme.primary
    Text("রান রেট গ্রাফ (সর্বোচ্চ ${"%.1f".format(top)})")
    Canvas(Modifier.fillMaxWidth().height(120.dp)) {
        val points = rates.mapIndexed { i, r -> Offset(size.width * (i + 1) / (rates.size + 1), size.height * (1 - r / top)) }
        points.forEach { drawCircle(color, 6f, it) }
        points.zipWithNext { a, b -> drawLine(color, a, b, strokeWidth = 4f) }
    }
}
