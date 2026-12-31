package com.onepiece.ai

import android.content.Context

data class AssistantProfile(
    val displayName: String = "",
    val callName: String = "",
    val language: String = "English",
    val voiceReplies: Boolean = true
)

object AssistantProfileStorage {
    private const val PREFS = "one_piece_assistant_profile"
    private const val KEY_DISPLAY_NAME = "display_name"
    private const val KEY_CALL_NAME = "call_name"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_VOICE = "voice_replies"
    private const val KEY_SETUP_COMPLETE = "setup_complete"

    fun load(context: Context): AssistantProfile {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return AssistantProfile(
            displayName = prefs.getString(KEY_DISPLAY_NAME, "").orEmpty(),
            callName = prefs.getString(KEY_CALL_NAME, "").orEmpty(),
            language = prefs.getString(KEY_LANGUAGE, "English").orEmpty(),
            voiceReplies = prefs.getBoolean(KEY_VOICE, true)
        )
    }

    fun isSetupComplete(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_SETUP_COMPLETE, false)

    fun save(context: Context, profile: AssistantProfile) {
        require(profile.displayName.isNotBlank()) { "Please enter your name." }
        require(profile.callName.isNotBlank()) { "Please enter how the assistant should address you." }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_DISPLAY_NAME, profile.displayName.trim())
            .putString(KEY_CALL_NAME, profile.callName.trim())
            .putString(KEY_LANGUAGE, profile.language)
            .putBoolean(KEY_VOICE, profile.voiceReplies)
            .putBoolean(KEY_SETUP_COMPLETE, true)
            .apply()
    }

    fun reset(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
