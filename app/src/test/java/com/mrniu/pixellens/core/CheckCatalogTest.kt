// Copyright The PixelLens Contributors

package com.mrniu.pixellens.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 目录是导航和报告的唯一真源，先保证它自身自洽。 */
class CheckCatalogTest {

    @Test
    fun `编号唯一且按分组排列`() {
        val ids = CheckCatalog.ids
        assertEquals(ids.size, ids.distinct().size)
        // 目录顺序是给用户看的：先 PH，再 VR，最后汇总页。
        assertEquals("PH-01", ids.first())
        assertEquals("R-01", ids.last())
        assertTrue(ids.indexOf("VR-01") > ids.indexOf("PH-24"))
    }

    @Test
    fun `覆盖全部检测编号`() {
        val ids = CheckCatalog.ids.toSet()
        (1..24).forEach { assertTrue("PH-%02d".format(it) in ids, "缺少 PH-%02d".format(it)) }
        (1..11).forEach { assertTrue("VR-%02d".format(it) in ids, "缺少 VR-%02d".format(it)) }
        assertTrue("R-01" in ids)
    }

    @Test
    fun `只有结果页没有帧`() {
        val empty = CheckCatalog.all.filter { it.frames.isEmpty() }.map { it.id }
        assertEquals(listOf("R-01"), empty)
    }

    @Test
    fun `runnable 排除结果页`() {
        assertTrue("R-01" !in CheckCatalog.runnable.map { it.id })
        assertEquals(CheckCatalog.all.size - 1, CheckCatalog.runnable.size)
    }

    @Test
    fun `所有文案都有中英两份`() {
        val texts = buildList {
            CheckGroup.entries.forEach { add(it.title) }
            CheckCatalog.all.forEach { spec ->
                add(spec.title)
                add(spec.purpose)
                spec.frames.forEach { add(it.label) }
            }
        }
        texts.forEach { text ->
            assertTrue(text.zh.isNotBlank(), "缺中文：$text")
            assertTrue(text.en.isNotBlank(), "缺英文：$text")
        }
        // 跟随系统语言：zh 开头走中文，其余走英文。
        val sample = LocalizedText("中文", "English")
        assertEquals("中文", sample.forLanguage("zh"))
        assertEquals("中文", sample.forLanguage("zh-Hans"))
        assertEquals("English", sample.forLanguage("en"))
        assertEquals("English", sample.forLanguage("ja"))
    }

    @Test
    fun `纯色帧分量在合法范围`() {
        CheckCatalog.all.flatMap { it.frames }.forEach { frame ->
            if (frame is FrameSpec.Solid) {
                val alpha = (frame.argb ushr 24) and 0xFF
                assertEquals(0xFF, alpha, "${frame.label} 必须不透明")
            }
        }
    }
}
