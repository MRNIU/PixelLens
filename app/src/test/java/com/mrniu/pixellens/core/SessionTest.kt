// Copyright The PixelLens Contributors

package com.mrniu.pixellens.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 状态机不依赖 Android，逐条断言就能覆盖全部路径。 */
class SessionTest {

    @Test
    fun `走到最后一帧后记录通过并进入下一项`() {
        var session = SessionState.single("PH-04") // 7 帧纯色
        repeat(session.frameCount - 1) { session = session.advance() }

        assertEquals(session.frameCount - 1, session.frameIndex)

        session = session.advance()
        assertEquals(1, session.results.size)
        assertEquals(Verdict.PASS, session.results.single().verdict)
        assertEquals("PH-04", session.results.single().checkId)
        assertTrue(session.finished)
    }

    @Test
    fun `标记任一帧则该检测项为异常`() {
        var session = SessionState.single("PH-01")
        session = session.mark()
        repeat(session.frameCount) { session = session.advance() }

        assertEquals(Verdict.FAIL, session.results.single().verdict)
        assertTrue(session.results.single().note.contains("1 帧"))
    }

    @Test
    fun `跳过记录为 SKIPPED 并结束`() {
        val session = SessionState.single("PH-01").skip()
        assertEquals(Verdict.SKIPPED, session.results.single().verdict)
        assertTrue(session.finished)
    }

    @Test
    fun `中途退出只记录当前项`() {
        var session = SessionState.fullRun()
        repeat(session.frameCount) { session = session.advance() }
        assertEquals(1, session.results.size)

        session = session.quit()
        assertTrue(session.finished)
        assertEquals(2, session.results.size)
        assertEquals(Verdict.SKIPPED, session.results.last().verdict)
    }

    @Test
    fun `重新开始保留范围清空结果`() {
        var session = SessionState.group(CheckGroup.VR)
        repeat(session.frameCount) { session = session.advance() }
        assertTrue(session.results.isNotEmpty())

        session = session.restart()
        assertEquals(0, session.checkIndex)
        assertEquals(0, session.frameIndex)
        assertTrue(session.results.isEmpty())
        assertFalse(session.finished)
    }

    @Test
    fun `上一帧只在本项内回退`() {
        var session = SessionState.single("PH-04")
        assertFalse(session.canGoPrevious)

        session = session.advance().advance()
        assertEquals(2, session.frameIndex)
        assertTrue(session.canGoPrevious)

        session = session.mark()
        session = session.previous()
        assertEquals(1, session.frameIndex)
        assertEquals(setOf(2), session.markedFrames)

        session = session.previous().previous()
        assertEquals(0, session.frameIndex)
        assertFalse(session.canGoPrevious)
        assertTrue(session.results.isEmpty())
    }

    @Test
    fun `结束后的上一帧不生效`() {
        var session = SessionState.single("PH-01")
        repeat(session.frameCount) { session = session.advance() }
        assertTrue(session.finished)
        assertEquals(session, session.previous())
    }

    @Test
    fun `当前检测项决定可用的帧`() {
        val session = SessionState.fullRun()
        assertEquals("PH-01", session.currentId)
        assertEquals(8, session.frameCount)
        assertEquals("白", session.frame?.label?.zh)
    }

    @Test
    fun `未知编号不产生当前项`() {
        val session = SessionState.single("NO-SUCH")
        assertNull(session.current)
        assertNull(session.frame)
        assertEquals(0, session.frameCount)
    }

    @Test
    fun `完成整轮后结束`() {
        var session = SessionState.fullRun()
        val total = CheckCatalog.runnable.size
        while (!session.finished) {
            session = session.advance()
        }
        assertEquals(total, session.results.size)
        assertTrue(session.results.all { it.verdict == Verdict.PASS })
    }
}
