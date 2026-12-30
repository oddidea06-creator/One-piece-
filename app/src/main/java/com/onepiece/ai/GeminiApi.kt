
package com.onepiece.ai

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiApi {

    private const val MODEL = "gemini-3.8-flash"

    fun generateReply(
        apiKey: String,
        prompt: String
    ): String {
        var connection: HttpURLConnection? = null

        return try {
            val url = URL(
                "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"
            )

            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 60000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
            }

            val requestBody = JSONObject().apply {
                put(
                    "contents",
                    org.json.JSONArray().put(
                        JSONObject().apply {
                            put(
                                "parts",
                                org.json.JSONArray().put(
                                    JSONObject().put("text", prompt)
                                )
                            )
                        }
                    )
                )
            }

            connection.outputStream.use { output ->
                output.write(
                    requestBody.toString().toByteArray(Charsets.UTF_8)
                )
            }

            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val responseText = stream?.bufferedReader()?.use {
                it.readText()
            } ?: ""

            if (statusCode !in 200..299) {
                val message = try {
                    JSONObject(responseText)
                        .getJSONObject("error")
                        .optString("message", "Gemini API error")
                } catch (_: Exception) {
                    "Gemini API error: HTTP $statusCode"
                }

                throw Exception(message)
            }

            val responseJson = JSONObject(responseText)
            val candidates = responseJson.optJSONArray("candidates")
                ?: throw Exception("Gemini returned no response.")

            if (candidates.length() == 0) {
                throw Exception("Gemini returned an empty response.")
            }

            val parts = candidates
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")

            val answer = StringBuilder()

            for (i in 0 until parts.length()) {
                answer.append(parts.getJSONObject(i).optString("text"))
            }

            answer.toString().ifBlank {
                "Gemini returned an empty response."
            }

        } catch (e: Exception) {
            "Error: ${e.message ?: "Unable to connect to Gemini"}"
        } finally {
            connection?.disconnect()
        }
    }
}
