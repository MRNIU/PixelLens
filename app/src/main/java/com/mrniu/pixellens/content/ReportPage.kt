// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content

import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrniu.pixellens.content.i18n.LocalStrings
import com.mrniu.pixellens.content.ui.ActionRow
import com.mrniu.pixellens.content.ui.Palette
import com.mrniu.pixellens.content.ui.PillButton
import com.mrniu.pixellens.content.ui.PillTone
import com.mrniu.pixellens.content.ui.VerdictDot
import com.mrniu.pixellens.core.CheckCatalog
import com.mrniu.pixellens.core.CheckResult
import com.mrniu.pixellens.core.NavCommand
import com.mrniu.pixellens.core.Verdict
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import com.pico.spatial.ui.design.TextFieldDefaults
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** 报告保留每项的原始判断，用户可补充观察并分段截图。 */
@Composable
internal fun ReportPage(app: AppState) {
    val text = LocalStrings.current
    val results = app.session.results
    val passed = results.count { it.verdict == Verdict.PASS }
    val failed = results.count { it.verdict == Verdict.FAIL }
    val skipped = results.count { it.verdict == Verdict.SKIPPED }
    val context = LocalContext.current
    val mode = remember(context) {
        context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)?.mode
    }
    val resolution = if (mode != null && mode.physicalWidth > 0 && mode.physicalHeight > 0) {
        "${mode.physicalWidth} × ${mode.physicalHeight} px"
    } else text.unknown
    val rate = mode?.refreshRate?.takeIf { it.isFinite() && it > 0f }?.let { "$it Hz" } ?: text.unknown
    val dateFormat = remember(text.language) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM, Locale.forLanguageTag(text.language))
    }

    // 底部多留一截：底边按钮不贴面板边缘，避免被吃掉底部几像素。
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 36.dp, top = 32.dp, end = 36.dp, bottom = 56.dp),
    ) {
        Text(text = text.reportTitle, color = Palette.text, fontSize = 42.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            text = text.deviceLine("${Build.MANUFACTURER} ${Build.MODEL}", results.size),
            color = Palette.secondary,
            fontSize = 18.sp,
        )
        Text(text = text.displayMode(resolution, rate), color = Palette.secondary, fontSize = 18.sp)

        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            SummaryItem(text.pass, passed, Palette.pass)
            SummaryItem(text.fail, failed, Palette.fail)
            SummaryItem(text.skipped, skipped, Palette.skipped)
        }

        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier.weight(1f).scrollPage(app),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (results.isEmpty()) {
                Text(text = text.emptyResults, color = Palette.secondary, fontSize = 18.sp)
            }
            results.forEach { result ->
                key(result.checkId) {
                    ResultRow(result, dateFormat) { note ->
                        app.apply(NavCommand.Note(result.checkId, note))
                    }
                }
            }
            val untouched = CheckCatalog.runnable.map { it.id }.filter { id ->
                results.none { it.checkId == id }
            }
            if (untouched.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = text.notTested(untouched.joinToString(", ")),
                    color = Palette.secondary,
                    fontSize = 16.sp,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(text = text.screenshotHint, color = Palette.secondary, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))

        ActionRow {
            PillButton(text.runAgain, { app.apply(NavCommand.Restart) }, tone = PillTone.PRIMARY)
            PillButton(text.backToMenu, { app.apply(NavCommand.Back) })
        }
    }
}

@Composable
private fun SummaryItem(label: String, count: Int, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        VerdictDot(color, size = 12)
        Spacer(Modifier.width(8.dp))
        Text(text = "$label $count", color = Palette.text, fontSize = 20.sp)
    }
}

@Composable
private fun ResultRow(result: CheckResult, dateFormat: DateFormat, onNote: (String) -> Unit) {
    val text = LocalStrings.current
    val spec = CheckCatalog.find(result.checkId)
    val color = when (result.verdict) {
        Verdict.PASS -> Palette.pass
        Verdict.FAIL -> Palette.fail
        Verdict.SKIPPED -> Palette.skipped
    }
    val label = when (result.verdict) {
        Verdict.PASS -> text.pass
        Verdict.FAIL -> text.fail
        Verdict.SKIPPED -> text.skipped
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Palette.card)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VerdictDot(color)
            Text(
                text = "${result.checkId}  ${spec?.title?.forLanguage(text.language).orEmpty()}",
                color = Palette.text,
                fontSize = 18.sp,
            )
            Text(text = label, color = color, fontSize = 17.sp)
            val time = if (result.timestampMillis > 0L) dateFormat.format(Date(result.timestampMillis)) else text.unknown
            Text(text = text.recordedAt(time), color = Palette.secondary, fontSize = 16.sp)
        }
        if (result.markedFrames.isNotEmpty()) {
            val frames = result.markedFrames.sorted().joinToString(", ") { index ->
                val name = spec?.frames?.getOrNull(index)?.label?.forLanguage(text.language) ?: text.unknown
                "${index + 1} ($name)"
            }
            Text(text = text.flaggedFrames(frames), color = Palette.text, fontSize = 16.sp)
        }
        result.exitReason?.let { reason ->
            Text(text = text.exitReason(reason), color = Palette.secondary, fontSize = 16.sp)
        }
        // 光标移动和输入法组词也属于编辑操作；仅焦点停留不会持续重置计时。
        var editor by remember { mutableStateOf(TextFieldValue(result.note)) }
        TextField(
            value = editor.copy(text = result.note),
            onValueChange = { value ->
                editor = value
                onNote(value.text)
            },
            placeholder = { Text(text = text.noteHint) },
            colors = TextFieldDefaults.textFieldColors(
                textColor = Palette.text,
                placeholderColor = Palette.secondary,
                backgroundColor = Palette.background,
                focusedColor = Palette.cardHover,
            ),
            modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) onNote(result.note) },
        )
    }
}
