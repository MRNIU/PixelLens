# 商店素材

这个目录只放**文本类**的商店资料和素材源文件；渲染出来的图片体积大、可重新生成，
放在仓库根目录的 `store-assets/`，已被 `.gitignore` 忽略。

## 目录

| 路径 | 用途 |
| --- | --- |
| `listing.zh.md` | 中文商店文案：名称、一句话介绍、版本介绍、完整简介 |
| `listing.en.md` | 英文商店文案（PICO 海外商店） |
| `assets/*.html` | 海报和详情页的排版源文件，固定像素尺寸 |
| `assets/style.css` | 素材共用样式与品牌色 |
| `assets/render.sh` | 用无头 Chrome 重新渲染全部图片 |

## 生成

需要 macOS、Google Chrome。仓库根目录执行：

```bash
./store/assets/render.sh
```

输出到 `store-assets/`：图标 PNG、海报 JPG、详情页 JPG。

## 规格对照

| 素材 | 文件 | 尺寸 | 格式 | 限制 |
| --- | --- | --- | --- | --- |
| 应用图标 | `icon-1024x1024.png` | 1024×1024 | PNG | ≤ 4 MB，与 APK 图标一致 |
| 宣传海报（宽） | `poster-wide-2560x1440.jpg` | 2560×1440 | JPG | ≤ 5 MB |
| 宣传海报（方） | `poster-square-1024x1024.jpg` | 1024×1024 | JPG | ≤ 5 MB |
| 详情页 01–06 | `detail-0N-2560x1440.jpg` | 2560×1440 | JPG | 每张 ≤ 5 MB |

图标直接复制 `app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png`，
所以换图标后必须重新执行一次渲染脚本，保证商店图标和 APK 内的一致。

## 海报里的数字

页面上的「36 项检测」以 `CheckCatalog` 为准：36 项定义里包含汇总页（R-01），
其中 35 项有可运行的画面。改检测清单时，记得同步 `listing.*.md` 和
`assets/poster-wide.html` 的统计数字。
