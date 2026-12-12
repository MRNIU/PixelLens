// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

/** 页面配色。集中在这里，改主题只改这一处。 */
internal object Palette {
    val background = Color(0xF20B0D10)
    val card = Color(0xF21A1E24)
    val cardHover = Color(0xFF252B33)
    val border = Color(0xFF3A424D)
    val primary = Color(0xFF4C9BFF)
    val text = Color(0xFFF2F5F8)
    val secondary = Color(0xFF9AA6B4)
    val pass = Color(0xFF3ECF8E)
    val fail = Color(0xFFFF5A6E)
    val skipped = Color(0xFFB08A3E)

    /** 安全警告：比状态色更亮，避免在黑色面板上糊成一片。 */
    val warning = Color(0xFFFFC24D)
}

internal enum class PillTone { NORMAL, PRIMARY, DANGER }

/**
 * 统一的可点选控件。
 *
 * 没有手绘按钮阴影之类的东西：在 VR 里，可点性来自光标悬停高亮和足够大的命中区，
 * 不是来自视觉拟物。任何输入方式（手柄射线、手势捏合、直接戳、注视＋捏合）都通过
 * [clickable] 进入同一个回调，所以这里不需要区分输入来源。
 */
@Composable
internal fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: PillTone = PillTone.NORMAL,
    enabled: Boolean = true,
) {
    val accent = when (tone) {
        PillTone.NORMAL -> Palette.border
        PillTone.PRIMARY -> Palette.primary
        PillTone.DANGER -> Palette.fail
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(48.dp))
            .background(if (enabled) Palette.card else Palette.card.copy(alpha = 0.5f))
            .border(2.dp, accent, RoundedCornerShape(48.dp))
            .spatialHoverEffect()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 26.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (enabled) Palette.text else Palette.secondary,
            fontSize = 20.sp,
        )
    }
}

/** 状态圆点，报告和目录里共用。 */
@Composable
internal fun VerdictDot(color: Color, size: Int = 10) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(color),
    )
}

/** 一行操作按钮，间距统一。 */
@Composable
internal fun ActionRow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}
