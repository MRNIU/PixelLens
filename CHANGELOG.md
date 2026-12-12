# 更新记录

格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [SemVer](https://semver.org/lang/zh-CN/)。

## [Unreleased]

### 新增

- 由 PICO 官方 `planar` 模板初始化的工程骨架（Spatial SDK 6.3.4）
- 文档体系：产品定义、检测项清单、架构、开发环境、上架清单、路线图
- CI：单测 + lint + debug 打包；`v*` tag 触发 release 打包并附 GitHub Release

## [0.1.0] - 骨架

### 新增

- 空窗口应用：`Main.kt` / `platform/` / `content/HomePage.kt`
- 版本号与包名集中到 `gradle.properties`
- 签名配置从 `keystore.properties` 读取

### 验证

- 2026-12-12：`assembleDebug` 通过（JDK 21.0.13.1 + AGP 8.13.2 + SDK 35），APK 33 MB
- 2026-12-12：PICO Space Pro 安装并启动成功，窗口容器 `PixelLensMain` 创建于 2160×1280，无崩溃
