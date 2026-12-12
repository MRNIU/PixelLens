// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrniu.pixellens.content.i18n.LocalStrings
import com.mrniu.pixellens.content.ui.ActionRow
import com.mrniu.pixellens.content.ui.Palette
import com.mrniu.pixellens.content.ui.PillButton
import com.mrniu.pixellens.content.ui.PillTone
import com.mrniu.pixellens.content.ui.VerdictDot
import com.mrniu.pixellens.core.CheckCatalog
import com.mrniu.pixellens.core.CheckGroup
import com.mrniu.pixellens.core.CheckSpec
import com.mrniu.pixellens.core.NavCommand
import com.mrniu.pixellens.core.Verdict
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

/** 每项至少占多宽，列数由面板实际宽度算出来。 */
private val MIN_CHIP_WIDTH = 330.dp

/** 列与列、行与行之间的间距。 */
private val CHIP_GAP = 12.dp

/** 列表底部渐隐高度：提示后面还有内容，而不是被面板裁掉。 */
private val FADE_HEIGHT = 40.dp

/**
 * 目录页。
 *
 * 全部检测项按分组铺开，每一项都可以单独点进去跑；顶部是「全部跑一遍」，
 * 底部固定一条安全提示——静态画面停留过久会让面板留下残影。
 */
@Composable
internal fun HomePage(app: AppState) {
    val text = LocalStrings.current
    // 底部多留一截：面板边缘会吃掉最后几像素，贴边的内容看着像被裁掉。
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 36.dp, top = 32.dp, end = 36.dp, bottom = 56.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(text = text.homeTitle, color = Palette.text, fontSize = 42.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = text.homeSubtitle,
                    color = Palette.secondary,
                    fontSize = 18.sp,
                )
            }
            Spacer(Modifier.weight(1f))
            ActionRow {
                PillButton(
                    text = text.startAll,
                    onClick = { app.apply(NavCommand.StartAll) },
                    tone = PillTone.PRIMARY,
                )
                PillButton(text.report, { app.goReport() })
            }
        }

        Spacer(Modifier.height(18.dp))

        // 列表比面板高，滚动是正常的；底部渐隐告诉用户下面还有内容，
        // 而不是让半行文字贴在面板边缘、看着像被裁掉。
        Box(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                CheckGroup.entries
                    .filter { it != CheckGroup.REPORT }
                    .forEach { group ->
                        GroupSection(app, group)
                    }
                Spacer(Modifier.height(FADE_HEIGHT))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(FADE_HEIGHT)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Palette.background),
                        ),
                    ),
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(text = text.burnInWarning, color = Palette.warning, fontSize = 17.sp)
    }
}

@Composable
private fun GroupSection(app: AppState, group: CheckGroup) {
    val text = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = group.title.forLanguage(text.language), color = Palette.secondary, fontSize = 20.sp)
        BoxWithConstraints {
            // 面板宽度由物理尺寸换算而来，不同设备不一样；列数按实际宽度算，避免右侧被裁掉。
            val columns = ((maxWidth + CHIP_GAP) / (MIN_CHIP_WIDTH + CHIP_GAP))
                .toInt()
                .coerceIn(1, 4)
            val chipWidth = (maxWidth - CHIP_GAP * (columns - 1)) / columns

            // BoxWithConstraints 是 Box：子节点会叠在一起，必须再包一层 Column 才能逐行排列。
            Column(verticalArrangement = Arrangement.spacedBy(CHIP_GAP)) {
                CheckCatalog.all
                    .filter { it.group == group }
                    .chunked(columns)
                    .forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(CHIP_GAP)) {
                            row.forEach { spec ->
                                CheckChip(app, spec, chipWidth)
                            }
                        }
                    }
            }
        }
    }
}

@Composable
private fun CheckChip(app: AppState, spec: CheckSpec, width: Dp) {
    val text = LocalStrings.current
    val verdict = app.session.resultFor(spec.id)?.verdict
    val dot = when (verdict) {
        Verdict.PASS -> Palette.pass
        Verdict.FAIL -> Palette.fail
        Verdict.SKIPPED -> Palette.skipped
        null -> Palette.border
    }
    Row(
        modifier = Modifier
            .width(width)
            .clip(RoundedCornerShape(18.dp))
            .background(Palette.card)
            .spatialHoverEffect()
            .clickable { app.apply(NavCommand.Open(spec.id)) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VerdictDot(dot)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${spec.id}  ${spec.title.forLanguage(text.language)}",
                color = Palette.text,
                fontSize = 19.sp,
            )
            Text(
                text = if (spec.frames.isEmpty()) {
                    text.summaryPage
                } else {
                    text.frameCount(spec.frames.size)
                },
                color = Palette.secondary,
                fontSize = 15.sp,
            )
        }
    }
}
