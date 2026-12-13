// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.pattern

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.mrniu.pixellens.core.FrameSpec
import com.mrniu.pixellens.core.StereoPattern

/** StereoImage 的 SideBySide 纹理，每眼独占一个 512×512 方形区域。 */
internal object StereoFrameSource {
    private const val EYE_SIZE = 512

    fun render(frame: FrameSpec.Stereo): Bitmap {
        val bitmap = Bitmap.createBitmap(EYE_SIZE * 2, EYE_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint()
        val center = EYE_SIZE / 2f
        for (eye in 0..1) {
            val left = (eye * EYE_SIZE).toFloat()
            val cx = left + center
            val direction = if (eye == 0) -1 else 1
            paint.color = if (eye == 0) frame.leftArgb else frame.rightArgb
            canvas.drawRect(left, 0f, left + EYE_SIZE, EYE_SIZE.toFloat(), paint)
            paint.color = Color.WHITE
            when (frame.pattern) {
                StereoPattern.SOLID -> Unit
                StereoPattern.FUSION_TARGET -> canvas.drawCircle(cx + direction * 2f, center, 8f, paint)
                StereoPattern.IPD_MARKERS -> {
                    canvas.drawCircle(cx, center, 4f, paint)
                    val markerX = cx + direction * 22f
                    canvas.drawRect(markerX - 2f, center - 8f, markerX + 2f, center + 8f, paint)
                }
            }
        }
        return bitmap
    }
}
