// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mrniu.pixellens.core.ExitReason
import com.mrniu.pixellens.core.NavCommand
import com.mrniu.pixellens.core.SessionState
import com.mrniu.pixellens.core.advance
import com.mrniu.pixellens.core.mark
import com.mrniu.pixellens.core.previous
import com.mrniu.pixellens.core.quit
import com.mrniu.pixellens.core.restart
import com.mrniu.pixellens.core.skip
import com.mrniu.pixellens.core.withNote

internal enum class Page { HOME, CHECK, REPORT }

internal class AppState(private val exitApp: () -> Unit) {
    var page by mutableStateOf(Page.HOME)
        private set
    var session by mutableStateOf(SessionState.fullRun())
        private set
    var hudVisible by mutableStateOf(false)
        private set
    var hudToken by mutableIntStateOf(0)
        private set
    var lastInputMillis = SystemClock.elapsedRealtime()
        private set

    // 用户可能在后台绘制纹理期间继续按键，标记或结束一帧前要等对应的画面提交。
    var frameGeneration by mutableLongStateOf(0)
        private set
    private var submittedGeneration = -1L
    private var headGestureArmed = false

    fun frameSubmitted(generation: Long) {
        if (generation == frameGeneration) submittedGeneration = generation
    }

    fun onFrameFailure(generation: Long) {
        if (page != Page.CHECK || generation != frameGeneration) return
        session = session.quit(System.currentTimeMillis(), ExitReason.RENDER_FAILED)
        page = Page.REPORT
        hudVisible = false
        frameGeneration++
    }

    fun onIdleTimeout() {
        lastInputMillis = SystemClock.elapsedRealtime()
        when (page) {
            Page.CHECK -> {
                frameGeneration++
                session = session.quit(System.currentTimeMillis(), ExitReason.IDLE_TIMEOUT)
                page = Page.HOME
            }
            Page.REPORT -> page = Page.HOME
            Page.HOME -> exitApp()
        }
        hudVisible = false
    }

    fun concealHud() {
        hudVisible = false
    }

    fun apply(command: NavCommand) {
        lastInputMillis = SystemClock.elapsedRealtime()
        val previousPage = page
        val previousId = session.currentId
        val previousIndex = session.frameIndex
        val ready = page == Page.CHECK && submittedGeneration == frameGeneration
        val timestamp = System.currentTimeMillis()
        when (command) {
            NavCommand.Next -> if (ready) session = session.advance(timestamp)
            NavCommand.Previous -> if (ready) session = session.previous()
            NavCommand.Mark -> if (ready) session = session.mark()
            NavCommand.Skip -> if (page == Page.CHECK) session = session.skip(timestamp)
            NavCommand.Restart -> {
                session = session.restart()
                page = Page.CHECK
            }
            NavCommand.StartAll -> {
                session = SessionState.fullRun()
                page = Page.CHECK
            }
            is NavCommand.Open -> {
                session = SessionState.single(command.checkId, session.results)
                page = Page.CHECK
            }
            NavCommand.Report -> page = Page.REPORT
            NavCommand.ScrollList -> Unit
            is NavCommand.Note -> if (page == Page.REPORT) session = session.withNote(command.checkId, command.note)
            NavCommand.Back -> when (page) {
                Page.CHECK -> {
                    session = session.quit(timestamp)
                    page = Page.HOME
                }
                Page.REPORT -> page = Page.HOME
                Page.HOME -> exitApp()
            }
        }

        if (page == Page.CHECK && session.finished) page = Page.REPORT
        if (page != previousPage || session.currentId != previousId || session.frameIndex != previousIndex) {
            frameGeneration++
            hudVisible = false
            headGestureArmed = false
        }
    }

    /** 低头仅唤出控制条，轻微摆动不会延长静态画面的停留时间。 */
    fun onHeadForward(forwardY: Float) {
        if (page != Page.CHECK) return
        if (forwardY > -0.26f) headGestureArmed = true
        if (headGestureArmed && forwardY < -0.34f) {
            headGestureArmed = false
            hudVisible = true
            hudToken++
        }
    }
}
