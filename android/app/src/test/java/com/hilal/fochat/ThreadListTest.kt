package com.hilal.fochat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The drawer and task-thread decisions, tested with real shapes of data. */
class ThreadListTest {

    private fun chat(id: String, title: String, at: String) =
        ChatSummary(id = id, title = title, updatedAt = at, turnCount = 2, isTask = false)

    private fun task(id: String, title: String, at: String) =
        ChatSummary(id = id, title = title, updatedAt = at, turnCount = 0, isTask = true)

    @Test
    fun newestFirstAcrossBothKinds() {
        val merged = ThreadList.merge(
            listOf(chat("c1", "What is a river?", "2026-12-15T03:00:00"), chat("c2", "Old chat", "2026-12-14T03:00:00")),
            listOf(task("t1", "Plan my week", "2026-12-15T04:00:00")),
        )
        assertEquals(listOf("t1", "c1", "c2"), merged.map { it.id })
    }

    @Test
    fun sameTitleKeepsBothAndEachOpensItsOwnThread() {
        val sameTitle = "Plan how I should ask my landlord for a repair date"
        val merged = ThreadList.merge(
            listOf(chat("c1", sameTitle, "2026-12-15T03:00:00")),
            listOf(task("t1", sameTitle, "2026-12-15T03:00:01")),
        )
        assertEquals(2, merged.size)
        assertEquals(setOf("c1", "t1"), merged.map { it.id }.toSet())
        val fromChat = merged.first { it.id == "c1" }
        val fromTask = merged.first { it.id == "t1" }
        assertFalse(ThreadList.opensTaskThread(fromChat))
        assertTrue(ThreadList.opensTaskThread(fromTask))
    }

    @Test
    fun theListIsCappedAndDropsTheOldest() {
        val many = (1..20).map { chat("c$it", "Chat $it", "2026-12-15T03:%02d:00".format(it)) }
        val merged = ThreadList.merge(many, emptyList())
        assertEquals(ThreadList.LIMIT, merged.size)
        assertEquals("c20", merged.first().id)
        assertFalse(merged.any { it.id == "c1" })
    }

    @Test
    fun anEmptyAccountShowsNothing() {
        assertEquals(emptyList<ChatSummary>(), ThreadList.merge(emptyList(), emptyList()))
    }

    @Test
    fun aStoppedRunWithOutputKeepsItAndSaysStopped() {
        val text = ThreadList.stoppedText("1. State the repair, urgency, and why it matters.")
        assertTrue(text.startsWith("1. State the repair"))
        assertTrue(text.endsWith("(stopped)"))
    }

    @Test
    fun aStoppedRunWithNoOutputInventsNothing() {
        assertEquals("Stopped before it produced anything.", ThreadList.stoppedText(""))
        assertEquals("Stopped before it produced anything.", ThreadList.stoppedText("   "))
    }

    @Test
    fun theActivityLineIsTheServersOwnWord() {
        assertEquals("Planning\u2026", ThreadList.activityLine("Planning"))
        assertEquals("Checking\u2026", ThreadList.activityLine(" Checking "))
        assertEquals("Working\u2026", ThreadList.activityLine(""))
    }
    @Test
    fun drawerSearchMatchesEveryWordInOwnHistoryTitles() {
        val rows = listOf(chat("a", "Weekend packing list", ""), task("b", "Pack for the weekend", ""))
        assertEquals(listOf("a"), ThreadList.filterTitles(rows, "  WEEKEND   list ").map { it.id })
        assertEquals(emptyList<ChatSummary>(), ThreadList.filterTitles(rows, "missing"))
        assertEquals(rows, ThreadList.filterTitles(rows, " "))
    }
}
