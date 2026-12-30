
package com.onepiece.ai

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

object GeminiApi {

    private const val MODEL = "gemini-3.5-flash"
    private const val MAX_RETRIES = 2
    private const val CONNECT_TIMEOUT = 15000
    private const val READ_TIMEOUT = 90000
    private const val MAX_OUTPUT_TOKENS = 8192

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
        } catch (_: Exception) {
            return "Error: Could not prepare your message."
        }

        var attempt = 0

        while (attempt <= MAX_RETRIES) {
            var connection: HttpURLConnection? = null
            val answer = StringBuilder()

            try {
                val url = URL(
                    "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:streamGenerateContent?alt=sse"
                )

                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.connectTimeout = CONNECT_TIMEOUT
                connection.readTimeout = READ_TIMEOUT
                connection.doOutput = true

                connection.setRequestProperty(
                    "Content-Type", "application/json"
                )
                connection.setRequestProperty(
                    "Accept", "text/event-stream"
                )
                connection.setRequestProperty(
                    "x-goog-api-key", apiKey
                )

                connection.outputStream.use { output ->
                    output.write(requestBody.toByteArray(Charsets.UTF_8))
                }

                val responseCode = connection.responseCode

                if (responseCode !in 200..299) {
                    val errorText = connection.errorStream
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: ""

                    val details = extractError(errorText)

                    when (responseCode) {
                        400 -> return "Error: Invalid request. $details"
                        401 -> return "Error: Invalid Gemini API key."
                        403 -> return "Error: API access denied. $details"
                        404 -> return "Error: Gemini model unavailable: $MODEL"
                        429 -> return "Error: Gemini quota or rate limit exceeded. $details"

                        500, 502, 503, 504 -> {
                            if (attempt < MAX_RETRIES) {
                                attempt++
                                connection.disconnect()
                                connection = null
                                Thread.sleep(retryDelay(attempt))
                                continue
                            }

                            return "Error: Gemini server is busy. Please try again."
                        }

                        else -> return "Error: Gemini API HTTP $responseCode. $details"
                    }
                }

                connection.inputStream.bufferedReader().use { reader ->
                    readStream(reader) { chunk ->
                        answer.append(chunk)

                        try {
                            onChunk(chunk)
                        } catch (_: Exception) {
                            // Ignore UI callback errors.
                        }
                    }
                }

                return answer.toString().trim().ifBlank {
                    "Error: Gemini returned an empty answer."
                }

            } catch (e: SocketTimeoutException) {
                if (answer.isNotEmpty()) {
                    return answer.toString()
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
                    return answer.toString()
                }

                if (attempt < MAX_RETRIES) {
                    attempt++
                    connection?.disconnect()
                    connection = null
                    Thread.sleep(retryDelay(attempt))
                    continue
                }

                return "Error: Network connection failed."

            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                return if (answer.isNotEmpty()) {
                    answer.toString()
                } else {
                    "Error: Request was interrupted."
                }

            } catch (e: Exception) {
                return if (answer.isNotEmpty()) {
                    answer.toString()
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

            if (!line.startsWith("data:")) continue

            val jsonText = line.removePrefix("data:").trim()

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

            if (candidates.length() == 0) return ""

            val candidate = candidates.optJSONObject(0)
                ?: return ""

            val content = candidate.optJSONObject("content")
                ?: return ""

            val parts = content.optJSONArray("parts")
                ?: return ""

            val result = StringBuilder()

            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i)
                val text = part?.optString("text")
                    ?.takeIf { it.isNotBlank() }

                if (text != null) result.append(text)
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

        history.forEach { message ->
            val content = JSONObject()

            content.put(
                "role",
                if (message.isUser) "user" else "model"
            )

            val parts = JSONArray()
            parts.put(JSONObject().put("text", message.text))
            content.put("parts", parts)

            contents.put(content)
        }

        val systemInstruction = JSONObject()
        val systemParts = JSONArray()

        systemParts.put(
            JSONObject().put(
                "text",
                """
                You are ONE PIECE AI, an intelligent and helpful personal AI assistant.

                Your responsibilities:
                1. Understand the complete conversation.
                2. Remember earlier messages in the current conversation when relevant.
                3. Respond naturally in Hindi, Urdu, Hinglish and English.
                4. Give accurate, useful and clear answers.
                5. Explain complicated things in simple steps.
                6. Follow the user's instructions carefully.
                7. Be friendly, conversational and respectful.
                8. Never invent facts, sources, links or capabilities.
                9. Be honest when you do not know something.
                10. Never claim to search the internet unless a search tool actually provided results.

                Keep answers focused on what the user asks.
                """.trimIndent()
            )
        )

        systemInstruction.put("parts", systemParts)

        val generationConfig = JSONObject()
        generationConfig.put("maxOutputTokens", MAX_OUTPUT_TOKENS)

        val requestBody = JSONObject()
        requestBody.put("systemInstruction", systemInstruction)
        requestBody.put("contents", contents)
        requestBody.put("generationConfig", generationConfig)

        return requestBody.toString()
    }

    private fun extractError(responseText: String): String {
        if (responseText.isBlank()) {
            return "No additional error details."
        }

        return try {
            JSONObject(responseText)
                .optJSONObject("error")
                ?.optString("message")
                ?.takeIf { it.isNotBlank() }
                ?: "Unknown API error."
        } catch (_: Exception) {
            "Could not read API error details."
        }
    }

    private fun retryDelay(attempt: Int): Long {
        return when (attempt) {
            1 -> 2000L
            else -> 5000L
        }
    }
}
