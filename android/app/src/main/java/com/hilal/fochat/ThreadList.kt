package com.hilal.fochat

/**
 * The rules the drawer and the task thread follow, kept as plain functions so they can be
 * tested without a phone: what the drawer shows, and what a stopped run says.
 */
object ThreadList {

    /** How many threads the drawer lists. */
    const val LIMIT = 12

    /**
     * One list for both kinds, newest first. Two threads with the same title both stay -
     * they are different conversations - and each keeps its own id and kind, so a row can
     * only ever open the thread it came from.
     */
    fun merge(chats: List<ChatSummary>, tasks: List<ChatSummary>, limit: Int = LIMIT): List<ChatSummary> {
        val all = chats + tasks
        return all
            .sortedWith(
                compareByDescending<ChatSummary> { it.pinned }
                    .thenByDescending { it.updatedAt }
                    .thenBy { it.isTask },
            )
            .take(limit)
    }

    /** Search only the titles already returned for this signed-in account. */
    fun filterTitles(chats: List<ChatSummary>, query: String): List<ChatSummary> {
        val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return if (words.isEmpty()) chats else chats.filter { chat -> words.all { chat.title.contains(it, ignoreCase = true) } }
    }

    /** Which thread a drawer row opens. A task row never opens a chat, whatever it is called. */
    fun opensTaskThread(chat: ChatSummary): Boolean = chat.isTask

    /** What a stopped run leaves in its thread. Never an invented answer. */
    fun stoppedText(reply: String): String {
        val kept = reply.trim()
        return if (kept.isEmpty()) "Stopped before it produced anything." else "$kept\n\n(stopped)"
    }

    /** The one line under a task thread while it runs, from the server's own progress word. */
    fun activityLine(progress: String): String {
        val word = progress.trim()
        return if (word.isEmpty()) "Working\u2026" else word + "\u2026"
    }
}
