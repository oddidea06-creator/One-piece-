package com.onepiece.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("‹ Back", color = Color.White) }
            Text("About", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(50.dp))
            Text("ONE PIECE", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black)
            Text("ASSISTANT", color = Color(0xFFB794F6), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(22.dp))
            Text("Your personal AI assistant", color = Color.White, fontSize = 17.sp)
            Spacer(Modifier.height(12.dp))
            Text("Version ${BuildConfig.VERSION_NAME}", color = Color(0xFFB7B7C2), fontSize = 13.sp)
            Spacer(Modifier.height(34.dp))
            Text(
                "ONE PIECE ASSISTANT connects to Google Gemini using your separately configured API key. The key is encrypted and stored on this device. Prompts are sent to Google to generate responses. Turn on Web Search when you need current information and source links.",
                color = Color(0xFFB7B7C2),
                fontSize = 14.sp,
                lineHeight = 22.sp
            )
        }
    }
}
