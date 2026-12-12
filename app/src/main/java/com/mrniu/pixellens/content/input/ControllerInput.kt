// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import com.mrniu.pixellens.core.NavCommand
import com.pico.spatial.tracking.controller.ControllerTrackingProvider
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.abs

/**
 * 摇杆翻帧。
 *
 * 推过 [threshold] 发一次命令，之后必须回到 [rearm] 以内才能再发——这样一次推到底只翻一帧，
 * 不会因为摇杆在阈值附近抖动而连翻好几帧。两帧之间是整屏闪变，宁可多推一次，也不要翻过头。
 */
internal class ThumbstickStepper(
    private val threshold: Float = 0.65f,
    private val rearm: Float = 0.3f,
) {
    private var armed = true

    /** @return 要发出的命令；没推够、还没回中或输入无效时返回 null。 */
    fun onStick(x: Float): NavCommand? {
        if (x.isNaN()) return null
        if (abs(x) < rearm) armed = true
        if (!armed) return null
        return when {
            x >= threshold -> {
                armed = false
                NavCommand.Next
            }

            x <= -threshold -> {
                armed = false
                NavCommand.Previous
            }

            else -> null
        }
    }
}

/**
 * 手柄快捷键。
 *
 * 左右摇杆横推翻帧，右手 `A` 下一帧，左手 `X` 标记异常，`B` / `Y` 退回上一级。
 *
 * Stage 运行时会吞掉 `KEYCODE_BACK`（实测到不了 Activity 的 `OnBackInvokedCallback`），
 * 所以 `B` / `Y` 这里直接读按键状态，而不是等系统转成返回事件。
 *
 * 回调在数据线程上，统一转成 [NavCommand] 再回到主线程消费。
 */
@Composable
internal fun rememberControllerCommands(): SharedFlow<NavCommand> {
    val commands = remember { MutableSharedFlow<NavCommand>(extraBufferCapacity = 16) }

    DisposableEffect(Unit) {
        val provider = ControllerTrackingProvider()
        provider.start()
        val leftStick = ThumbstickStepper()
        val rightStick = ThumbstickStepper()
        var lastA = false
        var lastX = false
        var lastB = false
        var lastY = false
        val listener = ControllerTrackingProvider.ControllerActionListener { action ->
            // 两只手柄都更新状态：只用一只时，另一只的「已回中」不会把状态卡死。
            val stick = leftStick.onStick(action.left.thumbstickValue.x)
                ?: rightStick.onStick(action.right.thumbstickValue.x)
            stick?.let { commands.tryEmit(it) }

            val a = action.right.aButtonPressed
            val b = action.right.bButtonPressed
            val x = action.left.xButtonPressed
            val y = action.left.yButtonPressed
            // 只在按下的那一帧发事件，避免按住时连续翻帧或连退好几级。
            if (a && !lastA) commands.tryEmit(NavCommand.Next)
            if (x && !lastX) commands.tryEmit(NavCommand.Mark)
            if ((b && !lastB) || (y && !lastY)) commands.tryEmit(NavCommand.Back)
            lastA = a
            lastB = b
            lastX = x
            lastY = y
        }
        provider.addControllerActionListener(listener)
        onDispose {
            provider.removeControllerActionListener(listener)
            provider.stop()
        }
    }

    return commands
}
