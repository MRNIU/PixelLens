# AGENTS.md

给在本仓库工作的 AI 协作者（Claude Code / Codex / Cursor 等）的工程约定与设计口径。
**人也要读**——这里的规则决定项目为什么长这样。开发流程、环境搭建见 [CONTRIBUTING.md](CONTRIBUTING.md)。

---

## 1. 项目一句话

PixelLens（像素镜）是运行在 PICO Space Pro 上的 VR 显示检测工具：用全屏、可复现的画面，把坏点、色带、亮度不均、拖影、左右眼差异这些只能靠眼睛判断的问题，变成有步骤、可记录的检测流程。

技术形态：PICO Spatial SDK 6.3 + Kotlin + Spatial Compose，单模块 Gradle Android 工程。

## 2. 产品定位（实现时不要偏离）

- 面向普通用户：新机验机、二手机交易、多设备抽检。**不面向屏厂产线**（那需要光学仪器与量化标准）。
- 应用只记录「用户看到什么」，**不推断「屏好不好」**，也不给维修或保修建议。
- 不做游戏化、不做账号、不做付费、不联网。

三条设计原则，冲突时按顺序：

1. **画面必须诚实**：检测画面不用主题色、不用半透明、不用圆角、不做动画。任何装饰都会干扰判断。
2. **数值显式**：灰阶写 `50%`，不写 `surfaceVariant`。用户看到什么就应该是什么。
3. **单手可退出**：全屏状态下只用拇指能按到的键；任何状态按返回都能回首页，不会卡死。

## 3. 硬约束

1. **不要改动官方模板的「骨架三件套」结构**：
   - `Main.kt` 的 `fun mainApp(scope: SpatialAppScope)`
   - `platform/SpatialApplication.kt` 里的 `launch(::mainApp)`
   - `AndroidManifest.xml` 里的 `pico.spatial.windowcontainer.*` meta-data
   这些是 `pico-cli project create` 的产物，`pico-cli doctor` 会检查。要改窗口形态（planar → volumetric）先改本文档再改代码。
2. **不要手改 `gradlew` / `gradle/wrapper/*`**。升级 Gradle 用 `./gradlew wrapper --gradle-version X`。
3. **依赖版本只写在 `gradle/libs.versions.toml`**，不在 `app/build.gradle.kts` 里写字面量版本号。
4. **保留模板的依赖排除规则**（`configurations.all { resolutionStrategy { exclude(...) } }`）。它把 Compose 的 `ui` / `foundation` 换成 Spatial 版本；删掉会同时拉进两套 Compose。
5. **不要新增模块**，除非先说明理由。单模块足够，多模块拖慢 VR 调试循环。
6. **`namespace` / `applicationId` 是 `com.mrniu.pixellens`**。改名属于破坏性变更，要同步目录、manifest、`strings.xml` 和本文档。
7. **不要提交** `local.properties`、`keystore.properties`、`keystore/`、`*.jks`、`.pico-env.json`、`build/`。
8. **不要新建 `docs/` 目录**。工程知识写在本文件或代码注释里，用户向的内容写进 README。

## 4. 代码结构

```
app/src/main/java/com/mrniu/pixellens/
├── Main.kt              应用根节点：WindowContainer → PicoTheme → HomePage
├── platform/            进程入口与 Activity（原则上不动）
└── content/             页面与检测画面
                        （规划：core/ 放与 UI 无关的模型与状态机）
```

| 包 | 职责 | 允许依赖 |
| --- | --- | --- |
| `platform/` | 进程入口、Activity 声明，与 SDK 生命周期绑定 | Spatial SDK platform |
| `content/` | Composable 页面与画面渲染，只读状态、只发事件 | `core/`、Spatial UI |
| `core/`（待建） | 检测项定义、步骤状态机、结果模型、参数常量 | 纯 Kotlin + JUnit，**不依赖 Android** |

关键约束：**`core/` 里不能出现 `android.*` 或 `androidx.compose.*`**，这样检测逻辑能在普通 JVM 单测里跑，不需要设备。

命名：页面 `XxxPage`，可复用画面部件 `XxxView`；`HomePage()` 是根页面，签名不要随意改。
注释写「为什么」，不写「做了什么」；代码本身能说明的不写注释。

## 5. 检测项口径

检测逻辑的唯一真源就是本节。实现与这里冲突时以这里为准；需要调整口径，先改本节。

### 通用交互

- 进入检测项即全屏：隐藏标题栏、材质背景与系统 UI。
- 右手柄 `A` / 左手柄 `X`：下一步；返回键 / `B`：退出回首页。
- 每项结束必须落到 **通过 / 异常（附备注）/ 跳过** 三者之一，不允许看完什么都没记。
- 画面切换不做淡入淡出——过渡动画会污染残影观察。

### 检测项

| ID | 名称 | 画面 | 判定提示 | 备注 |
| --- | --- | --- | --- | --- |
| P-01 | 纯色循环 | 白、黑、红、绿、蓝、青、品红、黄，8 帧全屏，手动切换 | 视线缓慢扫过画面，注意常亮/常暗的点；左右眼是否一致 | 亮度固定为系统最大的 50%，避免极端亮度掩盖坏点 |
| P-02 | 坏点定位 | 黑底 + 16×8 低亮灰网格 | 发现坏点后切到网格，记住它落在哪一格 | 网格只作参考线，不改变底色饱和度 |
| P-03 | 灰阶阶梯 | 16 级灰阶条带（0–100%），可切单级全屏 | 相邻两级能否分辨？最低几级开始并成一片？ | 单级灰阶必须用 sRGB 精确值，不能用主题色 |
| P-04 | 均匀性 | 25% / 50% / 75% 三档灰场 | 盯住中央，用余光感受四周是否有发亮/发暗的区块 | 主观项，以「是否影响正常观影」为准 |
| P-05 | 渐变与色带 | 水平灰度、水平 RGB、对角渐变 | 渐变里有没有明显的竖条台阶 | — |
| P-06 | 残影 | 高对比方块沿固定轨迹匀速移动，三档速度 | 移动方块后面有没有持续影子 | 需要记录当前刷新率 |
| P-07 | 单眼模式 | 任一画面 + 左眼 / 右眼 / 双眼遮罩 | 同一画面左右眼对比亮度、色温 | 依赖 Spatial SDK 分眼渲染，实现前先确认 API |
| P-08 | 报告 | 检测项列表 + 结论 + 备注 + 设备信息 | — | 首版只做屏内展示 + 系统截图，不做文件导出 |

**不在范围**：陀螺仪、手柄、摄像头、麦克风、自动化图像回读、维修结论。

### 数据形状

```kotlin
enum class Verdict { PASS, FAIL, SKIPPED }

data class CheckResult(
    val checkId: String,
    val verdict: Verdict,
    val note: String = "",
    val timestampMillis: Long,
)
```

扩展（例如坏点坐标）要单独加字段，不要塞进 `note` 字符串。

### 新增检测项的交付标准

缺任何一项都算没做完：

1. `core/` 里的检测项定义（id、标题、步骤列表、判定提示）。
2. `content/` 里对应的渲染。
3. 至少一个纯 JVM 单测覆盖状态迁移（进入 → 切换 → 记录结论 → 退出）。
4. 本文档第 5 节对应条目从「计划」改为「已实现」，写清口径。

## 6. 窗口形态

官方 `planar` 模板：可缩放、可移动的 2D 窗口容器。

- `style = 1`（Planar），`defaultsize = 1080x640 dp`
- `worldscaletype = 1`（Dynamic，距离变化时保持可读）
- `captionbar = 0`、`materialbackground = 1` 是初始值；检测画面需要在运行时把它们关掉

选 planar 不选 volumetric 的理由：检测工具要的是一块稳定、可预期的平面，不需要 3D 空间感。

## 7. 上架 PICO Vibe Lab

- PICO 应用分 **PICO Store**（正式商店）与 **Vibe Lab**（开发者/实验内容渠道）。设备上已预装 Vibe Lab 客户端（`com.picovr.vibelab`）。本项目走 Vibe Lab。
- 提交前必须齐备：已签名 release APK、512×512 图标、≥3 张截图、中英文案、隐私说明（不联网不采集）、版本说明。
- 签名与 CI 还原方式见 [CONTRIBUTING.md](CONTRIBUTING.md#签名与发布)。
- 版本号规则：`versionCode` 每次提交必 +1；`versionName` 语义化，`0.x` 表示 Vibe Lab 阶段，`1.0.0` 再考虑进 Store。
- **待核对**（首次提交时补齐，不要凭印象写进文档）：Vibe Lab 对纯工具类应用的门槛、是否强制英文文案、Spatial 应用的额外要求、审核周期与重提规则。

## 8. 变更与提交

- 分支：`feat/…`、`fix/…`、`docs/…`、`chore/…`。
- Conventional Commits，中文正文；**每个 commit 必须带 `Signed-off-by`**（`git commit -s`）。
- 一个提交只做一件事；文档与实现分开提交。
- 改版本号或发布行为时同步更新 `CHANGELOG.md`。

## 9. 报告结果的方式

- 本机没有 JDK / Android SDK 时不要假装跑过构建；说明缺什么、哪一步没验证。
- 给出实际命令与输出；失败就说失败。
- 涉及渲染的改动，最终要在真机上确认。`screencap` 抓不到 Spatial 画面，别拿空截图当证据。

## 10. 需要停下来问人的情况

- 新增第三方依赖或升级 SDK 版本。
- 改包名、`namespace`、签名配置。
- 检测口径有歧义（比如「灰阶 1% 算不算可见」）。
- 要动 `platform/` 下的文件或 manifest 的窗口 meta-data。
