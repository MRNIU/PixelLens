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

internal class ControllerInput {
    private val leftStick = ThumbstickStepper()
    private val rightStick = ThumbstickStepper()
    private var lastA = false
    private var lastB = false
    private var lastX = false
    private var lastY = false

    fun onSample(
        leftStickX: Float = 0f,
        rightStickX: Float = 0f,
        a: Boolean = false,
        b: Boolean = false,
        x: Boolean = false,
        y: Boolean = false,
    ): List<NavCommand> {
        // 即使另一输入优先，也要消耗这次按下或横推，避免下一次采样补发。
        val leftStep = leftStick.onStick(leftStickX)
        val rightStep = rightStick.onStick(rightStickX)
        val back = (b && !lastB) || (y && !lastY)
        val mark = x && !lastX
        val next = a && !lastA
        lastA = a
        lastB = b
        lastX = x
        lastY = y

        if (back) return listOf(NavCommand.Back)
        val step = if (next) NavCommand.Next else leftStep ?: rightStep
        return when {
            mark && step != null -> listOf(NavCommand.Mark, step)
            mark -> listOf(NavCommand.Mark)
            step != null -> listOf(step)
            else -> emptyList()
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
 * 回调在数据线程上。同一次采样的命令一起入队，主线程按列表顺序消费。
 */
@Composable
internal fun rememberControllerCommands(): SharedFlow<List<NavCommand>> {
    val commands = remember { MutableSharedFlow<List<NavCommand>>(extraBufferCapacity = 16) }

    DisposableEffect(Unit) {
        val provider = ControllerTrackingProvider()
        provider.start()
        val input = ControllerInput()
        val listener = ControllerTrackingProvider.ControllerActionListener { action ->
            val batch = input.onSample(
                leftStickX = action.left.thumbstickValue.x,
                rightStickX = action.right.thumbstickValue.x,
                a = action.right.aButtonPressed,
                b = action.right.bButtonPressed,
                x = action.left.xButtonPressed,
                y = action.left.yButtonPressed,
            )
            if (batch.isNotEmpty()) commands.tryEmit(batch)
        }
        provider.addControllerActionListener(listener)
        onDispose {
            provider.removeControllerActionListener(listener)
            provider.stop()
        }
    }

    return commands
}
