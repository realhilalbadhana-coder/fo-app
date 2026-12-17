package com.hilal.fochat

import android.content.Context
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

sealed class ApiResult<out T> {
    data class Ok<T>(val value: T) : ApiResult<T>()
    data class Failure(val message: String, val signedOut: Boolean = false) : ApiResult<Nothing>()
}

data class TaskConversation(val id: String, val title: String, val channel: String, val startedAt: String)

data class TaskTurn(val role: String, val text: String, val stopped: Boolean = false)

data class TaskReply(val status: String, val reply: String, val progress: String, val conversationId: String, val error: String = "")

data class TaskTranscript(val turns: List<TaskTurn>, val status: String, val progress: String, val error: String)

data class TaskCall(val url: String, val expiresInMinutes: Int)

data class ChatReply(val answer: String, val conversationId: String, val latencyMs: Int)

/** One conversation in this account's own history: a chat or a task. */
data class ChatSummary(
    val id: String,
    val title: String,
    val updatedAt: String,
    val turnCount: Int,
    val isTask: Boolean,
    val pinned: Boolean = false,
)

/** A conversation as it opens: its turns and whether it is pinned. */
data class OpenedConversation(val turns: List<StoredTurn>, val pinned: Boolean)

/** One turn as the server has it, with the vote that was recorded on it, if any. */
data class StoredTurn(val role: String, val text: String, val vote: String, val index: Int)

/** One frame of a streamed answer, exactly as the server sent it. */
sealed class StreamEvent {
    /** A stage that is actually happening now: thinking, writing, saving. */
    data class Stage(val stage: String) : StreamEvent()

    /** A piece of the answer that has already passed the server's checks. */
    data class Chunk(val text: String) : StreamEvent()

    /** The server pulled the answer back and replaced it; this is what to show instead. */
    data class Replace(val text: String) : StreamEvent()

    /** The turn finished and is saved on the server. */
    data class Done(
        val answer: String,
        val conversationId: String,
        val latencyMs: Int,
        val turnIndex: Int = -1,
    ) : StreamEvent()

    data class Failed(val message: String, val signedOut: Boolean = false) : StreamEvent()
}

/** Lets the stop button close the connection, which is what stops the model upstream. */
class ChatStreamHandle {
    @Volatile var cancelled: Boolean = false
        private set
    @Volatile private var connection: HttpURLConnection? = null

    fun attach(value: HttpURLConnection) {
        connection = value
        if (cancelled) runCatching { value.disconnect() }
    }

    fun detach() {
        connection = null
    }

    fun cancel() {
        cancelled = true
        runCatching { connection?.disconnect() }
    }
}

data class SignupResult(val accountId: String, val recoveryCode: String)

/** What the server says about this account: may it see the Task tab, does it have a password. */
data class AccountInfo(val task: Boolean, val hasPassword: Boolean, val accountId: String = "", val taskOwner: Boolean = false, val notebooks: Boolean = false, val scheduled: Boolean = false, val images: Boolean = false, val students: Boolean = false)

data class NotebookSummary(val id: String, val name: String, val count: Int = 0)
data class OpenNotebook(val notebook: NotebookSummary, val chats: List<ChatSummary>)

data class SettingsUsage(
    val taskRuns: Int, val taskLimit: Int, val modelCalls: Int, val chars: Int,
    val chats: Int, val notebooks: Int, val images: Int, val scheduled: Int, val facts: Int,
)

data class SettingsOverview(
    val email: String,
    val name: String,
    val accountId: String,
    val usage: SettingsUsage,
    val prefs: Map<String, Boolean>,
    val theme: String,
    val memory: List<String>,
    val models: List<String>,
    val appVersion: String,
    val serverName: String,
)

data class WebReadResult(val url: String, val title: String, val status: Int)

data class ChatImage(val id: String, val title: String, val conversationId: String, val at: String) {
    fun localTime(): String = runCatching {
        java.time.Instant.parse(at).atZone(java.time.ZoneId.systemDefault())
            .format(java.time.format.DateTimeFormatter.ofPattern("d MMM, h:mm a"))
    }.getOrDefault(at)
}

data class ScheduledRun(
    val id: String,
    val title: String,
    val prompt: String,
    val runAt: String,
    val state: String,
    val error: String? = null,
) {
    /** The run's time in the phone's own zone, so the list never shows a server clock. */
    fun localTime(): String = runCatching {
        java.time.Instant.parse(runAt)
            .atZone(java.time.ZoneId.systemDefault())
            .format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM, h:mm a"))
    }.getOrDefault(runAt)
}

/** Talks to the proxy. The Wajo key never reaches this app. */
object Api {
    private val baseUrl = BuildConfig.API_BASE_URL.trimEnd('/')

    private class HttpError(val code: Int, val body: String) : Exception("http $code")

    private fun post(path: String, body: JSONObject, token: String?, readTimeoutMs: Int = 95_000): JSONObject {
        val connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            this.readTimeout = readTimeoutMs
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            if (token != null) setRequestProperty("Authorization", "Bearer $token")
        }
        return try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else (connection.errorStream ?: connection.inputStream)
            val text = stream.bufferedReader().use(BufferedReader::readText)
            if (code in 200..299) JSONObject(text) else throw HttpError(code, text)
        } finally {
            connection.disconnect()
        }
    }

    private fun errorMessage(code: Int, body: String): String {
        val message = try {
            JSONObject(body).optJSONObject("error")?.optString("message")
        } catch (e: Exception) {
            null
        }
        return when {
            !message.isNullOrBlank() -> message
            code == 504 -> "The server waited too long for an answer (HTTP 504). Try again."
            code == 502 -> "The server could not get an answer (HTTP 502). Try again."
            else -> "The server returned an error (HTTP $code)."
        }
    }

    private fun <T> guard(block: () -> T): ApiResult<T> = try {
        ApiResult.Ok(block())
    } catch (e: HttpError) {
        ApiResult.Failure(errorMessage(e.code, e.body), signedOut = e.code == 401)
    } catch (e: SocketTimeoutException) {
        ApiResult.Failure("The server took too long to answer. Check your connection and try again.")
    } catch (e: IOException) {
        ApiResult.Failure("Can't reach the server. Check your internet connection and try again (${e.javaClass.simpleName}).")
    } catch (e: Exception) {
        ApiResult.Failure("Something went wrong (${e.javaClass.simpleName}).")
    }

    fun signup(context: Context, phone: String, password: String): ApiResult<SignupResult> = guard {
        val json = post(
            "/api/signup",
            JSONObject().put("phone", phone).put("password", password),
            token = null,
            readTimeoutMs = 30_000,
        )
        TokenStore.save(context, json.getString("accessToken"), json.getString("refreshToken"))
        SignupResult(json.getString("accountId"), json.getString("recoveryCode"))
    }

    /** Email and password: the second way in, alongside phone. Same account rules. */
    fun signupWithEmail(context: Context, email: String, password: String): ApiResult<SignupResult> = guard {
        val json = post(
            "/api/signup",
            JSONObject().put("email", email).put("password", password),
            token = null,
            readTimeoutMs = 30_000,
        )
        TokenStore.save(context, json.getString("accessToken"), json.getString("refreshToken"))
        SignupResult(json.getString("accountId"), json.getString("recoveryCode"))
    }

    fun signinWithEmail(context: Context, email: String, password: String): ApiResult<Unit> = guard {
        val json = post(
            "/api/signin",
            JSONObject().put("email", email).put("password", password),
            token = null,
            readTimeoutMs = 30_000,
        )
        TokenStore.save(context, json.getString("accessToken"), json.getString("refreshToken"))
    }

    /**
     * Set a new password with the recovery code from sign-up. The proxy returns a
     * fresh session on success, so this signs the person back in.
     */
    fun recover(context: Context, email: String, recoveryCode: String, newPassword: String): ApiResult<Unit> = guard {
        val json = post(
            "/api/recover",
            JSONObject()
                .put("email", email)
                .put("recoveryCode", recoveryCode)
                .put("newPassword", newPassword),
            token = null,
            readTimeoutMs = 30_000,
        )
        TokenStore.save(context, json.getString("accessToken"), json.getString("refreshToken"))
    }

    fun signin(context: Context, phone: String, password: String): ApiResult<Unit> = guard {
        val json = post(
            "/api/signin",
            JSONObject().put("phone", phone).put("password", password),
            token = null,
            readTimeoutMs = 30_000,
        )
        TokenStore.save(context, json.getString("accessToken"), json.getString("refreshToken"))
    }

    /** Where the GitHub button sends the browser. The proxy redirects on to GitHub. */
    fun githubStartUrl(): String = "$baseUrl/api/auth/github/start"

    /**
     * Finish a GitHub sign-in. The proxy handed the app a one-time code through
     * dax://auth?code=...; this trades it for a session. The code dies on use.
     */
    /** Where the Google button sends the browser. The proxy redirects on to Google. */
    fun googleStartUrl(): String = "$baseUrl/api/auth/google/start"

    /** Finish a Google sign-in from the one-time code the proxy handed back. */
    fun googleExchange(context: Context, code: String): ApiResult<Unit> = guard {
        val json = post(
            "/api/auth/google/exchange",
            JSONObject().put("code", code),
            token = null,
            readTimeoutMs = 30_000,
        )
        TokenStore.save(context, json.getString("accessToken"), json.getString("refreshToken"))
    }

    fun githubExchange(context: Context, code: String): ApiResult<Unit> = guard {
        val json = post(
            "/api/auth/github/exchange",
            JSONObject().put("code", code),
            token = null,
            readTimeoutMs = 30_000,
        )
        TokenStore.save(context, json.getString("accessToken"), json.getString("refreshToken"))
    }

    /** Exchange the refresh token for a new pair. The old refresh token dies. */
    private fun refresh(context: Context): Boolean {
        val token = TokenStore.refresh(context) ?: return false
        return try {
            val json = post(
                "/api/refresh",
                JSONObject().put("refreshToken", token),
                token = null,
                readTimeoutMs = 30_000,
            )
            TokenStore.save(context, json.getString("accessToken"), json.getString("refreshToken"))
            true
        } catch (e: Exception) {
            false
        }
    }

    fun chat(
        context: Context,
        message: String,
        conversationId: String?,
        model: String = "auto",
        image: String? = null,
        newChat: Boolean = false,
    ): ApiResult<ChatReply> {
        val body = JSONObject().put("message", message).put("model", model)
        if (conversationId != null) body.put("conversationId", conversationId)
        if (newChat) body.put("newChat", true)
        if (image != null) body.put("image", image)
        var token = TokenStore.access(context)
        if (token.isNullOrBlank()) {
            return ApiResult.Failure("You are signed out. Sign in again.", signedOut = true)
        }
        val first = try {
            post("/api/chat", body, token)
        } catch (e: HttpError) {
            if (e.code == 401 && refresh(context)) {
                token = TokenStore.access(context)
                try {
                    post("/api/chat", body, token)
                } catch (retry: HttpError) {
                    return ApiResult.Failure(errorMessage(retry.code, retry.body), signedOut = retry.code == 401)
                } catch (retry: Exception) {
                    return ApiResult.Failure("The server did not answer (${retry.javaClass.simpleName}).")
                }
            } else {
                return ApiResult.Failure(errorMessage(e.code, e.body), signedOut = e.code == 401)
            }
        } catch (e: SocketTimeoutException) {
            return ApiResult.Failure("The server took too long to answer. Check your connection and try again.")
        } catch (e: IOException) {
            return ApiResult.Failure("Can't reach the server. Check your internet connection and try again (${e.javaClass.simpleName}).")
        }
        val answer = first.optString("answer")
        if (answer.isBlank()) {
            return ApiResult.Failure("The server answered with an empty reply.")
        }
        return ApiResult.Ok(
            ChatReply(answer, first.optString("conversationId"), first.optInt("latencyMs")),
        )
    }

    /**
     * One turn, read as the server writes it. Emits only what the server actually sent:
     * a stage that is happening, pieces that already passed the checks, then done.
     * Cancelling the handle closes the socket, and the server stops the model.
     */
    fun chatStream(
        context: Context,
        message: String,
        conversationId: String?,
        model: String = "auto",
        image: String? = null,
        handle: ChatStreamHandle = ChatStreamHandle(),
        newChat: Boolean = false,
    ): Flow<StreamEvent> = flow {
        var token = TokenStore.access(context)
        if (token.isNullOrBlank()) {
            emit(StreamEvent.Failed("You are signed out. Sign in again.", signedOut = true))
            return@flow
        }
        val body = JSONObject().put("message", message).put("model", model)
        if (conversationId != null) body.put("conversationId", conversationId)
        if (image != null) body.put("image", image)
        if (newChat) body.put("newChat", true)
        val payload = body.toString().toByteArray(Charsets.UTF_8)

        fun open(access: String): HttpURLConnection =
            (URL("$baseUrl/api/chat/stream").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 120_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "text/event-stream")
                setRequestProperty("Authorization", "Bearer $access")
            }

        var connection = open(token)
        handle.attach(connection)
        try {
            connection.outputStream.use { it.write(payload) }
            var code = connection.responseCode
            if (code == 401 && refresh(context)) {
                connection.disconnect()
                token = TokenStore.access(context)
                if (token.isNullOrBlank()) {
                    emit(StreamEvent.Failed("You are signed out. Sign in again.", signedOut = true))
                    return@flow
                }
                connection = open(token)
                handle.attach(connection)
                connection.outputStream.use { it.write(payload) }
                code = connection.responseCode
            }
            if (code !in 200..299) {
                val text = (connection.errorStream ?: connection.inputStream)
                    .bufferedReader().use(BufferedReader::readText)
                emit(StreamEvent.Failed(errorMessage(code, text), signedOut = code == 401))
                return@flow
            }
            val reader = connection.inputStream.bufferedReader()
            var event = ""
            val data = StringBuilder()
            var finished = false
            while (!handle.cancelled) {
                val line = reader.readLine() ?: break
                when {
                    line.startsWith("event:") -> event = line.removePrefix("event:").trim()
                    line.startsWith("data:") -> {
                        if (data.isNotEmpty()) data.append('\n')
                        data.append(line.removePrefix("data:").trim())
                    }
                    line.isBlank() -> {
                        val frame = runCatching { JSONObject(data.toString()) }.getOrNull()
                        if (event.isNotEmpty() && frame != null) {
                            when (event) {
                                "stage" -> emit(StreamEvent.Stage(frame.optString("stage")))
                                "chunk" -> emit(StreamEvent.Chunk(frame.optString("text")))
                                "replace" -> emit(StreamEvent.Replace(frame.optString("text")))
                                "error" -> emit(
                                    StreamEvent.Failed(
                                        frame.optString("message").ifBlank { "The model did not answer. Try again." },
                                    ),
                                )
                                "done" -> {
                                    emit(
                                        StreamEvent.Done(
                                            answer = frame.optString("answer"),
                                            conversationId = frame.optString("conversationId"),
                                            latencyMs = frame.optInt("latencyMs"),
                                            turnIndex = frame.optInt("turnIndex", -1),
                                        ),
                                    )
                                    finished = true
                                }
                            }
                        }
                        event = ""
                        data.setLength(0)
                    }
                }
                if (finished) break
            }
            if (!finished && !handle.cancelled) {
                emit(StreamEvent.Failed("The answer stopped early. Try again."))
            }
        } catch (e: SocketTimeoutException) {
            if (!handle.cancelled) {
                emit(StreamEvent.Failed("The server took too long to answer. Check your connection and try again."))
            }
        } catch (e: IOException) {
            if (!handle.cancelled) {
                emit(
                    StreamEvent.Failed(
                        "Can't reach the server. Check your internet connection and try again (${e.javaClass.simpleName}).",
                    ),
                )
            }
        } finally {
            handle.detach()
            runCatching { connection.disconnect() }
        }
    }.flowOn(Dispatchers.IO)

    // ------------------------------------------------------------------ history
    // Everything here is this account's own conversations. The server decides whose they
    // are from the token; no account id is ever sent from the app.

    fun historyList(context: Context): ApiResult<List<ChatSummary>> = guard {
        val json = getJson("/api/history", TokenStore.access(context))
        val array = json.optJSONArray("conversations") ?: JSONArray()
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            ChatSummary(
                id = item.optString("id"),
                title = item.optString("title").ifBlank { "New chat" },
                updatedAt = item.optString("updatedAt"),
                turnCount = item.optInt("turnCount"),
                isTask = false,
                pinned = item.optBoolean("pinned"),
            )
        }.filter { it.id.isNotBlank() }
    }

    fun historyOpen(context: Context, conversationId: String): ApiResult<OpenedConversation> = guard {
        val json = getJson("/api/history?id=" + java.net.URLEncoder.encode(conversationId, "UTF-8"), TokenStore.access(context))
        val array = json.optJSONArray("turns") ?: JSONArray()
        val turns = (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            StoredTurn(
                role = item.optString("role"),
                text = item.optString("text"),
                vote = item.optString("vote"),
                index = index,
            )
        }.filter { it.text.isNotBlank() }
        OpenedConversation(turns = turns, pinned = json.optBoolean("pinned"))
    }

    fun renameConversation(context: Context, conversationId: String, title: String): ApiResult<String> = guard {
        val json = authed(
            context,
            "/api/chat/rename",
            JSONObject().put("id", conversationId).put("title", title),
        )
        json.optString("title")
    }

    fun pinConversation(context: Context, conversationId: String, pinned: Boolean): ApiResult<Boolean> = guard {
        val json = authed(
            context,
            "/api/chat/pin",
            JSONObject().put("id", conversationId).put("pinned", pinned),
        )
        json.optBoolean("pinned")
    }

    fun deleteConversation(context: Context, conversationId: String): ApiResult<Boolean> = guard {
        authed(context, "/api/chat/delete", JSONObject().put("id", conversationId))
        true
    }

    // ---------------------------------------------------------------- task tab
    // These talk to Fo through the proxy. Nothing here invents a task: the list and
    // the transcripts are his real Fo conversations.

    private fun getJson(path: String, token: String?): JSONObject {
        val connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            if (token != null) setRequestProperty("Authorization", "Bearer $token")
        }
        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else (connection.errorStream ?: connection.inputStream)
            val text = stream.bufferedReader().use(BufferedReader::readText)
            if (code in 200..299) JSONObject(text) else throw HttpError(code, text)
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Whether this account may see the Task tab. The Task tab acts on the owner's own
     * Fo account, so the server decides and the app never assumes.
     */
    fun taskAllowed(context: Context): ApiResult<AccountInfo> = guard {
        val json = getJson("/api/me", TokenStore.access(context))
        AccountInfo(
            accountId = json.optString("accountId", ""),
            task = json.optBoolean("task", false),
            taskOwner = json.optBoolean("taskOwner", false),
            notebooks = json.optBoolean("notebooks", false),
            scheduled = json.optBoolean("scheduled", false),
            images = json.optBoolean("images", false),
            students = json.optBoolean("students", false),
            hasPassword = json.optBoolean("hasPassword", true),
        )
    }

    private fun authed(context: Context, path: String, body: JSONObject, timeoutMs: Int = 70_000): JSONObject {
        val token = TokenStore.access(context)
            ?: throw HttpError(401, "{\"error\":{\"message\":\"You are signed out.\"}}")
        return post(path, body, token, timeoutMs)
    }

    private fun notebookRow(obj: JSONObject) = NotebookSummary(
        id = obj.getString("id"), name = obj.getString("name"), count = obj.optInt("count"),
    )

    private fun notebookRequest(context: Context, operation: String, body: JSONObject = JSONObject()): JSONObject {
        val used = TokenStore.access(context) ?: throw HttpError(401, "{}")
        val path = "/api/notebooks/$operation"
        return try {
            post(path, body, used, 18_000)
        } catch (error: HttpError) {
            if (error.code != 401 || !refresh(context)) throw error
            post(path, body, TokenStore.access(context), 18_000)
        }
    }

    private fun settingsCall(context: Context, action: String, body: JSONObject = JSONObject()): JSONObject {
        val used = TokenStore.access(context) ?: throw HttpError(401, "{}")
        val path = "/api/settings/" + action
        return try {
            post(path, body, used, 30_000)
        } catch (error: HttpError) {
            if (error.code != 401 || !refresh(context)) throw error
            post(path, body, TokenStore.access(context), 30_000)
        }
    }

    fun settingsOverview(context: Context): ApiResult<SettingsOverview> = guard {
        val json = settingsCall(context, "overview")
        val usage = json.getJSONObject("usage")
        val prefs = json.optJSONObject("prefs")
        val facts = json.optJSONArray("memory") ?: JSONArray()
        val models = json.optJSONArray("models") ?: JSONArray()
        val about = json.optJSONObject("about")
        SettingsOverview(
            email = json.getJSONObject("account").optString("email"),
            name = json.getJSONObject("account").optString("name"),
            accountId = TokenStore.accountId(context).orEmpty(),
            usage = SettingsUsage(
                taskRuns = usage.optInt("taskRuns"), taskLimit = usage.optInt("taskLimit"),
                modelCalls = usage.optInt("modelCalls"), chars = usage.optInt("chars"),
                chats = usage.optInt("chats"), notebooks = usage.optInt("notebooks"),
                images = usage.optInt("images"), scheduled = usage.optInt("scheduled"),
                facts = usage.optInt("facts"),
            ),
            prefs = buildMap {
                prefs?.keys()?.forEach { key -> put(key, prefs.optBoolean(key)) }
            },
            theme = json.optString("theme", "warm"),
            memory = (0 until facts.length()).map { facts.optString(it) },
            models = (0 until models.length()).map { models.optString(it) },
            appVersion = about?.optString("app").orEmpty(),
            serverName = about?.optString("server").orEmpty(),
        )
    }

    fun settingsPrefs(context: Context, body: JSONObject): ApiResult<Boolean> = guard {
        settingsCall(context, "prefs", body)
        true
    }

    fun settingsMemory(context: Context, add: String? = null, remove: String? = null): ApiResult<List<String>> = guard {
        val body = JSONObject()
        if (add != null) body.put("add", add)
        if (remove != null) body.put("remove", remove)
        val rows = settingsCall(context, "memory", body).optJSONArray("facts") ?: JSONArray()
        (0 until rows.length()).map { rows.optString(it) }
    }

    fun settingsReport(context: Context, text: String): ApiResult<Boolean> = guard {
        settingsCall(context, "report", JSONObject().put("text", text)).optBoolean("saved")
    }

    fun settingsWebTest(context: Context): ApiResult<WebReadResult> = guard {
        val json = settingsCall(context, "web-test")
        WebReadResult(json.optString("url"), json.optString("title"), json.optInt("status"))
    }

    fun settingsExport(context: Context): ApiResult<String> = guard {
        settingsCall(context, "export").toString(2)
    }

    fun settingsClearHistory(context: Context): ApiResult<Int> = guard {
        settingsCall(context, "clear-history").optInt("removed")
    }

    private fun scheduledRow(obj: JSONObject) = ScheduledRun(
        id = obj.getString("id"),
        title = obj.optString("title", "Scheduled run"),
        prompt = obj.optString("prompt", ""),
        runAt = obj.optString("runAt", ""),
        state = obj.optString("state", "scheduled"),
        error = obj.optString("error").takeIf { it.isNotBlank() },
    )

    private fun scheduledRequest(context: Context, operation: String, body: JSONObject = JSONObject()): JSONObject {
        val used = TokenStore.access(context) ?: throw HttpError(401, "{}")
        val path = "/api/scheduled/$operation"
        return try {
            post(path, body, used, 18_000)
        } catch (error: HttpError) {
            if (error.code != 401 || !refresh(context)) throw error
            post(path, body, TokenStore.access(context), 18_000)
        }
    }

    fun imageList(context: Context): ApiResult<List<ChatImage>> = guard {
        val used = TokenStore.access(context) ?: throw HttpError(401, "{}")
        val rows = post("/api/images/list", JSONObject(), used, 18_000).getJSONArray("images")
        (0 until rows.length()).map {
            val row = rows.getJSONObject(it)
            ChatImage(row.getString("id"), row.optString("title", "New chat"),
                row.optString("conversationId"), row.optString("at"))
        }
    }

    /** The picture itself, decoded for the viewer. A broken one returns null rather than a placeholder. */
    fun imageOpen(context: Context, id: String): ApiResult<androidx.compose.ui.graphics.ImageBitmap?> = guard {
        val used = TokenStore.access(context) ?: throw HttpError(401, "{}")
        val dataUrl = post("/api/images/get", JSONObject().put("id", id), used, 30_000).getString("dataUrl")
        decodeDataUrl(dataUrl)
    }

    /** A small decode for the grid: the same picture, sampled down so a list stays light. */
    fun imageThumb(context: Context, id: String): ApiResult<androidx.compose.ui.graphics.ImageBitmap?> = guard {
        val used = TokenStore.access(context) ?: throw HttpError(401, "{}")
        val dataUrl = post("/api/images/get", JSONObject().put("id", id), used, 30_000).getString("dataUrl")
        val comma = dataUrl.indexOf(',')
        if (comma <= 0) null else {
            val bytes = android.util.Base64.decode(dataUrl.substring(comma + 1), android.util.Base64.DEFAULT)
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 320 && bounds.outHeight / (sample * 2) >= 320) sample *= 2
            val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
        }
    }

    private fun decodeDataUrl(dataUrl: String): androidx.compose.ui.graphics.ImageBitmap? {
        val comma = dataUrl.indexOf(',')
        if (comma <= 0) return null
        val bytes = android.util.Base64.decode(dataUrl.substring(comma + 1), android.util.Base64.DEFAULT)
        val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        return bitmap.asImageBitmap()
    }

    fun scheduledList(context: Context): ApiResult<List<ScheduledRun>> = guard {
        val rows = scheduledRequest(context, "list").getJSONArray("runs")
        (0 until rows.length()).map { scheduledRow(rows.getJSONObject(it)) }
    }

    fun scheduledCreate(context: Context, title: String, prompt: String, at: java.time.Instant): ApiResult<ScheduledRun> = guard {
        scheduledRow(
            scheduledRequest(context, "create", JSONObject()
                .put("title", title)
                .put("prompt", prompt)
                .put("runAt", at.toString())).getJSONObject("run"),
        )
    }

    fun scheduledCancel(context: Context, id: String): ApiResult<ScheduledRun> = guard {
        scheduledRow(scheduledRequest(context, "cancel", JSONObject().put("id", id)).getJSONObject("run"))
    }

    fun notebookList(context: Context): ApiResult<List<NotebookSummary>> = guard {
        val rows = notebookRequest(context, "list").getJSONArray("notebooks")
        (0 until rows.length()).map { notebookRow(rows.getJSONObject(it)) }
    }

    fun notebookOpen(context: Context, id: String): ApiResult<OpenNotebook> = guard {
        val result = notebookRequest(context, "open", JSONObject().put("id", id))
        val rows = result.getJSONArray("chats")
        OpenNotebook(notebookRow(result.getJSONObject("notebook")),
            (0 until rows.length()).map {
                val chat = rows.getJSONObject(it)
                ChatSummary(chat.getString("id"), chat.optString("title", "New chat"), chat.optString("updatedAt"),
                    chat.optInt("turnCount"), isTask = false, pinned = chat.optBoolean("pinned"))
            })
    }

    fun notebookCreate(context: Context, name: String): ApiResult<NotebookSummary> = guard {
        notebookRow(notebookRequest(context, "create", JSONObject().put("name", name)).getJSONObject("notebook"))
    }

    fun notebookRename(context: Context, id: String, name: String): ApiResult<NotebookSummary> = guard {
        notebookRow(notebookRequest(context, "rename", JSONObject().put("id", id).put("name", name)).getJSONObject("notebook"))
    }

    fun notebookMembership(context: Context, id: String, chatId: String, add: Boolean): ApiResult<NotebookSummary> = guard {
        notebookRow(notebookRequest(context, if (add) "add" else "remove",
            JSONObject().put("id", id).put("chatId", chatId)).getJSONObject("notebook"))
    }

    fun notebookDelete(context: Context, id: String): ApiResult<Boolean> = guard {
        notebookRequest(context, "delete", JSONObject().put("id", id)).getBoolean("deleted")
    }

    fun taskConversations(context: Context): ApiResult<List<TaskConversation>> = guard {
        val json = authed(context, "/api/task/conversations", JSONObject())
        val array = json.optJSONArray("conversations") ?: JSONArray()
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            TaskConversation(
                id = item.optString("id"),
                title = item.optString("title"),
                channel = item.optString("channel"),
                startedAt = item.optString("startedAt"),
            )
        }.filter { it.id.isNotBlank() }
    }

    private fun readTaskTranscript(context: Context, conversationId: String): TaskTranscript {
        val json = authed(context, "/api/task/conversation", JSONObject().put("id", conversationId))
        val array = json.optJSONArray("turns") ?: JSONArray()
        val turns = (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            TaskTurn(role = item.optString("role"), text = item.optString("text"), stopped = item.optBoolean("stopped"))
        }.filter { it.text.isNotBlank() }
        return TaskTranscript(turns, json.optString("status"), json.optString("progress"), json.optString("error"))
    }

    fun taskTranscript(context: Context, conversationId: String): ApiResult<List<TaskTurn>> = guard {
        readTaskTranscript(context, conversationId).turns
    }

    fun taskTranscriptState(context: Context, conversationId: String): ApiResult<TaskTranscript> = guard {
        readTaskTranscript(context, conversationId)
    }

    /**
     * A task message that carries the text of a page he opened himself. The server treats it as
     * evidence, which is the honest route for portals that refuse our own fetch.
     */
    fun taskSendWithPage(
        context: Context,
        message: String,
        pageUrl: String,
        pageText: String,
        conversationId: String?,
    ): ApiResult<TaskReply> = guard {
        val body = JSONObject().put("message", message).put("pageText", pageText).put("pageUrl", pageUrl)
        if (!conversationId.isNullOrBlank()) body.put("conversationId", conversationId)
        val json = authed(context, "/api/task/send", body, timeoutMs = 75_000)
        TaskReply(
            status = json.optString("status", "complete"),
            reply = json.optString("reply"),
            progress = json.optString("progress"),
            conversationId = json.optString("conversationId"),
            error = json.optString("error"),
        )
    }

    fun taskSend(context: Context, message: String, conversationId: String?): ApiResult<TaskReply> = guard {
        val body = JSONObject().put("message", message)
        if (!conversationId.isNullOrBlank()) body.put("conversationId", conversationId)
        val json = authed(context, "/api/task/send", body, timeoutMs = 75_000)
        TaskReply(
            status = json.optString("status", "complete"),
            reply = json.optString("reply"),
            progress = json.optString("progress"),
            conversationId = json.optString("conversationId"),
            error = json.optString("error"),
        )
    }

    fun taskReply(context: Context, conversationId: String): ApiResult<TaskReply> = guard {
        val json = authed(context, "/api/task/reply", JSONObject().put("conversationId", conversationId), timeoutMs = 70_000)
        TaskReply(
            status = json.optString("status", "complete"),
            reply = json.optString("reply"),
            progress = json.optString("progress"),
            conversationId = json.optString("conversationId"),
            error = json.optString("error"),
        )
    }

    fun taskRename(context: Context, conversationId: String, title: String): ApiResult<String> = guard {
        val json = authed(
            context,
            "/api/task/rename",
            JSONObject().put("conversationId", conversationId).put("title", title),
        )
        json.optString("title")
    }

    fun taskDelete(context: Context, conversationId: String): ApiResult<Boolean> = guard {
        authed(context, "/api/task/delete", JSONObject().put("conversationId", conversationId))
        true
    }

    /** Ask a running task to end at its next step. The server ends it cleanly and marks it stopped. */
    fun taskStop(context: Context, conversationId: String): ApiResult<String> = guard {
        val json = authed(context, "/api/task/stop", JSONObject().put("conversationId", conversationId))
        json.optString("status", "")
    }

    /** Record a vote on one answer turn. The server keeps it with the turn. */
    fun vote(context: Context, conversationId: String, turnIndex: Int, vote: String): ApiResult<String> = guard {
        val json = authed(
            context,
            "/api/chat/vote",
            JSONObject().put("conversationId", conversationId).put("index", turnIndex).put("vote", vote),
        )
        json.optString("vote", "")
    }

    fun taskCall(context: Context): ApiResult<TaskCall> = guard {
        val json = authed(context, "/api/task/call", JSONObject())
        TaskCall(url = json.optString("url"), expiresInMinutes = json.optInt("expiresInMinutes", 10))
    }

    fun signOutEverywhere(context: Context): ApiResult<Unit> = guard {
        val token = TokenStore.access(context)
        if (!token.isNullOrBlank()) {
            post("/api/signout-all", JSONObject(), token, readTimeoutMs = 30_000)
        }
        TokenStore.clear(context)
    }

    fun deleteAccount(context: Context, password: String, confirm: String = ""): ApiResult<Unit> = guard {
        val token = TokenStore.access(context)
        if (token.isNullOrBlank()) throw IOException("not signed in")
        post(
            "/api/delete-account",
            JSONObject().put("password", password).put("confirm", confirm),
            token,
            readTimeoutMs = 30_000,
        )
        TokenStore.clear(context)
    }
}
