
package com.onepiece.ai

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext

private enum class AppScreen {
    HOME, CHAT, SETTINGS, HISTORY, API_KEY
}

@Composable
fun OnePieceApp() {
    val context = LocalContext.current

    var apiKey by remember(context) {
        mutableStateOf(loadStoredApiKey(context))
    }

    var selectedChat by remember {
        mutableStateOf<ChatSession?>(null)
    }

    var currentScreen by rememberSaveable {
        mutableStateOf(
            if (apiKey.isBlank()) AppScreen.API_KEY.name
            else AppScreen.HOME.name
        )
    }

    fun saveApiKey(key: String) {
        val cleanKey = key.trim()

        try {
            ApiKeyStorage.saveApiKey(context, cleanKey)
            apiKey = cleanKey
            currentScreen = AppScreen.HOME.name
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Unable to save API key securely: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    when (currentScreen) {

        AppScreen.HOME.name -> HomeScreen(
            onOpenChat = {
                selectedChat = null
                currentScreen = AppScreen.CHAT.name
            },
            onOpenSettings = {
                currentScreen = AppScreen.SETTINGS.name
            },
            onOpenHistory = {
                currentScreen = AppScreen.HISTORY.name
            }
        )

        AppScreen.CHAT.name -> ChatScreen(
            apiKey = apiKey,
            onBack = {
                currentScreen = AppScreen.HOME.name
            },
            onChangeApiKey = {
                currentScreen = AppScreen.API_KEY.name
            },
            initialSession = selectedChat
        )

        AppScreen.SETTINGS.name -> SettingsScreen(
            apiKey = apiKey,
            onBack = {
                currentScreen = AppScreen.HOME.name
            },
            onChangeApiKey = {
                currentScreen = AppScreen.API_KEY.name
            },
            onCheckUpdates = {
                UpdateManager.checkForUpdates(context)
            }
        )

        AppScreen.HISTORY.name -> ChatHistoryScreen(
            onBack = {
                currentScreen = AppScreen.HOME.name
            },
            onOpenChat = { session ->
                selectedChat = session
                currentScreen = AppScreen.CHAT.name
            }
        )

        AppScreen.API_KEY.name -> GeminiKeyScreen(
            currentApiKey = apiKey,
            onSave = { key ->
                saveApiKey(key)
            },
            onBack = {
                currentScreen = if (apiKey.isBlank()) {
                    AppScreen.API_KEY.name
                } else {
                    AppScreen.SETTINGS.name
                }
            }
        )

        else -> {
            currentScreen = AppScreen.HOME.name
        }
    }
}

private fun loadStoredApiKey(context: Context): String {
    val secureKey = ApiKeyStorage.getApiKey(context)

    if (secureKey.isNotBlank()) {
        return secureKey
    }

    // Migrate an existing key from the old preferences.
    val oldPreferences = context.getSharedPreferences(
        "one_piece_settings",
        Context.MODE_PRIVATE
    )

    val oldKey = oldPreferences.getString(
        "gemini_api_key",
        ""
    ) ?: ""

    if (oldKey.isNotBlank()) {
        return try {
            ApiKeyStorage.saveApiKey(context, oldKey)

            oldPreferences.edit()
                .remove("gemini_api_key")
                .apply()

            oldKey
        } catch (_: Exception) {
            oldKey
        }
    }

    return ""
}
