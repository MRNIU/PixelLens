// Copyright 2026 MRNIU

package com.mrniu.pixellens.content

import androidx.compose.runtime.Composable

/**
 * 首页占位。
 *
 * 骨架阶段刻意保持为空：先跑通「构建 → 安装 → 在 PICO Space Pro 上打开窗口」，
 * 再按 AGENTS.md 第 5 节的顺序逐个实现检测项。
 *
 * 计划中的入口结构（尚未实现）：
 *  - content/HomePage.kt          检测项列表 + 快速全屏检测入口
 *  - content/panel/               纯色、灰阶、渐变、棋盘格等面板级画面
 *  - content/report/              人工判定与结果汇总
 *  - core/                        检测项模型、状态机、报告导出
 */
@Composable
fun HomePage() {
    // TODO(v0.1): 渲染检测项网格
}
