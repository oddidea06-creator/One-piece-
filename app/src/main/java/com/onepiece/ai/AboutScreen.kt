package com.onepiece.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(OnePiecePalette.Navy, OnePiecePalette.Ocean)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("‹ BACK", color = OnePiecePalette.Gold) }
            Text("ABOUT THE SHIP", color = OnePiecePalette.Foam,
                fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(42.dp))
            Surface(shape = CircleShape, color = OnePiecePalette.Red,
                border = androidx.compose.foundation.BorderStroke(3.dp, OnePiecePalette.Gold)) {
                Text("☠", modifier = Modifier.padding(28.dp),
                    color = OnePiecePalette.Foam, fontSize = 58.sp)
            }
            Spacer(Modifier.height(22.dp))
            Text("ONE PIECE", color = OnePiecePalette.Foam,
                fontSize = 30.sp, fontWeight = FontWeight.Black)
            Text("ASSISTANT", color = OnePiecePalette.Gold,
                fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
            Spacer(Modifier.height(22.dp))
            Text("Your personal AI companion for the voyage ahead.",
                color = OnePiecePalette.Muted, fontSize = 15.sp)
            Spacer(Modifier.height(12.dp))
            Text("Version ${BuildConfig.VERSION_NAME}",
                color = OnePiecePalette.Gold, fontSize = 12.sp)
            Spacer(Modifier.height(30.dp))
            Text(
                "ONE PIECE ASSISTANT connects to Google Gemini using your separately configured API key. The key is encrypted and stored on this device. Prompts are sent to Google to generate responses. Turn on Web Search when you need current information and source links.",
                color = OnePiecePalette.Muted, fontSize = 13.sp, lineHeight = 21.sp
            )
        }
    }
}
