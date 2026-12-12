// Copyright The PixelLens Contributors

package com.mrniu.pixellens.core

/** 检测项分组，对应界面上的分区。 */
enum class CheckGroup(val title: String) {
    BASIC("基础画面"),
    COLOR("色彩与亮度"),
    UNIFORMITY("缺陷与均匀性"),
    MOTION("动态"),
    VR("VR 特有"),
    REPORT("汇总"),
}

/**
 * 一个检测项。
 *
 * 新增检测项时只需要在 [CheckCatalog] 里加一条，导航、提示条、结果记录和输入都自动生效。
 * [frames] 为空表示这一项由页面自己处理（例如结果报告）。
 *
 * @property purpose 一句话说明「看什么」，显示在检测前的说明和提示条里。
 */
data class CheckSpec(
    val id: String,
    val title: String,
    val group: CheckGroup,
    val purpose: String,
    val frames: List<FrameSpec>,
)

/**
 * 检测范围目录，与 `AGENTS.md` 第 5 节一一对应。
 *
 * 这里是唯一真源：界面顺序、编号、提示语都来自它，不要在别处再写一遍。
 * 画面参数可以按经验调整，但调之前先看 `AGENTS.md` 的检测口径。
 */
object CheckCatalog {

    private fun solid(label: String, argb: Int) = FrameSpec.Solid(label, argb)

    private fun pattern(label: String, spec: PatternSpec, resolution: Int = 2048) =
        FrameSpec.Pattern(label, spec, resolution)

    private fun custom(label: String, key: String) = FrameSpec.Custom(label, key)

    val all: List<CheckSpec> = listOf(
        // ---------------------------------------------------------------- A. 基础画面
        CheckSpec(
            id = "PH-01",
            title = "纯色循环",
            group = CheckGroup.BASIC,
            purpose = "视线扫过画面，找常亮/常暗的点和色偏；顺便确认左右眼是否一致。",
            frames = listOf(
                solid("白", Argb.WHITE),
                solid("黑", Argb.BLACK),
                solid("红", Argb.RED),
                solid("绿", Argb.GREEN),
                solid("蓝", Argb.BLUE),
                solid("青", Argb.CYAN),
                solid("品红", Argb.MAGENTA),
                solid("黄", Argb.YELLOW),
            ),
        ),
        CheckSpec(
            id = "PH-02",
            title = "坏点定位",
            group = CheckGroup.BASIC,
            purpose = "发现坏点后切到网格，记住它在第几行第几列。",
            frames = listOf(
                solid("黑场", Argb.BLACK),
                pattern(
                    "16×8 网格",
                    PatternSpec.Grid(
                        spacingPx = 128,
                        linePx = 3,
                        lineArgb = Argb.gray(24),
                        backgroundArgb = Argb.BLACK,
                        crosshair = true,
                    ),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-03",
            title = "灰阶阶梯",
            group = CheckGroup.BASIC,
            purpose = "相邻两级能不能分开；最低几级开始并成一片。",
            frames = listOf(
                pattern(
                    "16 级",
                    PatternSpec.GraySteps(levels = (0..15).map { it * 17 }),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-04",
            title = "单级灰阶",
            group = CheckGroup.BASIC,
            purpose = "1% 与 5% 是否可辨；100% 是否发灰。",
            frames = listOf(0, 1, 5, 50, 95, 99, 100).map { percent ->
                solid("$percent%", Argb.grayPercent(percent))
            },
        ),
        CheckSpec(
            id = "PH-05",
            title = "渐变",
            group = CheckGroup.BASIC,
            purpose = "渐变里有没有明显台阶或色带。",
            frames = listOf(
                pattern(
                    "水平灰度",
                    PatternSpec.Gradient(Argb.BLACK, Argb.WHITE, GradientAxis.HORIZONTAL),
                ),
                pattern(
                    "水平 RGB",
                    PatternSpec.Gradient(Argb.RED, Argb.BLUE, GradientAxis.HORIZONTAL),
                ),
                pattern(
                    "对角灰度",
                    PatternSpec.Gradient(Argb.BLACK, Argb.WHITE, GradientAxis.DIAGONAL),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-06",
            title = "棋盘格",
            group = CheckGroup.BASIC,
            purpose = "棋盘是否清晰，有没有摩尔纹或糊成一片。",
            frames = listOf(1, 2, 4, 8).map { cell ->
                pattern(
                    "$cell px",
                    PatternSpec.Checker(cell, Argb.WHITE, Argb.BLACK),
                )
            },
        ),
        CheckSpec(
            id = "PH-07",
            title = "解析力",
            group = CheckGroup.BASIC,
            purpose = "星芒中心是否糊、边缘线是否粘连。",
            frames = listOf(
                pattern("西门子星", PatternSpec.Star(72, Argb.WHITE, Argb.BLACK)),
                pattern(
                    "细线网格",
                    PatternSpec.Grid(8, 1, Argb.WHITE, Argb.BLACK),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-08",
            title = "文字清晰度",
            group = CheckGroup.BASIC,
            purpose = "最小字号能否读清、边缘是否发虚。",
            frames = listOf(96, 64, 44, 32, 24).map { size ->
                pattern(
                    "$size px",
                    PatternSpec.Text(
                        content = "PixelLens 像素镜 0123456789",
                        sizePx = size,
                        foregroundArgb = Argb.WHITE,
                        backgroundArgb = Argb.BLACK,
                    ),
                )
            },
        ),
        CheckSpec(
            id = "PH-09",
            title = "满幅检查",
            group = CheckGroup.BASIC,
            purpose = "边框是否完整可见，有没有黑边或被裁切。",
            frames = listOf(
                pattern("白框", PatternSpec.Border(Argb.BLACK, Argb.WHITE, 2)),
                pattern("黑框", PatternSpec.Border(Argb.WHITE, Argb.BLACK, 2)),
            ),
        ),

        // ---------------------------------------------------------------- B. 色彩与亮度
        CheckSpec(
            id = "PH-10",
            title = "色带与抖动",
            group = CheckGroup.COLOR,
            purpose = "是否有竖条台阶；抖动是否可见颗粒。",
            frames = listOf(
                pattern(
                    "平滑渐变",
                    PatternSpec.Gradient(Argb.BLACK, Argb.WHITE, GradientAxis.HORIZONTAL),
                ),
                pattern(
                    "64 级量化",
                    PatternSpec.Gradient(Argb.BLACK, Argb.WHITE, GradientAxis.HORIZONTAL, bands = 64),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-11",
            title = "伽马",
            group = CheckGroup.COLOR,
            purpose = "哪个方块与背景融合，估计伽马偏高还是偏低。",
            frames = listOf(
                pattern(
                    "50% 灰底",
                    PatternSpec.Blocks(
                        backgroundArgb = Argb.gray(128),
                        blockColors = listOf(100, 112, 120, 124, 127, 129, 132, 136, 144, 156)
                            .map(Argb::gray),
                        blockPx = 120,
                        gapPx = 24,
                    ),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-12",
            title = "黑位与白位",
            group = CheckGroup.COLOR,
            purpose = "最暗/最亮几档消失，也就是剪切点在哪。",
            frames = listOf(
                pattern(
                    "暗部 1–5%",
                    PatternSpec.Blocks(
                        backgroundArgb = Argb.BLACK,
                        blockColors = (1..5).map { Argb.grayPercent(it) },
                        blockPx = 160,
                        gapPx = 32,
                    ),
                ),
                pattern(
                    "高光 95–100%",
                    PatternSpec.Blocks(
                        backgroundArgb = Argb.WHITE,
                        blockColors = (95..100).map { Argb.grayPercent(it) },
                        blockPx = 160,
                        gapPx = 32,
                    ),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-13",
            title = "色温一致性",
            group = CheckGroup.COLOR,
            purpose = "白场是否偏黄或偏蓝；左右眼是否一致。",
            frames = listOf(
                solid("纯白", Argb.WHITE),
                pattern(
                    "冷暖参考",
                    PatternSpec.Blocks(
                        backgroundArgb = Argb.gray(128),
                        blockColors = listOf(0xFFFFF1DC.toInt(), Argb.WHITE, 0xFFDCE8FF.toInt()),
                        blockPx = 240,
                        gapPx = 48,
                    ),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-14",
            title = "亮度阶梯",
            group = CheckGroup.COLOR,
            purpose = "每一档亮度是否均匀递进，有没有跳变。",
            frames = listOf(
                pattern(
                    "10 档白",
                    PatternSpec.GraySteps(levels = (1..10).map { it * 255 / 10 }),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-15",
            title = "饱和度",
            group = CheckGroup.COLOR,
            purpose = "低饱和档是否并阶、偏色。",
            frames = listOf(
                pattern(
                    "红",
                    PatternSpec.Blocks(
                        backgroundArgb = Argb.gray(64),
                        blockColors = listOf(
                            0xFFFFE0E0.toInt(),
                            0xFFFFB0B0.toInt(),
                            0xFFFF8080.toInt(),
                            0xFFFF4040.toInt(),
                            0xFFFF0000.toInt(),
                        ),
                        blockPx = 200,
                        gapPx = 32,
                    ),
                ),
                pattern(
                    "绿",
                    PatternSpec.Blocks(
                        backgroundArgb = Argb.gray(64),
                        blockColors = listOf(
                            0xFFE0FFE0.toInt(),
                            0xFFB0FFB0.toInt(),
                            0xFF80FF80.toInt(),
                            0xFF40FF40.toInt(),
                            0xFF00FF00.toInt(),
                        ),
                        blockPx = 200,
                        gapPx = 32,
                    ),
                ),
                pattern(
                    "蓝",
                    PatternSpec.Blocks(
                        backgroundArgb = Argb.gray(64),
                        blockColors = listOf(
                            0xFFE0E0FF.toInt(),
                            0xFFB0B0FF.toInt(),
                            0xFF8080FF.toInt(),
                            0xFF4040FF.toInt(),
                            0xFF0000FF.toInt(),
                        ),
                        blockPx = 200,
                        gapPx = 32,
                    ),
                ),
            ),
        ),

        // ---------------------------------------------------------------- C. 缺陷与均匀性
        CheckSpec(
            id = "PH-16",
            title = "灰场均匀性",
            group = CheckGroup.UNIFORMITY,
            purpose = "盯住中央，用余光找发亮/发暗的区块（mura）。",
            frames = listOf(25, 50, 75).map { percent ->
                solid("$percent% 灰", Argb.grayPercent(percent))
            },
        ),
        CheckSpec(
            id = "PH-17",
            title = "纯色均匀性",
            group = CheckGroup.UNIFORMITY,
            purpose = "同色场里有没有一块块色差。",
            frames = listOf(
                solid("红", Argb.RED),
                solid("绿", Argb.GREEN),
                solid("蓝", Argb.BLUE),
            ),
        ),
        CheckSpec(
            id = "PH-18",
            title = "低亮灰扫查",
            group = CheckGroup.UNIFORMITY,
            purpose = "低亮下最容易暴露 mura 与脏污。",
            frames = listOf(5, 10).map { percent ->
                solid("$percent% 灰", Argb.grayPercent(percent))
            },
        ),
        CheckSpec(
            id = "PH-19",
            title = "残影/烧屏",
            group = CheckGroup.UNIFORMITY,
            purpose = "灰场上有没有留下上一帧的轮廓。",
            frames = listOf(
                pattern("高对比棋盘", PatternSpec.Checker(128, Argb.WHITE, Argb.BLACK)),
                solid("50% 灰", Argb.grayPercent(50)),
            ),
        ),
        CheckSpec(
            id = "PH-20",
            title = "表面缺陷",
            group = CheckGroup.UNIFORMITY,
            purpose = "面板划痕、指纹、灰尘在纯色场上最明显。",
            frames = listOf(
                solid("纯黑", Argb.BLACK),
                solid("纯白", Argb.WHITE),
            ),
        ),

        // ---------------------------------------------------------------- D. 动态
        CheckSpec(
            id = "PH-21",
            title = "拖影",
            group = CheckGroup.MOTION,
            purpose = "方块后面有没有持续影子。",
            frames = listOf(4000, 2500, 1500).map { period ->
                pattern(
                    "${period / 1000f} 秒/趟",
                    PatternSpec.MovingBlock(Argb.BLACK, Argb.WHITE, 160, period),
                )
            },
        ),
        CheckSpec(
            id = "PH-22",
            title = "余像",
            group = CheckGroup.MOTION,
            purpose = "黑场上是否残留亮斑，多久消失。",
            frames = listOf(
                solid("白块停留", Argb.WHITE),
                solid("切黑", Argb.BLACK),
            ),
        ),
        CheckSpec(
            id = "PH-23",
            title = "闪烁/PWM",
            group = CheckGroup.MOTION,
            purpose = "是否感到闪烁或眼疲劳，低亮度最明显。",
            frames = listOf(10, 30, 50).map { percent ->
                solid("$percent% 灰", Argb.grayPercent(percent))
            },
        ),
        CheckSpec(
            id = "PH-24",
            title = "动态文字",
            group = CheckGroup.MOTION,
            purpose = "运动中能否读清。",
            frames = listOf(6000, 4000, 2500).map { period ->
                pattern(
                    "${period / 1000f} 秒/趟",
                    PatternSpec.ScrollingText(
                        content = "PixelLens 动态文字 0123456789",
                        sizePx = 72,
                        foregroundArgb = Argb.WHITE,
                        backgroundArgb = Argb.BLACK,
                        periodMillis = period,
                    ),
                )
            },
        ),

        // ---------------------------------------------------------------- E. VR 特有
        CheckSpec(
            id = "VR-01",
            title = "单眼遮罩",
            group = CheckGroup.VR,
            purpose = "分别看左右面板，定位单侧问题。",
            frames = listOf(
                FrameSpec.Stereo("左眼", Argb.WHITE, Argb.BLACK),
                FrameSpec.Stereo("右眼", Argb.BLACK, Argb.WHITE),
                solid("双眼", Argb.WHITE),
            ),
        ),
        CheckSpec(
            id = "VR-02",
            title = "双眼对齐",
            group = CheckGroup.VR,
            purpose = "左右眼的十字是否重合，有没有上下/左右错位。",
            frames = listOf(
                pattern(
                    "十字网格",
                    PatternSpec.Grid(
                        spacingPx = 64,
                        linePx = 2,
                        lineArgb = Argb.WHITE,
                        backgroundArgb = Argb.BLACK,
                        crosshair = true,
                    ),
                ),
            ),
        ),
        CheckSpec(
            id = "VR-03",
            title = "双眼亮度匹配",
            group = CheckGroup.VR,
            purpose = "两只眼睛看到的白色亮度是否一致。",
            frames = listOf(
                FrameSpec.Stereo("左白右黑", Argb.WHITE, Argb.BLACK),
                FrameSpec.Stereo("左黑右白", Argb.BLACK, Argb.WHITE),
            ),
        ),
        CheckSpec(
            id = "VR-04",
            title = "双眼色温匹配",
            group = CheckGroup.VR,
            purpose = "左右眼色温是否一致。",
            frames = listOf(
                FrameSpec.Stereo("左暖右冷", 0xFFFFF1DC.toInt(), 0xFFDCE8FF.toInt()),
                FrameSpec.Stereo("左冷右暖", 0xFFDCE8FF.toInt(), 0xFFFFF1DC.toInt()),
            ),
        ),
        CheckSpec(
            id = "VR-05",
            title = "色差/紫边",
            group = CheckGroup.VR,
            purpose = "边缘是否出现彩色描边（色散）。",
            frames = listOf(custom("白线白点", "vr.chromatic")),
        ),
        CheckSpec(
            id = "VR-06",
            title = "畸变与边缘拉伸",
            group = CheckGroup.VR,
            purpose = "网格线是否笔直；边缘格子是否明显拉宽。",
            frames = listOf(
                pattern(
                    "方格网格",
                    PatternSpec.Grid(96, 2, Argb.WHITE, Argb.BLACK),
                ),
            ),
        ),
        CheckSpec(
            id = "VR-07",
            title = "甜点区",
            group = CheckGroup.VR,
            purpose = "转头看边缘时，清晰度下降多少。",
            frames = listOf(custom("中心与四角", "vr.sweetSpot")),
        ),
        CheckSpec(
            id = "VR-08",
            title = "视场边界",
            group = CheckGroup.VR,
            purpose = "画面能铺到多边缘；有没有黑角。",
            frames = listOf(
                pattern("边缘标记", PatternSpec.Border(Argb.WHITE, Argb.BLACK, 4)),
            ),
        ),
        CheckSpec(
            id = "VR-09",
            title = "纱窗效应",
            group = CheckGroup.VR,
            purpose = "是否看到网格状颗粒（SDE）。",
            frames = listOf(
                pattern(
                    "1 px 棋盘",
                    PatternSpec.Checker(1, Argb.WHITE, Argb.BLACK),
                    resolution = 4096,
                ),
            ),
        ),
        CheckSpec(
            id = "VR-10",
            title = "融合压力",
            group = CheckGroup.VR,
            purpose = "能否轻松融合成单一图像，有无重影。",
            frames = listOf(custom("视差目标", "vr.fusion")),
        ),
        CheckSpec(
            id = "VR-11",
            title = "瞳距适配",
            group = CheckGroup.VR,
            purpose = "调整 IPD 时，两个标记是否都能落在清晰区。",
            frames = listOf(custom("中心单点", "vr.ipd")),
        ),

        // ---------------------------------------------------------------- F. 汇总
        CheckSpec(
            id = "R-01",
            title = "结果报告",
            group = CheckGroup.REPORT,
            purpose = "汇总所有检测项结论、备注与设备信息。",
            frames = emptyList(),
        ),
    )

    /** 按编号查找。找不到时返回 null，由调用方决定是忽略还是报错。 */
    fun find(id: String): CheckSpec? = all.firstOrNull { it.id == id }

    /** 目录里所有编号，测试和报告用。 */
    val ids: List<String> get() = all.map { it.id }

    /** 需要逐帧观察的检测项（排除结果页）。 */
    val runnable: List<CheckSpec> get() = all.filter { it.frames.isNotEmpty() }
}
