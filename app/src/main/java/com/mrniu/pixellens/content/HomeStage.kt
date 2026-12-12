// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content

import androidx.compose.runtime.Composable

/**
 * 检测场景的根节点。
 *
 * 整个检测都在一个 Full 沉浸的 Stage 里完成：没有窗口边框、没有真实环境透传，
 * 画面直接铺满双眼视场，这是能覆盖到面板边缘像素的前提。
 *
 * 检测项按 AGENTS.md 第 5 节的编号逐个实现，目前只有 PH-01 纯色循环。
 */
@Composable
fun HomeStage() {
    Checker()
}
