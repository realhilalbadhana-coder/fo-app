package com.hilal.fochat

/** Single active screen, with Task checked against the signed-in account's capability. */
internal enum class DaxRoute {
    HOME, CHAT, TASK;

    fun visibleWith(taskEnabled: Boolean): DaxRoute =
        if (this == TASK && !taskEnabled) HOME else this

    companion object {
        fun forThread(thread: ChatSummary, taskEnabled: Boolean): DaxRoute =
            (if (thread.isTask) TASK else CHAT).visibleWith(taskEnabled)
    }
}
