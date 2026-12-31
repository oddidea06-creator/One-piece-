package com.onepiece.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AssistantBackground = Color(0xFF080B14)
private val AssistantAccent = Color(0xFF9D83FF)

@Composable
fun WelcomeScreen(onContinue: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(AssistantBackground)
            .padding(26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(150.dp).background(
                Brush.radialGradient(listOf(Color(0xFF705CE6), Color(0xFF18264B))),
                CircleShape
            ),
            contentAlignment = Alignment.Center
        ) {
            Text("✦", color = Color.White, fontSize = 76.sp)
        }
        Spacer(Modifier.height(34.dp))
        Text("ONE PIECE", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text("ASSISTANT", color = AssistantAccent, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Your personal assistant. Your world of tools, ideas, and intelligence.",
            color = Color(0xFFABB4C8), fontSize = 14.sp, lineHeight = 22.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(38.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AssistantAccent)
        ) { Text("Get Started", fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(14.dp))
        Text("Your profile is stored on this device in this first version.", color = Color(0xFF69758B), fontSize = 11.sp, textAlign = TextAlign.Center)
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
        modifier = Modifier.fillMaxSize().background(AssistantBackground)
            .verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Text("LET'S SET UP YOUR ASSISTANT", color = AssistantAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Text("First, tell me about you.", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("These details personalize ONE PIECE ASSISTANT on this device.", color = Color(0xFF9AA4B8), fontSize = 14.sp, lineHeight = 21.sp)

        OutlinedTextField(
            value = displayName, onValueChange = { displayName = it; error = null },
            modifier = Modifier.fillMaxWidth(), label = { Text("Your name") },
            placeholder = { Text("Enter your name") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
        )
        OutlinedTextField(
            value = callName, onValueChange = { callName = it; error = null },
            modifier = Modifier.fillMaxWidth(), label = { Text("What should I call you?") },
            placeholder = { Text("For example: Captain") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
        )

        Text("Preferred language", color = Color.White, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
            languages.forEach { option ->
                val selected = language == option
                FilterChip(
                    selected = selected,
                    onClick = { language = option },
                    label = { Text(option, fontSize = 11.sp) }
                )
            }
        }
        Surface(color = Color(0xFF141B2B), shape = RoundedCornerShape(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Spoken replies", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Let the assistant read answers aloud.", color = Color(0xFF9AA4B8), fontSize = 12.sp)
                }
                Switch(checked = voiceReplies, onCheckedChange = { voiceReplies = it })
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                if (displayName.isBlank() || callName.isBlank()) {
                    error = "Please fill in both name fields."
                } else {
                    onSave(AssistantProfile(displayName.trim(), callName.trim(), language, voiceReplies))
                }
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AssistantAccent)
        ) { Text("Save Profile & Continue", fontWeight = FontWeight.Bold) }
        Text(
            "This is a local profile, not a cloud login. Account sign-in can be connected after the authentication provider is configured.",
            color = Color(0xFF77839A), fontSize = 11.sp, lineHeight = 17.sp,
            textAlign = TextAlign.Center
        )
    }
}
