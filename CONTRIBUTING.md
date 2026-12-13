<!-- Copyright 2026 MRNIU -->

# 贡献指南

工程约定、检测口径、架构约束见 [AGENTS.md](AGENTS.md)。本文只管「怎么把环境跑起来、怎么提交」。

## 环境

| 工具 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 21 | 工程与 CI 使用 Gradle 9.6.0、AGP 9.5.3 |
| Android SDK | `platforms;android-35`、`build-tools;36.0.0`、`platform-tools` | `compileSdk` / `targetSdk` 都是 35 |
| `pico-cli` | 1.x（`npm i -g @picoxr/pico-cli`） | 可选，用于设备管理与环境自检 |
| `adb` | 任意近期版本 | 安装与调试 |

本机（macOS / Apple Silicon）的实际安装位置：

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export ANDROID_HOME="$HOME/Library/Android/sdk"
```

`local.properties` 里的 `sdk.dir` 指向同一个 SDK 目录，不需要写进仓库。

SDK 组件用 `sdkmanager` 装：

```bash
sdkmanager "platform-tools" "platforms;android-35" "build-tools;36.0.0"
```

下载被网络截断时（`Error reading Zip content`、`SSL unexpected eof`）直接重跑同一条命令，通常第二次就过。

`pico-cli setup` 与 `pico-cli project configure` 属于可选项，只影响 AI 辅助与知识库，**不影响构建**：

```bash
pico-cli setup --agent-tool claude-code --region cn --yes --format json
pico-cli project configure --platform spatial --project "$PWD" --workspace-root "$PWD" --agent-tool claude-code --yes --format json
```

setup 要求 PATH 上有 `claude` CLI；没有会直接失败并提示，不需要反复重试。configure 会往仓库里写 `.claude/skills/` 与 `.pico-env.json`，两者都已在 `.gitignore` 中。

## 在 Android Studio 使用 PICO Emulator

本机工程和 Android Studio 使用同一 SDK 根目录 `~/Library/Android/sdk/`。PICO 6.3 的模拟器和系统镜像位于 `~/Library/PICO/sdk/6.3/emulator/`。下面的命令在 macOS 终端运行。

```bash
ADB="$HOME/Library/Android/sdk/platform-tools/adb"
PICO_BUNDLE="$HOME/Library/PICO/sdk/6.3/emulator"
AVD=PixelLens_PICO_6_3
export PATH="$(dirname "$ADB"):$PATH"

pico-cli emulator doctor
pico-cli emulator list --managed-only
# 仅在列表中还没有这个名字时创建。--location 限定使用已安装的镜像。
pico-cli emulator create --avd "$AVD" --location "$PICO_BUNDLE"
pico-cli emulator start --avd "$AVD" --location "$PICO_BUNDLE"
```

PICO AVD 位于 `~/.pico/avd/`，普通手机 AVD 位于 `~/.android/avd/`。本机的 `pico-cli 1.0.0` 创建成功，但启动时报 `No installed version matches '6.3.0'. Available versions: 6.3.1.`。遇到这条错误时，直接用 CLI 自带的 Primer 按已安装版本启动刚创建的 AVD：

```bash
PRIMER_JAR="$(npm root -g)/@picoxr/pico-cli/vendor/primer-cli/primer-cli-all.jar"
"$JAVA_HOME/bin/java" -jar "$PRIMER_JAR" --no-banner emulator start \
  --location "$HOME/Library/PICO/sdk" --version 6.3.1 -- "$AVD"
```

用 `pico-cli emulator status --format json` 查看运行实例的 adb serial。下面以本次的 `emulator-5554` 为例。与真机同时连接时，先核对 AVD 名称，再用同一 serial 执行后续命令。

```bash
SERIAL=emulator-5554
"$ADB" -s "$SERIAL" emu avd name                     # PixelLens_PICO_6_3
"$ADB" -s "$SERIAL" get-state                       # device
"$ADB" -s "$SERIAL" shell getprop sys.boot_completed # 1 表示开机完成
```

从仓库根目录运行 `open -a "Android Studio" "$PWD"` 打开工程。已有 PICO Spatial Plugin 时，也可以通过 **View → Tool Windows → PICO** 打开设备面板，在已有 PICO 模拟器行点击 **Start**。通过 CLI 启动的实例上线后，Studio 和终端会通过本机同一个 adb server 发现它。

仅检查设备连接时，可在 Studio 欢迎页打开 **More Actions → Virtual Device Manager**。本机显示名为 **Pico swan_arm64**，类型为 **Virtual**，开机后显示 **Android 16.0 | arm64**、API **36**。需要部署时，在工程工具栏选择 **app** 运行配置，再从目标设备菜单选择该模拟器，点击 **Run** 或 **Debug**。[Android Studio 运行指南](https://developer.android.com/studio/run)

## 重编单眼遮罩材质

修改 `spatial/eye-mask/Sources/Scenes/EyeMask.usda` 后，用本机 PICO Spatial Editor 编译材质，再更新 APK 的资产。临时目录存放编辑器缓存和编译记录。

```bash
mask_build=$(mktemp -d)
cp -R spatial/eye-mask "$mask_build/source"
pico-cli editor pack --project "$mask_build/source/EyeMask.spatialproject" \
  --workspace-root "$mask_build" --bundle-name eye-mask \
  --output-path "$mask_build/out/eye-mask.bundle" --sidecar-dir "$mask_build/out" &&
  cp "$mask_build/out/eye-mask.bundle" app/src/main/assets/eye-mask.bundle
```

## 构建与验证

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

装到设备并启动（`SERIAL` 设为预期模拟器或真机的实际 serial）：

```bash
adb -s "$SERIAL" install -r app/build/outputs/apk/debug/app-debug.apk
adb -s "$SERIAL" shell am start -n com.mrniu.pixellens/.platform.LaunchActivity
```

或者用 `pico-cli`：

```bash
pico-cli app install app/build/outputs/apk/debug/app-debug.apk --replace --device "$SERIAL"
pico-cli app launch com.mrniu.pixellens --device "$SERIAL"
pico-cli app logcat --package com.mrniu.pixellens --device "$SERIAL"
```

### 验证的边界

- `adb shell screencap` **抓不到 Spatial 画面**，只会得到几十字节的空图。Spatial 内容渲染在独立合成层，别把空截图当成渲染失败的证据。
- 要截 Spatial 画面，用 `pico-cli capture screenshot --device "$SERIAL" --spatial --size 4160x2176 --out shot.png`。`--size` 必填，用物理分辨率才能看出边缘像素有没有被覆盖。
- 确认 Stage 是否起来，看日志：`adb -s "$SERIAL" logcat -d | grep -iE "stage|handleContainerStateChanged" | tail -5`。应能看到 `stageStyle=3, immersion=100`。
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
