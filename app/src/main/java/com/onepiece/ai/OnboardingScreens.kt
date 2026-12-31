package com.onepiece.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val WelcomeNavy = OnePiecePalette.Navy
private val WelcomeGold = OnePiecePalette.Gold
private val WelcomeRed = OnePiecePalette.Red
private val WelcomeWhite = OnePiecePalette.Foam

@Composable
fun WelcomeScreen(onContinue: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF071A2D), Color(0xFF0B3654), WelcomeNavy))
        ).padding(26.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(174.dp).background(
                    Brush.radialGradient(listOf(WelcomeGold.copy(alpha = 0.24f), Color.Transparent)),
                    CircleShape
                ).border(1.dp, WelcomeGold.copy(alpha = 0.65f), CircleShape).padding(12.dp)
                    .border(2.dp, WelcomeRed, CircleShape).padding(12.dp)
                    .background(WelcomeRed, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("☠", color = WelcomeWhite, fontSize = 62.sp)
                    Text("ONE PIECE", color = WelcomeWhite, fontSize = 14.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                }
            }
            Spacer(Modifier.height(32.dp))
            Text("ONE PIECE", color = WelcomeWhite, fontSize = 30.sp,
                fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("ASSISTANT", color = WelcomeGold, fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold, letterSpacing = 5.sp)
            Spacer(Modifier.height(14.dp))
            Text("YOUR VOYAGE. YOUR AI. YOUR RULES.",
                color = OnePiecePalette.Muted, fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp,
                textAlign = TextAlign.Center)
            Spacer(Modifier.height(38.dp))
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WelcomeGold, contentColor = WelcomeNavy)
            ) { Text("BOARD THE SHIP  →", fontWeight = FontWeight.Black, letterSpacing = 1.sp) }
            Spacer(Modifier.height(16.dp))
            Text("Set up your local captain profile to begin.",
                color = Color(0xFF89A9BD), fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun ProfileSetupScreen(
    initialProfile: AssistantProfile,
    onSave: (AssistantProfile) -> Unit
) {
    var displayName by remember { mutableStateOf(initialProfile.displayName) }
    var callName by remember { mutableStateOf(initialProfile.callName) }
    var language by remember { mutableStateOf(initialProfile.language.ifBlank { "English" }) }
    var voiceReplies by remember { mutableStateOf(initialProfile.voiceReplies) }
    var error by remember { mutableStateOf<String?>(null) }
    val languages = listOf("English", "Hindi", "Urdu", "Hinglish")

    Column(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(WelcomeNavy, Color(0xFF0B2D4A)))
        ).verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Text("CAPTAIN REGISTRATION", color = WelcomeGold, fontSize = 10.sp,
            fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text("Who is joining the crew?", color = WelcomeWhite, fontSize = 27.sp,
            fontWeight = FontWeight.Black)
        Text("Personalize your assistant before setting sail.",
            color = OnePiecePalette.Muted, fontSize = 13.sp)
        OutlinedTextField(
            value = displayName, onValueChange = { displayName = it; error = null },
            modifier = Modifier.fillMaxWidth(), label = { Text("Your name") },
            placeholder = { Text("Enter your name") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            shape = RoundedCornerShape(14.dp)
        )
        OutlinedTextField(
            value = callName, onValueChange = { callName = it; error = null },
            modifier = Modifier.fillMaxWidth(), label = { Text("What should I call you?") },
            placeholder = { Text("Captain, Boss, or your name") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            shape = RoundedCornerShape(14.dp)
        )
        Text("YOUR LANGUAGE", color = WelcomeGold, fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            languages.forEach { option ->
                FilterChip(selected = language == option, onClick = { language = option },
                    label = { Text(option, fontSize = 10.sp) })
            }
        }
        Surface(color = Color(0xFF123B58), shape = RoundedCornerShape(15.dp),
            border = BorderStroke(1.dp, Color(0xFF315B75))) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Voice replies", color = WelcomeWhite, fontWeight = FontWeight.Bold)
                    Text("Read assistant answers aloud", color = OnePiecePalette.Muted, fontSize = 11.sp)
                }
                Switch(checked = voiceReplies, onCheckedChange = { voiceReplies = it })
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        Button(
            onClick = {
                if (displayName.isBlank() || callName.isBlank()) error = "Please fill in both name fields."
                else onSave(AssistantProfile(displayName.trim(), callName.trim(), language, voiceReplies))
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(containerColor = WelcomeRed)
        ) { Text("SAVE PROFILE & SET SAIL", fontWeight = FontWeight.Black, color = Color.White) }
        Text(
            "This profile is stored on this device. Google / email account sign-in is not connected yet.",
            color = Color(0xFF89A9BD), fontSize = 10.sp, lineHeight = 16.sp,
            textAlign = TextAlign.Center
        )
    }
}
