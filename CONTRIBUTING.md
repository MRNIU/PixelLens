# 贡献指南

## 开始之前

1. 读 [README.md](README.md) 了解项目，读 [docs/02-test-suite.md](docs/02-test-suite.md) 了解检测口径。
2. AI 协作者额外读 [AGENTS.md](AGENTS.md)——那里的约束是强制的。
3. 大改动（新增检测项之外的结构调整）先开 issue 讨论，不要直接提 PR。

## 开发流程

```bash
git checkout -b feat/panel-solid-color
# 改代码
./gradlew :app:testDebugUnitTest :app:lintDebug
./gradlew :app:assembleDebug
```

- 一个 PR 只做一件事。
- 涉及检测画面的改动，必须在真机上确认过，并在 PR 描述里写清「在 PICO Space Pro 上看到什么」。
- 新增检测项要同时更新 `docs/02-test-suite.md`，缺文档的 PR 不合。

## 提交信息

Conventional Commits，中文正文可以：

```
feat(panel): 增加纯色检测的 8 色循环
fix(input): 修复 B 键退出后仍停留在全屏的问题
docs(test-suite): 明确灰阶判定口径
```

类型：`feat` `fix` `docs` `test` `refactor` `chore` `ci`。

## 代码风格

- Kotlin official style，2 空格缩进，不提交格式化噪声。
- `core/` 不依赖 Android；`content/` 不写业务判断。
- 检测画面禁止主题着色、透明、圆角与动画。

## 报告问题

请附上：设备型号、系统版本、应用版本（`pico-cli app info com.mrniu.pixellens`）、复现步骤、以及 `pico-cli app logcat --package com.mrniu.pixellens` 的相关片段。

## 行为准则

参与本项目即表示同意 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。
