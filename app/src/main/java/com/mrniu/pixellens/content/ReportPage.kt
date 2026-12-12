// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/**
 * 结果页。
 *
 * 只做汇总展示：结论来自 [AppState.session]，不再重新判断。
 * 「导出」留给后续版本；这里先把每一项的结论、帧数和备注摆清楚，用户能截图或口头念给售后。
 */
@Composable
internal fun ReportPage(app: AppState) {
    val results = app.session.results
    val passed = results.count { it.verdict == Verdict.PASS }
    val failed = results.count { it.verdict == Verdict.FAIL }
    val skipped = results.count { it.verdict == Verdict.SKIPPED }

    Column(modifier = Modifier.fillMaxSize().padding(36.dp)) {
        Text(text = "检测报告", color = Palette.text, fontSize = 42.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${Build.MANUFACTURER} ${Build.MODEL} · ${results.size} 项已记录",
            color = Palette.secondary,
            fontSize = 18.sp,
        )

        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            SummaryItem("通过", passed, Palette.pass)
            SummaryItem("异常", failed, Palette.fail)
            SummaryItem("跳过", skipped, Palette.skipped)
        }

        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (results.isEmpty()) {
                Text(
                    text = "还没有任何结果。回到目录选一项，或点「全部检测」。",
                    color = Palette.secondary,
                    fontSize = 18.sp,
                )
            }
            results.forEach { ResultRow(it) }
            val untouched = CheckCatalog.runnable.map { it.id }.filter { id ->
                results.none { it.checkId == id }
            }
            if (untouched.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "未检测：${untouched.joinToString("、")}",
                    color = Palette.secondary,
                    fontSize = 16.sp,
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        ActionRow {
            PillButton("再测一次", { app.apply(NavCommand.Restart) }, tone = PillTone.PRIMARY)
            PillButton("回到目录", { app.apply(NavCommand.Back) })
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
private fun ResultRow(result: CheckResult) {
    val spec = CheckCatalog.find(result.checkId)
    val color = when (result.verdict) {
        Verdict.PASS -> Palette.pass
        Verdict.FAIL -> Palette.fail
        Verdict.SKIPPED -> Palette.skipped
    }
    val label = when (result.verdict) {
        Verdict.PASS -> "通过"
        Verdict.FAIL -> "异常"
        Verdict.SKIPPED -> "跳过"
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Palette.card)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VerdictDot(color)
        Spacer(Modifier.width(12.dp))
        Text(
            text = "${result.checkId}  ${spec?.title ?: ""}",
            color = Palette.text,
            fontSize = 18.sp,
            modifier = Modifier.width(360.dp),
        )
        Text(text = label, color = color, fontSize = 17.sp)

        if (result.note.isNotEmpty()) {
            Spacer(Modifier.width(16.dp))
            Text(text = result.note, color = Palette.secondary, fontSize = 16.sp)
        }
    }
}
