# 开发环境与工作流

## 前置

| 工具 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 21 | Gradle 8.13 / AGP 8.13 要求 |
| Android SDK | `platforms;android-35` | `compileSdk` / `targetSdk` 都是 35 |
| Node.js | ≥ 20 | 仅 `pico-cli` 需要 |
| `pico-cli` | 1.x | `npm i -g @picoxr/pico-cli` |
| `adb` | 任意近期版本 | 调试与安装 |

**当前机器状态（2026-12-12 实测）**：

| 项 | 状态 |
| --- | --- |
| `pico-cli` | ✅ 1.0.0 |
| JDK | ✅ 21.0.13.1，`/opt/homebrew/opt/openjdk@21`（`brew install openjdk@21`） |
| Android SDK | ✅ `/opt/homebrew/share/android-commandlinetools`（platforms/android-35、build-tools/35.0.0、platform-tools） |
| `local.properties` | ✅ 已指向上面的 SDK 目录（不入库） |
| `pico-cli setup` | ⚠️ 未完成：Agent 插件环节要求 PATH 上有 `claude` CLI，本机只有桌面端 Claude，没有该命令 |
| `pico-cli project configure` | ⚠️ 未执行（依赖 setup） |

构建前导出的环境变量（当前 shell 里需要）：

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export ANDROID_HOME=/opt/homebrew/share/android-commandlinetools
```

SDK 组件用 `sdkmanager` 安装；`brew install --cask android-commandlinetools` 的下载曾因网络截断失败，重试 `sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"` 才装齐。若再遇到 `Error reading Zip content`，直接重跑同一命令。

Agent 插件可以先不装——**构建和调试不依赖它**，只影响 `pico-cli` 的知识库与 AI 辅助功能。要补的话，先装 Claude Code CLI 再执行：

```bash
pico-cli setup --agent-tool claude-code --region cn --yes --format json
```

## 设备

- 型号：PICO Space Pro（`ro.product.model=B3110`，`ro.product.device=swan`）
- 系统：Android 16（API 36）
- 面板：物理分辨率 4160×2176，密度 320 dpi，`arm64-v8a`
- 设备上预装 `com.picovr.vibelab`（Vibe Lab 客户端）

连接检查：

```bash
adb devices -l
pico-cli device list --format json
```

## 日常循环

```bash
./gradlew :app:assembleDebug
pico-cli app install app/build/outputs/apk/debug/app-debug.apk --replace
pico-cli app launch com.mrniu.pixellens
pico-cli app logcat --package com.mrniu.pixellens
```

没有 `pico-cli` 时用 `adb` 等价命令：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.mrniu.pixellens/.platform.LaunchActivity
adb logcat -s PixelLens:V AndroidRuntime:E
```

截图（用于确认布局）：

```bash
adb exec-out screencap -p > /tmp/pixellens.png
```

> 实测结论：`screencap` **抓不到 Spatial 窗口内容**，只会得到几十字节的空图。Spatial 应用渲染在独立的合成层里，不是普通 Activity 的 surface。验收只能靠人眼、`dumpsys` 和日志——别把「截图是空的」当成渲染失败的证据。

确认窗口容器是否真的起来：

```bash
adb logcat -d | grep "handleContainerStateChanged" | tail -3
```

正常会看到 `name=PixelLensMain ... size(2160, 1280, 1280) spatialApp=true`（1080×640 dp 在 320 dpi 下是 2 倍像素）。

## 项目脚手架

`pico-cli` 的官方生成命令（本仓库就是由它初始化后改名的）：

```bash
pico-cli project create --sdk-type spatial --template planar \
  --name PixelLens --package com.mrniu.pixellens --dir .
```

改名时需要成对修改的地方：

1. `settings.gradle.kts` 的 `rootProject.name`
2. `app/build.gradle.kts` 的 `namespace` 与 `applicationId`
3. `app/src/main/java/com/mrniu/pixellens/` 目录层级
4. `AndroidManifest.xml` 的 `android:theme`（`@style/Theme.PixelLens`）
5. `res/values*/themes.xml` 的 style 名
6. `res/values/strings.xml` 的 `app_name`

## 环境自检

```bash
pico-cli doctor --project "$PWD" --platform spatial --format json
pico-cli project detect --project "$PWD" --format json
```

`project detect` 应识别出 `platform: spatial`、BOM `com.pico.spatial:6.3.4`。识别不到说明 Gradle 文件被改坏了。

单元测试命名：`core` 里每个检测项一个 `XxxCheckTest`，用 Given/When/Then 三段式中文描述，例如 `when 进入第三步 then 页面索引为 2`。
