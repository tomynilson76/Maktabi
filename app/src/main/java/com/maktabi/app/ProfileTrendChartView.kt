package com.maktabi.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.view.View
import kotlin.math.max

internal class ProfileTrendChartView(
    context: Context,
    private val labelTypeface: Typeface
) : View(context) {
    var points: List<ProfileTrendPoint> = emptyList()
        set(value) {
            field = value
            invalidate()
        }
    var labelColor: Int = 0xff68756e.toInt()
        set(value) {
            field = value
            invalidate()
        }
    var lineColor: Int = 0xff15947d.toInt()
        set(value) {
            field = value
            invalidate()
        }
    var gridColor: Int = 0xffdce4df.toInt()
        set(value) {
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (points.isEmpty()) return

        val left = 12f * density
        val right = width - 12f * density
        val top = 14f * density
        val bottom = height - 34f * density
        if (right <= left || bottom <= top) return

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gridColor
            strokeWidth = density
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            style = Paint.Style.STROKE
            strokeWidth = 3f * density
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            style = Paint.Style.FILL
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor
            textSize = 10f * density
            textAlign = Paint.Align.CENTER
            typeface = labelTypeface
        }
        repeat(4) { index ->
            val y = top + (bottom - top) * index / 3f
            canvas.drawLine(left, y, right, y, gridPaint)
        }

        val maximum = max(1L, points.maxOf { it.amount.coerceAtLeast(0L) }).toFloat()
        val spanX = right - left
        val chartHeight = bottom - top
        val path = Path()
        val positions = points.mapIndexed { index, point ->
            val x = if (points.size == 1) (left + right) / 2f
            else left + spanX * index / (points.size - 1)
            val y = bottom - point.amount.coerceAtLeast(0L) / maximum * chartHeight
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            x to y
        }
        canvas.drawPath(path, linePaint)
        points.forEachIndexed { index, point ->
            val (x, y) = positions[index]
            canvas.drawCircle(x, y, 4f * density, pointPaint)
            if (points.size <= 16 || index % 5 == 0 || index == points.lastIndex) {
                canvas.drawText(point.label, x, height - 9f * density, labelPaint)
            }
        }
    }
}
