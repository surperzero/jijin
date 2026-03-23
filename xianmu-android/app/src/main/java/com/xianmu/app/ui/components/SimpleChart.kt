package com.xianmu.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun SimpleLineChart(
    data: List<Double>,
    modifier: Modifier = Modifier.fillMaxWidth().height(200.dp),
    lineColor: Color = Color(0xFF409EFF),
    fillColor: Color = Color(0xFF409EFF).copy(alpha = 0.1f)
) {
    if (data.size < 2) return
    val minVal = data.min()
    val maxVal = data.max()
    val range = if (maxVal - minVal == 0.0) 1.0 else maxVal - minVal

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stepX = w / (data.size - 1)
        val points = data.mapIndexed { i, v ->
            Offset(i * stepX, (h - ((v - minVal) / range * h)).toFloat())
        }

        // Fill area
        val fillPath = Path().apply {
            moveTo(points.first().x, h)
            points.forEach { lineTo(it.x, it.y) }
            lineTo(points.last().x, h)
            close()
        }
        drawPath(fillPath, fillColor)

        // Line
        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }
        drawPath(linePath, lineColor, style = Stroke(width = 2.dp.toPx()))
    }
}
