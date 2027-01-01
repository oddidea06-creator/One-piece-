package com.onepiece.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable

@Composable
fun ScreenSaverScreen(onExit: () -> Unit) {
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF020B16), Color(0xFF082B45), Color(0xFF020B16))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(onClick = onExit),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(236.dp).border(1.dp, OnePiecePalette.Gold.copy(alpha = 0.45f), CircleShape)
                    .padding(13.dp).border(2.dp, OnePiecePalette.Red.copy(alpha = 0.8f), CircleShape)
                    .padding(12.dp).border(1.dp, Color(0xFF4B8AA8), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("☠", color = OnePiecePalette.Gold, fontSize = 76.sp)
                    Text("ONE PIECE", color = OnePiecePalette.Foam, fontSize = 17.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("ASSISTANT", color = OnePiecePalette.Gold, fontSize = 10.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                }
            }
            Spacer(Modifier.height(34.dp))
            Text("THE SEA IS CALLING", color = OnePiecePalette.Gold, fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
            Spacer(Modifier.height(9.dp))
            Text("Tap anywhere to return", color = Color(0xFF8BAFC2), fontSize = 12.sp,
                textAlign = TextAlign.Center)
        }
    }
}
