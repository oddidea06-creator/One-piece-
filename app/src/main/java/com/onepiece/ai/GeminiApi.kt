
package com.onepiece.ai

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiApi {

    private const val MODEL_NAME = "gemini-3.5-flash"

    private const val BASE_URL =
        "https://generativelanguage.googleapis.com/v1beta/models/"

    fun generateReply(
        apiKey: String,
        history: List<ChatMessage>
    ): String {

        require(apiKey.isNotBlank()) {
            "Gemini API key is missing. Please add your API key in Settings."
        }

        require(history.isNotEmpty()) {
            "Message history is empty."
        }

        var connection: HttpURLConnection? = null

        try {
            val url = URL(
                BASE_URL + MODEL_NAME + ":generateContent"
            )

            connection = url.openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.connectTimeout = 20000
            connection.readTimeout = 60000
            connection.doOutput = true
            connection.doInput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json; charset=UTF-8"
            )

            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            connection.setRequestProperty(
                "x-goog-api-key",
                apiKey.trim()
            )

            val contents = JSONArray()

            for (message in history) {
                if (message.text.isBlank()) continue

                val role = if (message.isUser) {
                    "user"
                } else {
                    "model"
                }

                val content = JSONObject()
                    .put("role", role)
                    .put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put("text", message.text)
                        )
                    )

                contents.put(content)
            }

            if (contents.length() == 0) {
                throw Exception("No valid messages to send.")
            }

            val requestBody = JSONObject()
                .put("contents", contents)

            connection.outputStream.use { output ->
                output.write(
                    requestBody.toString().toByteArray(Charsets.UTF_8)
                )
                output.flush()
            }

            val responseCode = connection.responseCode

            val responseText = if (responseCode in 200..299) {
                connection.inputStream.bufferedReader().use {
                    it.readText()
                }
            } else {
                connection.errorStream?.bufferedReader()?.use {
                    it.readText()
                } ?: ""
            }

            val response = try {
                JSONObject(responseText)
            } catch (_: Exception) {
                throw Exception(
                    "Invalid response from Gemini. Please try again."
                )
            }

            if (responseCode !in 200..299) {
                val errorMessage = response
                    .optJSONObject("error")
                    ?.optString("message")
                    ?.takeIf { it.isNotBlank() }

                throw Exception(
                    errorMessage ?: "Gemini API error: HTTP $responseCode"
                )
            }

            val candidates = response.optJSONArray("candidates")

            if (candidates == null || candidates.length() == 0) {
                val blockReason = response
                    .optJSONObject("promptFeedback")
                    ?.optString("blockReason")

                if (!blockReason.isNullOrBlank()) {
                    throw Exception(
                        "Gemini blocked this prompt: $blockReason"
                    )
                }

                throw Exception(
                    "Gemini returned an empty response. Please try again."
                )
            }

            val candidate = candidates.optJSONObject(0)
                ?: throw Exception("Invalid Gemini response.")

            val finishReason = candidate.optString("finishReason")

            if (
                finishReason == "SAFETY" ||
                finishReason == "RECITATION" ||
                finishReason == "BLOCKLIST" ||
                finishReason == "PROHIBITED_CONTENT"
            ) {
                throw Exception(
                    "Gemini could not answer because the response was blocked: $finishReason"
                )
            }

            val parts = candidate
                .optJSONObject("content")
                ?.optJSONArray("parts")

            if (parts == null || parts.length() == 0) {
                throw Exception("Gemini did not return any text.")
            }

            val reply = StringBuilder()

            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                val text = part.optString("text", "")

                if (text.isNotBlank()) {
                    if (reply.isNotEmpty()) {
                        reply.append("\n")
                    }
                    reply.append(text)
                }
            }

            val finalReply = reply.toString().trim()

            if (finalReply.isBlank()) {
                throw Exception("Gemini returned an empty message.")
            }

            return finalReply

        } catch (e: Exception) {
            throw Exception(
                e.message ?: "Unable to connect to Gemini. Please try again.",
                e
            )
        } finally {
            connection?.disconnect()
        }
    }
}
