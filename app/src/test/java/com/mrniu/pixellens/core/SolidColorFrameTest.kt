// Copyright The PixelLens Contributors

package com.mrniu.pixellens.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SolidColorFrameTest {
    @Test
    fun `PH-01 是八帧且首尾为纯白与纯黄`() {
        val frames = SolidColorFrame.PH01
        assertEquals(8, frames.size)
        assertEquals(SolidColorFrame("白", 255, 255, 255), frames.first())
        assertEquals(SolidColorFrame("黄", 255, 255, 0), frames.last())
        assertEquals(frames.size, frames.map { it.name }.toSet().size)
    }

    @Test
    fun `只有单通道满值的帧才算是原色`() {
        assertTrue(SolidColorFrame("红", 255, 0, 0).isPrimary)
        assertFalse(SolidColorFrame("白", 255, 255, 255).isPrimary)
        assertFalse(SolidColorFrame("青", 0, 255, 255).isPrimary)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `分量超出 0 到 255 时拒绝构造`() {
        SolidColorFrame("坏值", 256, 0, 0)
    }
}
