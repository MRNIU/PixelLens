# AGENTS.md

给在本仓库工作的 AI 协作者（Claude Code / Codex / Cursor 等）的工程约定与设计口径。
**人也要读**——这里的规则决定项目为什么长这样。开发流程、环境搭建见 [CONTRIBUTING.md](CONTRIBUTING.md)。

---

## 1. 项目一句话

PixelLens（像素镜）是运行在 PICO Space Pro 上的 VR 显示检测工具：在一个 Full 沉浸的 Stage 里，用全屏、可复现的画面，把坏点、色带、亮度不均、拖影、左右眼差异这些只能靠眼睛判断的问题，变成有步骤、可记录的检测流程。

技术形态：PICO Spatial SDK 6.3 + Kotlin + Spatial Compose，单模块 Gradle 工程。

## 2. 产品定位

- 面向普通用户：新机验机、二手机交易、多设备抽检。**不面向屏厂产线**（需要光学仪器与量化标准）。
- 覆盖面要比浏览器版屏幕检测工具更广：既包含常规显示器检测项，也包含 **VR 头显特有的项目**（单眼、双眼对齐、畸变、色差、纱窗效应等）。
- 应用只记录「用户看到什么」，**不推断「屏好不好」**，也不给维修或保修建议。
- 不做游戏化、不做账号、不做付费、不联网。

三条设计原则，冲突时按顺序：

1. **画面必须诚实**：检测画面不用主题色、不用半透明、不用圆角、不做动画。任何装饰都会干扰判断。
2. **画面必须铺满**：检测画面要覆盖到视场边缘，否则边缘像素根本没被检查到。
3. **单手可退出**：全屏状态下只用拇指能按到的键；任何状态按返回都能回首页，不会卡死。

## 3. 硬约束

1. **窗口形态是 Stage，不是 WindowContainer**。应用根节点必须是 `DefaultStage { PicoTheme { … } }`，manifest 用 `pico.spatial.stage.*`。改成 planar/volumetric 会直接破坏「覆盖整块面板」这个前提，属于产品级回退。
2. **Stage 样式固定为 Full（`stage.style = 3`）**。检测时不能透出真实环境——Mixed 样式下你看到的一半是房间，像素检测没有意义。也不要暴露 Progressive 的沉浸度调节。
3. **不要改动官方模板的骨架结构**：`Main.kt` 的 `fun mainApp(scope: SpatialAppScope)`、`platform/SpatialApplication.kt` 里的 `launch(::mainApp)`。`pico-cli doctor` 会检查。
4. **不要手改 `gradlew` / `gradle/wrapper/*`**。升级用 `./gradlew wrapper --gradle-version X`。
5. **依赖版本只写在 `gradle/libs.versions.toml`**。
6. **保留模板的依赖排除规则**（`configurations.all { resolutionStrategy { exclude(...) } }`），它把 Compose 的 `ui` / `foundation` 换成 Spatial 版本。
7. **不要新增模块**，除非先说明理由。
8. **`namespace` / `applicationId` 是 `com.mrniu.pixellens`**。改名是破坏性变更，要同步目录、manifest、`strings.xml` 和本文档。
9. **不要提交** `local.properties`、`keystore.properties`、`keystore/`、`*.jks`、`.pico-env.json`、`.claude/`、`build/`。
10. **不要新建 `docs/` 目录**。工程知识写本文或代码注释，用户向内容写 README。
11. **每个源文件首行加 `// Copyright The PixelLens Contributors`**（XML 用 `<!-- Copyright The PixelLens Contributors -->`）。

## 4. 代码结构

```
app/src/main/java/com/mrniu/pixellens/
├── Main.kt                      DefaultStage → PicoTheme → HomeStage
├── platform/                    进程入口与 Activity（原则上不动）
├── content/                     2D 页面、ECS 场景、输入
│   ├── HomeStage.kt             根节点：建场景、挂面板、汇聚全部输入
│   ├── AppState.kt              页面与运行状态，唯一的变换入口 apply(NavCommand)
│   ├── HomePage.kt              目录页（分区 + 自适应网格）
│   ├── CheckHud.kt              检测时的信息卡与控制条
│   ├── ReportPage.kt            结果报告
│   ├── i18n/Strings.kt          界面文案（中文 / 英文），跟随系统语言
│   ├── ui/Controls.kt           PillButton / Palette / VerdictDot 等基础控件
│   ├── input/                   手柄 → NavCommand
│   └── pattern/
│       ├── FullFieldPlane.kt    铺满视场的 ECS 平面（相机锚定）
│       ├── FrameSource.kt       静态图案 → 位图 + 采样方式
│       ├── StereoFrameSource.kt 左右眼分别绘制到并排位图
│       ├── Painters.kt          PatternSpec.Static 的 Canvas 绘制
│       └── CustomPainters.kt    按 key 注册的专用画面
└── core/                        纯 Kotlin：目录、帧描述、会话、结果
```

| 包 | 职责 | 允许依赖 |
| --- | --- | --- |
| `platform/` | 进程入口、Activity，与 SDK 生命周期绑定 | Spatial SDK platform |
| `content/` | Composable 页面与画面，只读状态、只发事件 | `core/`、Spatial UI、Spatial ECS |
| `core/` | 检测项定义、帧参数、会话状态、结果模型 | 纯 Kotlin，**不依赖 Android** |

状态只有一条流向：**输入 → `NavCommand` → `AppState.apply()` → 页面/`SessionState` 重组 → 渲染器**。
新增入口（新手势、语音、外接设备）只要产出 `NavCommand`，其余部分不用改。

关键约束：`core/` 里不能出现 `android.*` 或 `androidx.compose.*`，这样参数与结果逻辑能被普通 JVM 测试覆盖。

命名：页面 `XxxPage`，画面部件 `XxxView`；`HomeStage()` 是根节点，签名不要随意改。
注释写「为什么」，不写「做了什么」。

## 5. 检测项清单

**唯一真源是代码里的 `core/CheckCatalog.kt`**：编号、标题、顺序、提示语、帧序列都在那里，
界面和导航全部由它生成。本节是同一份清单的可读版本，用于讨论检测口径。

两份必须同步：改编号或口径先改本节并说明理由，再改 `CheckCatalog`。实现与本节冲突时暂停，先对齐。

实现进度（2026-12）：目录与可运行项均为数十项（R-01 报告页由页面自身处理），
纯色直接使用材质，静态图案使用纹理，动态和分眼图案使用各自的覆盖层。
融合和 IPD 检测需要左右眼分别收到目标；共享图案只用于两眼看同一画面的项目。

### 通用交互

- 进入检测项即全屏：只留画面本身，不叠任何 UI。
- 手柄：左右摇杆横推翻帧（一次推到底只翻一帧），`A` 下一帧，`X` 标记异常；
  `B` / `Y` 退回上一级（检测中回目录，目录页退出应用）。
- 手势：在面板上左右拖动翻帧，向左下一帧、向右上一帧；按钮点击不受影响。
- 每项结束落到 **通过 / 异常（附备注）/ 跳过** 之一。逐项抽检在同一进程内累计，重测替换该项；开始全量新一轮时清空旧结果。记录异常帧编号，报告中可补观察备注。
- 画面切换不做淡入淡出——过渡会污染残影观察。
- 除标注「手动」的项目外，画面自动停留由用户按键推进，不设定时切换。

### A. 基础画面

| ID | 名称 | 画面 | 判定提示 |
| --- | --- | --- | --- |
| PH-01 | 纯色循环 | 白、黑、红、绿、蓝、青、品红、黄 8 帧全屏 | 视线扫过画面，找常亮/常暗的点和色偏；左右眼是否一致 |
| PH-02 | 坏点定位 | 黑底 + 16×8 低亮灰网格 | 发现坏点后切到网格，记住它在哪一格 |
| PH-03 | 灰阶阶梯 | 16 级灰度条带（0–100%），标注数值 | 相邻两级能否分辨；最低几级开始并成一片 |
| PH-04 | 单级灰阶 | 全屏 0/1/5/50/95/99/100% 逐级切换 | 1% 与 5% 是否可辨；100% 是否发灰 |
| PH-05 | 渐变 | 水平灰度、水平 RGB、对角渐变 | 渐变里有没有明显台阶或色带 |
| PH-06 | 棋盘格 | 1/2/4/8 px 棋盘，逐档切换 | 棋盘是否清晰、有无摩尔纹或糊成一片 |
| PH-07 | 解析力 | 细线网格 + 西门子星，中心与四角各一组 | 星芒中心是否糊、边缘线是否粘连 |
| PH-08 | 文字清晰度 | 同一段文字 5 档字号（正文到小字） | 最小字号能否读清、边缘是否发虚 |
| PH-09 | 满幅检查 | 带一纹素外框的纯色 + 四个内移角标 | 记录角标和外框的可见范围；检测面超出视场时，外框会被裁切 |

### B. 色彩与亮度

| ID | 名称 | 画面 | 判定提示 |
| --- | --- | --- | --- |
| PH-10 | 色带与抖动 | 同一张 8-bit 纹理中，左侧平滑灰度渐变、右侧 64 级量化渐变，端点均为黑与白 | 以右侧已知台阶为对照，观察左侧可见的色带或颗粒 |
| PH-11 | 伽马 | 等面积黑白细纹参考与均匀灰块 | 细纹视觉混合后，观察哪一档与它等亮；记录视觉匹配结果 |
| PH-12 | 黑位与白位 | 黑底上 1–5% 暗块；白底上 95–100% 亮块 | 最暗/最亮几档消失，也就是剪切点在哪 |
| PH-13 | 色温一致性 | 白场 + 冷/暖参考条 | 白场是否偏黄或偏蓝；左右眼是否一致 |
| PH-14 | 亮度阶梯 | 10 档纯白（10%–100%） | 每档是否均匀递进，有无跳变 |
| PH-15 | 饱和度 | 红/绿/蓝三原色各 5 档饱和度 | 低饱和档是否并阶、偏色 |

### C. 缺陷与均匀性

| ID | 名称 | 画面 | 判定提示 |
| --- | --- | --- | --- |
| PH-16 | 灰场均匀性 | 25% / 50% / 75% 三档灰场 | 盯住中央，用余光找发亮/发暗的区块（mura） |
| PH-17 | 纯色均匀性 | 红、绿、蓝满屏各一帧 | 同色场里有没有一块块色差 |
| PH-18 | 低亮灰扫查 | 5% 与 10% 灰场 | 低亮下最容易暴露 mura 与脏污 |
| PH-19 | 残影/烧屏 | 高对比棋盘停留 30 秒后切到 50% 灰 | 灰场上有没有留下棋盘轮廓 |
| PH-20 | 表面缺陷 | 纯黑场 + 纯白场各停留 | 镜头/面板上的划痕、指纹、灰尘 |
| PH-26 | 局部调光分区 | 5×3 白块阵列 + 单个白块 + 全白参考 | 亮块周围有没有灰雾或光晕；黑区是否够黑 |

### D. 动态

| ID | 名称 | 画面 | 判定提示 |
| --- | --- | --- | --- |
| PH-21 | 拖影 | 高对比方块沿固定轨迹匀速移动，三档速度 | 方块后面有没有持续影子 |
| PH-22 | 余像 | 黑底局部白块，手动观察 5 秒后切黑 | 黑场上是否残留亮斑，多久消失 |
| PH-23 | 闪烁/PWM | 10% / 30% / 50% 灰场各手动观察 10 秒 | 是否感到闪烁（低亮度最明显） |
| PH-24 | 动态文字 | 一行文字横向滚动，三档速度 | 运动中能否读清 |
| PH-25 | 应用帧率与抖动 | 白条按 Compose 帧固定步长扫过，显示应用帧率与帧间隔标准差 | 观察白条是否匀速；设备显示模式的刷新率另见报告 |

### E. VR 特有

| ID | 名称 | 画面 | 判定提示 |
| --- | --- | --- | --- |
| VR-01 | 单眼遮罩 | 目标为任一画面的左眼 / 右眼 / 双眼模式；目前目录仅提供白场，单眼遮罩的覆盖限制见 8.4 | 分别观察左右眼的白场，记录单侧差异 |
| VR-02 | 双眼对齐 | 十字准星 + 网格，双眼同时可见 | 左右眼的十字是否重合，有没有上下/左右错位 |
| VR-03 | 双眼亮度匹配 | 左半屏白、右半屏白交替遮罩 | 两只眼睛看到的白色亮度是否一致 |
| VR-04 | 双眼色温匹配 | 白场 + 单眼遮罩 | 左右眼色温是否一致 |
| VR-05 | 色差/紫边 | 高对比白线、白点在视场中心与边缘 | 边缘是否出现彩色描边（色散） |
| VR-06 | 畸变与边缘拉伸 | 方格网格铺满视场 | 网格线是否笔直；边缘格子是否明显拉宽 |
| VR-07 | 甜点区 | 中心与四角各一组细字/细线 | 画面锚定头部，保持头部平视，移动视线比较各组清晰度 |
| VR-08 | 视场边界 | 全屏纯色 + 视场边缘标记 | 画面能铺到多边缘；有没有黑角 |
| VR-09 | 纱窗效应 | 1 px 棋盘与细网格 | 是否看到网格状颗粒（SDE） |
| VR-10 | 融合压力 | 左右眼轻微视差的小目标 | 能否轻松融合成单一图像，有无重影 |
| VR-11 | 瞳距适配 | 中心单点 + 双眼标记 | 调整 IPD 时，两个标记是否都能落在清晰区 |

### F. 汇总

| ID | 名称 | 内容 |
| --- | --- | --- |
| R-01 | 结果报告 | 所有检测项结论 + 备注 + 设备信息（型号、分辨率、刷新率、时间），屏内展示 + 系统截图 |

**不在范围**：陀螺仪、手柄、摄像头、麦克风、自动化图像回读、维修结论。

### 数据形状

```kotlin
enum class Verdict { PASS, FAIL, SKIPPED }
enum class ExitReason { EARLY_EXIT, IDLE_TIMEOUT, RENDER_FAILED }

data class CheckResult(
    val checkId: String,
    val verdict: Verdict,
    val note: String = "",
    val timestampMillis: Long = 0L,
    val markedFrames: Set<Int> = emptySet(),
    val exitReason: ExitReason? = null,
)
```

`markedFrames` 保存从 0 开始的帧下标，报告显示从 1 开始的编号及帧名。中途返回或空闲超时的原因写入 `exitReason`，正常完成或跳过单项时留空。`note` 留给用户在报告中补充观察。

## 6. 测试与实现纪律

这是一个画面为主的工具，**测试保持简单**，不要为它搭一套复杂的状态机测试框架。

- 只测纯函数：检测项列表的顺序、帧参数换算（百分比 → ARGB）、结果汇总计数、文案是否中英齐全。
- 每个检测项**不需要**单独写测试；画面正确性靠真机确认。
- 不引入 mocking 框架、不写 UI 测试、不追求覆盖率数字。
- 新增检测项的交付标准：`core/` 的定义 + `content/` 的渲染 + 本文档第 5 节标为「已实现」。测试能写就写一行，写不出来不必硬凑。

## 7. Stage 与渲染

- `DefaultStage` 提供沉浸式空间，manifest 声明 `stage.id`、`stage.style = 3`（Full）。
- 双眼共享的纯色和静态图案使用 Stage 中的满视场检测面。分眼图案与运动目标各自受覆盖层面板尺寸限制。
- 画面颜色直接给 ARGB，不经过主题；需要精确灰阶时用 sRGB 数值换算。
- 进入检测及翻帧后隐藏 HUD，控制面板仍可接收横向拖动。低头唤出 HUD，返回键离开检测。单纯头动不会刷新空闲计时。

场景由三层叠起来，层与层的距离是硬约束：

| 层 | 距离 | 内容 | 说明 |
| --- | --- | --- | --- |
| 检测面 | 1.2 m | 3.6 m 见方的 ECS 平面 | 铺满视场；纯色和静态图案都走这里 |
| 双目覆盖层 | 1.1 m | 遮罩使用 3.6 m 米制面板；中央目标使用独立的 512×512 dp 面板 | 同一帧只启用其中一个。大面板受平台裁切，小目标在正方形面板上分眼绘制 |
| 动态覆盖层 | 1.1 m | 1600×900 dp 的 2D 面板 | PH-21 方块、PH-24 滚动文字和 PH-25 应用帧节奏白条只在面板内运动，面板外由检测面显示背景色 |
| 控制面板 | 1.05 m | 1200×720 dp 的 2D 面板 | 目录、控制条、报告共用同一块 |

## 8. SDK API 速查

这一节只记「怎么用」，不解释 SDK 原理。完整文档在
`~/Library/PICO/sdk/6.3/agent-vault/spatial/`（`documentation/`、`api-reference/`、`sample-snippets/`）。

### 8.1 全屏平面：相机锚定 + 材质挂在锚点自己身上

```kotlin
val anchor = AnchorEntity(AnchorTarget.createCameraTarget()).apply {
    components.get<AnchorComponent>()?.apply {
        trackingMode = AnchorComponent.TrackingMode.CONTINUOUS
        positionOffset = Vector3(0f, 0f, -1.2f)   // 正前方 1.2 m
        rotationOffset = Quat.identity()
    }
}
// 关键：ModelComponent 必须设在锚点实体上。给子实体加模型，父锚点的偏移不会生效。
anchor.components.set(ModelComponent(mesh, material))
```

`mesh` 用 `MeshResource.createPlane(3.6f, 3.6f, 0f)`，`material` 用
`UnlitMaterial.create(BlendingMode.OPAQUE)`。在材质上调用 `setCullingMode(MaterialCullingMode.NONE)` 和 `setApplyToneMapping(false)`，关闭背面剔除和色调映射。

### 8.2 把位图贴上去

```kotlin
val texture = TextureResource.create(bitmap, TextureCreateOption().apply {
    mipmapMode = TextureMipmapMode.NONE
})
val sampler = MaterialTextureSampler().apply {
    magFilter = if (nearest) SamplerMagFilter.NEAREST else SamplerMagFilter.LINEAR
    minFilter = if (nearest) SamplerMinFilter.NEAREST else SamplerMinFilter.LINEAR
    sWrapMode = SamplerWrapMode.CLAMP_TO_EDGE
    tWrapMode = SamplerWrapMode.CLAMP_TO_EDGE
}
material.setBaseColorTextureParameter(MaterialTextureParameter(texture, sampler))
```

最近邻还是线性由图案决定：硬边（棋盘、网格、灰阶条带）用最近邻，否则 1 px 图案会被插值糊成灰；
普通渐变和文字用线性。PH-10 的并排对照用最近邻保留已知台阶，PH-11 也用最近邻保留参考条纹。判定逻辑集中在 `FrameSource.isHardEdged()`。

纯色由 `FullFieldPlane.setColor()` 设置独立材质的底色。由图案切回纯色时先挂上纯色材质，再释放图案的材质与纹理。

### 8.3 2D 面板（SpatialUI）

```kotlin
val panel = attachmentPanelComponent(size = panelSize(1200.dp, 720.dp)) { HomePage(app) }
val anchor = cameraAnchor(1.05f).apply { components.set(panel) }   // 组件设在锚点自己身上
content.addEntity(anchor)
```

和 8.1 的模型一样，面板组件要设在锚点实体上。挂成锚点的子节点时，子节点拿不到锚定的运行时变换，
面板会留在世界原点附近——表现是「转头就露出黑边、画面跟着头移动错位」，而不是跟着面板走。

- 面板尺寸**直接用 dp**。用 `LocalPhysicalLengthConverter` 从米换算出来的 dp 和面板内部密度对不上，内容会比面板宽，右侧控件被裁掉。
- 面板尺寸有平台上限：dp 与米两条路径都会封顶。dp 侧约 1600 dp 后不再变大；米制 `panelSize(3.6f, 3.6f, LengthUnit.Meters)` 比 dp 大，但 7.2 m 与 3.6 m 渲染结果完全一样，说明同样封顶。
- 面板离眼睛 0.75 m 和 1.0 m 实测不渲染，1.05 m 以上正常。调整距离后必须真机复验。
- 隐藏面板用 `Entity.enabled = false`，不要从场景里摘除再重建。

### 8.4 双目画面

```kotlin
StereoImage(
    bitmap = bitmap, // 由 StereoFrameSource.render(frame).asImageBitmap() 生成
    textureLayout = TextureLayout.SideBySide,
    modifier = Modifier.fillMaxSize(),
)
```

左半张进左眼、右半张进右眼。位图要够大（本项目 1024×512）：2×1 的位图被放大后会被插值成渐变，
左右眼的纯色会变成灰阶，检测结果不可信。

VR-01/03/04 分别设置每眼底色。VR-10 的 `FUSION_TARGET` 在每眼画一个位置略有偏移的点，VR-11 的 `IPD_MARKERS` 在每眼画中心点和该眼自己的标记。这些帧的有效范围均限于面板中央视场。

**已知限制（未解决）**：`StereoImage` 只能放在 2D 面板里，而单块面板覆盖不到整个视场。
5120×2880 的 spatial 截图上，`panelSize(3.6 m)` 只覆盖 74% × 75%，此后再调大也会被平台封顶；
拼 3×2 块面板在截图里能铺满，但头显里仍是一块会随头部移动露出边缘的矩形。
SDK 6.3.4 没有按眼渲染的 ECS 材质或渲染层 API，所以双目检测项目前只能覆盖视场中间一块。
跟踪：[issue #1](https://github.com/MRNIU/PixelLens/issues/1)。

### 8.5 输入

```kotlin
// input 为监听器复用的 ControllerInput，保留按键边沿和摇杆回中状态。
val batch = input.onSample(
    leftStickX = action.left.thumbstickValue.x,
    rightStickX = action.right.thumbstickValue.x,
    a = action.right.aButtonPressed, b = action.right.bButtonPressed,
    x = action.left.xButtonPressed, y = action.left.yButtonPressed,
)
if (batch.isNotEmpty()) commands.tryEmit(batch)

// B/Y 直接读按键状态：PICO Stage 运行时会吞掉 KEYCODE_BACK，实测到不了 Activity。
// 系统返回（手势/按键）仍由 LaunchActivity 注册 OnBackInvokedCallback 经 BackDispatch 转回场景。

// 头显朝向：旋转 (0,0,-1) 的 Y 分量，-1 是正下方
val forwardY = 2f * (rotation.w * rotation.x - rotation.y * rotation.z)
val lookingDown = forwardY < -0.34f   // 约 -20°

// 2D 面板上的按钮：视线/手柄光标直接点
Modifier.spatialHoverEffect().clickable(enabled) { app.apply(NavCommand.Next) }
```

`spatialHoverEffect()` 来自 `com.pico.spatial.ui.foundation.hover`，`clickable` 来自
`androidx.compose.foundation`。两者叠在一起，鼠标、手柄射线、手势点选都能触发。

### 8.6 逐帧动画

```kotlin
LaunchedEffect(period) {
    val start = withFrameNanos { it }
    while (true) withFrameNanos { now -> progress = ((now - start) % period).toFloat() / period }
}
```

用来做「稳定周期」的拖影和滚动文字。不要用补间动画：缓动曲线会让速度和位置不可复现。

### 8.7 资源生命周期

`FullFieldPlane` 拥有 mesh、material、texture，必须在 `DisposableEffect.onDispose` 里
调 `destroy()`。替换纹理时先绑定新纹理，再释放旧纹理，以免切换时检测面有一帧没有纹理。

## 9. 新增一项检测：照着做就行

以现有 PH-26 局部调光分区为例，前两帧用 `PatternSpec.LocalDimming` 画白块，最后一帧用 `FrameSpec.Solid` 显示全白参考。

1. **加目录条目** —— `core/CheckCatalog.kt` 里追加 `CheckSpec(id, title, group, purpose, frames)`。
   导航、目录页、控制条、结果记录、编号连续性测试都会自动生效。
2. **选帧类型** —— 先看能不能用现成的：
   - 单色 → `FrameSpec.Solid(LocalizedText("白", "White"), Argb.WHITE)`
   - 静态图案 → `FrameSpec.Pattern(LocalizedText("棋盘", "Checkerboard"), PatternSpec.Checker(4, Argb.WHITE, Argb.BLACK))`
   - 运动图案 → `FrameSpec.Pattern` 配 `PatternSpec.Dynamic`，由 `HomeStage.kt` 的 `DynamicOverlay` 逐帧绘制
   - 左右眼不同 → `FrameSpec.Stereo(LocalizedText("左眼", "Left eye"), Argb.WHITE, Argb.BLACK)`，需要逐眼标记时指定 `StereoPattern`
   - 都不是 → 见第 3 步
3. **要自定义画面时** —— 在 `content/pattern/CustomPainters.kt` 的 `render(key, sizePx)` 里加一个
   `when` 分支，用 `Canvas` 画一张 `sizePx` 见方的位图，然后目录里用 `FrameSpec.Custom(label, key)` 引用。
   没注册的 key 会画占位文字，不会崩溃，可以先占位后补画面。
4. **需要新图案类型时** —— 在 `core/FrameSpec.kt` 定义参数。静态图案实现 `PatternSpec.Static`，在 `Painters.kt` 补绘制分支，在 `FrameSource.isHardEdged()` 选采样方式。动态图案实现 `PatternSpec.Dynamic` 并接入 `DynamicOverlay`。
5. **补一条断言** —— `CheckCatalogTest` 会自动覆盖编号唯一与顺序；只有真正新增规则时才加测试。
6. **真机确认** —— 装上去，用目录里对应条目进一次，截图或肉眼确认。`adb screencap` 抓不到 Spatial
   画面，必须用 `pico-cli capture screenshot --spatial`。
7. **回写文档** —— 第 5 节的表格补齐画面和观察口径，实现进度沿用「数十项」。

## 10. 多语言、状态与静态画面安全

### 多语言

- 跟随系统语言：`zh` 开头用中文，其余用英文。判断只在一处，不散落到页面里。
- 所有面向用户的文案必须中英成对：
  - 检测项、帧名、分组名在 `core/` 里用 `LocalizedText(zh, en)`，和检测定义写在同一行；
  - 页面骨架与按钮在 `content/i18n/Strings.kt`，两个实现（`Chinese` / `English`）共享一个接口，漏字段编译不过。
- 不要在 Composable 里写死中文；不要为文案建资源 ID 映射表，两份定义放一起更不容易漏。
- 检测画面里画出来的文字（PH-08 文字清晰度等）保持语言中立，只放品牌与数字。
- 新增语言：在 `Strings.forLanguage` 加分支，并让 `LocalizedText` 支持第三种文本。`CheckCatalogTest` 会检查中英都非空。

### 不持久化

- 应用**不写任何持久化数据**：没有 SharedPreferences、DataStore、文件、数据库。
- 每次启动都是独立的一次检测，进程结束状态即丢，换人、换机器不会带上一次的结果。
- `allowBackup="false"`，不参与系统备份与换机迁移。
- 结果靠用户自己截图；需要导出时另立需求，不要顺手落盘。

### 静态画面与自动退出

静态画面停留过久会在面板上留下残影，极端情况下烧屏。这条是产品级约束，不是可选项：

- 目录页底部固定显示警告。
- **30 秒无操作**：检测页停止本次检测并回到目录，报告页回目录，目录页退出应用。滚动目录或报告列表属于导航输入。实现见 `HomeStage.IDLE_TIMEOUT_MILLIS` 与 `AppState.onIdleTimeout()`。
- 头部轻微转动不算操作，只有明确的导航/按钮输入才重置计时——否则人盯着画面不动时保护会失效。
- 改超时时长要同步三处：常量、目录页警告文案（`Strings.burnInWarning`）、README。

## 11. 变更与提交

- 分支：`feat/…`、`fix/…`、`docs/…`、`chore/…`。
- Conventional Commits，中文正文；**每个 commit 必须带 `Signed-off-by`**（`git commit -s`）。
- 一个提交只做一件事；文档与实现分开提交。
- 改版本号或发布行为时同步更新 `CHANGELOG.md`；商店文案与发布字段见 `store/RELEASE.md`。
- 文案里不要写具体检测项数量，统一用「数十项」，数量以 `core/CheckCatalog.kt` 为准。

## 12. 报告结果的方式

- 本机没有 JDK / Android SDK 时不要假装跑过构建；说明缺什么、哪一步没验证。
- 给出实际命令与输出；失败就说失败。
- 涉及渲染的改动要在真机确认。`screencap` 抓不到 Spatial 画面，别拿空截图当证据。

## 13. 需要停下来问人的情况

- 新增第三方依赖或升级 SDK 版本。
- 改包名、`namespace`、签名配置。
- 改 Stage 样式或窗口形态。
- 检测口径有歧义（比如「灰阶 1% 算不算可见」）。
