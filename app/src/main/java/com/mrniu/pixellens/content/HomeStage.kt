// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content

import androidx.compose.runtime.Composable

/**
 * 检测场景的根节点。
 *
 * 整个检测都在一个 Full 沉浸的 Stage 里完成：没有窗口边框、没有真实环境透传，
 * 画面直接铺满双眼视场，这是能覆盖到面板边缘像素的前提。
 *
 * 骨架阶段刻意保持为空。检测项与结构见 AGENTS.md 第 5 节，按 PH-01 起的编号逐个实现。
 *
 * 规划中的结构（尚未实现）：
 *  - content/Checker.kt      检测项导航与结果记录
 *  - content/pattern/        纯色、灰阶、渐变、棋盘格等画面
 *  - content/vr/             VR 专用画面（单眼、双眼对齐、畸变、色差）
 *  - core/                   检测项定义、参数常量、结果模型（纯 Kotlin）
 */
@Composable
fun HomeStage() {
    // TODO(v0.1): 渲染检测项入口
}
