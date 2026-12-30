
package com.onepiece.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object GeminiApi {

    private const val MODEL_NAME = "gemini-2.5-flash"

    private const val BASE_URL =
        "https://generativelanguage.googleapis.com/v1beta/models/"

    suspend fun generateReply(
        apiKey: String,
        history: List<ChatMessage>,
        onChunk: (String) -> Unit = {}
    ): String = withContext(Dispatchers.IO) {

        if (apiKey.isBlank()) {
            throw Exception("Gemini API key is missing.")
        }

        if (history.isEmpty()) {
            throw Exception("Please enter a message first.")
        }

        val url = URL("$BASE_URL$MODEL_NAME:generateContent")
        val connection = url.openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 20000
            connection.readTimeout = 60000
            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json"
            )
            connection.setRequestProperty(
                "x-goog-api-key",
                apiKey
            )

            val contents = JSONArray()

            history.forEach { message ->
                val parts = JSONArray().put(
                    JSONObject().put("text", message.text)
                )

                contents.put(
                    JSONObject()
                        .put(
                            "role",
                            if (message.isUser) "user" else "model"
                        )
                        .put("parts", parts)
                )
            }

            val requestBody = JSONObject()
                .put("contents", contents)

            connection.outputStream.use { output ->
                output.write(
                    requestBody.toString().toByteArray(Charsets.UTF_8)
                )
            }

            val responseCode = connection.responseCode

            val responseStream = if (responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val responseText = responseStream?.use { stream ->
                BufferedReader(
                    InputStreamReader(stream, Charsets.UTF_8)
                ).use { it.readText() }
            }.orEmpty()

            if (responseCode !in 200..299) {
                val errorMessage = try {
                    JSONObject(responseText)
                        .getJSONObject("error")
                        .optString("message", "Unknown API error")
                } catch (_: Exception) {
                    "Gemini API request failed."
                }

                throw Exception(
                    "Gemini Error ($responseCode): $errorMessage"
                )
            }

            val responseJson = JSONObject(responseText)

            val candidates = responseJson.optJSONArray("candidates")
                ?: throw Exception("Gemini returned no response.")

            if (candidates.length() == 0) {
                throw Exception("Gemini returned an empty response.")
            }

            val candidate = candidates.getJSONObject(0)
            val finishReason = candidate.optString("finishReason", "")

            if (finishReason == "SAFETY") {
                throw Exception(
                    "Gemini blocked this response for safety reasons. Try another prompt."
                )
            }

            val responseParts = candidate
                .optJSONObject("content")
                ?.optJSONArray("parts")
                ?: throw Exception(
                    "Gemini returned no text. Finish reason: $finishReason"
                )

            val replyBuilder = StringBuilder()

            for (i in 0 until responseParts.length()) {
                val part = responseParts.getJSONObject(i)
                val text = part.optString("text", "")

                if (text.isNotBlank()) {
                    replyBuilder.append(text)
                }
            }

            val reply = replyBuilder.toString().trim()

            if (reply.isBlank()) {
                throw Exception("Gemini returned an empty response.")
            }

            onChunk(reply)
            reply

        } finally {
            connection.disconnect()
        }
    }
}
