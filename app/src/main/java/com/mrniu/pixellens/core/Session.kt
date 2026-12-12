// Copyright The PixelLens Contributors

package com.mrniu.pixellens.core

/**
 * 一次检测运行的状态。
 *
 * 所有变换都是纯函数，返回新状态而不是就地修改——Compose 直接把它放进
 * `mutableStateOf`，测试里也能逐条断言，不需要任何 Android 环境。
 *
 * @property ids 这次要走的检测项编号，可以是全量，也可以是用户从目录里挑的几项。
 * @property checkIndex 当前检测项在 [ids] 里的下标。
 * @property frameIndex 当前画面在检测项里的下标。
 * @property markedFrames 当前检测项里被标记为异常的画面下标。
 * @property results 已经结束的检测项结论，按结束顺序排列。
 * @property finished 整个运行是否已经走完。
 */
data class SessionState(
    val ids: List<String>,
    val checkIndex: Int = 0,
    val frameIndex: Int = 0,
    val markedFrames: Set<Int> = emptySet(),
    val results: List<CheckResult> = emptyList(),
    val finished: Boolean = false,
) {
    val currentId: String? get() = ids.getOrNull(checkIndex)

    val current: CheckSpec? get() = currentId?.let(CheckCatalog::find)

    val frame: FrameSpec? get() = current?.frames?.getOrNull(frameIndex)

    val frameCount: Int get() = current?.frames?.size ?: 0

    /** 1 基，给提示条用；没有当前项时为 0。 */
    val frameOrdinal: Int get() = if (frameCount == 0) 0 else frameIndex + 1

    val progressOrdinal: Int get() = if (ids.isEmpty()) 0 else checkIndex + 1

    /** 本项还有没有上一帧。第一帧时「上一帧」按钮置灰。 */
    val canGoPrevious: Boolean get() = !finished && frameIndex > 0

    fun resultFor(id: String): CheckResult? = results.lastOrNull { it.checkId == id }

    companion object {
        /** 走完整本目录。 */
        fun fullRun(): SessionState = SessionState(ids = CheckCatalog.runnable.map { it.id })

        /** 只走其中一项，从目录点进来时用。 */
        fun single(checkId: String): SessionState = SessionState(ids = listOf(checkId))

        /** 只走某一个分组。 */
        fun group(group: CheckGroup): SessionState =
            SessionState(ids = CheckCatalog.runnable.filter { it.group == group }.map { it.id })
    }
}

/**
 * 进入下一帧；已经是最后一帧时结束当前检测项。
 *
 * 结束时的结论由标记决定：标记过任何一帧就是 [Verdict.FAIL]，否则 [Verdict.PASS]。
 * 用户主动跳过请用 [skip]。
 */
fun SessionState.advance(nowMillis: Long = 0L): SessionState {
    if (finished) return this
    val spec = current ?: return copy(finished = true)
    if (frameIndex < spec.frames.lastIndex) return copy(frameIndex = frameIndex + 1)
    val verdict = if (markedFrames.isEmpty()) Verdict.PASS else Verdict.FAIL
    return finishCurrent(verdict, nowMillis)
}

/**
 * 回到本项上一帧。
 *
 * 只在本项内回退：第一帧时保持不动，不跨检测项。跨项回退意味着要撤销已经写下的结论，
 * 而「重测上一项」在目录里点一次更直接，也不会让报告里出现自相矛盾的结果。
 */
fun SessionState.previous(): SessionState =
    if (finished || frameIndex <= 0) this else copy(frameIndex = frameIndex - 1)

/** 把当前画面记为异常，不前进。前进由 [advance] 负责，两者可以分开按。 */
fun SessionState.mark(): SessionState =
    if (finished || current == null) this else copy(markedFrames = markedFrames + frameIndex)

/** 当前检测项没看完就跳过，记为 [Verdict.SKIPPED]。 */
fun SessionState.skip(nowMillis: Long = 0L): SessionState =
    if (finished || current == null) this else finishCurrent(Verdict.SKIPPED, nowMillis)

/** 中途退出整个运行。已经结束的检测项保留，当前项记跳过，剩余项不再记录。 */
fun SessionState.quit(nowMillis: Long = 0L): SessionState {
    if (finished) return this
    val spec = current ?: return copy(finished = true)
    return copy(
        results = results + CheckResult(spec.id, Verdict.SKIPPED, note = "中途退出", timestampMillis = nowMillis),
        finished = true,
    )
}

/** 从头再来一次，范围不变。 */
fun SessionState.restart(): SessionState =
    SessionState(ids = ids)

private fun SessionState.finishCurrent(verdict: Verdict, nowMillis: Long): SessionState {
    val spec = current ?: return copy(finished = true)
    val note = when {
        verdict == Verdict.FAIL -> "${markedFrames.size} 帧标记异常"
        else -> ""
    }
    val recorded = results + CheckResult(spec.id, verdict, note, nowMillis)
    val nextIndex = checkIndex + 1
    return if (nextIndex >= ids.size) {
        copy(results = recorded, finished = true)
    } else {
        copy(
            checkIndex = nextIndex,
            frameIndex = 0,
            markedFrames = emptySet(),
            results = recorded,
        )
    }
}
