package com.example.myapplication

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

/**
 * Lightweight area line-chart rendering daily Gold (24K) or Silver (/kg) rate trends.
 */
class RateTrendChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var values: List<Long> = emptyList()
    private var isGoldMode: Boolean = true

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val areaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val nodeOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val nodeInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#183D1668")
    }

    private val linePath = Path()
    private val areaPath = Path()

    fun setData(rateValuesChronological: List<Long>, goldMode: Boolean) {
        values = rateValuesChronological
        isGoldMode = goldMode
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.isEmpty() || width <= 0 || height <= 0) return

        val density = resources.displayMetrics.density
        linePaint.strokeWidth = 3f * density
        gridPaint.strokeWidth = 1f * density

        val padH = 22f * density
        val padTop = 18f * density
        val padBottom = 18f * density

        val chartW = (width - padH * 2f).coerceAtLeast(1f)
        val chartH = (height - padTop - padBottom).coerceAtLeast(1f)

        // Subtle horizontal guide lines
        for (i in 0..2) {
            val y = padTop + chartH * (i / 2f)
            canvas.drawLine(padH, y, width - padH, y, gridPaint)
        }

        val points = if (values.size == 1) {
            listOf(PointF(padH + chartW * 0.5f, padTop + chartH * 0.45f))
        } else {
            val minVal = values.minOrNull() ?: 0L
            val maxVal = values.maxOrNull() ?: 1L
            val span = (maxVal - minVal).coerceAtLeast(1L).toFloat()

            values.mapIndexed { index, v ->
                val x = padH + chartW * (index.toFloat() / (values.size - 1).toFloat())
                val norm = (v - minVal).toFloat() / span
                val y = padTop + chartH * (0.85f - norm * 0.70f)
                PointF(x, y)
            }
        }

        linePath.reset()
        areaPath.reset()

        linePath.moveTo(points.first().x, points.first().y)
        areaPath.moveTo(points.first().x, height - padBottom)
        areaPath.lineTo(points.first().x, points.first().y)

        for (i in 1 until points.size) {
            val p = points[i]
            linePath.lineTo(p.x, p.y)
            areaPath.lineTo(p.x, p.y)
        }
        areaPath.lineTo(points.last().x, height - padBottom)
        areaPath.close()

        val primaryColor = if (isGoldMode) Color.parseColor("#E89F0C") else Color.parseColor("#4D2382")
        val fillTopColor = if (isGoldMode) Color.parseColor("#66F7CB45") else Color.parseColor("#446A41A8")
        val fillBottomColor = if (isGoldMode) Color.parseColor("#08F7CB45") else Color.parseColor("#056A41A8")
        val innerColor = if (isGoldMode) Color.parseColor("#FFF2AE") else Color.parseColor("#E6DFF5")

        areaPaint.shader = LinearGradient(
            0f,
            padTop,
            0f,
            height - padBottom,
            fillTopColor,
            fillBottomColor,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(areaPath, areaPaint)

        linePaint.color = primaryColor
        canvas.drawPath(linePath, linePaint)

        nodeOuterPaint.color = primaryColor
        nodeInnerPaint.color = innerColor
        val outerRadius = 5.5f * density
        val innerRadius = 2.6f * density
        points.forEach { pt ->
            canvas.drawCircle(pt.x, pt.y, outerRadius, nodeOuterPaint)
            canvas.drawCircle(pt.x, pt.y, innerRadius, nodeInnerPaint)
        }
    }
}
