# 更新记录

格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [SemVer](https://semver.org/lang/zh-CN/)。

## [Unreleased]

### 变更

- **改用官方 `stage` 模板重新生成工程**：`DefaultStage` + `stage.style = 3`（Full 沉浸），画面可铺满整个视场，取代 planar 窗口容器
- 检测项从 8 项扩到 30+ 项，分基础画面、色彩亮度、缺陷均匀性、动态、VR 特有五组，新增单眼、双眼对齐、色差、畸变、甜点区、纱窗效应、融合压力、瞳距适配等 VR 专有项
- README 改为面向用户的产品说明，开发计划与技术细节移出
- 删除 `docs/` 目录，工程知识并入 `AGENTS.md`，环境与发布流程并入 `CONTRIBUTING.md`
- 源文件版权头统一为 `Copyright The PixelLens Contributors`，LICENSE 持有人同步
- 提交规范要求 `Signed-off-by`，提交模板同步更新
- 测试要求简化：只测纯函数，不为每个检测项写用例
- 配置 `pico-cli setup` 与 `project configure`，生成物纳入 gitignore

## [0.1.0] - 骨架

### 新增

- 由 PICO 官方 `planar` 模板初始化的工程骨架（Spatial SDK 6.3.4）
- CI：单测 + lint + debug 打包；`v*` tag 触发 release 打包并附 GitHub Release

## [0.1.0] - 骨架

### 新增

- 空窗口应用：`Main.kt` / `platform/` / `content/HomePage.kt`
- 版本号与包名集中到 `gradle.properties`
- 签名配置从 `keystore.properties` 读取

### 验证

- 2026-12-12：`assembleDebug` 通过（JDK 21.0.13.1 + AGP 8.13.2 + SDK 35），APK 33 MB
- 2026-12-12：PICO Space Pro 安装并启动成功，窗口容器 `PixelLensMain` 创建于 2160×1280，无崩溃
