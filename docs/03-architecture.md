# 架构

## 总览

单模块 Android 应用，运行在 PICO Spatial SDK 之上。结构刻意保持浅：一层入口、一层页面、一层与 UI 无关的检测模型。

```
Application.onCreate()
  └── launch(::mainApp)                     platform/SpatialApplication.kt
        └── DefaultWindowContainer           Main.kt
              └── PicoTheme
                    └── HomePage()           content/HomePage.kt
                          └── 检测项页面       content/panel/*.kt      （计划）
                                └── 读取状态   core/*.kt               （计划）
```

## 职责边界

| 包 | 职责 | 允许依赖 |
| --- | --- | --- |
| `platform/` | 进程入口、Activity 声明。与 SDK 生命周期绑定 | Spatial SDK platform |
| `content/` | Composable 页面与画面渲染，只读状态、只发事件 | `core/`、Spatial UI |
| `core/` | 检测项定义、步骤状态机、结果模型、参数常量 | 纯 Kotlin + JUnit，**不依赖 Android** |

关键约束：**`core/` 里不能出现 `android.*` 或 `androidx.compose.*`**。这样检测逻辑能在普通 JVM 单测里跑，不需要模拟器。

## 窗口形态

采用官方 `planar` 模板：应用是一个可缩放、可移动的 2D 窗口容器，由 manifest 的 meta-data 决定初始表现：

- `windowcontainer.style = 1`（Planar）
- `defaultsize = 1080x640 dp`
- `worldscaletype = 1`（Dynamic：距离变化时保持可读性）
- `captionbar = 0`（默认显示标题栏；进入检测画面时需要在运行时隐藏）
- `materialbackground = 1`（默认带材质背景；检测画面需要能关掉）

选择 planar 而不是 volumetric 的理由：检测工具的价值在于「一块稳定、可预期的平面」，不需要 3D 空间感；planar 也让窗口能被用户拖到舒服的距离。

## 状态模型（提案）

```kotlin
// core/
data class CheckSpec(
    val id: String,              // "P-01"
    val title: String,
    val frames: List<FrameSpec>, // 每一步的画面参数
    val hint: String,            // 判定提示文案
)

sealed interface FrameSpec {
    data class Solid(val argb: Int) : FrameSpec
    data class Grayscale(val percent: Int) : FrameSpec
    data class Gradient(val from: Int, val to: Int) : FrameSpec
    // …
}
```

页面状态只有三种：`Idle`（首页）、`Running(spec, frameIndex)`、`Reporting`。不要引入额外状态层。

## 渲染约束

检测画面与普通 UI 必须走两套样式：

1. 普通 UI 使用 `PicoTheme` 的排版与颜色。
2. 检测画面**不接受主题着色**：颜色直接给 ARGB，尺寸以窗口容器为准，背景全屏铺满。
3. 检测画面期间关闭材质背景、标题栏与系统 UI。

## 依赖

版本唯一真源是 `gradle/libs.versions.toml`：

- PICO Spatial SDK BOM `6.3.4`（`com.pico.spatial:bom`），提供 `core` / `ui.*` / `sense` / `tracking`。
- AGP 8.13.2，Kotlin 2.1.20，Compose Compiler 跟随 Kotlin。
- 测试：JUnit 4（JVM）、AndroidX Test + Espresso（仪器，暂不写）。

注意模板自带的依赖排除规则：`configurations.all { resolutionStrategy { exclude(...) } }` 把 Compose 的 `ui` / `foundation` 换成了 Spatial 版本。**不要删这段**，否则会拉进两套 Compose 而不自知。

## 构建与产物

- `:app:assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`（日常调试）
- `:app:assembleRelease` → 需要 `keystore.properties`，否则产出未签名包（仅供检查）
- 单测：`:app:testDebugUnitTest`；lint：`:app:lintDebug`
- ABI 只保留 `arm64-v8a`，与设备一致，减小包体。

## 技术债与已知缺口

- 本机未安装 JDK / Android SDK，构建验证依赖 CI 与安装后的本地环境。
- 分眼渲染 API 尚未确认（P-07 的前置条件）。
- 刷新率读取方式未定（P-06 需要记录）。
