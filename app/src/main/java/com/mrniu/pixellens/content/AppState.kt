// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mrniu.pixellens.content.pattern.FullFieldPlane
import com.mrniu.pixellens.core.NavCommand
import com.mrniu.pixellens.core.SessionState
import com.mrniu.pixellens.core.advance
import com.mrniu.pixellens.core.mark
import com.mrniu.pixellens.core.previous
import com.mrniu.pixellens.core.quit
import com.mrniu.pixellens.core.restart
import com.mrniu.pixellens.core.skip

/** 应用只有三页：目录、检测、报告。 */
internal enum class Page {
    HOME,
    CHECK,
    REPORT,
}

/**
 * 应用的共享状态。
 *
 * 只放「页面需要看到」的东西；ECS 对象（检测面）放在 [plane] 里，但它不参与 Compose 状态比较，
 * 避免把原生资源塞进重组。
 *
 * 所有状态变换都走 [apply]，页面按钮和手柄快捷键调用同一个入口，行为不会分叉。
 */
internal class AppState {
    var page by mutableStateOf(Page.HOME)
        private set

    var session by mutableStateOf(SessionState.fullRun())
        private set

    /** 控制条是否可见。检测画面本身必须干净，所以默认只停留几秒。 */
    var hudVisible by mutableStateOf(true)
        private set

    /** 每次要求显示控制条就 +1，用来重启自动隐藏计时。 */
    var hudToken by mutableIntStateOf(0)
        private set

    var plane: FullFieldPlane? = null

    /** 最近一次用户操作的时刻。超时判断只看它，不看头部有没有在动。 */
    var lastInputMillis by mutableLongStateOf(System.currentTimeMillis())
        private set

    private var lookingDown = false

    fun startAll() {
        session = SessionState.fullRun()
        page = Page.CHECK
        reveal()
    }

    fun open(checkId: String) {
        session = SessionState.single(checkId)
        page = Page.CHECK
        reveal()
    }

    fun goReport() {
        page = Page.REPORT
        hudVisible = false
    }

    fun goHome() {
        page = Page.HOME
        hudVisible = false
    }

    fun reveal() {
        hudVisible = true
        hudToken++
        lastInputMillis = System.currentTimeMillis()
    }

    /**
     * 无操作超时。
     *
     * 检测页停在静态画面上会让面板留下残影，所以超时后直接停止这次检测并回到目录；
     * 报告页回目录；已经在目录页则返回 false，由调用方决定退出应用。
     */
    fun onIdleTimeout(): Boolean {
        val now = System.currentTimeMillis()
        lastInputMillis = now
        return when (page) {
            Page.CHECK -> {
                session = session.quit(now)
                page = Page.HOME
                hudVisible = false
                true
            }

            Page.REPORT -> {
                page = Page.HOME
                hudVisible = false
                true
            }

            Page.HOME -> false
        }
    }

    /** 计时到了就收起控制条。检测画面本身不该被任何东西挡着。 */
    fun concealHud() {
        if (page == Page.CHECK) hudVisible = false
    }

    /**
     * 运行一条命令。
     *
     * 页面判断集中在最后：只要检测页跑完就自动进报告页，按钮和手柄都不会漏掉这个跳转。
     */
    fun apply(command: NavCommand) {
        val now = System.currentTimeMillis()
        lastInputMillis = now
        when (command) {
            NavCommand.Next -> if (page == Page.CHECK) session = session.advance(now)
            NavCommand.Previous -> if (page == Page.CHECK) session = session.previous()
            NavCommand.Mark -> if (page == Page.CHECK) session = session.mark()
            NavCommand.Skip -> if (page == Page.CHECK) session = session.skip(now)
            NavCommand.Restart -> {
                session = session.restart()
                page = Page.CHECK
            }

            NavCommand.StartAll -> {
                session = SessionState.fullRun()
                page = Page.CHECK
            }

            is NavCommand.Open -> {
                session = SessionState.single(command.checkId)
                page = Page.CHECK
            }

            NavCommand.Back -> when (page) {
                Page.CHECK -> {
                    session = session.quit(now)
                    page = Page.HOME
                }

                Page.REPORT -> page = Page.HOME
                Page.HOME -> Unit
            }
        }

        if (page == Page.CHECK && session.finished) page = Page.REPORT
        if (page == Page.CHECK) reveal() else hudVisible = false
    }

    /**
     * 头显前向的 Y 分量，-1 是正下方。
     *
     * 低头是「显示控制条」的通用入口：不需要手柄，不需要权限，戴着头显就能用。
     * 只在进入低头状态的那一帧触发，避免持续低头时反复重置计时。
     */
    fun onHeadForward(forwardY: Float) {
        val down = forwardY < LOOK_DOWN_THRESHOLD
        if (down && !lookingDown && page == Page.CHECK) reveal()
        lookingDown = down
    }

    private companion object {
        /** 约 -20°。再低一点才触发，正常看画面边缘不会误触。 */
        const val LOOK_DOWN_THRESHOLD = -0.34f
    }
}
