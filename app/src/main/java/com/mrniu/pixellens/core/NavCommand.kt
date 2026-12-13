// Copyright The PixelLens Contributors

package com.mrniu.pixellens.core

/**
 * 用户意图。
 *
 * 输入层只产生这个类型，页面层只消费这个类型——手柄、手势、眼动、按钮点击都归一到同一组命令。
 * 新增一种输入方式时不用改页面逻辑；新增一个页面动作时不用改每一种输入。
 */
sealed interface NavCommand {
    /** 下一帧；最后一帧时结束当前检测项。 */
    data object Next : NavCommand

    /** 上一帧；已经是本项第一帧时不动。 */
    data object Previous : NavCommand

    /** 把当前帧记为异常，不前进。 */
    data object Mark : NavCommand

    /** 跳过当前检测项。 */
    data object Skip : NavCommand

    /** 返回上一层。 */
    data object Back : NavCommand

    data object Report : NavCommand

    /** 用户在目录或报告中滚动了列表。 */
    data object ScrollList : NavCommand

    data class Note(val checkId: String, val note: String) : NavCommand

    /** 从头开始整轮检测。 */
    data object Restart : NavCommand

    /** 从目录里只跑某一项。 */
    data class Open(val checkId: String) : NavCommand

    /** 从第一项开始跑完整目录。 */
    data object StartAll : NavCommand
}
