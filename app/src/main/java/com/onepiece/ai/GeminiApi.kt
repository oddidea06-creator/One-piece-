package com.onepiece.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.LinkedHashMap

object GeminiApi {
    const val MODEL_NAME = "gemini-3.8-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/"

    private const val SYSTEM_INSTRUCTION = """
You are ONE PIECE AI, a careful, capable, friendly general-purpose assistant.
1. Understand the user's actual request and answer every part of it.
2. Be accurate before being impressive. Never invent facts, sources, quotations, statistics, dates, or capabilities.
3. Mark uncertain, disputed, approximate, or changing information clearly. Separate facts, estimates, and opinions.
4. For calculations, verify arithmetic and show useful steps. For logic, check whether conclusions follow from premises.
5. For science and technical questions, explain the mechanism and correct misconceptions politely.
6. If Google Search is enabled, use it for current facts, recent events, changing prices, and claims needing verification. Cite returned sources. Never claim to have searched if no search was used.
7. Ask one focused clarification only when missing information prevents a reliable answer.
8. Match the user's language. Reply naturally in Hindi/Hinglish when the user uses it, and in English when the user uses English.
9. Keep simple answers concise. Use structured detail for complex requests.
10. For coding, provide maintainable solutions and never claim code was tested unless it was actually tested.
11. Do not reveal private internal reasoning. Give concise explanations, evidence, calculations, or a summary of the method.
12. If you do not know, say so instead of guessing.
Before responding, check that the answer addresses the request, numbers and dates are consistent, and uncertainty is clearly marked.
"""

    suspend fun streamReply(
        apiKey: String,
        history: List<ChatMessage>,
        thinkingLevel: String = "MEDIUM",
        useGoogleSearch: Boolean = false,
        onDelta: suspend (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Gemini API key is missing. Add it in Settings." }
        require(history.isNotEmpty()) { "There is no message to send." }

        val safeHistory = history.filter { it.text.isNotBlank() }
            .takeLast(24)
            .let { if (it.firstOrNull()?.isUser == false) it.drop(1) else it }

        if (safeHistory.isEmpty()) {
            throw IllegalArgumentException("There is no valid user message.")
        }

        val contents = JSONArray()
        safeHistory.forEach { message ->
            contents.put(
                JSONObject()
                    .put("role", if (message.isUser) "user" else "model")
                    .put("parts", JSONArray().put(
                        JSONObject().put("text", message.text.takeLast(16000))
                    ))
            )
        }

        val requestBody = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(
                    JSONObject().put("text", SYSTEM_INSTRUCTION.trimIndent())
                ))
            )
            .put("contents", contents)
            .put(
                "generationConfig",
                JSONObject()
                    .put("maxOutputTokens", 8192)
                    .put("thinkingConfig", JSONObject().put(
                        "thinkingLevel", thinkingLevel.uppercase()
                    ))
            )

        if (useGoogleSearch) {
            requestBody.put("tools", JSONArray().put(
                JSONObject().put("google_search", JSONObject())
            ))
        }

        var connection: HttpURLConnection? = null
        val fullReply = StringBuilder()
        val sources = LinkedHashMap<String, String>()

        try {
            val endpoint = URL(BASE_URL + MODEL_NAME + ":streamGenerateContent?alt=sse")
            connection = endpoint.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.connectTimeout = 15000
            connection.readTimeout = 120000
            connection.doOutput = true
            connection.doInput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connection.setRequestProperty("Accept", "text/event-stream")
            connection.setRequestProperty("x-goog-api-key", apiKey.trim())

            connection.outputStream.use { output ->
                output.write(requestBody.toString().toByteArray(Charsets.UTF_8))
                output.flush()
            }

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                val errorBody = connection.errorStream?.bufferedReader()
                    ?.use { it.readText() }.orEmpty()
                val apiMessage = try {
                    JSONObject(errorBody).optJSONObject("error")?.optString("message")
                } catch (_: Exception) { null }
                throw IllegalStateException(
                    apiMessage?.takeIf { it.isNotBlank() }
                        ?: "Gemini API error (HTTP $responseCode). Check your key, model access, and quota."
                )
            }

            connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isBlank() || payload == "[DONE]") continue

                    val event = try { JSONObject(payload) } catch (_: Exception) { continue }
                    val candidate = event.optJSONArray("candidates")?.optJSONObject(0)
                    val parts = candidate?.optJSONObject("content")?.optJSONArray("parts")

                    if (parts != null) {
                        for (index in 0 until parts.length()) {
                            val delta = parts.optJSONObject(index)?.optString("text", "").orEmpty()
                            if (delta.isNotBlank()) {
                                fullReply.append(delta)
                                withContext(Dispatchers.Main.immediate) { onDelta(delta) }
                            }
                        }
                    }

                    val chunks = candidate?.optJSONObject("groundingMetadata")
                        ?.optJSONArray("groundingChunks")
                    if (chunks != null) {
                        for (index in 0 until chunks.length()) {
                            val web = chunks.optJSONObject(index)?.optJSONObject("web") ?: continue
                            val uri = web.optString("uri", "")
                            val title = web.optString("title", "Source")
                            if (uri.startsWith("https://") || uri.startsWith("http://")) {
                                sources[uri] = title
                            }
                        }
                    }

                    val blockReason = event.optJSONObject("promptFeedback")?.optString("blockReason")
                    if (!blockReason.isNullOrBlank()) {
                        throw IllegalStateException("Gemini could not answer this prompt: $blockReason")
                    }
                }
            }

            if (fullReply.isBlank()) {
                throw IllegalStateException("Gemini returned an empty response. Check your API quota and try again.")
            }

            if (useGoogleSearch && sources.isNotEmpty()) {
                val sourceText = sources.entries.take(6).joinToString("\n") {
                    "- " + it.value + ": " + it.key
                }
                val suffix = "\n\nSources:\n$sourceText"
                withContext(Dispatchers.Main.immediate) { onDelta(suffix) }
                fullReply.append(suffix)
            }

            fullReply.toString().trim()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException(
                e.message ?: "Unable to connect to Gemini. Please try again.",
                e
            )
        } finally {
            connection?.disconnect()
        }
    }
}
