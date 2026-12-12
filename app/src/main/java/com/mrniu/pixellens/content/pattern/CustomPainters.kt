// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.pattern

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface

/**
 * 需要专门构图、暂时没有通用图案能表达的 VR 检测帧。
 *
 * `FrameSpec.Custom` 的 `key` 在这里一一对应。后续想换成更精细的构图，只改这一个文件。
 * 每个 key 都返回一张方图，尺寸为 [sizePx]。
 */
internal object CustomPainters {

    fun render(key: String, sizePx: Int): Bitmap = when (key) {
        "vr.chromatic" -> chromatic(sizePx)
        "vr.sweetSpot" -> sweetSpot(sizePx)
        "vr.fusion" -> fusion(sizePx)
        "vr.ipd" -> ipd(sizePx)
        else -> unknown(key, sizePx)
    }

    /** 黑底白线白点：看边缘是否有彩色描边（横向色散）。 */
    private fun chromatic(size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.BLACK)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = (size / 256f).coerceAtLeast(2f)
        }
        // 中央细竖线，最容易看出左右眼的色散差。
        canvas.drawLine(size / 2f, 0f, size / 2f, size.toFloat(), paint)
        canvas.drawLine(0f, size / 2f, size.toFloat(), size / 2f, paint)

        // 四周的点阵：色散在视场边缘最明显。
        val dot = paint.apply { style = Paint.Style.FILL }
        val step = size / 8
        for (row in 1..7) {
            for (col in 1..7) {
                canvas.drawCircle(col * step.toFloat(), row * step.toFloat(), size / 220f, dot)
            }
        }
        return bitmap
    }

    /** 中心与四角放同一块高频图案，转头比较清晰度落差。 */
    private fun sweetSpot(size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.BLACK)

        val tiles = listOf(
            size * 0.5f to size * 0.5f,
            size * 0.15f to size * 0.15f,
            size * 0.85f to size * 0.15f,
            size * 0.15f to size * 0.85f,
            size * 0.85f to size * 0.85f,
        )
        val box = size / 7f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = box * 0.42f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.MONOSPACE
        }
        for ((cx, cy) in tiles) {
            canvas.drawRect(cx - box, cy - box, cx + box, cy + box, paint.apply { style = Paint.Style.STROKE; strokeWidth = size / 400f })
            canvas.drawText("E", cx, cy + box * 0.15f, paint.apply { style = Paint.Style.FILL })
        }
        return bitmap
    }

    /** 两个上下错位的框，任务是融合成一条连续的竖线。 */
    private fun fusion(size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.BLACK)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val gap = size / 10f
        val half = size / 2 - gap
        // 左半：偏上；右半：偏下。融合正常时看起来是一条线。
        canvas.drawRect(0f, size / 2f - half, size / 2f - gap, size / 2f + half, paint)
        canvas.drawRect(size / 2f + gap, size / 2f - half * 0.94f, size / 2f + half, size / 2f + half * 1.06f, paint)
        return bitmap
    }

    /** 中央一个十字，用于确认 IPD 调整后标记仍落在清晰区。 */
    private fun ipd(size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.BLACK)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = size / 200f
        }
        val arm = size / 8f
        canvas.drawLine(size / 2f - arm, size / 2f, size / 2f + arm, size / 2f, paint)
        canvas.drawLine(size / 2f, size / 2f - arm, size / 2f, size / 2f + arm, paint)
        canvas.drawCircle(size / 2f, size / 2f, arm * 0.45f, paint.apply { style = Paint.Style.STROKE })
        return bitmap
    }

    /** 不认识的 key 给一块纯灰并留下字样，避免帧是黑的、让人以为程序挂了。 */
    private fun unknown(key: String, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(32, 32, 32))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = size / 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(key, size / 2f, size / 2f, paint)
        return bitmap
    }
}
