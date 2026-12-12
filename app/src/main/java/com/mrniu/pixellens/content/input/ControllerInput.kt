// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import com.mrniu.pixellens.core.NavCommand
import com.pico.spatial.tracking.controller.ControllerTrackingProvider
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * 手柄快捷键。
 *
 * 只做「翻帧」和「标记」两件事，其余操作交给画面上的按钮——这样没有手柄的用户也能走完全流程，
 * 手柄只是快一点。回调在数据线程上，统一转成 [NavCommand] 再回到主线程消费。
 *
 * `B` / `Y` 被系统当作返回键，这里不拦截；返回由页面自己的退出按钮和系统返回共同处理。
 */
@Composable
internal fun rememberControllerCommands(): SharedFlow<NavCommand> {
    val commands = remember { MutableSharedFlow<NavCommand>(extraBufferCapacity = 16) }

    DisposableEffect(Unit) {
        val provider = ControllerTrackingProvider()
        provider.start()
        var lastA = false
        var lastX = false
        val listener = ControllerTrackingProvider.ControllerActionListener { action ->
            val a = action.right.aButtonPressed
            val x = action.left.xButtonPressed
            // 只在按下的那一帧发事件，避免按住时连续翻帧。
            if (a && !lastA) commands.tryEmit(NavCommand.Next)
            if (x && !lastX) commands.tryEmit(NavCommand.Mark)
            lastA = a
            lastX = x
        }
        provider.addControllerActionListener(listener)
        onDispose {
            provider.removeControllerActionListener(listener)
            provider.stop()
        }
    }

    return commands
}
