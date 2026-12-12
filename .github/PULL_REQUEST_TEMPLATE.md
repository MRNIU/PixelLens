## 做了什么

<!-- 一段话说明改动。 -->

## 为什么

<!-- 解决的问题或达成的目标。相关 issue：Fixes #123 -->

## 怎么验证的

- [ ] `./gradlew :app:testDebugUnitTest` 通过
- [ ] `./gradlew :app:lintDebug` 通过
- [ ] `./gradlew :app:assembleDebug` 通过
- [ ] 真机验证（PICO Space Pro）

真机观察结果：

<!-- 例如：进入纯色检测后画面填满窗口，无标题栏残留；按 B 可返回首页。 -->

## 检查项

- [ ] 提交信息包含 `Signed-off-by`（`git commit -s`）
- [ ] 涉及检测画面的改动，没有使用主题色、透明度、圆角或动画
- [ ] `core/` 未引入 Android 依赖
- [ ] 新增检测项已更新 `AGENTS.md` 第 5 节的检测项口径
- [ ] 版本号变更已同步 `CHANGELOG.md`
- [ ] 没有提交密钥、`local.properties`、`.pico-env.json`
