
package com.onepiece.ai

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiApi {

    private const val MODEL = "gemini-3.8-flash"

    private const val SYSTEM_INSTRUCTION = """
You are ONE PIECE AI, an intelligent, helpful and natural conversational AI assistant.

Your goals:
1. Understand the user's complete conversation, not just the latest message.
2. Use previous messages to understand context and follow-up questions.
3. Give accurate, useful, clear and well-structured answers.
4. Respond in the same language as the user. Understand Hindi, Urdu, Hinglish and English.
5. Explain difficult topics in simple language when needed.
6. For coding tasks, provide complete, practical and technically correct code.
7. Never pretend that you searched the internet, opened a file, ran code or verified something when you did not.
8. If you are uncertain, say so honestly.
9. Ask a clarification question only when it is genuinely necessary.
10. Avoid unnecessary repetition and generic introductions.
11. Be friendly, conversational and natural.
12. Follow the user's requested format and level of detail.

You are the AI assistant inside the ONE PIECE AI application.
"""

    fun generateReply(
        apiKey: String,
        history: List<ChatMessage>
    ): String {

        var connection: HttpURLConnection? = null

        return try {

            if (apiKey.isBlank()) {
                throw Exception("API key is missing.")
            }

            if (history.isEmpty()) {
                throw Exception("There is no message to send.")
            }

            val url = URL(
                "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"
            )

            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 90000
                doOutput = true

                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
            }

            val contents = JSONArray()

            history.forEach { message ->

                val text = message.text.trim()

                if (text.isNotEmpty()) {
                    contents.put(
                        JSONObject().apply {
                            put(
                                "role",
                                if (message.isUser) "user" else "model"
                            )

                            put(
                                "parts",
                                JSONArray().put(
                                    JSONObject().put("text", text)
                                )
                            )
                        }
                    )
                }
            }

            val requestBody = JSONObject().apply {

                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put(
                                "text",
                                SYSTEM_INSTRUCTION
                            )
                        )
                    )
                )

                put("contents", contents)

                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.7)
                        put("topP", 0.95)
                        put("maxOutputTokens", 8192)
                    }
                )
            }

            connection.outputStream.use { output ->
                output.write(
                    requestBody.toString().toByteArray(Charsets.UTF_8)
                )
            }

            val statusCode = connection.responseCode

            val responseStream = if (statusCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val responseText = responseStream?.bufferedReader()?.use {
                it.readText()
            } ?: ""

            if (statusCode !in 200..299) {

                val errorMessage = try {
                    JSONObject(responseText)
                        .getJSONObject("error")
                        .optString("message", "Unknown API error")
                } catch (_: Exception) {
                    "HTTP $statusCode"
                }

                throw Exception(errorMessage)
            }

            val responseJson = JSONObject(responseText)

            val candidates = responseJson.optJSONArray("candidates")
                ?: throw Exception("Gemini returned no candidates.")

            if (candidates.length() == 0) {
                throw Exception("Gemini returned an empty response.")
            }

            val candidate = candidates.getJSONObject(0)

            val content = candidate.optJSONObject("content")
                ?: throw Exception(
                    "Gemini did not return readable content."
                )

            val parts = content.optJSONArray("parts")
                ?: throw Exception("Gemini returned no text parts.")

            val answer = StringBuilder()

            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i)
                val text = part?.optString("text", "").orEmpty()

                if (text.isNotBlank()) {
                    if (answer.isNotEmpty()) answer.append("\n")
                    answer.append(text)
                }
            }

            answer.toString().trim().ifBlank {
                val reason = candidate.optString(
                    "finishReason",
                    "UNKNOWN"
                )

                "Gemini could not produce a text answer. Reason: $reason"
            }

        } catch (e: Exception) {

            "Error: ${e.message ?: "Unable to connect to Gemini"}"

        } finally {
            connection?.disconnect()
        }
    }
}
