// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import com.mrniu.pixellens.core.ExitReason

/**
 * 界面文案。
 *
 * 检测项本身的文案在 [com.mrniu.pixellens.core.CheckCatalog] 里，和检测定义写在一起；
 * 这里只放页面骨架和按钮。两种语言都实现同一个接口，编译器会盯着别漏字段。
 *
 * 跟随系统语言：`zh` 开头用中文，其余用英文（见 [forLanguage]）。
 */
internal interface Strings {

    /** BCP-47 主语言标签，解析 `CheckCatalog` 里的 [com.mrniu.pixellens.core.LocalizedText] 时用。 */
    val language: String

    // ---------------------------------------------------------------- 目录页
    val homeTitle: String
    val homeSubtitle: String
    val startAll: String
    val report: String
    fun frameCount(frames: Int): String
    val summaryPage: String
    val burnInWarning: String

    // ---------------------------------------------------------------- 检测控制条
    fun frameProgress(ordinal: Int, total: Int): String
    val previousFrame: String
    val nextFrame: String
    val finishCheck: String
    val markIssue: String
    val skipCheck: String
    val exitCheck: String
    fun markedFrames(count: Int): String
    val controllerHint: String

    // ---------------------------------------------------------------- 结果报告
    val reportTitle: String
    fun deviceLine(device: String, recorded: Int): String
    fun displayMode(resolution: String, rate: String): String
    fun recordedAt(time: String): String
    fun flaggedFrames(frames: String): String
    fun exitReason(reason: ExitReason): String
    val unknown: String
    val noteHint: String
    val screenshotHint: String
    val pass: String
    val fail: String
    val skipped: String
    val emptyResults: String
    fun notTested(ids: String): String
    val runAgain: String
    val backToMenu: String

    companion object {
        /** 按主语言标签取一套文案。新增语言在这里加分支。 */
        fun forLanguage(language: String): Strings =
            if (language.startsWith("zh")) Chinese else English
    }
}

private object Chinese : Strings {
    override val language = "zh"
    override val homeTitle = "PixelLens 像素镜"
    override val homeSubtitle = "数十项检测 · 视线或手柄光标点选 · 低头可随时唤出控制条"

    override val startAll = "全部检测"
    override val report = "结果报告"
    override fun frameCount(frames: Int) = "$frames 帧"
    override val summaryPage = "汇总页"
    override val burnInWarning =
        "静态画面长时间停留可能造成残影或烧屏。检测中 30 秒无操作会自动停止并回到目录。"

    override fun frameProgress(ordinal: Int, total: Int) = "第 $ordinal/$total 帧"
    override val previousFrame = "上一帧"
    override val nextFrame = "下一帧"
    override val finishCheck = "完成本项"
    override val markIssue = "标记异常"
    override val skipCheck = "跳过本项"
    override val exitCheck = "退出"
    override fun markedFrames(count: Int) = "已标记 $count 帧"
    override val controllerHint =
        "手柄：摇杆左右翻帧 · A 下一帧 · X 标记 · B/Y 返回　手势：在面板上左右拖动翻帧"

    override val reportTitle = "检测报告"
    override fun deviceLine(device: String, recorded: Int) = "$device · $recorded 项已记录"
    override fun displayMode(resolution: String, rate: String) =
        "Android 默认显示器当前模式 · 分辨率 $resolution · 刷新率 $rate"
    override fun recordedAt(time: String) = "记录时间 $time"
    override fun flaggedFrames(frames: String) = "异常帧：$frames"
    override fun exitReason(reason: ExitReason) = when (reason) {
        ExitReason.EARLY_EXIT -> "检测中途退出"
        ExitReason.IDLE_TIMEOUT -> "无操作超时退出"
        ExitReason.RENDER_FAILED -> "检测画面加载失败，本项未完成"
    }
    override val unknown = "未知"
    override val noteHint = "填写备注（选填）"
    override val screenshotHint = "系统截图保存当前可见内容。滚动列表可分段截图。"
    override val pass = "通过"
    override val fail = "异常"
    override val skipped = "跳过"
    override val emptyResults = "还没有任何结果。回到目录选一项，或点「全部检测」。"
    override fun notTested(ids: String) = "未检测：$ids"
    override val runAgain = "再测一次"
    override val backToMenu = "回到目录"
}

private object English : Strings {
    override val language = "en"
    override val homeTitle = "PixelLens"
    override val homeSubtitle =
        "Dozens of checks · point with gaze or controller · look down to show the toolbar"

    override val startAll = "Run all"
    override val report = "Report"
    override fun frameCount(frames: Int) = if (frames == 1) "1 frame" else "$frames frames"
    override val summaryPage = "Summary"
    override val burnInWarning =
        "A static image left on screen too long can cause image retention or burn-in. " +
            "After 30 seconds without input, PixelLens stops and returns to the menu."

    override fun frameProgress(ordinal: Int, total: Int) = "Frame $ordinal/$total"
    override val previousFrame = "Previous"
    override val nextFrame = "Next frame"
    override val finishCheck = "Finish"
    override val markIssue = "Mark issue"
    override val skipCheck = "Skip"
    override val exitCheck = "Exit"
    override fun markedFrames(count: Int) = "$count marked"
    override val controllerHint =
        "Controller: stick left/right frames · A next · X mark · B/Y back　Hands: drag left/right"

    override val reportTitle = "Test Report"
    override fun deviceLine(device: String, recorded: Int) = "$device · $recorded checks recorded"
    override fun displayMode(resolution: String, rate: String) =
        "Android default display mode · Resolution $resolution · Refresh rate $rate"
    override fun recordedAt(time: String) = "Recorded $time"
    override fun flaggedFrames(frames: String) = "Marked frames: $frames"
    override fun exitReason(reason: ExitReason) = when (reason) {
        ExitReason.EARLY_EXIT -> "Check ended early"
        ExitReason.IDLE_TIMEOUT -> "Check ended after inactivity"
        ExitReason.RENDER_FAILED -> "Test image could not load; check incomplete"
    }
    override val unknown = "Unknown"
    override val noteHint = "Add a note (optional)"
    override val screenshotHint = "System screenshots capture the visible results. Scroll to capture the rest."
    override val pass = "Pass"
    override val fail = "Issue"
    override val skipped = "Skipped"
    override val emptyResults = "No results yet. Pick a check from the menu, or run all."
    override fun notTested(ids: String) = "Not tested: $ids"
    override val runAgain = "Run again"
    override val backToMenu = "Back to menu"
}

/** 当前系统的语言标签，例如 `zh`、`zh-CN`、`en-US`。 */
@Composable
internal fun systemLanguage(): String =
    LocalConfiguration.current.locales[0]?.language ?: "zh"

/** 当前文案。根节点提供，页面直接取用。 */
internal val LocalStrings = staticCompositionLocalOf<Strings> { Chinese }
