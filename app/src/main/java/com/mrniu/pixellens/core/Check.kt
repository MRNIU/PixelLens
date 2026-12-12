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

/**
 * 一项检测的结果。
 *
 * @property checkId 检测编号，与 AGENTS.md 第 5 节目录一致，例如 PH-01。
 * @property verdict 用户给出的结论。
 * @property note 用户看到的异常，例如“右上角一颗常亮白点”；没有异常时为空。
 * @property timestampMillis 结论产生的时刻，报告里用来还原检测顺序。
 */
data class CheckResult(
    val checkId: String,
    val verdict: Verdict,
    val note: String = "",
    val timestampMillis: Long = 0L,
)
