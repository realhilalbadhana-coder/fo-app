package com.hilal.fochat

import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

sealed class ApiResult {
    data class Ok(val answer: String, val conversationId: String, val latencyMs: Int) : ApiResult()
    data class Failure(val message: String) : ApiResult()
}

/** Talks to the proxy. The Wajo key never reaches this app. */
object Api {
    private val baseUrl = BuildConfig.API_BASE_URL.trimEnd('/')

    fun chat(userId: String, message: String, conversationId: String?): ApiResult {
        val payload = JSONObject().put("userId", userId).put("message", message)
        if (conversationId != null) payload.put("conversationId", conversationId)
        val body = payload.toString()

        var connection: HttpURLConnection? = null
        return try {
            connection = (URL("$baseUrl/api/chat").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 95_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else (connection.errorStream ?: connection.inputStream)
            val text = stream.bufferedReader().use(BufferedReader::readText)
            if (code in 200..299) {
                val json = JSONObject(text)
                val answer = json.optString("answer")
                val conversation = json.optString("conversationId")
                if (answer.isBlank()) {
                    ApiResult.Failure("The server answered with an empty reply (HTTP $code).")
                } else {
                    ApiResult.Ok(answer, conversation, json.optInt("latencyMs"))
                }
            } else {
                ApiResult.Failure(describeError(code, text))
            }
        } catch (e: SocketTimeoutException) {
            ApiResult.Failure("The server took too long to answer (over 95 seconds). Check your connection and try again.")
        } catch (e: IOException) {
            ApiResult.Failure("Can't reach the server. Check your internet connection and try again (${e.javaClass.simpleName}).")
        } finally {
            connection?.disconnect()
        }
    }

    private fun describeError(code: Int, text: String): String {
        val message = try {
            JSONObject(text).optJSONObject("error")?.optString("message")
        } catch (e: Exception) {
            null
        }
        return when {
            !message.isNullOrBlank() -> message
            code == 504 -> "The server waited too long for Fo (HTTP 504). Try again."
            code == 502 -> "The server could not get an answer from Fo (HTTP 502). Try again."
            else -> "The server returned an error (HTTP $code)."
        }
    }
}
