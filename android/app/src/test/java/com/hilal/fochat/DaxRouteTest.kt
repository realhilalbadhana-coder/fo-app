package com.hilal.fochat

import org.junit.Assert.assertEquals
import org.junit.Test

class DaxRouteTest {
    private val chat = ChatSummary("chat1", "Example", "", 0, isTask = false)
    private val task = ChatSummary("task1", "Example", "", 0, isTask = true)

    @Test fun sendingAnAllowedTaskShowsTaskNotHome() {
        assertEquals(DaxRoute.TASK, DaxRoute.TASK.visibleWith(taskEnabled = true))
    }

    @Test fun reopeningATaskHonorsAccountAccess() {
        assertEquals(DaxRoute.TASK, DaxRoute.forThread(task, taskEnabled = true))
        assertEquals(DaxRoute.HOME, DaxRoute.forThread(task, taskEnabled = false))
        assertEquals(DaxRoute.HOME, DaxRoute.TASK.visibleWith(taskEnabled = false))
    }

    @Test fun normalChatDoesNotDependOnTaskPermission() {
        assertEquals(DaxRoute.CHAT, DaxRoute.forThread(chat, taskEnabled = false))
        assertEquals(DaxRoute.CHAT, DaxRoute.forThread(chat, taskEnabled = true))
    }
}
