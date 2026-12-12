<!-- Copyright 2026 MRNIU -->

# 贡献指南

工程约定、检测口径、架构约束见 [AGENTS.md](AGENTS.md)。本文只管「怎么把环境跑起来、怎么提交」。

## 环境

| 工具 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 21 | AGP 8.13 / Gradle 8.13 要求 |
| Android SDK | `platforms;android-35`、`build-tools;35.0.0`、`platform-tools` | `compileSdk` / `targetSdk` 都是 35 |
| `pico-cli` | 1.x（`npm i -g @picoxr/pico-cli`） | 可选，用于设备管理与环境自检 |
| `adb` | 任意近期版本 | 安装与调试 |

本机（macOS / Apple Silicon）的实际安装位置：

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export ANDROID_HOME=/opt/homebrew/share/android-commandlinetools
```

`local.properties` 里的 `sdk.dir` 指向同一个 SDK 目录，不需要写进仓库。

SDK 组件用 `sdkmanager` 装：

```bash
sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"
```

下载被网络截断时（`Error reading Zip content`、`SSL unexpected eof`）直接重跑同一条命令，通常第二次就过。

`pico-cli setup` 与 `pico-cli project configure` 属于可选项，只影响 AI 辅助与知识库，**不影响构建**：

```bash
pico-cli setup --agent-tool claude-code --region cn --yes --format json
pico-cli project configure --platform spatial --project "$PWD" --workspace-root "$PWD" --agent-tool claude-code --yes --format json
```

setup 要求 PATH 上有 `claude` CLI；没有会直接失败并提示，不需要反复重试。configure 会往仓库里写 `.claude/skills/` 与 `.pico-env.json`，两者都已在 `.gitignore` 中。

## 构建与验证

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

装到设备并启动：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.mrniu.pixellens/.platform.LaunchActivity
```

或者用 `pico-cli`：

```bash
pico-cli app install app/build/outputs/apk/debug/app-debug.apk --replace
pico-cli app launch com.mrniu.pixellens
pico-cli app logcat --package com.mrniu.pixellens
```

### 验证的边界

- `adb shell screencap` **抓不到 Spatial 画面**，只会得到几十字节的空图。Spatial 内容渲染在独立合成层，别把空截图当成渲染失败的证据。
- 要截 Spatial 画面，用 `pico-cli capture screenshot --spatial --size 4160x2176 --out shot.png`。`--size` 必填，用物理分辨率才能看出边缘像素有没有被覆盖。
- 确认 Stage 是否起来，看日志：`adb logcat -d | grep -iE "stage|handleContainerStateChanged" | tail -5`。应能看到 `stageStyle=3, immersion=100`。
- 需要读实时 ECS 树时，`pico-cli scene-inspector` 要求应用声明 `android.permission.INTERNET`。这个权限只在调试时临时加到 `app/src/debug/AndroidManifest.xml`，用完删掉，不要提交。
- 涉及画面的改动，最终必须在真机上用眼睛确认。
- 报告结果时给出实际命令与输出；失败就写失败，没跑的检查就写没跑。

## 分支与提交

- 分支：`feat/…`、`fix/…`、`docs/…`、`chore/…`。
- 提交信息用 Conventional Commits，中文正文：

```text
feat(panel): 增加纯色检测的八色循环
fix(input): 修复 B 键退出后仍停留在全屏的问题
```

允许的 type：`feat` `fix` `refactor` `perf` `test` `docs` `build` `ci` `chore` `style` `revert`。
破坏性变更加 `!`：`feat(core)!: ...`。

**每个提交都必须带 `Signed-off-by`**，用 `git commit -s` 自动追加：

```text
Signed-off-by: Niu Zhihong <zhihong@nzhnb.com>
```

仓库已配置 commit 模板（`.gitmessage`）：

```bash
git config commit.template .gitmessage
```

一个提交只做一件事。改版本号或发布行为时同步更新 `CHANGELOG.md`。

## 新增检测项

交付标准见 [AGENTS.md 第 5 节](AGENTS.md#5-检测项口径)：模型、渲染、单测、口径文档四样齐了才算完成。

## 签名与发布

发布包必须用固定密钥签名，密钥不能进仓库。1.0.0 的密钥已经生成并验证过
（PKCS12 / RSA 4096 / 有效期 10000 天，别名 `pixellens`），放在 `keystore/` 目录，
该目录与仓库根目录的 `keystore.properties` 都已被 gitignore。

**密钥丢了就再也发不了更新**：请把 `keystore/` 复制到至少两个离线位置。重新生成只适用于
还没发布过的包名，命令：

```bash
keytool -genkeypair -v -keystore keystore/pixellens-release.jks \
  -storetype PKCS12 -alias pixellens -keyalg RSA -keysize 4096 -validity 10000
```

仓库根目录创建 `keystore.properties`（已 gitignore）：

```properties
storeFile=keystore/pixellens-release.jks
storePassword=***
keyAlias=pixellens
keyPassword=***
```

```bash
./gradlew :app:assembleRelease
```

产物在 `app/build/outputs/apk/release/app-release.apk`。没有 `keystore.properties` 时产出的是未签名包，**不能对外分发**。

CI 发布（`.github/workflows/release.yml`）在 `v*` tag 时从 secrets 还原密钥并打包，需要的 secrets：

| Secret | 内容 |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | `base64 -i keystore/pixellens-release.jks` |
| `KEYSTORE_PASSWORD` | keystore 口令 |
| `KEY_ALIAS` | `pixellens` |
| `KEY_PASSWORD` | key 口令 |

提交审核要填的字段、素材与检查清单见 [store/RELEASE.md](store/RELEASE.md)。

## 报告问题

请附上设备型号、系统版本、应用版本（`pico-cli app info com.mrniu.pixellens`）、复现步骤，以及 `pico-cli app logcat --package com.mrniu.pixellens` 的相关片段。

参与本项目即表示同意 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。
