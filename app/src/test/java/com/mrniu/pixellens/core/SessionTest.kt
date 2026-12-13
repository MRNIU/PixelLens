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
        session = session.mark().mark().advance().advance().mark()
        repeat(session.frameCount - session.frameIndex) { session = session.advance(100L) }

        val result = session.results.single()
        assertEquals(Verdict.FAIL, result.verdict)
        assertEquals(setOf(0, 2), result.markedFrames)
        assertEquals(100L, result.timestampMillis)
        assertEquals("", result.note)
        assertNull(result.exitReason)
    }

    @Test
    fun `跳过记录为 SKIPPED 并结束`() {
        val session = SessionState.single("PH-01").mark().skip()
        assertEquals(Verdict.SKIPPED, session.results.single().verdict)
        assertEquals(setOf(0), session.results.single().markedFrames)
        assertNull(session.results.single().exitReason)
        assertTrue(session.finished)
    }

    @Test
    fun `中途退出只记录当前项`() {
        var session = SessionState.fullRun()
        repeat(session.frameCount) { session = session.advance() }
        assertEquals(1, session.results.size)

        session = session.mark().quit(123L)
        assertTrue(session.finished)
        assertEquals(2, session.results.size)
        assertEquals(Verdict.SKIPPED, session.results.last().verdict)
        assertEquals(ExitReason.EARLY_EXIT, session.results.last().exitReason)
        assertEquals(setOf(0), session.results.last().markedFrames)
        assertEquals("", session.results.last().note)
    }

    @Test
    fun `单项完成替换旧结果并保留其他项的备注和时间`() {
        val old = CheckResult("PH-02", Verdict.FAIL, "old", 10L, setOf(0))
        val other = CheckResult("PH-01", Verdict.SKIPPED, "unfinished", 20L)
        val session = SessionState.single(old.checkId, listOf(old, other))

        assertEquals(old, session.resultFor(old.checkId))
        var completed = session
        repeat(session.frameCount) { completed = completed.advance(30L) }
        assertEquals(
            listOf(other, CheckResult(old.checkId, Verdict.PASS, timestampMillis = 30L)),
            completed.results,
        )
        assertEquals(listOf(other.checkId, old.checkId), session.skip(30L).results.map { it.checkId })
        val timedOut = session.mark().quit(30L, ExitReason.IDLE_TIMEOUT)
        assertEquals(
            listOf(other, CheckResult(old.checkId, Verdict.SKIPPED, "", 30L, setOf(0), ExitReason.IDLE_TIMEOUT)),
            timedOut.results,
        )
    }

    @Test
    fun `单项重新开始仅清除本项整轮重新开始清空报告`() {
        val other = CheckResult("PH-02", Verdict.PASS, "ok", 10L)
        val finished = SessionState.single("PH-01", listOf(other)).advance().mark().skip(20L)
        assertEquals(SessionState.single("PH-01", listOf(other)), finished.restart())

        val full = SessionState.fullRun()
        assertEquals(full, full.mark().skip(20L).restart())
    }

    @Test
    fun `备注可编辑和清空只影响已有的对应结果`() {
        val other = CheckResult("PH-02", Verdict.PASS, timestampMillis = 10L)
        val session = SessionState.single("PH-01", listOf(other)).mark().quit(20L)
        val result = session.results.last()
        val edited = session.withNote(result.checkId, "右上角白点")
        assertEquals(listOf(other, result.copy(note = "右上角白点")), edited.results)
        assertEquals(session, edited.withNote(result.checkId, ""))
        assertEquals(edited, edited.withNote("NO-SUCH", "missing"))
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
