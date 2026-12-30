
package com.onepiece.ai

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiApi {

    private const val MODEL = "gemini-3.5-flash"

    fun generateReply(
        apiKey: String,
        history: List<ChatMessage>
    ): String {

        var connection: HttpURLConnection? = null

        try {

            if (apiKey.isBlank()) {
                return "Error: Gemini API key is missing."
            }

            if (history.isEmpty()) {
                return "Error: Please enter a message."
            }

            val contents = JSONArray()

            history.forEach { message ->

                val content = JSONObject()
                content.put(
                    "role",
                    if (message.isUser) "user" else "model"
                )

                val parts = JSONArray()
                parts.put(
                    JSONObject().put("text", message.text)
                )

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

                    1. Understand the user's complete conversation, not just the latest message.
                    2. Remember and use earlier messages in the current conversation when relevant.
                    3. Respond naturally in the language the user uses, including Hindi, Urdu, Hinglish and English.
                    4. Give accurate, useful and clear answers.
                    5. Explain complicated things in simple steps when needed.
                    6. Follow the user's instructions carefully.
                    7. Be friendly, conversational and respectful.
                    8. Never invent facts, sources, links or capabilities.
                    9. If you do not know something, say so honestly.
                    10. Do not claim to have searched the internet unless a search tool actually provided results.

                    Keep answers focused on what the user asks.
                    """.trimIndent()
                )
            )

            systemInstruction.put("parts", systemParts)

            val generationConfig = JSONObject()
            generationConfig.put("temperature", 0.7)
            generationConfig.put("topP", 0.95)
            generationConfig.put("maxOutputTokens", 8192)

            val requestBody = JSONObject()
            requestBody.put("systemInstruction", systemInstruction)
            requestBody.put("contents", contents)
            requestBody.put("generationConfig", generationConfig)

            val url = URL(
                "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"
            )

            connection = url.openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.connectTimeout = 20000
            connection.readTimeout = 90000
            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json"
            )

            connection.setRequestProperty(
                "x-goog-api-key",
                apiKey
            )

            connection.outputStream.use { output ->
                output.write(
                    requestBody.toString().toByteArray(Charsets.UTF_8)
                )
            }

            val responseCode = connection.responseCode

            val responseText = if (responseCode in 200..299) {
                connection.inputStream.bufferedReader().use {
                    it.readText()
                }
            } else {
                connection.errorStream?.bufferedReader()?.use {
                    it.readText()
                } ?: "Unknown API error"
            }

            if (responseCode !in 200..299) {

                val errorMessage = try {
                    JSONObject(responseText)
                        .optJSONObject("error")
                        ?.optString("message")
                        ?: responseText
                } catch (e: Exception) {
                    responseText
                }

                return "Error: Gemini API ($responseCode): $errorMessage"
            }

            val response = JSONObject(responseText)

            val candidates = response.optJSONArray("candidates")
                ?: return "Error: Gemini returned no response."

            if (candidates.length() == 0) {
                return "Error: Gemini could not generate an answer."
            }

            val candidate = candidates.optJSONObject(0)
                ?: return "Error: Invalid Gemini response."

            val responseContent = candidate.optJSONObject("content")
                ?: return "Error: Gemini response content is missing."

            val responseParts = responseContent.optJSONArray("parts")
                ?: return "Error: Gemini response parts are missing."

            val answer = StringBuilder()

            for (i in 0 until responseParts.length()) {

                val part = responseParts.optJSONObject(i)

                val text = part?.optString("text")
                    ?.takeIf { it.isNotBlank() }

                if (text != null) {
                    answer.append(text)
                }
            }

            val finalAnswer = answer.toString().trim()

            if (finalAnswer.isBlank()) {
                return "Error: Gemini returned an empty answer."
            }

            return finalAnswer

        } catch (e: Exception) {

            return "Error: ${e.message ?: "Unable to connect to Gemini."}"

        } finally {

            connection?.disconnect()
        }
    }
}
