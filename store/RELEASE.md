# PixelLens 1.0.0 发布信息

PICO 开发者后台（发布管理 → 创建应用 / 提交审核）要填的每一项，这里都有可直接复制的内容，
以及容易卡住的地方。素材文件在仓库根目录的 `store-assets/`（被 gitignore，跑一次
`./store/assets/render.sh` 即可重新生成）。

## 一、包与版本

| 项 | 值 |
| --- | --- |
| 包名 | `com.mrniu.pixellens` |
| 版本名 | `1.0.0` |
| 版本号 | `1` |
| 应用名 | `PixelLens 像素镜` |
| 安装包 | `app/build/outputs/apk/release/app-release.apk`（签名后约 27 MB；成品另存为 `store-assets/PixelLens-1.0.0-release.apk`） |
| minSdkVersion | 35 |
| targetSdkVersion | 35 |
| 应用类型 | **Native**（不是 Unity / WebXR / 模拟器包） |
| 权限 | 仅 AndroidX 应用私有广播接收器权限（`signature`），无网络或敏感用户权限 |

版本号集中在 `gradle.properties`（`pixellens.versionCode` / `pixellens.versionName`），
改完重新打包。首次发布版本号不填也不拦，但**后续每个版本的 versionCode 必须大于上一个**，
所以发布时就按 `1` 起步，以后逐次 +1。

## 二、设备兼容（提交前务必核对）

`minSdkVersion = 35` 对应 PICO OS 6。后台如果要求选择兼容设备，**只能勾选 PICO OS 6 的机型
（当前是 PICO Space Pro）**；勾选 PICO 4 / PICO 4 Ultra / Neo3 这类旧系统机型会与 APK 声明不符，
审核会以「声明兼容但无法安装」驳回。

若以后要覆盖旧机型，需要把 `minSdk` 降到 34（含 PICO 4 Ultra）或 29（含 PICO 4 / Neo3），
并回退 Spatial SDK 中依赖 OS 6 的 API——这是一个独立工程，不在 1.0.0 的范围内。

## 三、签名

已经生成好并验证过：

- 密钥库：`keystore/pixellens-release.jks`（PKCS12，RSA 4096，有效期 10000 天，别名 `pixellens`）
- 本地配置：仓库根目录 `keystore.properties`（已被 gitignore）
- CI 用 Base64：`keystore/ANDROID_KEYSTORE_BASE64.txt`
- 证书 SHA-256：`43:1E:87:0A:34:52:33:71:C7:65:D5:8A:B9:92:81:5C:A0:93:63:FA:6F:5F:C2:52:31:D3:6D:16:D4:B7:CE:93`

**这两个文件目录都不能提交、不能丢。** 首次提审不做签名校验，但之后每次更新都必须用同一张
证书签名，否则后台会拒收；密钥丢了，这个包名就再也发不了更新。请把整个 `keystore/` 目录
复制到至少两个离线位置（密码管理器、加密 U 盘）。

### 自动化（GitHub Actions）

`.github/workflows/release.yml` 已经接好，只需在仓库
Settings → Secrets and variables → Actions 里加四个 Secret：

| Secret | 值来源 |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | `keystore/ANDROID_KEYSTORE_BASE64.txt` 的全部内容（一行） |
| `KEYSTORE_PASSWORD` | `keystore.properties` 的 `storePassword` |
| `KEY_ALIAS` | `pixellens` |
| `KEY_PASSWORD` | `keystore.properties` 的 `keyPassword` |

之后推一个 `v1.0.0` 的 tag（或在 Actions 页面手动触发），工作流会还原密钥、`assembleRelease`、
用 `apksigner` 校验签名，并把 APK 作为 Release 产物挂出来。本地打包不需要这些 Secret，
读的是 `keystore.properties`。

核对后台登记的指纹与 APK 是否一致：

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

## 四、商店字段

文案的完整版在 `store/listing.zh.md`（国内）和 `store/listing.en.md`（海外），逐段复制即可。
要点与实际限制：

| 字段 | 限制 | 本应用填写 |
| --- | --- | --- |
| 应用名称 | ≤ 50 字符 | `PixelLens 像素镜` |
| 一句话介绍 | ≤ 60 字符 | `为 PICO 头显打造的屏幕检测工具：数十项画面逐帧排查坏点、色偏、拖影与双目差异。`（42 字符） |
| 版本介绍 | ≤ 8000 字符 | `store/listing.zh.md` 的「版本介绍」整段 |
| 完整简介 | ≤ 8000 字符 | `store/listing.zh.md` 的「完整简介」整段 |
| 应用分类 | 单选 | 工具 / Utilities（若无「工具」，选最接近的生产力类，不要选游戏） |
| 年龄分级 | 问卷 | 无用户生成内容、无社交、无付费、无广告 → 最低年龄档 |
| 隐私政策 | 必填 URL | 见下一节 |
| 应用图标 | 1024×1024 PNG，2–3 层 | APK 内已内置分层图标，后台通常自动读取；如需手动上传用 `store-assets/icon-1024x1024.png` |
| 应用截图 | 4–7 张，2560×1440，每张 ≤ 5 MB | 用真机截取的界面截图，见第六节 |
| 宣传图 | 1024×1024 与 2560×1440 | `store-assets/poster-square-1024x1024.jpg`、`poster-wide-2560x1440.jpg` |
| 详情图（可选长图） | 2560×1440，≤ 5 MB | `store-assets/detail-01..06-2560x1440.jpg` |

注意：一句话介绍后台按**平台审核口径 60 字符**限制，不是早期文档里的 180；写超了会被表单截断。
仓库里的两份文案已经按 60 字符校准。

## 五、隐私政策

合并后的 APK 清单仅声明并使用 `com.mrniu.pixellens.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`，
用于保护动态注册的广播接收器。应用不申请 `android.permission.INTERNET` 或敏感用户权限。商店隐私政策有中英两版。

- 中文：`store/PRIVACY.zh.md`
- 英文：`store/PRIVACY.en.md`

后台要的是一个**可公开访问的 URL**。二选一：

1. 直接用 GitHub 的渲染页面（最快）：
   `https://github.com/MRNIU/PixelLens/blob/main/store/PRIVACY.zh.md`
2. 用 GitHub Pages 托管成正式页面（更像产品，建议长期用这个）：
   仓库 Settings → Pages → Source 选 `main` / `/docs`，或新建 `docs/` 放一份 HTML。
   当前仓库没有 Pages 配置，需要时再开。

提交前用浏览器打开确认能匿名访问（未登录窗口），并且语言与提交的商店区域一致。

## 六、截图

要求 4–7 张、2560×1440、每张 ≤ 5 MB，且必须是**应用真实运行界面**（宣传海报不能顶替）。
已经用 PICO Space Pro 抓好四张，放在 `store-assets/screenshots/`（生成物，不入库）：

| 文件 | 内容 |
| --- | --- |
| `screenshot-01-menu.png` | 目录页，数十项检测分组 |
| `screenshot-02-gradient.png` | 渐变检测画面（全屏铺满） |
| `screenshot-03-binocular.png` | 双眼对齐，含检测信息卡与控制条 |
| `screenshot-04-report.png` | 现有素材显示设备型号、通过 0 项、异常 0 项、跳过 1 项，以及 VR-02 的记录和未检测清单。报告页改版后需按待发布版本重新截取。 |

抓图时用 5120×2880 的 spatial 截屏，再按内容边界裁成 2560×1440，避免面板外的大片黑边：

```bash
pico-cli capture screenshot --spatial --size 5120x2880 --replace --out /tmp/shot.png
ffmpeg -i /tmp/shot.png -vf "crop=2667:1500:919:668,scale=2560:1440:flags=lanczos" out.png
```

注意两点：

- 应用有 30 秒空闲保护，目录页停留过久会自动退出。抓图要和 `pico-cli interact` 点击放在同一条脚本里，
  几秒内完成；截图时若跳到桌面，就是保护已经触发，重新启动再抓。
- 目录页和报告页按上面的 `crop` 参数裁；全屏检测画面本来就铺满，直接 `scale=2560:1440` 即可。

## 七、提交前检查清单

- [ ] `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease` 全绿
- [ ] `apksigner verify` 通过，证书指纹与后台登记一致
- [ ] 真机安装 release 包，走完一轮检测、回到目录、退出
- [ ] 后台应用名/图标/版本号与 APK 内一致（后台会比对）
- [ ] 兼容设备只勾 PICO OS 6 机型
- [ ] 一句话介绍 ≤ 60 字符，复制后确认没被截断
- [ ] 隐私政策 URL 匿名可打开
- [ ] 截图 4–7 张、2560×1440、每张 ≤ 5 MB
- [ ] 宣传图与图标尺寸、格式、体积符合要求
- [ ] `keystore/` 已离线备份，GitHub Secrets 已配置

## 八、发版流程

1. 改 `gradle.properties` 的版本号（如 `1.0.1` / `2`）
2. 更新 `CHANGELOG.md` 与 `store/listing.*.md` 的版本介绍
3. 提交并打 tag：`git tag v1.0.1 && git push origin v1.0.1`
4. 从 Actions 产物或本地 `assembleRelease` 取签名 APK
5. 后台上传、填写字段、提交审核
