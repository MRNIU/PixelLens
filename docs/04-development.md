# 开发环境与工作流

## 前置

| 工具 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 21 | Gradle 8.13 / AGP 8.13 要求 |
| Android SDK | `platforms;android-35` | `compileSdk` / `targetSdk` 都是 35 |
| Node.js | ≥ 20 | 仅 `pico-cli` 需要 |
| `pico-cli` | 1.x | `npm i -g @picoxr/pico-cli` |
| `adb` | 任意近期版本 | 调试与安装 |

**当前机器状态**：`pico-cli 1.0.0`、`adb`、Node 26 已装；**没有 JDK、没有 Android SDK**，`pico-cli setup` 尚未执行（region 未配置）。第一次真正构建前必须先补齐这两项：

```bash
pico-cli setup --agent-tool claude-code --region cn --yes --format json
```

`setup` 会安装 JDK、PICO 插件与知识库，写入用户级状态，需要本人确认后执行。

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

截图（用于验收画面是否真的全屏、是否被透明层干扰）：

```bash
adb exec-out screencap -p > /tmp/pixellens.png
```

> 注意：系统截图通常只抓单眼或窗口，**不能代替人眼判断**，仅用于确认布局。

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
