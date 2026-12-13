// Copyright The PixelLens Contributors

package com.mrniu.pixellens.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** 图案参数由目录直接给出，写错要当场炸掉，而不是画出一张看不出问题的图。 */
class PatternSpecTest {

    @Test
    fun `色带对照在同一帧使用共享黑白端点的两组灰阶`() {
        val frame = CheckCatalog.find("PH-10")!!.frames.single() as FrameSpec.Pattern
        val ramps = frame.spec as PatternSpec.GrayRampComparison
        assertEquals((0..255).toList(), ramps.smoothLevels)
        assertEquals(64, ramps.quantizedLevels.size)
        assertEquals(ramps.smoothLevels.first(), ramps.quantizedLevels.first())
        assertEquals(ramps.smoothLevels.last(), ramps.quantizedLevels.last())
        assertEquals(true, ramps.quantizedLevels.zipWithNext().all { (a, b) -> b - a in 4..5 })
    }

    @Test
    fun `坏点网格按纹理尺寸分成十六列八行`() {
        val frame = CheckCatalog.find("PH-02")!!.frames.filterIsInstance<FrameSpec.Pattern>().single()
        val grid = frame.spec as PatternSpec.Grid
        assertEquals(frame.resolutionPx, 16 * grid.spacingPx)
        assertEquals(frame.resolutionPx, 8 * grid.rowSpacingPx)
    }

    @Test
    fun `白块阵列不接受空的列或行`() {
        assertFailsWith<IllegalArgumentException> {
            PatternSpec.LocalDimming(columns = 0, rows = 3, blockArgb = Argb.WHITE, backgroundArgb = Argb.BLACK)
        }
        assertFailsWith<IllegalArgumentException> {
            PatternSpec.LocalDimming(columns = 5, rows = 0, blockArgb = Argb.WHITE, backgroundArgb = Argb.BLACK)
        }
    }

    @Test
    fun `刷新率探针不接受零宽白条或零步长`() {
        assertFailsWith<IllegalArgumentException> {
            PatternSpec.RefreshProbe(Argb.BLACK, Argb.WHITE, barPx = 0, stepPx = 12)
        }
        assertFailsWith<IllegalArgumentException> {
            PatternSpec.RefreshProbe(Argb.BLACK, Argb.WHITE, barPx = 64, stepPx = 0)
        }
    }

    @Test
    fun `新增检测项的参数都在有效范围内`() {
        val specs = CheckCatalog.all.flatMap { check ->
            check.frames.mapNotNull { frame -> (frame as? FrameSpec.Pattern)?.spec }
        }
        val dimming = specs.filterIsInstance<PatternSpec.LocalDimming>()
        val probes = specs.filterIsInstance<PatternSpec.RefreshProbe>()
        assertEquals(2, dimming.size)
        assertEquals(1, probes.size)
        dimming.forEach {
            assertEquals(true, it.columns > 0 && it.rows > 0)
        }
    }
}
