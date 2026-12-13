// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.pattern

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import com.mrniu.pixellens.core.Argb
import com.mrniu.pixellens.core.GradientAxis
import com.mrniu.pixellens.core.PatternSpec
import kotlin.math.max

/**
 * 把 [PatternSpec] 画成一张方形位图。
 *
 * 这一层是「内容」而不是「基础设施」：新增图案时在 `core/PatternSpec.kt` 加一个 data class，
 * 在这里加一个 `when` 分支即可，不需要改导航、输入或结果逻辑。
 *
 * 所有函数都可以在任意线程调用；大尺寸位图建议放到 `Dispatchers.Default`。
 */
object Painters {

    /** 灰度阶梯上标注的百分比文字大小，相对整张图的比例。 */
    private const val LABEL_SCALE = 0.022f

    fun render(spec: PatternSpec.Static, sizePx: Int): Bitmap {
        require(sizePx > 0) { "位图边长必须大于 0：$sizePx" }
        return when (spec) {
            is PatternSpec.GraySteps -> graySteps(spec, sizePx)
            is PatternSpec.Gradient -> gradient(spec, sizePx)
            PatternSpec.GrayRampComparison -> grayRampComparison(sizePx)
            is PatternSpec.Checker -> checker(spec, sizePx)
            is PatternSpec.Grid -> grid(spec, sizePx)
            is PatternSpec.Text -> text(spec, sizePx)
            is PatternSpec.ResolutionTargets -> resolutionTargets(spec, sizePx)
            is PatternSpec.GammaMatch -> gammaMatch(spec, sizePx)
            is PatternSpec.Blocks -> blocks(spec, sizePx)
            is PatternSpec.Border -> border(spec, sizePx)
            is PatternSpec.LocalDimming -> localDimming(spec, sizePx)
        }
    }

    private fun empty(sizePx: Int, background: Int): Bitmap =
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply { eraseColor(background) }

    private fun fillPaint(color: Int) = Paint().apply {
        this.color = color
        style = Paint.Style.FILL
        isAntiAlias = false
    }

    private fun graySteps(spec: PatternSpec.GraySteps, sizePx: Int): Bitmap {
        val bitmap = empty(sizePx, Color.BLACK)
        val canvas = Canvas(bitmap)
        val count = spec.levels.size
        if (count == 0) return bitmap

        // 检测面宽于可见视场，把完整阶梯放在中间半幅，两端的灰度延伸到纹理边缘。
        val inset = sizePx / 4
        val bandWidth = (sizePx - 2 * inset).toFloat() / count
        val paint = fillPaint(Color.WHITE)
        for (index in 0 until count) {
            val left = if (index == 0) 0f else inset + index * bandWidth
            val right = if (index == count - 1) sizePx.toFloat() else inset + (index + 1) * bandWidth
            paint.color = android.graphics.Color.rgb(
                spec.levels[index],
                spec.levels[index],
                spec.levels[index],
            )
            canvas.drawRect(left, 0f, right, sizePx.toFloat(), paint)
        }

        if (spec.showLabels) {
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = sizePx * LABEL_SCALE
                textAlign = Paint.Align.CENTER
                typeface = Typeface.MONOSPACE
                textSize *= minOf(1f, bandWidth * 0.9f / measureText("100%"))
            }
            for (index in 0 until count) {
                val centerX = inset + (index + 0.5f) * bandWidth
                val level = spec.levels[index]
                labelPaint.color = if (level > 128) Color.BLACK else Color.WHITE
                val percent = (level * 100 + 127) / 255
                canvas.drawText("$percent%", centerX, sizePx * 0.62f, labelPaint)
            }
        }
        return bitmap
    }

    private fun grayRampComparison(sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = fillPaint(Color.BLACK)
        // 检测面需要越过视场边缘。把两端放在可观察区域内，并向上下延伸端点颜色。
        val rampTop = sizePx * 35 / 100
        val rampHeight = sizePx * 30 / 100
        fun drawRamp(left: Int, right: Int, levels: List<Int>) {
            for ((index, gray) in levels.withIndex()) {
                val top = if (index == 0) 0 else rampTop + index * rampHeight / levels.size
                val bottom = if (index == levels.lastIndex) sizePx else rampTop + (index + 1) * rampHeight / levels.size
                paint.color = Argb.gray(gray)
                canvas.drawRect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), paint)
            }
        }
        val middle = sizePx / 2
        drawRamp(0, middle, PatternSpec.GrayRampComparison.smoothLevels)
        drawRamp(middle, sizePx, PatternSpec.GrayRampComparison.quantizedLevels)
        return bitmap
    }

    private fun gradient(spec: PatternSpec.Gradient, sizePx: Int): Bitmap {
        val bitmap = empty(sizePx, Color.BLACK)
        val canvas = Canvas(bitmap)
        val paint = fillPaint(Color.WHITE)

        if (spec.bands <= 0) {
            val (x0, y0, x1, y1) = when (spec.axis) {
                GradientAxis.HORIZONTAL -> floatArrayOf(0f, 0f, sizePx.toFloat(), 0f)
                GradientAxis.VERTICAL -> floatArrayOf(0f, 0f, 0f, sizePx.toFloat())
                GradientAxis.DIAGONAL -> floatArrayOf(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
            }
            paint.shader = LinearGradient(
                x0, y0, x1, y1,
                spec.fromArgb, spec.toArgb,
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), paint)
            return bitmap
        }

        // 量化渐变：每一档画一条实色，档与档之间没有插值，台阶会直接露出来。
        for (index in 0 until spec.bands) {
            val t = index.toFloat() / (spec.bands - 1).coerceAtLeast(1)
            paint.shader = null
            paint.color = blend(spec.fromArgb, spec.toArgb, t)
            when (spec.axis) {
                GradientAxis.HORIZONTAL -> {
                    val left = index * sizePx / spec.bands
                    val right = (index + 1) * sizePx / spec.bands
                    canvas.drawRect(left.toFloat(), 0f, right.toFloat(), sizePx.toFloat(), paint)
                }

                GradientAxis.VERTICAL -> {
                    val top = index * sizePx / spec.bands
                    val bottom = (index + 1) * sizePx / spec.bands
                    canvas.drawRect(0f, top.toFloat(), sizePx.toFloat(), bottom.toFloat(), paint)
                }

                GradientAxis.DIAGONAL -> {
                    // 对角量化用整幅斜条带，避免逐像素循环。
                    val left = index * sizePx / spec.bands
                    val right = (index + 1) * sizePx / spec.bands
                    canvas.drawRect(left.toFloat(), 0f, right.toFloat(), sizePx.toFloat(), paint)
                }
            }
        }
        return bitmap
    }

    private fun checker(spec: PatternSpec.Checker, sizePx: Int): Bitmap {
        val cell = spec.cellPx.coerceAtLeast(1).toFloat()
        val tile = Bitmap.createBitmap(
            intArrayOf(spec.lightArgb, spec.darkArgb, spec.darkArgb, spec.lightArgb),
            2, 2, Bitmap.Config.ARGB_8888,
        )
        val paint = fillPaint(Color.WHITE).apply {
            isFilterBitmap = false
            shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
                setLocalMatrix(Matrix().apply { setScale(cell, cell) })
            }
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawPaint(paint)
        }
    }

    private fun grid(spec: PatternSpec.Grid, sizePx: Int): Bitmap {
        val bitmap = empty(sizePx, spec.backgroundArgb)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply {
            color = spec.lineArgb
            strokeWidth = spec.linePx.coerceAtLeast(1).toFloat()
            style = Paint.Style.STROKE
            isAntiAlias = false
        }
        for (x in 0..sizePx step spec.spacingPx.coerceAtLeast(1)) {
            canvas.drawLine(x.toFloat(), 0f, x.toFloat(), sizePx.toFloat(), paint)
        }
        for (y in 0..sizePx step spec.rowSpacingPx.coerceAtLeast(1)) {
            canvas.drawLine(0f, y.toFloat(), sizePx.toFloat(), y.toFloat(), paint)
        }
        if (spec.crosshair) {
            paint.strokeWidth = max(spec.linePx.toFloat(), sizePx * 0.004f)
            canvas.drawLine(sizePx / 2f, 0f, sizePx / 2f, sizePx.toFloat(), paint)
            canvas.drawLine(0f, sizePx / 2f, sizePx.toFloat(), sizePx / 2f, paint)
        }
        return bitmap
    }

    private fun text(spec: PatternSpec.Text, sizePx: Int): Bitmap {
        val bitmap = empty(sizePx, spec.backgroundArgb)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.foregroundArgb
            textSize = spec.sizePx.toFloat()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.MONOSPACE
        }
        val metrics = paint.fontMetrics
        val baseline = sizePx / 2f - (metrics.ascent + metrics.descent) / 2f
        canvas.drawText(spec.content, sizePx / 2f, baseline, paint)
        return bitmap
    }

    private fun resolutionTargets(spec: PatternSpec.ResolutionTargets, sizePx: Int): Bitmap {
        val bitmap = empty(sizePx, spec.backgroundArgb)
        val canvas = Canvas(bitmap)
        val paint = fillPaint(spec.foregroundArgb)
        val radius = (sizePx / 24).coerceAtLeast(1)
        val diameter = 2 * radius
        val gridStep = (sizePx / 256).coerceAtLeast(1)
        val sector = 360f / spec.spokes

        fun drawTarget(cx: Int, cy: Int) {
            val top = (cy - radius).toFloat()
            val bottom = (cy + radius).toFloat()
            val starRight = (cx - gridStep).toFloat()
            for (spoke in 0 until spec.spokes) {
                canvas.drawArc(starRight - diameter, top, starRight, bottom, spoke * sector, sector / 2f, true, paint)
            }
            val gridLeft = (cx + gridStep).toFloat()
            for (offset in 0 until diameter step gridStep) {
                canvas.drawRect(gridLeft + offset, top, gridLeft + offset + 1f, bottom, paint)
                canvas.drawRect(gridLeft, top + offset, gridLeft + diameter, top + offset + 1f, paint)
            }
        }
        drawTarget(sizePx / 2, sizePx / 2)
        // 横、纵视场不同。沿用同一个方形纹理比例时，角落两组会跑到可见范围之外。
        val nearX = sizePx / 3
        val nearY = sizePx * 38 / 100
        drawTarget(nearX, nearY)
        drawTarget(sizePx - nearX, nearY)
        drawTarget(nearX, sizePx - nearY)
        drawTarget(sizePx - nearX, sizePx - nearY)
        return bitmap
    }

    private fun gammaMatch(spec: PatternSpec.GammaMatch, sizePx: Int): Bitmap {
        val bitmap = empty(sizePx, Color.BLACK)
        val canvas = Canvas(bitmap)
        val paint = fillPaint(Color.WHITE)
        val stripe = (sizePx / 1024).coerceAtLeast(1)
        for (y in 0 until sizePx step 2 * stripe) {
            canvas.drawRect(0f, y.toFloat(), sizePx.toFloat(), (y + stripe).toFloat(), paint)
        }
        val columns = 5
        val pitch = sizePx / 8f
        val side = pitch * 0.65f
        val rows = (spec.levels.size + columns - 1) / columns
        spec.levels.forEachIndexed { index, percent ->
            val cx = sizePx / 2f + (index % columns - (columns - 1) / 2f) * pitch
            val cy = sizePx / 2f + (index / columns - (rows - 1) / 2f) * pitch
            paint.color = Argb.grayPercent(percent)
            canvas.drawRect(cx - side / 2, cy - side / 2, cx + side / 2, cy + side / 2, paint)
        }
        return bitmap
    }

    private fun blocks(spec: PatternSpec.Blocks, sizePx: Int): Bitmap {
        val bitmap = empty(sizePx, spec.backgroundArgb)
        val canvas = Canvas(bitmap)
        val paint = fillPaint(Color.WHITE)
        val count = spec.blockColors.size
        if (count == 0) return bitmap

        val gap = spec.gapPx.coerceAtLeast(0)
        val block = spec.blockPx.coerceIn(1, sizePx)
        val total = count * block + gap * (count - 1)
        var left = (sizePx - total) / 2
        val top = (sizePx - block) / 2f
        for (color in spec.blockColors) {
            paint.color = color
            canvas.drawRect(left.toFloat(), top, (left + block).toFloat(), top + block, paint)
            left += block + gap
        }
        return bitmap
    }

    /**
     * 白块阵列。
     *
     * 每格中心留出 60% 的白块，四周是纯黑：亮块之间的黑区就是观察分区背光溢光的地方。
     */
    private fun localDimming(spec: PatternSpec.LocalDimming, sizePx: Int): Bitmap {
        val bitmap = empty(sizePx, spec.backgroundArgb)
        val canvas = Canvas(bitmap)
        val paint = fillPaint(spec.blockArgb)
        val cellWidth = sizePx.toFloat() / (spec.columns * 2 + 1)
        val cellHeight = sizePx.toFloat() / (spec.rows * 2 + 1)
        for (row in 0 until spec.rows) {
            for (column in 0 until spec.columns) {
                val left = cellWidth * (column * 2 + 1)
                val top = cellHeight * (row * 2 + 1)
                canvas.drawRect(left, top, left + cellWidth, top + cellHeight, paint)
            }
        }
        return bitmap
    }

    private fun border(spec: PatternSpec.Border, sizePx: Int): Bitmap {
        val bitmap = empty(sizePx, spec.backgroundArgb)
        val canvas = Canvas(bitmap)
        val thickness = spec.thicknessPx.coerceAtLeast(1).toFloat()
        val paint = Paint().apply {
            color = spec.lineArgb
            strokeWidth = thickness
            style = Paint.Style.STROKE
            isAntiAlias = false
        }
        val inset = thickness / 2f
        canvas.drawRect(inset, inset, sizePx - inset, sizePx - inset, paint)
        if (spec.cornerMarkers) {
            // 检测面大于视场，角标向内留出距离，便于与最外侧的一纹素边框分别观察。
            val marginX = sizePx * 0.25f
            val marginY = sizePx * 0.35f
            val arm = sizePx * 0.035f
            paint.strokeWidth = max(2f, sizePx / 256f)
            for (x in listOf(marginX, sizePx - marginX)) {
                for (y in listOf(marginY, sizePx - marginY)) {
                    canvas.drawLine(x, y, if (x == marginX) x + arm else x - arm, y, paint)
                    canvas.drawLine(x, y, x, if (y == marginY) y + arm else y - arm, paint)
                }
            }
        }
        return bitmap
    }

    private fun blend(from: Int, to: Int, t: Float): Int {
        val clamped = t.coerceIn(0f, 1f)
        val a = (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * clamped).toInt()
        val r = (Color.red(from) + (Color.red(to) - Color.red(from)) * clamped).toInt()
        val g = (Color.green(from) + (Color.green(to) - Color.green(from)) * clamped).toInt()
        val b = (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * clamped).toInt()
        return Color.argb(a, r, g, b)
    }
}
