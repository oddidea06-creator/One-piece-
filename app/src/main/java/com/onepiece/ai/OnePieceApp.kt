package com.onepiece.ai

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.onepiece.ai.auth.AuthRepository
import com.onepiece.ai.auth.AuthViewModel

private enum class AppScreen { WELCOME, PROFILE_SETUP, HOME, CHAT, SETTINGS, HISTORY, API_KEY, ABOUT, SCREEN_SAVER }

@Composable
fun OnePieceApp() {
    val context = LocalContext.current
    val authRepository = remember(context) { AuthRepository(context) }
    val authViewModel: AuthViewModel = viewModel(
        factory = remember(authRepository) { AuthViewModel.Factory(authRepository) }
    )
    val authState by authViewModel.state.collectAsStateWithLifecycle()
    var apiKey by remember(context) { mutableStateOf(loadStoredApiKey(context)) }
    var selectedChat by remember { mutableStateOf<ChatSession?>(null) }
    var firstPrompt by remember { mutableStateOf("") }
    var profile by remember(context) { mutableStateOf(AssistantProfileStorage.load(context)) }
    var currentScreen by rememberSaveable {
        mutableStateOf(
            if (authState.isAuthenticated && AssistantProfileStorage.isSetupComplete(context)) {
                AppScreen.HOME.name
            } else {
                AppScreen.WELCOME.name
            }
        )
    }

    LaunchedEffect(authState.isAuthenticated) {
        if (authState.isAuthenticated && currentScreen == AppScreen.WELCOME.name) {
            currentScreen = if (AssistantProfileStorage.isSetupComplete(context)) {
                AppScreen.HOME.name
            } else {
                AppScreen.PROFILE_SETUP.name
            }
        }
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
                "Unable to save API key securely: " + (e.message ?: "Unknown error"),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    when (currentScreen) {
        AppScreen.WELCOME.name -> WelcomeScreen(
            authState = authState,
            onEmailChanged = authViewModel::onEmailChanged,
            onPasswordChanged = authViewModel::onPasswordChanged,
            onSignInOrRegister = authViewModel::signInOrRegister,
            onToggleMode = authViewModel::toggleMode,
            onResetPassword = authViewModel::resetPassword,
            onContinue = { currentScreen = AppScreen.PROFILE_SETUP.name }
        )

        AppScreen.PROFILE_SETUP.name -> ProfileSetupScreen(
            initialProfile = profile,
            onSave = { newProfile ->
                try {
                    AssistantProfileStorage.save(context, newProfile)
                    profile = newProfile
                    currentScreen = AppScreen.HOME.name
                } catch (e: Exception) {
                    Toast.makeText(context, e.message ?: "Unable to save profile.", Toast.LENGTH_LONG).show()
                }
            }
        )

        AppScreen.HOME.name -> HomeScreen(
            onOpenChat = {
                selectedChat = null
                firstPrompt = ""
                currentScreen = AppScreen.CHAT.name
            },
            onOpenSettings = { currentScreen = AppScreen.SETTINGS.name },
            onOpenHistory = { currentScreen = AppScreen.HISTORY.name },
            onOpenAbout = { currentScreen = AppScreen.ABOUT.name },
            onStartChat = { prompt ->
                selectedChat = null
                firstPrompt = prompt
                currentScreen = AppScreen.CHAT.name
            },
            userName = profile.callName,
            onOpenProfile = { currentScreen = AppScreen.PROFILE_SETUP.name }
        )

        AppScreen.CHAT.name -> ChatScreen(
            apiKey = apiKey,
            onBack = { currentScreen = AppScreen.HOME.name },
            onOpenSettings = { currentScreen = AppScreen.SETTINGS.name },
            onOpenHistory = { currentScreen = AppScreen.HISTORY.name },
            onOpenAbout = { currentScreen = AppScreen.ABOUT.name },
            initialSession = selectedChat,
            initialPrompt = firstPrompt
        )

        AppScreen.SETTINGS.name -> SettingsScreen(
            apiKey = apiKey,
            onBack = { currentScreen = AppScreen.HOME.name },
            onChangeApiKey = { currentScreen = AppScreen.API_KEY.name },
            onCheckUpdates = { UpdateManager.checkForUpdates(context) },
            onOpenScreenSaver = { currentScreen = AppScreen.SCREEN_SAVER.name },
            onOpenHistory = { currentScreen = AppScreen.HISTORY.name },
            onOpenAbout = { currentScreen = AppScreen.ABOUT.name },
            onOpenProfile = { currentScreen = AppScreen.PROFILE_SETUP.name },
            onSignOut = {
                authViewModel.signOut()
                currentScreen = AppScreen.WELCOME.name
            }
        )

        AppScreen.HISTORY.name -> ChatHistoryScreen(
            onBack = { currentScreen = AppScreen.SETTINGS.name },
            onOpenChat = { session ->
                selectedChat = session
                firstPrompt = ""
                currentScreen = AppScreen.CHAT.name
            }
        )

        AppScreen.API_KEY.name -> GeminiKeyScreen(
            currentApiKey = apiKey,
            onSave = { saveApiKey(it) },
            onBack = {
                currentScreen = if (apiKey.isBlank()) AppScreen.SETTINGS.name
                else AppScreen.SETTINGS.name
            }
        )

        AppScreen.ABOUT.name -> AboutScreen(
            onBack = { currentScreen = AppScreen.SETTINGS.name }
        )

        AppScreen.SCREEN_SAVER.name -> ScreenSaverScreen(
            onExit = { currentScreen = AppScreen.SETTINGS.name }
        )

        else -> currentScreen = AppScreen.HOME.name
    }
}

private fun loadStoredApiKey(context: Context): String {
    val secureKey = ApiKeyStorage.getApiKey(context)
    if (secureKey.isNotBlank()) return secureKey

    val oldPreferences = context.getSharedPreferences(
        "one_piece_settings",
        Context.MODE_PRIVATE
    )
    val oldKey = oldPreferences.getString("gemini_api_key", "") ?: ""
    if (oldKey.isNotBlank()) {
        return try {
            ApiKeyStorage.saveApiKey(context, oldKey)
            oldPreferences.edit().remove("gemini_api_key").apply()
            oldKey
        } catch (_: Exception) {
            oldKey
        }
    }
    return ""
}
