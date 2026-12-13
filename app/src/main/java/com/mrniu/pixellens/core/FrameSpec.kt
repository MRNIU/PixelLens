// Copyright The PixelLens Contributors

package com.mrniu.pixellens.core

/**
 * 检测画面里的一帧。
 *
 * 一个检测项由若干帧组成，用户逐帧观察。帧只是「要显示什么」的描述，
 * 怎么画由 `content/` 层的渲染器决定，这样 `core/` 能保持纯 Kotlin、可被 JVM 测试覆盖。
 */
sealed interface FrameSpec {
    /** 显示在提示条上的帧名，例如「红」/「Red」。中英双语定义见 [LocalizedText]。 */
    val label: LocalizedText

    /**
     * 单色铺满。
     *
     * 直接改材质颜色，不经过位图采样，颜色值原样输出——纯色检测必须这样，
     * 任何缩放或色彩空间转换都会让「纯色」不再纯。
     *
     * @property argb 0xAARRGGBB。检测画面一律不透明，alpha 固定为 0xFF。
     */
    data class Solid(
        override val label: LocalizedText,
        val argb: Int,
    ) : FrameSpec

    /**
     * 程序化图案。渲染器把 [spec] 画成一张 [resolutionPx] 见方的位图，贴到检测面上。
     *
     * 分辨率决定「1 像素」在画面里有多大：2048 对应 3.6 m 检测面上约 1.76 mm 一个纹素。
     * 需要更细的图案（纱窗、1 px 棋盘）时可以单独调高，代价是生成时间和显存。
     */
    data class Pattern(
        override val label: LocalizedText,
        val spec: PatternSpec,
        val resolutionPx: Int = 2048,
    ) : FrameSpec

    /**
     * 需要专门绘制的画面，[key] 对应 `content/pattern/Painters.kt` 里注册的绘制器。
     *
     * 没有注册绘制器时渲染器显示占位文字，不会崩溃——新增检测项可以先占位再补画面。
     */
    data class Custom(
        override val label: LocalizedText,
        val key: String,
    ) : FrameSpec

    /**
     * 每眼有独立底色。交替黑白场由满视场材质绘制，带标记的目标使用中央面板。
     */
    data class Stereo(
        override val label: LocalizedText,
        val leftArgb: Int,
        val rightArgb: Int,
        val pattern: StereoPattern = StereoPattern.SOLID,
    ) : FrameSpec {
        /** 黑白互补时，材质只需一个参数就能同时更新两眼。 */
        val whiteMaskOnLeft: Boolean?
            get() = when {
                pattern != StereoPattern.SOLID -> null
                leftArgb == Argb.WHITE && rightArgb == Argb.BLACK -> true
                leftArgb == Argb.BLACK && rightArgb == Argb.WHITE -> false
                else -> null
            }
    }
}

enum class StereoPattern { SOLID, FUSION_TARGET, IPD_MARKERS }

/** 渐变方向。 */
enum class GradientAxis {
    HORIZONTAL,
    VERTICAL,
    DIAGONAL,
}

/**
 * 可以用通用绘制器画出来的图案。
 *
 * 新增图案类型时：在这里加一个 data class，在 `Painters.kt` 加一个 `draw` 分支，
 * 再在主目录里引用。不需要改导航、输入或结果逻辑。
 */
sealed interface PatternSpec {
    sealed interface Static : PatternSpec
    sealed interface Dynamic : PatternSpec {
        val backgroundArgb: Int
    }

    /** 竖向灰度阶梯。[levels] 是 0..255 的灰度值，[showLabels] 决定是否在每级下面标数值。 */
    data class GraySteps(
        val levels: List<Int>,
        val showLabels: Boolean = true,
    ) : Static

    /** 线性渐变。[bands] 大于 0 时量化成这么多级，用来暴露色带。 */
    data class Gradient(
        val fromArgb: Int,
        val toArgb: Int,
        val axis: GradientAxis,
        val bands: Int = 0,
    ) : Static

    /** 左右并排的 8-bit 灰度渐变，共用黑白端点以便对照。 */
    object GrayRampComparison : Static {
        val smoothLevels = (0..255).toList()
        val quantizedLevels = (0 until 64).map { (it * 255 + 31) / 63 }
    }

    /** 棋盘格，格子边长以纹素计。 */
    data class Checker(
        val cellPx: Int,
        val lightArgb: Int,
        val darkArgb: Int,
    ) : Static

    /** 网格线。用于坏点定位、畸变和双眼对齐。 */
    data class Grid(
        val spacingPx: Int,
        val linePx: Int,
        val lineArgb: Int,
        val backgroundArgb: Int,
        val crosshair: Boolean = false,
        val rowSpacingPx: Int = spacingPx,
    ) : Static

    /** 居中文字。 */
    data class Text(
        val content: String,
        val sizePx: Int,
        val foregroundArgb: Int,
        val backgroundArgb: Int,
    ) : Static

    /** 中央与四角各放一组相同的西门子星与细线网格。 */
    data class ResolutionTargets(
        val spokes: Int,
        val foregroundArgb: Int,
        val backgroundArgb: Int,
    ) : Static

    /** 在等宽黑白参考条纹上比较各档均匀灰块。 */
    data class GammaMatch(val levels: List<Int>) : Static

    /** 一排方块，用于黑位、白位、饱和度等判断。 */
    data class Blocks(
        val backgroundArgb: Int,
        val blockColors: List<Int>,
        val blockPx: Int,
        val gapPx: Int,
    ) : Static

    /** 满幅边框，检查画面有没有被裁切。 */
    data class Border(
        val backgroundArgb: Int,
        val lineArgb: Int,
        val thicknessPx: Int,
        val cornerMarkers: Boolean = false,
    ) : Static

    /** 匀速移动的方块，用来观察拖影。[periodMillis] 走完一趟的时间。 */
    data class MovingBlock(
        override val backgroundArgb: Int,
        val blockArgb: Int,
        val blockPx: Int,
        val periodMillis: Int,
    ) : Dynamic

    /** 横向滚动文字，用来观察运动中的可读性。 */
    data class ScrollingText(
        val content: String,
        val sizePx: Int,
        val foregroundArgb: Int,
        override val backgroundArgb: Int,
        val periodMillis: Int,
    ) : Dynamic

    /**
     * 粗白块阵列：几行几列的白块压在黑底上。
     *
     * 分区背光（local dimming）的亮区会把光溢到相邻暗区，形成灰雾和光晕。
     * 白块越大越亮，溢光越明显；黑底保留的黑色越深，对比度越好。
     */
    data class LocalDimming(
        val columns: Int,
        val rows: Int,
        val blockArgb: Int,
        val backgroundArgb: Int,
    ) : Static {
        init {
            require(columns > 0) { "列数必须大于 0：$columns" }
            require(rows > 0) { "行数必须大于 0：$rows" }
        }
    }

    /**
     * 白条在应用的每次动画帧回调中移动固定步长，统计值描述应用帧回调的间隔。
     */
    data class RefreshProbe(
        override val backgroundArgb: Int,
        val barArgb: Int,
        val barPx: Int,
        val stepPx: Int,
    ) : Dynamic {
        init {
            require(barPx > 0) { "白条宽度必须大于 0：$barPx" }
            require(stepPx > 0) { "每帧步长必须大于 0：$stepPx" }
        }
    }
}

/** 检测画面里反复用到的颜色。集中在这里，避免各检测项各写一套灰阶。 */
object Argb {
    fun of(alpha: Int, red: Int, green: Int, blue: Int): Int =
        (alpha shl 24) or (red shl 16) or (green shl 8) or blue

    fun rgb(red: Int, green: Int, blue: Int): Int = of(0xFF, red, green, blue)

    /** [value] 取 0..255，三通道相同。 */
    fun gray(value: Int): Int = rgb(value, value, value)

    /** 百分比灰阶，并按 sRGB 约定四舍五入到 0..255。 */
    fun grayPercent(percent: Int): Int {
        require(percent in 0..100) { "百分比必须在 0..100 之间：$percent" }
        val value = (percent * 255 + 50) / 100
        return gray(value)
    }

    const val BLACK: Int = 0xFF000000.toInt()
    const val WHITE: Int = 0xFFFFFFFF.toInt()
    const val RED: Int = 0xFFFF0000.toInt()
    const val GREEN: Int = 0xFF00FF00.toInt()
    const val BLUE: Int = 0xFF0000FF.toInt()
    const val CYAN: Int = 0xFF00FFFF.toInt()
    const val MAGENTA: Int = 0xFFFF00FF.toInt()
    const val YELLOW: Int = 0xFFFFFF00.toInt()
}
