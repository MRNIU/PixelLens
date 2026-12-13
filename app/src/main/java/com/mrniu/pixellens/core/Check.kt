// Copyright The PixelLens Contributors

package com.mrniu.pixellens.core

/**
 * 一项检测的结论。
 *
 * [SKIPPED] 表示用户没有给出判断就离开了。报告里单独列出，不算通过。
 */
enum class Verdict {
    PASS,
    FAIL,
    SKIPPED,
}

enum class ExitReason {
    EARLY_EXIT,
    IDLE_TIMEOUT,
    RENDER_FAILED,
}

/**
 * 一项检测的结果。
 *
 * @property checkId 检测编号，与 AGENTS.md 第 5 节目录一致，例如 PH-01。
 * @property verdict 用户给出的结论。
 * @property note 用户自己的观察，未填写时为空。
 * @property timestampMillis 结论产生的时刻，报告里用来还原检测顺序。
 * @property markedFrames 用户标记的画面下标，从 0 开始。
 * @property exitReason 提前结束整次运行的原因，正常完成或只跳过一项时为空。
 */
data class CheckResult(
    val checkId: String,
    val verdict: Verdict,
    val note: String = "",
    val timestampMillis: Long = 0L,
    val markedFrames: Set<Int> = emptySet(),
    val exitReason: ExitReason? = null,
)
