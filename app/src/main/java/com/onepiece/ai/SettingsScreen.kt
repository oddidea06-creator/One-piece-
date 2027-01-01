package com.onepiece.ai

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    apiKey: String,
    onBack: () -> Unit,
    onChangeApiKey: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenScreenSaver: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenProfile: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("one_piece_settings", Context.MODE_PRIVATE)
    }
    var screenSaverEnabled by remember {
        mutableStateOf(prefs.getBoolean("screen_saver_enabled", true))
    }

    Column(Modifier.fillMaxSize().background(OnePiecePalette.Navy)
        .windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(
            Modifier.fillMaxWidth().background(OnePiecePalette.Ocean).padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("‹ BACK", color = OnePiecePalette.Gold) }
            Text("SHIP CONTROLS", color = OnePiecePalette.Foam, fontSize = 18.sp,
                fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            SettingsHeading("AI CORE")
            SettingsPanel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Gemini Brain", color = OnePiecePalette.Foam, fontWeight = FontWeight.Bold)
                        Text(if (apiKey.isNotBlank()) "API key saved securely on this device. Connection is checked when you send a prompt." else "Connect an API key to activate AI replies",
                            color = OnePiecePalette.Muted, fontSize = 12.sp)
                    }
                    Text(if (apiKey.isNotBlank()) "KEY SAVED" else "NOT SET",
                        color = OnePiecePalette.Gold,
                        fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.height(13.dp))
                Button(onClick = onChangeApiKey, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = OnePiecePalette.Red),
                    shape = RoundedCornerShape(12.dp)) {
                    Text(if (apiKey.isNotBlank()) "CHANGE API KEY" else "CONNECT GEMINI", fontWeight = FontWeight.Bold)
                }
            }

            SettingsHeading("DISPLAY & AMBIENCE")
            SettingsPanel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Ocean screen saver", color = OnePiecePalette.Foam, fontWeight = FontWeight.Bold)
                        Text("Enable the One Piece-inspired idle screen", color = OnePiecePalette.Muted, fontSize = 12.sp)
                    }
                    Switch(checked = screenSaverEnabled, onCheckedChange = {
                        screenSaverEnabled = it
                        prefs.edit().putBoolean("screen_saver_enabled", it).apply()
                    })
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onOpenScreenSaver, modifier = Modifier.fillMaxWidth(),
                    enabled = screenSaverEnabled, shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OnePiecePalette.Gold)) {
                    Text("PREVIEW SCREEN SAVER")
                }
            }

            SettingsHeading("APPLICATION")
            SettingsPanel {
                Text("App updates", color = OnePiecePalette.Foam, fontWeight = FontWeight.Bold)
                Text("Check for a newer ONE PIECE ASSISTANT build.",
                    color = OnePiecePalette.Muted, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                Button(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = OnePiecePalette.Gold,
                        contentColor = OnePiecePalette.Navy), shape = RoundedCornerShape(12.dp)) {
                    Text("CHECK FOR UPDATES", fontWeight = FontWeight.Black)
                }
            }

            SettingsHeading("YOUR APP")
            SettingsPanel {
                Text("Conversation history", color = OnePiecePalette.Foam, fontWeight = FontWeight.Bold)
                Text("Open and continue your saved conversations.", color = OnePiecePalette.Muted, fontSize = 12.sp)
                OutlinedButton(onClick = onOpenHistory, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OnePiecePalette.Gold)) {
                    Text("OPEN CHAT HISTORY")
                }
                HorizontalDivider(color = Color(0xFF315B75))
                Text("Captain profile", color = OnePiecePalette.Foam, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = onOpenProfile, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OnePiecePalette.Gold)) {
                    Text("EDIT PROFILE")
                }
                HorizontalDivider(color = Color(0xFF315B75))
                Text("About this app", color = OnePiecePalette.Foam, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = onOpenAbout, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OnePiecePalette.Gold)) {
                    Text("ABOUT ONE PIECE ASSISTANT")
                }
            }

            SettingsHeading("ACCOUNT")
            SettingsPanel {
                Text("Account security", color = OnePiecePalette.Foam, fontWeight = FontWeight.Bold)
                Text("Sign out of your Firebase account on this device.",
                    color = OnePiecePalette.Muted, fontSize = 12.sp)
                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OnePiecePalette.Gold)) {
                    Text("SIGN OUT")
                }
            }

            SettingsHeading("ABOUT THE SHIP")
            SettingsPanel {
                Text("ONE PIECE ASSISTANT", color = OnePiecePalette.Gold,
                    fontSize = 18.sp, fontWeight = FontWeight.Black)
                Text("Your personal AI companion for the voyage ahead.",
                    color = OnePiecePalette.Muted, fontSize = 12.sp)
                Text("Android application • Version 3.1",
                    color = OnePiecePalette.Muted, fontSize = 10.sp)
            }
            Text("SAIL BEYOND THE ORDINARY", modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center, color = Color(0xFF66869B),
                fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        }
    }
}

@Composable
private fun SettingsHeading(title: String) {
    Text(title, color = OnePiecePalette.Gold, fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
}

@Composable
private fun SettingsPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = OnePiecePalette.Panel,
        border = BorderStroke(1.dp, Color(0xFF315B75))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp), content = content)
    }
}
