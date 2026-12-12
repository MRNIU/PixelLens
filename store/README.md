# 商店素材

这个目录只放**文本类**的商店资料和素材源文件；渲染出来的图片体积大、可重新生成，
放在仓库根目录的 `store-assets/`，已被 `.gitignore` 忽略。

## 目录

| 路径 | 用途 |
| --- | --- |
| `listing.zh.md` | 中文商店文案：名称、一句话介绍、版本介绍、完整简介 |
| `listing.en.md` | 英文商店文案（PICO 海外商店） |
| `RELEASE.md` | 发布信息汇总：包与版本、签名、设备兼容、后台字段、检查清单 |
| `PRIVACY.zh.md` / `PRIVACY.en.md` | 隐私政策，后台必填项 |
| `assets/*.html` | 海报和详情页的排版源文件，固定像素尺寸 |
| `assets/style.css` | 素材共用样式与品牌色 |
| `assets/render.sh` | 用无头 Chrome 重新渲染全部图片 |

## 生成

需要 macOS、Google Chrome。仓库根目录执行：

```bash
./store/assets/render.sh
```

输出到 `store-assets/`：图标 PNG、海报 JPG、详情页 JPG。

真机截图单独放在 `store-assets/screenshots/`，抓图与裁剪方法见 `RELEASE.md` 第六节。
它不参与上面的渲染脚本，需要时重新从设备抓。

## 规格对照

| 素材 | 文件 | 尺寸 | 格式 | 限制 |
| --- | --- | --- | --- | --- |
| 应用图标 | `icon-1024x1024.png` | 1024×1024 | PNG | ≤ 4 MB，与 APK 图标一致 |
| 宣传海报（宽） | `poster-wide-2560x1440.jpg` | 2560×1440 | JPG | ≤ 5 MB |
| 宣传海报（方） | `poster-square-1024x1024.jpg` | 1024×1024 | JPG | ≤ 5 MB |
| 详情页 01–06 | `detail-0N-2560x1440.jpg` | 2560×1440 | JPG | 每张 ≤ 5 MB |

图标直接复制 `app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png`，
所以换图标后必须重新执行一次渲染脚本，保证商店图标和 APK 内的一致。

## 关于检测项数量

文案和海报里统一写「数十项」，不写具体数字，避免每次加检测都要改一圈物料。
真源是 `core/CheckCatalog.kt`；需要精确数字时看那里的列表长度即可。
