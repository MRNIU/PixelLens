// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrniu.pixellens.content.ui.ActionRow
import com.mrniu.pixellens.content.ui.Palette
import com.mrniu.pixellens.content.ui.PillButton
import com.mrniu.pixellens.content.ui.PillTone
import com.mrniu.pixellens.core.NavCommand
import com.pico.spatial.ui.design.Text

/**
 * 检测页的控制条。
 *
 * 检测画面本身必须是干净的，所以控制条只在刚进入和刚操作完的几秒内出现；
 * 用户低头、或被手柄触发时会重新出现（见 [AppState.onHeadForward] 和 `HomeStage`）。
 *
 * 所有操作都同时有按钮：没有手柄的用户一样能走完整个流程。
 */
@Composable
internal fun CheckHud(app: AppState) {
    val session = app.session
    val spec = session.current ?: return
    val frame = session.frame

    Box(modifier = Modifier.fillMaxSize()) {
        InfoCard(
            modifier = Modifier.align(Alignment.TopStart).padding(28.dp),
            app = app,
        )

        ControlBar(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp),
            app = app,
            spec = spec.id,
            frame = frame?.label ?: "—",
            frameOrdinal = session.frameOrdinal,
            frameCount = session.frameCount,
            marked = session.markedFrames.size,
        )
    }
}

@Composable
private fun InfoCard(modifier: Modifier, app: AppState) {
    val session = app.session
    val spec = session.current ?: return
    val objective = session.frame?.let { frame ->
        when (frame) {
            is com.mrniu.pixellens.core.FrameSpec.Solid -> "纯色 ${frame.label}"
            is com.mrniu.pixellens.core.FrameSpec.Pattern -> frame.spec::class.simpleName ?: frame.label
            is com.mrniu.pixellens.core.FrameSpec.Custom -> frame.label
            is com.mrniu.pixellens.core.FrameSpec.Stereo -> frame.label
        }
    } ?: ""

    Column(
        modifier = modifier
            .widthIn(max = 720.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Palette.background)
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "${spec.id}  ${spec.title}   ${session.progressOrdinal}/${session.ids.size}",
            color = Palette.text,
            fontSize = 22.sp,
        )
        Text(
            text = "第 ${session.frameOrdinal}/${session.frameCount} 帧 · $objective",
            color = Palette.secondary,
            fontSize = 17.sp,
        )
        Text(text = spec.purpose, color = Palette.secondary, fontSize = 16.sp)
    }
}

@Composable
private fun ControlBar(
    modifier: Modifier,
    app: AppState,
    spec: String,
    frame: String,
    frameOrdinal: Int,
    frameCount: Int,
    marked: Int,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(Palette.background)
            .padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "$spec · $frame", color = Palette.text, fontSize = 18.sp)
            Text(text = "$frameOrdinal/$frameCount", color = Palette.secondary, fontSize = 17.sp)
            if (marked > 0) {
                Text(text = "已标记 $marked 帧", color = Palette.fail, fontSize = 17.sp)
            }
        }
        ActionRow {
            PillButton(
                text = if (frameOrdinal >= frameCount) "完成本项" else "下一帧",
                onClick = { app.apply(NavCommand.Next) },
                tone = PillTone.PRIMARY,
            )
            PillButton(
                text = "标记异常",
                onClick = { app.apply(NavCommand.Mark) },
                tone = PillTone.DANGER,
            )
            PillButton("跳过本项", { app.apply(NavCommand.Skip) })
            PillButton("退出", { app.apply(NavCommand.Back) })
        }
        Text(
            text = "手柄：A 下一帧 · X 标记异常 · 触控板/扳机可直接点按钮",
            color = Palette.secondary,
            fontSize = 15.sp,
        )
    }
}
