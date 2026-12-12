# AGENTS.md

给在本仓库工作的 AI 协作者（Claude Code / Codex / Cursor 等）的工程约定。
**人也要读一遍**，这些规则是项目保持可维护的原因。

---

## 1. 项目一句话

PixelLens（像素镜）是运行在 PICO Space Pro 上的 VR 屏幕检测工具，用全屏可复现画面替代浏览器版屏幕检测。
技术形态：PICO Spatial SDK 6.3 + Kotlin + Spatial Compose，单模块 Gradle Android 工程。

## 2. 动手之前必须知道的硬约束

1. **不要改动官方模板的「骨架三件套」结构**：
   - `Main.kt` 的 `fun mainApp(scope: SpatialAppScope)`
   - `platform/SpatialApplication.kt` 里的 `launch(::mainApp)`
   - `AndroidManifest.xml` 里的 `pico.spatial.windowcontainer.*` meta-data
   这些是 `pico-cli project create` 的产物，`pico-cli doctor` 会检查它们。要改形态（planar → volumetric）先改文档再改代码。
2. **不要手改 `gradlew` / `gradle/wrapper/*`**。需要升级 Gradle 用 `./gradlew wrapper --gradle-version X`。
3. **依赖版本只写在 `gradle/libs.versions.toml`**，不在 `app/build.gradle.kts` 里写字面量版本号。
4. **不要新增模块**，除非架构文档先更新并说明理由。单模块足够，多模块会拖慢 VR 调试循环。
5. **`namespace` / `applicationId` 是 `com.mrniu.pixellens`**。改名属于破坏性变更，需要同步改目录、`AndroidManifest`、`strings.xml` 和本文档。
6. **不要提交** `local.properties`、`keystore.properties`、`*.jks`、`.pico-env.json`、`build/`。

## 3. 代码约定

- Kotlin，2 空格缩进，`kotlin.code.style=official`，不做手动格式化以外的风格改造。
- 包结构：`content/`（Composable 页面与检测画面）、`core/`（与 UI 无关的模型、状态机、计算）、`platform/`（入口，原则上不要动）。
- **检测逻辑必须与渲染分离**：一个检测项的「步骤定义、判定口径、结果」放在 `core/`，纯 Kotlin、可被 JVM 单测覆盖；Composable 只负责把状态画出来。
- Composable 命名：页面用 `XxxPage`，可复用的画面部件用 `XxxView`。`HomePage()` 是根页面，签名不要随意改。
- 颜色、亮度、尺寸等检测参数集中在 `core/` 的常量或数据类里，不要散落在 Composable 中。**检测画面里禁止使用主题色、透明度、圆角、动画**——它们会让观察结果失真。
- 注释写「为什么」，不写「做了什么」；代码本身能说明的不写注释。

## 4. 检测项的实现纪律

每新增一个检测项，必须同时交付：

1. `core/` 里的检测项定义（id、标题、步骤列表、判定提示）。
2. `content/` 里对应的渲染。
3. 至少一个纯 JVM 单测覆盖状态迁移（进入 → 切换步骤 → 记录结论 → 退出）。
4. `docs/02-test-suite.md` 里对应条目从「计划」改为「已实现」，并写清判定口径。

缺任何一项都算没做完。

## 5. 验证方式

本机没有 JDK / Android SDK 时不要假装跑过构建。可用的验证手段按顺序：

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
pico-cli device list
pico-cli app install app/build/outputs/apk/debug/app-debug.apk --replace
pico-cli app logcat --package com.mrniu.pixellens
```

- 报告结果时给出实际命令与输出；失败就说失败。
- 涉及渲染的改动，最终要在真机上确认（PICO Space Pro，adb 已连通）。
- CI（`.github/workflows/ci.yml`）跑单测、lint、`assembleDebug`；本地能过的问题不要留给 CI。

## 6. 变更与提交

- 分支：`feat/…`、`fix/…`、`docs/…`、`chore/…`。
- 提交信息用 Conventional Commits，中文正文可以：`feat(panel): 增加纯色检测的 8 色循环`。
- 一个提交只做一件事；文档与实现分开提交。
- 改版本号或发布行为时同步更新 `CHANGELOG.md`。

## 7. 文档优先级

冲突时按此顺序：`docs/02-test-suite.md`（检测口径）> `docs/03-architecture.md`（结构）> 本文 > README。
如果实现需要偏离文档，先改文档，再改代码。

## 8. 需要停下来问人的情况

- 要新增第三方依赖或 SDK 版本升级。
- 要改包名、`namespace`、签名配置。
- 检测口径存在歧义（比如「灰阶 1% 算不算可见」）。
- 要动 `platform/` 下的文件或 manifest 的窗口 meta-data。
