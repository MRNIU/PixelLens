// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.pattern

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import com.mrniu.pixellens.core.GradientAxis
import com.mrniu.pixellens.core.PatternSpec
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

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

    fun render(spec: PatternSpec, sizePx: Int): Bitmap {
        require(sizePx > 0) { "位图边长必须大于 0：$sizePx" }
        return when (spec) {
            is PatternSpec.GraySteps -> graySteps(spec, sizePx)
            is PatternSpec.Gradient -> gradient(spec, sizePx)
            is PatternSpec.Checker -> checker(spec, sizePx)
            is PatternSpec.Grid -> grid(spec, sizePx)
            is PatternSpec.Text -> text(spec, sizePx)
            is PatternSpec.Star -> star(spec, sizePx)
            is PatternSpec.Blocks -> blocks(spec, sizePx)
            is PatternSpec.Border -> border(spec, sizePx)
            is PatternSpec.MovingBlock -> movingBlock(spec, sizePx, progress = 0f)
            is PatternSpec.ScrollingText -> scrollingText(spec, sizePx, progress = 0f)
            is PatternSpec.LocalDimming -> localDimming(spec, sizePx)
            is PatternSpec.RefreshProbe -> refreshProbe(spec, sizePx)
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

        val paint = fillPaint(Color.WHITE)
        for (index in 0 until count) {
            val left = index * sizePx / count
            val right = (index + 1) * sizePx / count
            paint.color = android.graphics.Color.rgb(
                spec.levels[index],
                spec.levels[index],
                spec.levels[index],
            )
            canvas.drawRect(left.toFloat(), 0f, right.toFloat(), sizePx.toFloat(), paint)
        }

        if (spec.showLabels) {
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = sizePx * LABEL_SCALE
                textAlign = Paint.Align.CENTER
                typeface = Typeface.MONOSPACE
            }
            for (index in 0 until count) {
                val centerX = (index + 0.5f) * sizePx / count
                val level = spec.levels[index]
                labelPaint.color = if (level > 128) Color.BLACK else Color.WHITE
                val percent = (level * 100 + 127) / 255
                canvas.drawText("$percent%", centerX, sizePx * 0.965f, labelPaint)
            }
        }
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
        val cell = spec.cellPx.coerceAtLeast(1)
        val pixels = IntArray(sizePx * sizePx)
        var offset = 0
        for (y in 0 until sizePx) {
            val rowDark = (y / cell) % 2 == 1
            for (x in 0 until sizePx) {
                val dark = rowDark xor ((x / cell) % 2 == 1)
                pixels[offset++] = if (dark) spec.darkArgb else spec.lightArgb
            }
        }
        return Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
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
        val spacing = spec.spacingPx.coerceAtLeast(1)
        var offset = 0
        while (offset <= sizePx) {
            canvas.drawLine(offset.toFloat(), 0f, offset.toFloat(), sizePx.toFloat(), paint)
            canvas.drawLine(0f, offset.toFloat(), sizePx.toFloat(), offset.toFloat(), paint)
            offset += spacing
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

    private fun star(spec: PatternSpec.Star, sizePx: Int): Bitmap {
        val bitmap = empty(sizePx, spec.backgroundArgb)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.foregroundArgb
            strokeWidth = max(1f, sizePx / 512f)
            style = Paint.Style.STROKE
        }
        val center = sizePx / 2f
        val radius = sizePx * 0.46f
        val spokes = spec.spokes.coerceAtLeast(3)
        for (index in 0 until spokes) {
            val angle = index * 2.0 * Math.PI / spokes
            canvas.drawLine(
                center,
                center,
                center + (cos(angle) * radius).toFloat(),
                center + (sin(angle) * radius).toFloat(),
                paint,
            )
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

    /** 动态探针的静态帧：只在没有逐帧重绘的路径上用到，画白条在左端。 */
    private fun refreshProbe(spec: PatternSpec.RefreshProbe, sizePx: Int): Bitmap {
        val bitmap = empty(sizePx, spec.backgroundArgb)
        val canvas = Canvas(bitmap)
        val paint = fillPaint(spec.barArgb)
        val width = spec.barPx.coerceIn(1, sizePx).toFloat()
        canvas.drawRect(0f, 0f, width, sizePx.toFloat(), paint)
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
        return bitmap
    }

    /**
     * 动画帧的静态版本：只画起点。
     *
     * 真正的动画由 `AnimatedPatternView` 在主线程按时间重画；这里保证位图本身也是可用的，
     * 方便截图和测试。
     */
    private fun movingBlock(spec: PatternSpec.MovingBlock, sizePx: Int, progress: Float): Bitmap {
        val bitmap = empty(sizePx, spec.backgroundArgb)
        val canvas = Canvas(bitmap)
        val paint = fillPaint(spec.blockArgb)
        val block = spec.blockPx.coerceIn(1, sizePx)
        val x = (sizePx - block) * progress.coerceIn(0f, 1f)
        val y = (sizePx - block) / 2f
        canvas.drawRect(x, y, x + block, y + block, paint)
        return bitmap
    }

    private fun scrollingText(spec: PatternSpec.ScrollingText, sizePx: Int, progress: Float): Bitmap {
        val bitmap = empty(sizePx, spec.backgroundArgb)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.foregroundArgb
            textSize = spec.sizePx.toFloat()
            textAlign = Paint.Align.LEFT
            typeface = Typeface.MONOSPACE
        }
        val width = paint.measureText(spec.content)
        val x = sizePx - (sizePx + width) * progress.coerceIn(0f, 1f)
        val baseline = sizePx / 2f - (paint.fontMetrics.ascent + paint.fontMetrics.descent) / 2f
        canvas.drawText(spec.content, x, baseline, paint)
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
