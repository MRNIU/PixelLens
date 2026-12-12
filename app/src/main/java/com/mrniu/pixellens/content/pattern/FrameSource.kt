// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.pattern

import android.graphics.Bitmap
import com.mrniu.pixellens.core.FrameSpec
import com.mrniu.pixellens.core.PatternSpec

/** 一张可以直接送到检测面上的位图，以及采样方式。 */
internal data class RasterFrame(val bitmap: Bitmap, val nearest: Boolean)

/**
 * 把一帧描述变成位图。
 *
 * 这是「新增检测项」时唯一需要关心的渲染入口：只要 [FrameSpec] 里有的类型都在这里出现一次，
 * 页面、输入和结果逻辑都不用动。返回 null 表示这一帧不经过纹理（目前只有双目帧）。
 */
internal object FrameSource {

    fun raster(frame: FrameSpec): RasterFrame? = when (frame) {
        is FrameSpec.Solid -> RasterFrame(solid(frame.argb), nearest = true)
        is FrameSpec.Pattern -> RasterFrame(
            bitmap = Painters.render(frame.spec, frame.resolutionPx),
            nearest = isHardEdged(frame.spec),
        )

        is FrameSpec.Custom -> RasterFrame(
            bitmap = CustomPainters.render(frame.key, CUSTOM_RESOLUTION),
            nearest = false,
        )

        is FrameSpec.Stereo -> null
    }

    /**
     * 硬边图案必须最近邻放大，否则 1 px 棋盘会被线性插值糊成灰。
     * 渐变和文字反过来：线性插值才有平滑的效果。
     */
    private fun isHardEdged(spec: PatternSpec): Boolean = when (spec) {
        is PatternSpec.GraySteps,
        is PatternSpec.Checker,
        is PatternSpec.Grid,
        is PatternSpec.Star,
        is PatternSpec.Blocks,
        is PatternSpec.Border,
        is PatternSpec.LocalDimming,
        is PatternSpec.RefreshProbe,
        -> true

        is PatternSpec.Gradient,
        is PatternSpec.Text,
        is PatternSpec.MovingBlock,
        is PatternSpec.ScrollingText,
        -> false
    }

    /** 纯色只要 2×2：数值原样写进纹理，不经过任何缩放。 */
    private fun solid(argb: Int): Bitmap =
        Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888).apply { eraseColor(argb) }

    private const val CUSTOM_RESOLUTION = 2048
}
