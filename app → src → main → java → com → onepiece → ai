
package com.onepiece.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ChatSession(
    val id: String,
    val title: String,
    val messages: List<ChatMessage>,
    val updatedAt: Long
)

object ChatStorage {

    private const val PREFS = "one_piece_chat_history"
    private const val KEY_CHATS = "saved_chats"

    fun getChats(context: Context): List<ChatSession> {
        return try {
            val raw = context.getSharedPreferences(
                PREFS, Context.MODE_PRIVATE
            ).getString(KEY_CHATS, "[]") ?: "[]"

            val array = JSONArray(raw)
            val chats = mutableListOf<ChatSession>()

            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val messageArray = item.getJSONArray("messages")
                val messages = mutableListOf<ChatMessage>()

                for (j in 0 until messageArray.length()) {
                    val message = messageArray.getJSONObject(j)
                    messages.add(
                        ChatMessage(
                            text = message.optString("text"),
                            isUser = message.optBoolean("isUser")
                        )
                    )
                }

                chats.add(
                    ChatSession(
                        id = item.optString("id"),
                        title = item.optString("title"),
                        messages = messages,
                        updatedAt = item.optLong("updatedAt")
                    )
                )
            }

            chats.sortedByDescending { it.updatedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveChat(context: Context, chat: ChatSession) {
        val chats = getChats(context).toMutableList()
        chats.removeAll { it.id == chat.id }
        chats.add(chat)

        val array = JSONArray()

        chats.sortedByDescending { it.updatedAt }.forEach { session ->
            val item = JSONObject()
            item.put("id", session.id)
            item.put("title", session.title)
            item.put("updatedAt", session.updatedAt)

            val messages = JSONArray()

            session.messages.forEach { message ->
                messages.put(
                    JSONObject().apply {
                        put("text", message.text)
                        put("isUser", message.isUser)
                    }
                )
            }

            item.put("messages", messages)
            array.put(item)
        }

        context.getSharedPreferences(
            PREFS, Context.MODE_PRIVATE
        ).edit().putString(KEY_CHATS, array.toString()).apply()
    }

    fun deleteChat(context: Context, id: String) {
        val chats = getChats(context).filterNot { it.id == id }
        val array = JSONArray()

        chats.forEach { session ->
            val item = JSONObject()
            item.put("id", session.id)
            item.put("title", session.title)
            item.put("updatedAt", session.updatedAt)

            val messages = JSONArray()

            session.messages.forEach { message ->
                messages.put(
                    JSONObject().apply {
                        put("text", message.text)
                        put("isUser", message.isUser)
                    }
                )
            }

            item.put("messages", messages)
            array.put(item)
        }

        context.getSharedPreferences(
            PREFS, Context.MODE_PRIVATE
        ).edit().putString(KEY_CHATS, array.toString()).apply()
    }
}
