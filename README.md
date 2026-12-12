# PixelLens · 像素镜

> 面向 PICO Space Pro 的 **VR 屏幕（显示面板）检测工具**。
> 用一套沉浸式、可复现的画面，把「坏点、均匀性、灰阶、残影、色彩」这些只能靠眼睛判断的面板问题，变成有步骤、可记录的检测流程。

[![CI](https://github.com/MRNIU/PixelLens/actions/workflows/ci.yml/badge.svg)](https://github.com/MRNIU/PixelLens/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-PICO%20Spatial%20SDK%206.3-6f42c1.svg)](#技术栈)

---

## 这是什么

[bmcx 屏幕检测](https://screen.bmcx.com/) 是一套在浏览器里给显示器做体检的小工具：纯色、渐变、灰阶、坏点、拖影。PixelLens 把同样的事情搬到头显里——而且比网页版更严格：

- **画面真正填满视场**。网页版受浏览器窗口、系统缩放和边框限制；在 VR 里可以做到单眼全屏、无遮挡地观察面板本身。
- **左右眼可分别检测**。单眼模式能定位到具体是哪一块面板、哪个区域出问题，而不是「整体看着有点花」。
- **检测结果是可回传的**。每项检测都记下「通过／异常／跳过」和备注，最后汇总成一份可以截图、导出的报告，用于保修、二手交易或产线抽检。

一句话：**给 VR 头显做一次「验屏」。**

## 当前状态

| 阶段 | 内容 | 状态 |
| --- | --- | --- |
| M0 | 工程骨架、CI、文档、官方模板跑通 | ✅ 已完成 |
| M1 | 首页导航 + 纯色 / 坏点 / 灰阶三项基础检测 | ⬜ 未开始 |
| M2 | 均匀性、渐变与色带、残影、单眼模式 | ⬜ 未开始 |
| M3 | 报告汇总与导出、多语言、Vibe Lab 上架 | ⬜ 未开始 |

**仓库现在只有骨架**：能构建、能装到设备、打开是一个空窗口。检测功能按 [docs/02-test-suite.md](docs/02-test-suite.md) 的顺序逐步实现。

## 名字

- 英文 **PixelLens**：一个用来「看像素」的镜片，简短、好念、商店里容易搜到。
- 中文 **像素镜**：与英文同构，`镜` 同时指「透镜」和「验看」。
- 包名 `com.mrniu.pixellens`。

备选（未采用）：`PanelProof`（更偏产线）、`MuraLens`（更偏屏厂术语，普通用户不认识 mura）。

## 技术栈

- **PICO Spatial SDK 6.3**（Gradle BOM `com.pico.spatial:bom:6.3.4`），官方 `planar` 模板形态：一个可缩放的 2D 窗口容器。
- **Kotlin + Compose**（Spatial UI），`minSdk 35 / targetSdk 35`，仅 `arm64-v8a`。
- **官方约定**：`Application` 里 `launch(::mainApp)`，窗口形态由 `AndroidManifest` 的 `pico.spatial.windowcontainer.*` meta-data 声明——保持与 `pico-cli project create` 生成的结构一致，方便后续升级模板。

## 目录

```
PixelLens/
├── app/                          # 唯一模块
│   └── src/main/java/com/mrniu/pixellens/
│       ├── Main.kt               # 应用根节点：WindowContainer → Theme → HomePage
│       ├── platform/             # 进程入口与 Activity（尽量不动）
│       └── content/              # 页面与检测画面
├── docs/                         # 产品定义、检测项、架构、环境、上架
├── gradle/libs.versions.toml     # 依赖版本唯一真源
└── .github/workflows/            # CI 与 tag 发布
```

## 快速开始

前置：Node.js ≥ 20、JDK 21、Android SDK（`platforms;android-35`）、设备已 `adb` 连通。

```bash
git clone https://github.com/MRNIU/PixelLens.git && cd PixelLens
./gradlew :app:assembleDebug
```

安装并在设备上启动：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.mrniu.pixellens/.platform.LaunchActivity
```

用官方 CLI 更省事（它会自动选设备、拉日志）：

```bash
pico-cli app install app/build/outputs/apk/debug/app-debug.apk --replace
pico-cli app launch com.mrniu.pixellens
pico-cli app logcat --package com.mrniu.pixellens
```

版本号改 `gradle.properties` 里的 `pixellens.versionCode` / `pixellens.versionName`。签名、发布流程见 [docs/05-publishing.md](docs/05-publishing.md)。

## 文档

| 文档 | 内容 |
| --- | --- |
| [docs/01-product.md](docs/01-product.md) | 目标用户、使用场景、与网页版屏幕检测的取舍 |
| [docs/02-test-suite.md](docs/02-test-suite.md) | 检测项清单、判定口径、实现顺序 |
| [docs/03-architecture.md](docs/03-architecture.md) | 模块划分、状态模型、渲染约束 |
| [docs/04-development.md](docs/04-development.md) | 环境、pico-cli 工作流、真机调试 |
| [docs/05-publishing.md](docs/05-publishing.md) | Vibe Lab 上架清单与注意事项 |
| [docs/06-roadmap.md](docs/06-roadmap.md) | 里程碑与待决问题 |

## 参与

见 [CONTRIBUTING.md](CONTRIBUTING.md) 与 [AGENTS.md](AGENTS.md)（后者是给 AI 协作者看的工程约定）。提交前请保证 `./gradlew :app:testDebugUnitTest :app:lintDebug` 通过。

## 许可

[MIT](LICENSE)
