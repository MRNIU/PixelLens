// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrniu.pixellens.content.pattern.SolidColorPanel
import com.mrniu.pixellens.core.SolidColorFrame
import com.pico.spatial.core.ecs.AnchorComponent
import com.pico.spatial.core.ecs.AnchorEntity
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.anchor.AnchorTarget
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.controller.ControllerTrackingProvider
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow

/** 提示条停留时间。超时后隐藏，避免遮住正在检测的像素。 */
private const val HINT_VISIBLE_MILLIS = 2000L

/** 提示条挂在相机下方多远，单位米。 */
private val HINT_OFFSET = Vector3(0f, -0.36f, -1.0f)

private enum class Command { Next, MarkDefect }

/** 在 Compose 状态之外保存场景对象，避免把 ECS 实体塞进重组。 */
private class Holder<T> {
    var value: T? = null
}

/**
 * 检测项运行器：目前只有 PH-01 纯色循环，后续检测项按同样方式接进来。
 *
 * 手柄：A 下一帧（当前帧记为正常），X 标记当前帧异常并前进。
 * B / Y 是系统返回键，退出由系统处理，这里不拦截。
 */
@Composable
fun Checker() {
    val frames = SolidColorFrame.PH01

    var frameIndex by remember { mutableIntStateOf(0) }
    var failedFrames by remember { mutableStateOf(emptySet<Int>()) }
    var finished by remember { mutableStateOf(false) }
    var hintToken by remember { mutableIntStateOf(0) }

    val hintText = remember { mutableStateOf("") }
    val hintVisible = remember { mutableStateOf(true) }
    val colorHolder = remember { Holder<SolidColorPanel>() }
    val hintHolder = remember { Holder<Entity>() }

    val hintComponent = attachmentPanelComponent(size = panelSize(520.dp, 76.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black.copy(alpha = 0.82f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = hintText.value,
                color = Color.White,
                fontSize = 24.sp,
            )
        }
    }

    val commands = remember { MutableSharedFlow<Command>(extraBufferCapacity = 8) }

    fun advance() {
        if (finished) {
            frameIndex = 0
            failedFrames = emptySet()
            finished = false
        } else if (frameIndex == frames.lastIndex) {
            finished = true
        } else {
            frameIndex++
        }
        hintToken++
    }

    LaunchedEffect(commands) {
        commands.collect { command ->
            if (command == Command.MarkDefect && !finished) {
                failedFrames = failedFrames + frameIndex
            }
            advance()
        }
    }

    LaunchedEffect(frameIndex, finished, failedFrames) {
        hintText.value = when {
            finished && failedFrames.isEmpty() ->
                "PH-01 完成：${frames.size} 帧全部正常 · A 重新检测"

            finished ->
                "PH-01 完成：${failedFrames.size} 帧标记异常 · A 重新检测"

            else ->
                "PH-01 纯色 ${frameIndex + 1}/${frames.size} · ${frames[frameIndex].name}    " +
                    "A 下一帧 · X 标记异常"
        }
    }

    LaunchedEffect(hintToken) {
        hintVisible.value = true
        hintHolder.value?.enabled = true
        delay(HINT_VISIBLE_MILLIS)
        hintVisible.value = false
        hintHolder.value?.enabled = false
    }

    DisposableEffect(Unit) {
        val provider = ControllerTrackingProvider()
        provider.start()
        var lastA = false
        var lastX = false
        val listener = ControllerTrackingProvider.ControllerActionListener { action ->
            val a = action.right.aButtonPressed
            val x = action.left.xButtonPressed
            if (a && !lastA) commands.tryEmit(Command.Next)
            if (x && !lastX) commands.tryEmit(Command.MarkDefect)
            lastA = a
            lastX = x
        }
        provider.addControllerActionListener(listener)
        onDispose {
            provider.removeControllerActionListener(listener)
            provider.stop()
        }
    }

    LaunchedEffect(frameIndex) {
        colorHolder.value?.show(frames[frameIndex])
    }

    LaunchedEffect(hintVisible.value) {
        hintHolder.value?.enabled = hintVisible.value
    }

    SpatialView(modifier = Modifier.fillMaxSize()) { content, _ ->
        val panel = SolidColorPanel.create()
        panel.show(frames[frameIndex])
        content.addEntity(panel.root)
        colorHolder.value = panel

        val hintRoot = AnchorEntity(AnchorTarget.createCameraTarget()).apply {
            components.get<AnchorComponent>()?.apply {
                trackingMode = AnchorComponent.TrackingMode.CONTINUOUS
                positionOffset = HINT_OFFSET
                rotationOffset = Quat.identity()
            }
        }
        hintRoot.addChild(Entity().apply { components.set(hintComponent) })
        content.addEntity(hintRoot)
        hintHolder.value = hintRoot
    }

    DisposableEffect(Unit) {
        onDispose {
            colorHolder.value?.destroy()
            hintHolder.value?.destroy()
        }
    }
}
