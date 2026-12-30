
package com.onepiece.ai

// =====================================
// CHAT ROLE
// =====================================

enum class ChatRole {
    USER,
    ASSISTANT
}

// =====================================
// CHAT MESSAGE
// =====================================

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
) {

    val role: ChatRole
        get() = if (isUser) {
            ChatRole.USER
        } else {
            ChatRole.ASSISTANT
        }
}

// =====================================
// CHAT SESSION
// =====================================

data class ChatSession(
    val id: String,
    val title: String,
    val messages: List<ChatMessage>,
    val updatedAt: Long = System.currentTimeMillis()
) {

    val messageCount: Int
        get() = messages.size

    val lastMessage: ChatMessage?
        get() = messages.lastOrNull()
}
