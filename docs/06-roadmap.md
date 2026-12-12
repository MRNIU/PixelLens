# 路线图

## M0 · 骨架（当前）

- [x] 用 `pico-cli project create --template planar` 生成官方结构，改为 `PixelLens`
- [x] 版本号、包名集中到 `gradle.properties`
- [x] 签名配置支持 `keystore.properties`，CI 可从 secrets 还原
- [x] CI：单测 + lint + assembleDebug；tag 触发 release
- [x] 产品、检测项、架构、环境、上架文档
- [x] 本机补齐 JDK 21 + Android SDK，跑通第一次 `assembleDebug`（2026-12-12，BUILD SUCCESSFUL）
- [x] 真机打开空窗口确认形态：容器 `PixelLensMain` 创建于 2160×1280，Compose 初始化正常，无崩溃
- [ ] `pico-cli setup` 与 `project configure`（需要先装 Claude Code CLI；不影响构建）

## M1 · 最小可用（3 项检测）

- [ ] `core/` 引入 `CheckSpec` / `FrameSpec` / `Verdict` 模型与步骤状态机（带单测）
- [ ] 首页：检测项网格 + 进度 + 开始全部
- [ ] P-01 纯色循环（8 色）
- [ ] P-02 坏点定位网格
- [ ] P-03 灰阶阶梯（16 级 + 单级全屏）
- [ ] 全屏时隐藏标题栏/材质背景/系统 UI
- [ ] 手柄按键映射（A 下一步 / B 退出）

## M2 · 完整体检

- [ ] P-04 均匀性灰场
- [ ] P-05 渐变与色带
- [ ] P-06 残影（先确认刷新率读取方式）
- [ ] P-07 单眼模式（先确认分眼渲染 API）
- [ ] 结论记录与备注输入（VR 键盘）

## M3 · 报告与上架

- [ ] P-08 报告汇总页
- [ ] 系统截图引导（一键跳到截图入口）
- [ ] 中英双语文案
- [ ] 图标与截图素材
- [ ] Vibe Lab 首次提交

## 之后（未承诺）

- 报告导出为 PNG / JSON（需要存储权限或系统分享）
- 检测项自定义（用户自己选哪几项）
- 记录历史：同一台设备多次检测对比

## 待决问题

| 问题 | 影响 | 备注 |
| --- | --- | --- |
| Spatial SDK 的分眼渲染能力如何调用 | P-07 能否实现 | 需查 6.3 文档或示例 |
| 能否读取当前刷新率 | P-06 的判定说明 | 可能需要系统 API 或 SDK 能力 |
| 检测画面全屏时如何隐藏窗口标题栏 | 体验基础 | manifest 只给初始值，运行时需 API |
| Vibe Lab 对工具类应用的要求 | 上架 | 见 05-publishing.md |
