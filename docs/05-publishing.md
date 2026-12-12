# 发布到 PICO Vibe Lab

> **状态：待核对。** 本文写的是发布前必须准备好的东西和流程骨架；PICO 后台的字段名称与审核细则会变，**以开发者后台实际页面为准**，本文件里的「待确认」项在首次提交时补齐。

## 渠道认知

- PICO 应用分 PICO Store（正式商店）与 **Vibe Lab**（面向开发者/实验性内容的分发渠道）。设备上已预装 Vibe Lab 客户端（`com.picovr.vibelab`）。
- 本项目定位为**工具类实验应用**，走 Vibe Lab 更合适：审核链路短、不要求完整的商业素材、适合小体量工具。
- 上架需要 PICO 开发者账号，并完成实名/资质认证（个人账号即可，具体门槛以后台为准）。

## 发布前必须齐备的材料

| 类别 | 要求 | 本仓库位置 |
| --- | --- | --- |
| 安装包 | 已签名的 **release APK**（非 debug） | `:app:assembleRelease` 产物 |
| 应用图标 | 512×512 正方形 PNG，无圆角、无透明边 | 待制作 |
| 应用内图标 | 使用 Spatial 图标规范（3D/SDF 图层） | `app/src/main/res/` 现为模板占位 |
| 截图 | 至少 3 张，建议 16:9，展示首页/检测中/报告页 | 待制作 |
| 简介 | 一句话 + 100 字以内说明，中英各一份 | 见下方草稿 |
| 权限说明 | 本应用**不需要**任何危险权限 | — |
| 隐私说明 | 不收集、不上传任何数据；无网络行为 | 待撰写 |
| 版本说明 | `versionCode` / `versionName` 与 `gradle.properties` 一致 | ✅ |
| 支持方式 | 邮箱或 GitHub Issues 链接 | 待确认 |

## 商店文案草稿

**中文（一句话）**：用一套全屏可复现的画面，检测你的 PICO 头显屏幕有没有坏点、色带和亮度不均。

**中文（详情）**：
PixelLens（像素镜）把显示器验屏搬到 VR 里。纯色、灰阶、渐变、均匀性、残影、单眼对比共 8 项检测，全部为全屏画面，逐项记录结论并汇总成报告。适合新机开箱验机、二手交易取证、多设备抽检。不收集任何数据，不需要网络权限。

**English（one-liner）**：A full-screen display test suite for your PICO headset — dead pixels, banding, and uniformity, checked one screen at a time.

## 签名

发布包必须用**固定密钥**签名，且密钥不能进仓库：

1. 生成密钥（只做一次，妥善备份；丢了就无法覆盖更新）：

```bash
keytool -genkeypair -v -keystore keystore/pixellens-release.jks \
  -alias pixellens -keyalg RSA -keysize 2048 -validity 10000
```

2. 在仓库根目录创建 `keystore.properties`（已 gitignore）：

```properties
storeFile=keystore/pixellens-release.jks
storePassword=***
keyAlias=pixellens
keyPassword=***
```

3. 构建：

```bash
./gradlew :app:assembleRelease
```

产物在 `app/build/outputs/apk/release/app-release.apk`。没有 `keystore.properties` 时 Gradle 仍能产出未签名包，**不能用于提交**。

4. CI 发布：`.github/workflows/release.yml` 从 secrets 还原密钥后打包，`v*` tag 触发。需要配置：

| Secret | 内容 |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | `base64 -i keystore/pixellens-release.jks \| pbcopy` |
| `KEYSTORE_PASSWORD` | keystore 口令 |
| `KEY_ALIAS` | `pixellens` |
| `KEY_PASSWORD` | key 口令 |

## 提交流程（骨架）

1. 本地 `assembleRelease`，在真机安装验证：`pico-cli app install app/build/outputs/apk/release/app-release.apk --replace`。
2. 登录 PICO 开发者平台，创建应用，选择 **Vibe Lab** 分发渠道。
3. 填写包名 `com.mrniu.pixellens`、版本号、分类（工具 / 效率）。
4. 上传 APK、图标、截图、文案、隐私说明。
5. 提交审核，按反馈修改并重新上传（每次都要 +`versionCode`）。

## 版本号规则

- `versionCode`：单调递增整数，每次提交商店都要 +1，即使只是改文案。
- `versionName`：语义化 `0.1.0` / `0.2.0` / `1.0.0`；`0.x` 表示 Vibe Lab 阶段，`1.0.0` 再考虑进 Store。

## 上线检查清单

- [ ] release APK 已用固定密钥签名
- [ ] 真机安装后无崩溃，`pico-cli app watch-crash` 无异常
- [ ] 所有检测项可进入、可退出，返回键不会卡死
- [ ] 应用图标不是官方模板占位图
- [ ] 截图与实际界面一致（不能是设计稿）
- [ ] 隐私说明写明：不联网、不采集
- [ ] `versionCode` 比上一版大
- [ ] `CHANGELOG.md` 已更新

## 待确认（首次提交时补齐）

- Vibe Lab 是否接受纯工具类应用，是否有最低功能量要求。
- 是否强制要求英文文案 / 海外区上架。
- Spatial 应用在 Vibe Lab 是否有额外的窗口形态或性能要求。
- 审核周期与拒绝后的重提规则。
