// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.pattern

import android.graphics.Bitmap
import com.mrniu.pixellens.core.FrameSpec
import com.mrniu.pixellens.core.PatternSpec

/** 一张可以直接送到检测面上的位图，以及采样方式。 */
internal data class RasterFrame(val bitmap: Bitmap, val nearest: Boolean)

/** 只为检测面生成静态纹理。直接材质色、动态面板和双目面板各有独立绘制路径。 */
internal object FrameSource {

    fun raster(frame: FrameSpec): RasterFrame? = when (frame) {
        is FrameSpec.Pattern -> when (val spec = frame.spec) {
            is PatternSpec.Static -> RasterFrame(Painters.render(spec, frame.resolutionPx), isHardEdged(spec))
            is PatternSpec.Dynamic -> null
        }

        is FrameSpec.Custom -> RasterFrame(
            bitmap = CustomPainters.render(frame.key, CUSTOM_RESOLUTION),
            nearest = false,
        )

        is FrameSpec.Solid, is FrameSpec.Stereo -> null
    }

    /**
     * 硬边图案必须最近邻放大，否则 1 px 棋盘会被线性插值糊成灰。
     * 渐变和文字反过来：线性插值才有平滑的效果。
     */
    private fun isHardEdged(spec: PatternSpec.Static): Boolean = when (spec) {
        is PatternSpec.GraySteps,
        PatternSpec.GrayRampComparison,
        is PatternSpec.Checker,
        is PatternSpec.Grid,
        is PatternSpec.ResolutionTargets,
        is PatternSpec.GammaMatch,
        is PatternSpec.Blocks,
        is PatternSpec.Border,
        is PatternSpec.LocalDimming,
        -> true

        is PatternSpec.Gradient,
        is PatternSpec.Text,
        -> false
    }

    private const val CUSTOM_RESOLUTION = 2048
}
