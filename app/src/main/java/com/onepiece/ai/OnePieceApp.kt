
package com.onepiece.ai

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.saveable.rememberSaveable

// =====================================
// ONE PIECE AI - APP NAVIGATION
// =====================================

private enum class AppScreen {
    HOME,
    CHAT,
    SETTINGS,
    HISTORY,
    API_KEY
}

// =====================================
// MAIN APP CONTROLLER
// =====================================

@Composable
fun OnePieceApp() {

    val context = LocalContext.current

    // API KEY STORAGE
    val preferences = remember {
        context.getSharedPreferences(
            "one_piece_settings",
            android.content.Context.MODE_PRIVATE
        )
    }

    var apiKey by remember {
        mutableStateOf(
            preferences.getString("gemini_api_key", "") ?: ""
        )
    }

    // CURRENT SCREEN
    var currentScreen by rememberSaveable {
        mutableStateOf(
            if (apiKey.isBlank()) {
                AppScreen.API_KEY.name
            } else {
                AppScreen.HOME.name
            }
        )
    }

    // SAVE API KEY
    fun saveApiKey(key: String) {

        val cleanKey = key.trim()

        preferences.edit()
            .putString("gemini_api_key", cleanKey)
            .apply()

        apiKey = cleanKey
        currentScreen = AppScreen.HOME.name
    }

    // NAVIGATION
    when (currentScreen) {

        AppScreen.HOME.name -> {

            HomeScreen(
                onOpenChat = {
                    currentScreen = AppScreen.CHAT.name
                },
                onOpenSettings = {
                    currentScreen = AppScreen.SETTINGS.name
                },
                onOpenHistory = {
                    currentScreen = AppScreen.HISTORY.name
                }
            )
        }

        AppScreen.CHAT.name -> {

            ChatScreen(
                apiKey = apiKey,
                onBack = {
                    currentScreen = AppScreen.HOME.name
                },
                onChangeApiKey = {
                    currentScreen = AppScreen.API_KEY.name
                }
            )
        }

        AppScreen.SETTINGS.name -> {

            SettingsScreen(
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
        }

        AppScreen.HISTORY.name -> {

            ChatHistoryScreen(
                onBack = {
                    currentScreen = AppScreen.HOME.name
                },
                onOpenChat = {
                    currentScreen = AppScreen.CHAT.name
                }
            )
        }

        AppScreen.API_KEY.name -> {

            GeminiKeyScreen(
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
        }

        else -> {
            currentScreen = AppScreen.HOME.name
        }
    }
}
