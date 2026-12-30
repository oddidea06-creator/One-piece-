
package com.onepiece.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object ChatStorage {

    private const val PREFS_NAME = "one_piece_chat_storage"
    private const val CHATS_KEY = "saved_chats"

    private fun getPreferences(context: Context) =
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    // Save or update a conversation
    fun saveChat(
        context: Context,
        session: ChatSession
    ) {
        synchronized(this) {
            val chats = getChats(context).toMutableList()

            val existingIndex = chats.indexOfFirst {
                it.id == session.id
            }

            if (existingIndex >= 0) {
                chats[existingIndex] = session
            } else {
                chats.add(session)
            }

            saveAllChats(context, chats)
        }
    }

    // Get all saved conversations
    fun getChats(context: Context): List<ChatSession> {
        synchronized(this) {
            val savedData = getPreferences(context)
                .getString(CHATS_KEY, "[]")
                ?: "[]"

            return try {
                val jsonArray = JSONArray(savedData)
                val chats = mutableListOf<ChatSession>()

                for (i in 0 until jsonArray.length()) {
                    val chatObject = jsonArray.optJSONObject(i)
                        ?: continue

                    val messagesArray =
                        chatObject.optJSONArray("messages")
                            ?: JSONArray()

                    val messages = mutableListOf<ChatMessage>()

                    for (j in 0 until messagesArray.length()) {
                        val messageObject =
                            messagesArray.optJSONObject(j)
                                ?: continue

                        messages.add(
                            ChatMessage(
                                text = messageObject.optString("text", ""),
                                isUser = messageObject.optBoolean(
                                    "isUser",
                                    false
                                ),
                                timestamp = messageObject.optLong(
                                    "timestamp",
                                    System.currentTimeMillis()
                                )
                            )
                        )
                    }

                    chats.add(
                        ChatSession(
                            id = chatObject.optString("id", ""),
                            title = chatObject.optString(
                                "title",
                                "New Chat"
                            ),
                            messages = messages,
                            updatedAt = chatObject.optLong(
                                "updatedAt",
                                System.currentTimeMillis()
                            )
                        )
                    )
                }

                chats.filter { it.id.isNotBlank() }

            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    // Delete a conversation
    fun deleteChat(
        context: Context,
        chatId: String
    ) {
        synchronized(this) {
            val updatedChats = getChats(context)
                .filterNot { it.id == chatId }

            saveAllChats(context, updatedChats)
        }
    }

    // Delete all conversations
    fun deleteAllChats(context: Context) {
        synchronized(this) {
            saveAllChats(context, emptyList())
        }
    }

    // Save the complete chat list internally
    private fun saveAllChats(
        context: Context,
        chats: List<ChatSession>
    ) {
        val jsonArray = JSONArray()

        chats.forEach { session ->

            val messagesArray = JSONArray()

            session.messages.forEach { message ->
                val messageObject = JSONObject()
                    .put("text", message.text)
                    .put("isUser", message.isUser)
                    .put("timestamp", message.timestamp)

                messagesArray.put(messageObject)
            }

            val chatObject = JSONObject()
                .put("id", session.id)
                .put("title", session.title)
                .put("updatedAt", session.updatedAt)
                .put("messages", messagesArray)

            jsonArray.put(chatObject)
        }

        getPreferences(context)
            .edit()
            .putString(CHATS_KEY, jsonArray.toString())
            .apply()
    }
}
