package com.onepiece.ai

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

object GeminiApi {

    private const val MODEL = "gemini-3.8-flash"

    private const val API_URL =
        "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:streamGenerateContent?alt=sse"

    private const val CONNECT_TIMEOUT = 20000
    private const val READ_TIMEOUT = 120000

    private const val MAX_RETRIES = 2
    private const val MAX_OUTPUT_TOKENS = 8192

    private const val MAX_HISTORY_MESSAGES = 40
    private const val MAX_MESSAGE_CHARS = 30000

    private const val MAX_ERROR_CHARS = 1000

    private const val SYSTEM_INSTRUCTION = """
You are ONE PIECE AI, an intelligent personal AI assistant.

Your responsibilities:
1. Understand the user's complete conversation.
2. Use earlier conversation messages when relevant.
3. Respond naturally in Hindi, Urdu, Hinglish and English.
4. Give accurate, useful and clear answers.
5. Explain complicated topics in simple steps.
6. Follow the user's instructions carefully.
7. Be friendly, conversational and respectful.
8. Never invent facts, sources, links or capabilities.
9. Be honest when you do not know something.
10. Never claim to search the internet unless a search tool actually provided results.

Keep answers focused on the user's request.
"""
    fun generateReply(
        apiKey: String,
        history: List<ChatMessage>,
        onChunk: (String) -> Unit = {}
    ): String {

        if (apiKey.isBlank()) {
            return "Error: Gemini API key is missing."
        }

        if (history.isEmpty()) {
            return "Error: Please enter a message."
        }

        val requestBody = try {
            createRequestBody(history)
        } catch (e: Exception) {
            return "Error: Could not prepare your message."
        }

        var attempt = 0

        while (attempt <= MAX_RETRIES) {

            var connection: HttpURLConnection? = null
            val answer = StringBuilder()

            try {
                connection = URL(API_URL)
                    .openConnection() as HttpURLConnection

                connection.requestMethod = "POST"
                connection.connectTimeout = CONNECT_TIMEOUT
                connection.readTimeout = READ_TIMEOUT
                connection.doOutput = true
                connection.useCaches = false
                connection.instanceFollowRedirects = false

                connection.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
                )

                connection.setRequestProperty(
                    "Accept",
                    "text/event-stream"
                )

                connection.setRequestProperty(
                    "x-goog-api-key",
                    apiKey.trim()
                )

                connection.outputStream.use { output ->
                    output.write(
                        requestBody.toByteArray(Charsets.UTF_8)
                    )
                    output.flush()
                }

                val responseCode = connection.responseCode

                if (responseCode !in 200..299) {

                    val errorText = try {
                        connection.errorStream
                            ?.bufferedReader(Charsets.UTF_8)
                            ?.use { it.readText() }
                            ?: ""
                    } catch (_: Exception) {
                        ""
                    }

                    val details = extractError(errorText)

                    if (
                        responseCode in listOf(
                            408, 500, 502, 503, 504
                        ) && attempt < MAX_RETRIES
                    ) {
                        attempt++
                        connection.disconnect()
                        connection = null

                        Thread.sleep(retryDelay(attempt))
                        continue
                    }

                    return when (responseCode) {
                        400 ->
                            "Error: Invalid request. $details"

                        401 ->
                            "Error: Invalid Gemini API key."

                        403 ->
                            "Error: API access denied. $details"

                        404 ->
                            "Error: Gemini model is unavailable: $MODEL"

                        408 ->
                            "Error: Gemini request timed out."

                        429 ->
                            "Error: Gemini quota or rate limit exceeded. $details"

                        500, 502, 503, 504 ->
                            "Error: Gemini server is temporarily unavailable. Please try again."

                        else ->
                            "Error: Gemini API HTTP $responseCode. $details"
                    }
                }

                val inputStream = connection.inputStream

                inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    readStream(reader) { chunk ->

                        answer.append(chunk)

                        try {
                            onChunk(chunk)
                        } catch (_: Exception) {
                            // UI callback failure must not stop the API stream.
                        }
                    }
                }

                val finalAnswer = answer.toString().trim()

                return finalAnswer.ifBlank {
                    "Error: Gemini returned an empty answer."
                }

            } catch (e: SocketTimeoutException) {

                if (answer.isNotEmpty()) {
                    return answer.toString().trim()
                }

                if (attempt < MAX_RETRIES) {
                    attempt++
                    connection?.disconnect()
                    connection = null

                    Thread.sleep(retryDelay(attempt))
                    continue
                }

                return "Error: Connection timed out. Please try again."

            } catch (e: IOException) {

                if (answer.isNotEmpty()) {
                    return answer.toString().trim()
                }

                if (attempt < MAX_RETRIES) {
                    attempt++
                    connection?.disconnect()
                    connection = null

                    Thread.sleep(retryDelay(attempt))
                    continue
                }

                return "Error: Network connection failed. Check your internet connection."

            } catch (e: InterruptedException) {

                Thread.currentThread().interrupt()

                return if (answer.isNotEmpty()) {
                    answer.toString().trim()
                } else {
                    "Error: Request was interrupted."
                }

            } catch (e: Exception) {

                return if (answer.isNotEmpty()) {
                    answer.toString().trim()
                } else {
                    "Error: ${e.message ?: "Unexpected Gemini error."}"
                }

            } finally {
                connection?.disconnect()
            }
        }

        return "Error: Unable to connect to Gemini."
    }
    private fun readStream(
        reader: BufferedReader,
        onChunk: (String) -> Unit
    ) {

        while (true) {

            val line = reader.readLine() ?: break

            if (!line.startsWith("data:")) {
                continue
            }

            val jsonText = line
                .removePrefix("data:")
                .trim()

            if (jsonText.isBlank() || jsonText == "[DONE]") {
                continue
            }

            val chunk = extractText(jsonText)

            if (chunk.isNotEmpty()) {
                onChunk(chunk)
            }
        }
    }

    private fun extractText(jsonText: String): String {

        return try {

            val response = JSONObject(jsonText)

            val candidates = response.optJSONArray("candidates")
                ?: return ""

            if (candidates.length() == 0) {
                return ""
            }

            val candidate = candidates.optJSONObject(0)
                ?: return ""

            val content = candidate.optJSONObject("content")
                ?: return ""

            val parts = content.optJSONArray("parts")
                ?: return ""

            val result = StringBuilder()

            for (i in 0 until parts.length()) {

                val part = parts.optJSONObject(i)
                    ?: continue

                if (part.optBoolean("thought", false)) {
                    continue
                }

                val text = part.optString("text", "")

                if (text.isNotBlank()) {
                    result.append(text)
                }
            }

            result.toString()

        } catch (_: Exception) {
            ""
        }
    }

    private fun createRequestBody(
        history: List<ChatMessage>
    ): String {

        val contents = JSONArray()

        val selectedHistory = history
            .takeLast(MAX_HISTORY_MESSAGES)

        selectedHistory.forEach { message ->

            val text = message.text
                .take(MAX_MESSAGE_CHARS)

            if (text.isBlank()) {
                return@forEach
            }

            val content = JSONObject()

            content.put(
                "role",
                if (message.isUser) "user" else "model"
            )

            val parts = JSONArray()

            parts.put(
                JSONObject().put("text", text)
            )

            content.put("parts", parts)

            contents.put(content)
        }

        if (contents.length() == 0) {
            throw IllegalArgumentException(
                "Conversation history is empty."
            )
        }

        val systemParts = JSONArray()

        systemParts.put(
            JSONObject().put(
                "text",
                SYSTEM_INSTRUCTION
            )
        )

        val systemInstruction = JSONObject()
        systemInstruction.put("parts", systemParts)

        val generationConfig = JSONObject()

        generationConfig.put(
            "maxOutputTokens",
            MAX_OUTPUT_TOKENS
        )

        val requestBody = JSONObject()

        requestBody.put(
            "systemInstruction",
            systemInstruction
        )

        requestBody.put(
            "contents",
            contents
        )

        requestBody.put(
            "generationConfig",
            generationConfig
        )

        return requestBody.toString()
    }
    private fun extractError(
        responseText: String
    ): String {

        if (responseText.isBlank()) {
            return "No additional error details."
        }

        return try {

            val root = JSONObject(responseText)

            val error = root.optJSONObject("error")

            val message = error
                ?.optString("message")
                ?.takeIf { it.isNotBlank() }

            (message ?: "Unknown API error.")
                .take(MAX_ERROR_CHARS)

        } catch (_: Exception) {

            "Could not read API error details."
        }
    }

    private fun retryDelay(
        attempt: Int
    ): Long {

        return when (attempt) {
            1 -> 2000L
            else -> 5000L
        }
    }
}
