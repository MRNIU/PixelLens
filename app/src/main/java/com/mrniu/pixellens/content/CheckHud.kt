// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrniu.pixellens.content.i18n.LocalStrings
import com.mrniu.pixellens.content.ui.ActionRow
import com.mrniu.pixellens.content.ui.Palette
import com.mrniu.pixellens.content.ui.PillButton
import com.mrniu.pixellens.content.ui.PillTone
import com.mrniu.pixellens.core.FrameSpec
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
    val text = LocalStrings.current

    Box(modifier = Modifier.fillMaxSize()) {
        InfoCard(
            modifier = Modifier.align(Alignment.TopStart).padding(28.dp),
            app = app,
        )

        ControlBar(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp),
            app = app,
            spec = spec.id,
            frame = frame?.label?.forLanguage(text.language) ?: "—",
            frameOrdinal = session.frameOrdinal,
            frameCount = session.frameCount,
            marked = session.markedFrames.size,
            canGoPrevious = session.canGoPrevious,
        )
    }
}

@Composable
private fun InfoCard(modifier: Modifier, app: AppState) {
    val session = app.session
    val spec = session.current ?: return
    val text = LocalStrings.current
    val objective = session.frame?.label?.forLanguage(text.language) ?: ""

    Column(
        modifier = modifier
            .widthIn(max = 720.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Palette.background)
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "${spec.id}  ${spec.title.forLanguage(text.language)}   " +
                "${session.progressOrdinal}/${session.ids.size}",
            color = Palette.text,
            fontSize = 22.sp,
        )
        Text(
            text = "${text.frameProgress(session.frameOrdinal, session.frameCount)} · $objective",
            color = Palette.secondary,
            fontSize = 17.sp,
        )
        Text(
            text = spec.purpose.forLanguage(text.language),
            color = Palette.secondary,
            fontSize = 16.sp,
        )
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
    canGoPrevious: Boolean,
) {
    val text = LocalStrings.current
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
                Text(text = text.markedFrames(marked), color = Palette.fail, fontSize = 17.sp)
            }
        }
        ActionRow {
            PillButton(
                text = text.previousFrame,
                onClick = { app.apply(NavCommand.Previous) },
                enabled = canGoPrevious,
            )
            PillButton(
                text = if (frameOrdinal >= frameCount) text.finishCheck else text.nextFrame,
                onClick = { app.apply(NavCommand.Next) },
                tone = PillTone.PRIMARY,
            )
            PillButton(
                text = text.markIssue,
                onClick = { app.apply(NavCommand.Mark) },
                tone = PillTone.DANGER,
            )
            PillButton(text.skipCheck, { app.apply(NavCommand.Skip) })
            PillButton(text.exitCheck, { app.apply(NavCommand.Back) })
        }
        Text(
            text = text.controllerHint,
            color = Palette.secondary,
            fontSize = 15.sp,
        )
    }
}
