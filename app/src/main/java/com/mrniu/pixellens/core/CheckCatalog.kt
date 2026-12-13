// Copyright The PixelLens Contributors

package com.mrniu.pixellens.core

/** 目录里的短写法：同一行的中英文放在一起，改的时候不会漏掉另一半。 */
private fun l(zh: String, en: String) = LocalizedText(zh, en)

/** 检测项分组，对应界面上的分区。 */
enum class CheckGroup(val title: LocalizedText) {
    BASIC(l("基础画面", "Basics")),
    COLOR(l("色彩与亮度", "Color & Brightness")),
    UNIFORMITY(l("缺陷与均匀性", "Defects & Uniformity")),
    MOTION(l("动态", "Motion")),
    VR(l("VR 特有", "VR-Specific")),
    REPORT(l("汇总", "Summary")),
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
    val title: LocalizedText,
    val group: CheckGroup,
    val purpose: LocalizedText,
    val frames: List<FrameSpec>,
)

/**
 * 检测范围目录，与 `AGENTS.md` 第 5 节一一对应。
 *
 * 这里是唯一真源：界面顺序、编号、提示语都来自它，不要在别处再写一遍。
 * 画面参数可以按经验调整，但调之前先看 `AGENTS.md` 的检测口径。
 */
object CheckCatalog {

    private fun solid(label: LocalizedText, argb: Int) = FrameSpec.Solid(label, argb)

    private fun pattern(label: LocalizedText, spec: PatternSpec, resolution: Int = 2048) =
        FrameSpec.Pattern(label, spec, resolution)

    private fun custom(label: LocalizedText, key: String) = FrameSpec.Custom(label, key)

    val all: List<CheckSpec> = listOf(
        // ---------------------------------------------------------------- A. 基础画面
        CheckSpec(
            id = "PH-01",
            title = l("纯色循环", "Solid Colors"),
            group = CheckGroup.BASIC,
            purpose = l("视线扫过画面，找常亮/常暗的点和色偏；顺便确认左右眼是否一致。", "Sweep your eyes across each field to find stuck or dead pixels and color casts, and confirm both eyes agree."),
            frames = listOf(
                solid(l("白", "White"), Argb.WHITE),
                solid(l("黑", "Black"), Argb.BLACK),
                solid(l("红", "Red"), Argb.RED),
                solid(l("绿", "Green"), Argb.GREEN),
                solid(l("蓝", "Blue"), Argb.BLUE),
                solid(l("青", "Cyan"), Argb.CYAN),
                solid(l("品红", "Magenta"), Argb.MAGENTA),
                solid(l("黄", "Yellow"), Argb.YELLOW),
            ),
        ),
        CheckSpec(
            id = "PH-02",
            title = l("坏点定位", "Pixel Locator"),
            group = CheckGroup.BASIC,
            purpose = l("发现坏点后切到网格，记住它在第几行第几列。", "Once you spot a dead pixel, switch to the grid and note its row and column."),
            frames = listOf(
                solid(l("黑场", "Black"), Argb.BLACK),
                pattern(
                    l("16×8 网格", "16×8 grid"),
                    PatternSpec.Grid(
                        spacingPx = 128,
                        linePx = 3,
                        lineArgb = Argb.gray(24),
                        backgroundArgb = Argb.BLACK,
                        rowSpacingPx = 256,
                    ),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-03",
            title = l("灰阶阶梯", "Gray Steps"),
            group = CheckGroup.BASIC,
            purpose = l("相邻两级能不能分开；最低几级开始并成一片。", "Can you separate adjacent steps, and at which dark level do they merge?"),
            frames = listOf(
                pattern(
                    l("16 级", "16 levels"),
                    PatternSpec.GraySteps(levels = (0..15).map { it * 17 }),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-04",
            title = l("单级灰阶", "Single Gray Levels"),
            group = CheckGroup.BASIC,
            purpose = l("1% 与 5% 是否可辨；100% 是否发灰。", "Can you tell 1% from 5%, and does 100% look gray?"),
            frames = listOf(0, 1, 5, 50, 95, 99, 100).map { percent ->
                solid(l("$percent%", "$percent%"), Argb.grayPercent(percent))
            },
        ),
        CheckSpec(
            id = "PH-05",
            title = l("渐变", "Gradients"),
            group = CheckGroup.BASIC,
            purpose = l("渐变里有没有明显台阶或色带。", "Look for visible steps or banding in the gradient."),
            frames = listOf(
                pattern(
                    l("水平灰度", "Horizontal gray"),
                    PatternSpec.Gradient(Argb.BLACK, Argb.WHITE, GradientAxis.HORIZONTAL),
                ),
                pattern(
                    l("水平 RGB", "Horizontal RGB"),
                    PatternSpec.Gradient(Argb.RED, Argb.BLUE, GradientAxis.HORIZONTAL),
                ),
                pattern(
                    l("对角灰度", "Diagonal gray"),
                    PatternSpec.Gradient(Argb.BLACK, Argb.WHITE, GradientAxis.DIAGONAL),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-06",
            title = l("棋盘格", "Checkerboard"),
            group = CheckGroup.BASIC,
            purpose = l("棋盘是否清晰，有没有摩尔纹或糊成一片。", "Is the checkerboard sharp, or blurred with moire?"),
            frames = listOf(1, 2, 4, 8).map { cell ->
                pattern(
                    l("$cell px", "$cell px"),
                    PatternSpec.Checker(cell, Argb.WHITE, Argb.BLACK),
                    // 1–2 px 的棋盘放大两倍就糊成灰了，这两档用 4096 纹理。
                    resolution = if (cell <= 2) 4096 else 2048,
                )
            },
        ),
        CheckSpec(
            id = "PH-07",
            title = l("解析力", "Sharpness"),
            group = CheckGroup.BASIC,
            purpose = l("比较中央与四角的靶标：星芒在哪里开始模糊，网格细线能否分清？", "Compare the center target with all four corner targets. Where do the spokes blur, and can you separate the fine grid lines?"),
            frames = listOf(
                pattern(
                    l("西门子星与细线网格", "Siemens stars and fine grids"),
                    PatternSpec.ResolutionTargets(72, Argb.WHITE, Argb.BLACK),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-08",
            title = l("文字清晰度", "Text Clarity"),
            group = CheckGroup.BASIC,
            purpose = l("最小字号能否读清、边缘是否发虚。", "Can you read the smallest size, and do the edges look soft?"),
            frames = listOf(96, 64, 44, 32, 24).map { size ->
                pattern(
                    l("$size px", "$size px"),
                    PatternSpec.Text(
                        content = "PixelLens 0123456789 ABC",
                        sizePx = size,
                        foregroundArgb = Argb.WHITE,
                        backgroundArgb = Argb.BLACK,
                    ),
                )
            },
        ),
        CheckSpec(
            id = "PH-09",
            title = l("满幅检查", "Full-Field Check"),
            group = CheckGroup.BASIC,
            purpose = l("先找四角标记，再记录能看到哪几段一纹素边框。检测面超出视场时，外框会被裁切。", "Find the four corner marks, then note which parts of the one-texel border you can see. The field of view can crop the outer border of the test plane."),
            frames = listOf(
                pattern(l("白框", "White border"), PatternSpec.Border(Argb.BLACK, Argb.WHITE, 1, cornerMarkers = true)),
                pattern(l("黑框", "Black border"), PatternSpec.Border(Argb.WHITE, Argb.BLACK, 1, cornerMarkers = true)),
            ),
        ),

        // ---------------------------------------------------------------- B. 色彩与亮度
        CheckSpec(
            id = "PH-10",
            title = l("色带与抖动", "Banding & Dithering"),
            group = CheckGroup.COLOR,
            purpose = l(
                "以右侧 64 级灰阶为参照，观察左侧平滑渐变中是否能看到色带或颗粒。",
                "Use the 64 gray levels on the right as a reference. Look for bands or grain in the smooth gradient on the left.",
            ),
            frames = listOf(
                pattern(
                    l("左侧平滑渐变 · 右侧 64 级灰阶", "Smooth gradient on the left · 64 gray levels on the right"),
                    PatternSpec.GrayRampComparison,
                ),
            ),
        ),
        CheckSpec(
            id = "PH-11",
            title = l("伽马", "Gamma"),
            group = CheckGroup.COLOR,
            purpose = l("让黑白条纹在视野中融成一片，找出与它看起来最接近的均匀灰块。", "Let the black and white stripes blend together in your view. Which solid gray patch looks closest in brightness?"),
            frames = listOf(
                pattern(
                    l("等宽条纹与均匀灰块", "Equal-width stripes and gray patches"),
                    PatternSpec.GammaMatch(levels = (45..90 step 5).toList()),
                ),
            ),
        ),
        CheckSpec(
            id = "PH-12",
            title = l("黑位与白位", "Black & White Clipping"),
            group = CheckGroup.COLOR,
            purpose = l("最暗/最亮几档消失，也就是剪切点在哪。", "Which darkest and brightest steps vanish: that is the clipping point."),
            frames = listOf(
                pattern(
                    l("暗部 1–5%", "Shadows 1–5%"),
                    PatternSpec.Blocks(
                        backgroundArgb = Argb.BLACK,
                        blockColors = (1..5).map { Argb.grayPercent(it) },
                        blockPx = 160,
                        gapPx = 32,
                    ),
                ),
                pattern(
                    l("高光 95–100%", "Highlights 95–100%"),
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
            title = l("色温一致性", "White Balance Consistency"),
            group = CheckGroup.COLOR,
            purpose = l("白场是否偏黄或偏蓝；左右眼是否一致。", "Does white lean yellow or blue, and do both eyes agree?"),
            frames = listOf(
                solid(l("纯白", "Pure white"), Argb.WHITE),
                pattern(
                    l("冷暖参考", "Warm/cool reference"),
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
            title = l("亮度阶梯", "Brightness Ladder"),
            group = CheckGroup.COLOR,
            purpose = l("从 10% 到 100% 逐档切换全屏灰场，观察相邻两档亮度如何变化。", "Step through full-field grays from 10% to 100% and compare the brightness of adjacent levels."),
            frames = (10..100 step 10).map { percent ->
                solid(l("$percent% 全屏", "$percent% full field"), Argb.grayPercent(percent))
            },
        ),
        CheckSpec(
            id = "PH-15",
            title = l("饱和度", "Saturation"),
            group = CheckGroup.COLOR,
            purpose = l("低饱和档是否并阶、偏色。", "Do low-saturation steps merge or shift in hue?"),
            frames = listOf(
                pattern(
                    l("红", "Red"),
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
                    l("绿", "Green"),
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
                    l("蓝", "Blue"),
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
            title = l("灰场均匀性", "Gray Field Uniformity"),
            group = CheckGroup.UNIFORMITY,
            purpose = l("盯住中央，用余光找发亮/发暗的区块（mura）。", "Fix on the center and use peripheral vision to find bright or dark patches (mura)."),
            frames = listOf(25, 50, 75).map { percent ->
                solid(l("$percent% 灰", "$percent% gray"), Argb.grayPercent(percent))
            },
        ),
        CheckSpec(
            id = "PH-17",
            title = l("纯色均匀性", "Solid Color Uniformity"),
            group = CheckGroup.UNIFORMITY,
            purpose = l("同色场里有没有一块块色差。", "Look for patches of a different tint inside a single color field."),
            frames = listOf(
                solid(l("红", "Red"), Argb.RED),
                solid(l("绿", "Green"), Argb.GREEN),
                solid(l("蓝", "Blue"), Argb.BLUE),
            ),
        ),
        CheckSpec(
            id = "PH-18",
            title = l("低亮灰扫查", "Low-Light Gray Sweep"),
            group = CheckGroup.UNIFORMITY,
            purpose = l("低亮下最容易暴露 mura 与脏污。", "Low brightness is where mura and smudges show up most clearly."),
            frames = listOf(5, 10).map { percent ->
                solid(l("$percent% 灰", "$percent% gray"), Argb.grayPercent(percent))
            },
        ),
        CheckSpec(
            id = "PH-19",
            title = l("残影/烧屏", "Image Retention & Burn-in"),
            group = CheckGroup.UNIFORMITY,
            purpose = l("灰场上有没有留下上一帧的轮廓。", "Does the previous frame leave an outline on the gray field?"),
            frames = listOf(
                pattern(l("高对比棋盘", "High-contrast checkerboard"), PatternSpec.Checker(128, Argb.WHITE, Argb.BLACK)),
                solid(l("50% 灰", "50% gray"), Argb.grayPercent(50)),
            ),
        ),
        CheckSpec(
            id = "PH-20",
            title = l("表面缺陷", "Surface Defects"),
            group = CheckGroup.UNIFORMITY,
            purpose = l("面板划痕、指纹、灰尘在纯色场上最明显。", "Scratches, fingerprints and dust are most visible on a flat color field."),
            frames = listOf(
                solid(l("纯黑", "Pure black"), Argb.BLACK),
                solid(l("纯白", "Pure white"), Argb.WHITE),
            ),
        ),

        CheckSpec(
            id = "PH-26",
            title = l("局部调光分区", "Local Dimming Zones"),
            group = CheckGroup.UNIFORMITY,
            purpose = l(
                "亮块周围有没有灰雾或光晕；黑区是否够黑。",
                "Any haze or halo around bright blocks, and are dark areas truly dark?",
            ),
            frames = listOf(
                pattern(
                    l("白块阵列", "Block grid"),
                    PatternSpec.LocalDimming(
                        columns = 5,
                        rows = 3,
                        blockArgb = Argb.WHITE,
                        backgroundArgb = Argb.BLACK,
                    ),
                ),
                pattern(
                    l("单个白块", "Single block"),
                    PatternSpec.LocalDimming(
                        columns = 1,
                        rows = 1,
                        blockArgb = Argb.WHITE,
                        backgroundArgb = Argb.BLACK,
                    ),
                ),
                solid(l("全白参考", "Full white"), Argb.WHITE),
            ),
        ),

        // ---------------------------------------------------------------- D. 动态
        CheckSpec(
            id = "PH-21",
            title = l("拖影", "Motion Blur"),
            group = CheckGroup.MOTION,
            purpose = l("方块后面有没有持续影子。", "Does the moving block leave a trailing shadow?"),
            frames = listOf(4000, 2500, 1500).map { period ->
                pattern(
                    l("${period / 1000f} 秒/趟", "${period / 1000f} s/pass"),
                    PatternSpec.MovingBlock(Argb.BLACK, Argb.WHITE, 160, period),
                )
            },
        ),
        CheckSpec(
            id = "PH-22",
            title = l("余像", "Afterimage"),
            group = CheckGroup.MOTION,
            purpose = l("看黑底中央的白块 5 秒，然后手动切到黑场。是否留下亮斑，多久消失？", "Watch the central white patch on black for 5 seconds, then manually advance to black. Does a bright spot linger, and for how long?"),
            frames = listOf(
                pattern(l("白块 · 保持 5 秒", "White patch · hold 5 s"), PatternSpec.Blocks(Argb.BLACK, listOf(Argb.WHITE), 320, 0)),
                solid(l("切黑", "Cut to black"), Argb.BLACK),
            ),
        ),
        CheckSpec(
            id = "PH-23",
            title = l("闪烁/PWM", "Flicker (PWM)"),
            group = CheckGroup.MOTION,
            purpose = l("每档灰场观察 10 秒，再手动切换。在哪一档感到闪烁或眼疲劳？", "Watch each gray field for 10 seconds, then advance manually. At which level do you notice flicker or eye strain?"),
            frames = listOf(10, 30, 50).map { percent ->
                solid(l("$percent% 灰 · 保持 10 秒", "$percent% gray · hold 10 s"), Argb.grayPercent(percent))
            },
        ),
        CheckSpec(
            id = "PH-24",
            title = l("动态文字", "Moving Text"),
            group = CheckGroup.MOTION,
            purpose = l("运动中能否读清。", "Can you read the text while it moves?"),
            frames = listOf(6000, 4000, 2500).map { period ->
                pattern(
                    l("${period / 1000f} 秒/趟", "${period / 1000f} s/pass"),
                    PatternSpec.ScrollingText(
                        content = "PixelLens MOVING TEXT 0123456789",
                        sizePx = 72,
                        foregroundArgb = Argb.WHITE,
                        backgroundArgb = Argb.BLACK,
                        periodMillis = period,
                    ),
                )
            },
        ),

        CheckSpec(
            id = "PH-25",
            title = l("应用帧率与抖动", "App Frame Rate & Jitter"),
            group = CheckGroup.MOTION,
            purpose = l(
                "白条随应用帧回调推进。观察有无停顿，并对照应用帧率与帧间隔抖动。",
                "The bar advances on each app frame callback. Watch for pauses and compare them with the app frame rate and frame interval jitter.",
            ),
            frames = listOf(
                pattern(
                    l("逐帧白条", "Frame-stepped bar"),
                    PatternSpec.RefreshProbe(
                        backgroundArgb = Argb.BLACK,
                        barArgb = Argb.WHITE,
                        barPx = 64,
                        stepPx = 12,
                    ),
                ),
            ),
        ),

        // ---------------------------------------------------------------- E. VR 特有
        CheckSpec(
            id = "VR-01",
            title = l("单眼遮罩", "Single-Eye Mask"),
            group = CheckGroup.VR,
            purpose = l("单眼遮罩仅在 PICO 视场中央有效。分别观察左眼与右眼的白场。", "The single-eye mask covers only the center of the PICO view. Observe the white field with each eye in turn."),
            frames = listOf(
                FrameSpec.Stereo(l("左眼", "Left eye"), Argb.WHITE, Argb.BLACK),
                FrameSpec.Stereo(l("右眼", "Right eye"), Argb.BLACK, Argb.WHITE),
                solid(l("双眼", "Both eyes"), Argb.WHITE),
            ),
        ),
        CheckSpec(
            id = "VR-02",
            title = l("双眼对齐", "Binocular Alignment"),
            group = CheckGroup.VR,
            purpose = l("左右眼的十字是否重合，有没有上下/左右错位。", "Do the crosshairs line up, or is there horizontal or vertical misalignment?"),
            frames = listOf(
                pattern(
                    l("十字网格", "Crosshair grid"),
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
            title = l("双眼亮度匹配", "Eye Brightness Match"),
            group = CheckGroup.VR,
            purpose = l("单眼遮罩仅在 PICO 视场中央有效。两眼先后看到的白色亮度是否一致？", "The single-eye mask covers only the center of the PICO view. Does the same white field look equally bright to each eye?"),
            frames = listOf(
                FrameSpec.Stereo(l("左白右黑", "Left white, right black"), Argb.WHITE, Argb.BLACK),
                FrameSpec.Stereo(l("左黑右白", "Left black, right white"), Argb.BLACK, Argb.WHITE),
            ),
        ),
        CheckSpec(
            id = "VR-04",
            title = l("双眼色温匹配", "Eye White Balance Match"),
            group = CheckGroup.VR,
            purpose = l("单眼遮罩仅在 PICO 视场中央有效。比较同一白色在左右眼中是否偏暖或偏冷。", "The single-eye mask covers only the center of the PICO view. Does the same white look warmer or cooler in either eye?"),
            frames = listOf(
                FrameSpec.Stereo(l("左白右黑", "Left white, right black"), Argb.WHITE, Argb.BLACK),
                FrameSpec.Stereo(l("左黑右白", "Left black, right white"), Argb.BLACK, Argb.WHITE),
            ),
        ),
        CheckSpec(
            id = "VR-05",
            title = l("色差/紫边", "Chromatic Aberration"),
            group = CheckGroup.VR,
            purpose = l("边缘是否出现彩色描边（色散）。", "Do edges show colored fringing (dispersion)?"),
            frames = listOf(custom(l("白线白点", "White lines and dots"), "vr.chromatic")),
        ),
        CheckSpec(
            id = "VR-06",
            title = l("畸变与边缘拉伸", "Distortion & Edge Stretch"),
            group = CheckGroup.VR,
            purpose = l("网格线是否笔直；边缘格子是否明显拉宽。", "Are grid lines straight, and do edge cells stretch?"),
            frames = listOf(
                pattern(
                    l("方格网格", "Square grid"),
                    PatternSpec.Grid(96, 2, Argb.WHITE, Argb.BLACK),
                ),
            ),
        ),
        CheckSpec(
            id = "VR-07",
            title = l("甜点区", "Sweet Spot"),
            group = CheckGroup.VR,
            purpose = l("保持头部平视，把视线从中央移到四角。哪些位置的细字或线条变模糊？", "Keep your head facing forward and move your gaze from the center to each corner. Where do the letters or fine lines become blurry?"),
            frames = listOf(custom(l("中心与四角", "Center and corners"), "vr.sweetSpot")),
        ),
        CheckSpec(
            id = "VR-08",
            title = l("视场边界", "FOV Boundary"),
            group = CheckGroup.VR,
            purpose = l("画面能铺到多边缘；有没有黑角。", "How far does the image reach, and are there black corners?"),
            frames = listOf(
                pattern(l("边缘标记", "Edge markers"), PatternSpec.Border(Argb.WHITE, Argb.BLACK, 4, cornerMarkers = true)),
            ),
        ),
        CheckSpec(
            id = "VR-09",
            title = l("纱窗效应", "Screen Door Effect"),
            group = CheckGroup.VR,
            purpose = l("是否看到网格状颗粒（SDE）。", "Do you see a mesh-like grain (screen door effect)?"),
            frames = listOf(
                pattern(
                    l("1 px 棋盘", "1 px checkerboard"),
                    PatternSpec.Checker(1, Argb.WHITE, Argb.BLACK),
                    resolution = 4096,
                ),
                pattern(l("细网格", "Fine grid"), PatternSpec.Grid(8, 1, Argb.WHITE, Argb.BLACK)),
            ),
        ),
        CheckSpec(
            id = "VR-10",
            title = l("融合压力", "Fusion Stress"),
            group = CheckGroup.VR,
            purpose = l("在 PICO 视场中央，左右眼略微错开的目标能否轻松合成一个点？", "In the center of the PICO view, do the slightly offset targets fuse easily into one dot?"),
            frames = listOf(FrameSpec.Stereo(l("视差目标", "Parallax target"), Argb.BLACK, Argb.BLACK, StereoPattern.FUSION_TARGET)),
        ),
        CheckSpec(
            id = "VR-11",
            title = l("瞳距适配", "IPD Fit"),
            group = CheckGroup.VR,
            purpose = l("注视 PICO 视场中央的点并调整瞳距。左眼的左标记和右眼的右标记是否都清晰？", "Fixate on the central dot in the PICO view and adjust IPD. Are the left eye’s left mark and the right eye’s right mark both sharp?"),
            frames = listOf(FrameSpec.Stereo(l("中心点与单眼标记", "Center dot and eye markers"), Argb.BLACK, Argb.BLACK, StereoPattern.IPD_MARKERS)),
        ),

        // ---------------------------------------------------------------- F. 汇总
        CheckSpec(
            id = "R-01",
            title = l("结果报告", "Result Report"),
            group = CheckGroup.REPORT,
            purpose = l("汇总所有检测项结论、备注与设备信息。", "Collects every verdict, note and device detail in one page."),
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
