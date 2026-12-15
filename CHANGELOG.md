# 更新记录

格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [SemVer](https://semver.org/lang/zh-CN/)。

## [Unreleased]

## [1.1.0] - 2026-12-15

### 变更

- 中英文隐私政策明确 PixelLens 像素镜的开发者和发行商为 NZHNB，补充联系方式、报告内容和本地数据保留期限。
- 开发与 CI 使用 Gradle 9.6.0、AGP 9.5.3、Kotlin 2.2.10 和 Build Tools 36.0.0。
- PH-03 的 16 档灰阶标签、PH-07 的解析力靶标和 VR-07 的四角目标移入可见视场。VR-08 增加内移角标，VR-09 补齐细网格帧。
- PH-10 在同一张 8-bit 纹理中并排显示左侧平滑灰度渐变与右侧 64 级台阶。PH-11 以等宽黑白条纹为参考，由用户记录看起来等亮的均匀灰块。
- PH-22 提示观察黑底白块 5 秒后手动切黑。PH-23 提示每档灰场观察 10 秒后手动翻帧。
- PH-25 显示应用帧率与帧间隔标准差。移动方块、滚动文字和帧节奏白条的轨迹限于动态面板内。补全 PH-26 局部调光的白块阵列、单白块与全白参考说明。
- VR-10 融合目标与 VR-11 瞳距标记在正方形面板上按眼绘制。VR-01/03/04 的单眼白场改用相机锚定 ECS 检测面上的逐眼材质，可从中央扫视到边缘（[#1](https://github.com/MRNIU/PixelLens/issues/1)）。
- 进入检测和翻帧后隐藏 HUD，手柄与面板拖动可直接翻帧。低头唤出 HUD。手柄导航、手势翻帧、滚动目录或报告、按钮点选和备注编辑会刷新 30 秒空闲计时。
- 单项抽检结果在同一进程中累计，重测替换该项，全量新一轮清空旧结果。报告可补观察备注，并显示标记帧、记录时间、提前结束原因和系统当前显示模式的分辨率与刷新率。长报告可滚动后用系统截图分屏保存。

### 验证

- 35 项单测通过，Lint 无错误。签名 APK 的版本为 `1.1.0 (2)`，证书与 1.0.0 一致。
- PICO 模拟器从 1.0.0 覆盖安装 1.1.0，完成双眼对齐检测，查看报告并返回目录。
- PICO B3110 在发版前验收了 VR-01 的两个单眼白场，左右眼切换正确，转头未见矩形黑边。

## [1.0.0] - 2026-12-13

### 新增

- 检测框架成型：`core/CheckCatalog.kt` 作为检测范围的唯一真源，目录页、导航、提示条与结果记录全部由它生成
- 帧描述 `FrameSpec`（纯色 / 图案 / 专用画面 / 双目）、会话状态 `SessionState`（纯函数）、结果模型 `CheckResult`
- 全屏渲染链路：相机锚定的 ECS 平面 + `UnlitMaterial`，纯色直接改材质颜色，图案经 Canvas 光栅化后贴图
- 2D 面板承载目录、控制条与报告；控制条检测时自动收起，低头唤出
- 交互重设计为 VR 优先：手柄光标与 `A`/`X` 快捷键、手势点选、视线注视、头部朝向四种方式汇入同一条 `NavCommand`
- 结果报告页：逐项结论、异常备注、设备型号与未检测项
- 工程文档补充 SDK API 速查与「新增一项检测」流程
- 中英双语界面，跟随系统语言；检测项、帧名与页面文案都成对提供
- 静态画面安全保护：目录页常驻烧屏警告，30 秒无操作自动停止检测或退出应用
- 目录页列表底部渐隐，修复末尾文字与卡片贴边被裁切的观感
- 面板高度改为 1200×720 dp，目录页与报告页底部留白加到 56 dp，修掉按钮与警告文字下沿被面板边缘吃掉的问题
- 文案里的检测项数量统一模糊为「数十项」，新增检测时不必再同步商店物料
- `B`/`Y` 改为直接读取手柄状态（Stage 会吞掉 `KEYCODE_BACK`），系统返回仍保留 `OnBackInvokedCallback` 兜底
- README 与仓库简介改为产品口吻
- 上一帧：`SessionState.previous()` 与「上一帧」按钮，首帧自动置灰；只在本项内回退
- 手柄扩展：左右摇杆横推翻帧（带回中重装，一次推到底只翻一帧）；`B`/`Y` 退回上一级
- 手势翻帧：在面板上左右拖动切换上一帧 / 下一帧
- 商店素材：`store/` 存放中英文文案与 HTML 排版源，`store-assets/` 输出图标、海报与详情图
- 全新分层启动图标（深色底 + 镜环 + 像素网格 + 红色缺陷点），经 `pico-cli project icon create` 生成 3D/SDF 资源
- 发布信息汇总 `store/RELEASE.md`，隐私政策 `store/PRIVACY.zh.md` / `PRIVACY.en.md`
- 1.0.0 发布签名密钥（PKCS12 / RSA 4096），本地 `keystore.properties` 与 CI 用的 Base64 密钥就位
- 新增检测项 PH-25「刷新率与抖动」：白条按每帧固定步长扫过，面板上给出实测帧率与抖动标准差，把「画面卡」和「面板拖影」区分开
- 新增检测项 PH-26「局部调光分区」：5×3 白块阵列、单个白块与全白参考三帧，观察分区背光的溢光、光晕与黑区表现
- 双目覆盖层改为按米指定尺寸的面板（`panelSize(3.6f, 3.6f, LengthUnit.Meters)`），覆盖范围由此前的约 46% 提升到约 74%，并改为把面板组件直接设在锚点实体上

### 变更

- **改用官方 `stage` 模板重新生成工程**：`DefaultStage` + `stage.style = 3`（Full 沉浸），画面可铺满整个视场，取代 planar 窗口容器
- 检测项扩到数十项（含可运行画面与结果报告），分基础画面、色彩亮度、缺陷均匀性、动态、VR 特有五组，新增单眼、双眼对齐、色差、畸变、甜点区、纱窗效应、融合压力、瞳距适配等 VR 专有项
- 删除临时的 `Checker.kt`、`SolidColorPanel.kt`、`SolidColorFrame.kt` 及其测试，逻辑并入 `AppState`、`FullFieldPlane` 与 `FrameSource`
- 删除 `docs/` 目录，工程知识并入 `AGENTS.md`，环境与发布流程并入 `CONTRIBUTING.md`
- 源文件版权头统一为 `Copyright The PixelLens Contributors`，LICENSE 持有人同步
- 提交规范要求 `Signed-off-by`，提交模板同步更新
- 测试要求简化：只测纯函数，不为每个检测项写用例；新增文案中英齐全检查
- 应用不写入任何持久化数据，关闭系统备份（`allowBackup="false"`），每次运行独立
- 配置 `pico-cli setup` 与 `project configure`，生成物纳入 gitignore

### 验证

- 2026-12-13：`testDebugUnitTest`、`lintDebug` 通过；PICO Space Pro 安装启动，目录页、检测控制条、纯色全屏画面经 `pico-cli capture screenshot --spatial` 确认
- 2026-12-13：中英文案、30 秒无操作回目录、目录页底部渐隐在真机复验
- 2026-12-13：手柄 `B`/`Y`、摇杆翻帧、`A`/`X` 真机人工确认
- 2026-12-13：release 包 `apksigner verify` 通过，版本 `1.0.0 (1)`，minSdk 35

## [0.1.0] - 骨架

### 新增

- 由 PICO 官方模板初始化的工程骨架（Spatial SDK 6.3.4），空窗口应用：`Main.kt` / `platform/` / `content/HomePage.kt`
- 版本号与包名集中到 `gradle.properties`
- 签名配置从 `keystore.properties` 读取
- CI：单测 + lint + debug 打包；`v*` tag 触发 release 打包并附 GitHub Release

### 验证

- 2026-12-12：`assembleDebug` 通过（JDK 21.0.13.1 + AGP 8.13.2 + SDK 35），APK 33 MB
- 2026-12-12：PICO Space Pro 安装并启动成功，窗口容器 `PixelLensMain` 创建于 2160×1280，无崩溃
