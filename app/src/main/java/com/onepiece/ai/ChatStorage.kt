
package com.onepiece.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object ChatStorage {

    private const val PREFS_NAME = "one_piece_chat_storage"
    private const val CHATS_KEY = "saved_chats"
    private const val BACKUP_KEY = "saved_chats_backup"

    private fun getPreferences(context: Context) =
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    fun saveChat(
        context: Context,
        session: ChatSession
    ) {
        synchronized(this) {
            val preferences = getPreferences(context)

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

    fun getChats(context: Context): List<ChatSession> {
        synchronized(this) {
            val preferences = getPreferences(context)

            val mainData = preferences.getString(CHATS_KEY, null)
            val backupData = preferences.getString(BACKUP_KEY, null)

            if (mainData == null) {
                return try {
                    parseChats(backupData ?: "[]")
                } catch (_: Exception) {
                    emptyList()
                }
            }

            return try {
                parseChats(mainData)
            } catch (_: Exception) {
                try {
                    parseChats(backupData ?: "[]")
                } catch (_: Exception) {
                    emptyList()
                }
            }
        }
    }


    fun renameChat(context: Context, chatId: String, newTitle: String) {
        synchronized(this) {
            val cleanTitle = newTitle.trim()
            require(cleanTitle.isNotBlank()) { "Chat name cannot be empty." }
            val chats = getChats(context).toMutableList()
            val index = chats.indexOfFirst { it.id == chatId }
            require(index >= 0) { "Chat not found." }
            chats[index] = chats[index].copy(title = cleanTitle, updatedAt = System.currentTimeMillis())
            saveAllChats(context, chats)
        }
    }

    fun exportChats(context: Context): String {
        synchronized(this) {
            val jsonArray = JSONArray()
            getChats(context).forEach { session ->
                val messagesArray = JSONArray()
                session.messages.forEach { message ->
                    messagesArray.put(JSONObject().put("text", message.text).put("isUser", message.isUser).put("timestamp", message.timestamp))
                }
                jsonArray.put(JSONObject().put("id", session.id).put("title", session.title)
                    .put("updatedAt", session.updatedAt).put("messages", messagesArray))
            }
            return jsonArray.toString(2)
        }
    }

    fun importChats(context: Context, json: String) {
        synchronized(this) {
            val root = JSONArray(json)
            val imported = parseChats(root.toString())
            require(imported.isNotEmpty() || root.length() == 0) { "Backup contains no valid conversations." }
            val merged = getChats(context).associateBy { it.id }.toMutableMap()
            imported.forEach { incoming ->
                val existing = merged[incoming.id]
                if (existing == null || incoming.updatedAt >= existing.updatedAt) merged[incoming.id] = incoming
            }
            saveAllChats(context, merged.values.toList())
        }
    }

    fun deleteChat(
        context: Context,
        chatId: String
    ) {
        synchronized(this) {
            val preferences = getPreferences(context)

            val mainData = preferences.getString(CHATS_KEY, null)
            val backupData = preferences.getString(BACKUP_KEY, null)

            val chats = try {
                parseChats(mainData ?: backupData ?: "[]")
            } catch (_: Exception) {
                try {
                    parseChats(backupData ?: throw Exception("Backup unavailable"))
                } catch (_: Exception) {
                    throw IllegalStateException(
                        "Chat data is damaged. Refusing to delete or overwrite it."
                    )
                }
            }

            val updatedChats = chats.filterNot {
                it.id == chatId
            }

            saveAllChats(context, updatedChats)
        }
    }

    fun deleteAllChats(context: Context) {
        synchronized(this) {
            saveAllChats(context, emptyList())
        }
    }

    private fun parseChats(savedData: String): List<ChatSession> {
        val jsonArray = JSONArray(savedData)
        val chats = mutableListOf<ChatSession>()

        for (i in 0 until jsonArray.length()) {
            val chatObject = jsonArray.optJSONObject(i)
                ?: continue

            val id = chatObject.optString("id", "")

            if (id.isBlank()) continue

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
                    id = id,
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

        return chats
    }

    private fun saveAllChats(
        context: Context,
        chats: List<ChatSession>
    ) {
        val preferences = getPreferences(context)

        val jsonArray = JSONArray()

        chats.forEach { session ->

            val messagesArray = JSONArray()

            session.messages.forEach { message ->

                messagesArray.put(
                    JSONObject()
                        .put("text", message.text)
                        .put("isUser", message.isUser)
                        .put("timestamp", message.timestamp)
                )
            }

            jsonArray.put(
                JSONObject()
                    .put("id", session.id)
                    .put("title", session.title)
                    .put("updatedAt", session.updatedAt)
                    .put("messages", messagesArray)
            )
        }

        val newData = jsonArray.toString()

        val oldData = preferences.getString(CHATS_KEY, null)

        if (oldData != null) {
            try {
                parseChats(oldData)

                preferences.edit()
                    .putString(BACKUP_KEY, oldData)
                    .commit()

            } catch (_: Exception) {
                val backupData =
                    preferences.getString(BACKUP_KEY, null)

                try {
                    parseChats(backupData ?: throw Exception())
                } catch (_: Exception) {
                    throw IllegalStateException(
                        "Existing chat data is damaged. Refusing to overwrite it."
                    )
                }
            }
        }

        val saved = preferences.edit()
            .putString(CHATS_KEY, newData)
            .commit()

        if (!saved) {
            throw IllegalStateException(
                "Unable to save chat history."
            )
        }
    }
}
