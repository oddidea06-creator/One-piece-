package com.onepiece.ai

import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MapInk = Color(0xFF382313)
private val OldPaper = Color(0xFFE8D0A0)
private val PaperLight = Color(0xFFF6E8C7)
private val Leather = Color(0xFF6C351B)
private val Treasure = Color(0xFFFFC65A)
private val Sea = Color(0xFF075477)
private val SeaDeep = Color(0xFF032A43)
private val PirateRed = Color(0xFFB92D27)

@Composable
fun HomeScreen(
    onOpenChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAbout: () -> Unit,
    onStartChat: (String) -> Unit,
    userName: String = "",
    onOpenProfile: () -> Unit = {}
) {
    val context = LocalContext.current
    val apiConnected = remember(context) {
        mutableStateOf(ApiKeyStorage.getApiKey(context).isNotBlank())
    }
    val voiceInput = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) onStartChat(spoken)
    }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF063B59), SeaDeep, Color(0xFF021D31)))
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("THE GRAND LINE", color = Treasure, fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
                    Text("ONE PIECE ASSISTANT", color = PaperLight, fontSize = 18.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                }
                IconButton(onClick = onOpenSettings) {
                    Surface(shape = CircleShape, color = Color(0xFF432817),
                        border = BorderStroke(1.dp, Treasure)) {
                        Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                            Text("⚙", color = Treasure, fontSize = 22.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = PaperLight,
                border = BorderStroke(2.dp, Color(0xFF9B6B32)),
                shadowElevation = 7.dp
            ) {
                Column(Modifier.padding(horizontal = 15.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).background(
                            if (apiConnected.value) Color(0xFF24834E) else Color(0xFFB4771B), CircleShape))
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text("GEMINI BRAIN", color = Leather, fontSize = 9.sp,
                                fontWeight = FontWeight.Black, letterSpacing = 1.8.sp)
                            Text(if (apiConnected.value) "Your AI is ready to sail" else "Connect your AI to begin",
                                color = MapInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onOpenSettings) {
                            Text(if (apiConnected.value) "MANAGE" else "CONNECT",
                                color = Leather, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Text(
                if (userName.isNotBlank()) "WELCOME ABOARD, ${userName.uppercase()}!" else "WELCOME ABOARD, CAPTAIN!",
                color = PaperLight, fontSize = 19.sp, fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center, letterSpacing = 0.5.sp
            )
            Text("Your next adventure begins with one question.",
                color = Color(0xFFD0DCE0), fontSize = 12.sp, textAlign = TextAlign.Center)

            Spacer(Modifier.height(20.dp))
            // Antique chart panel: layered parchment, compass rings and a central assistant seal.
            Box(
                Modifier.fillMaxWidth().height(350.dp)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFFF4E2B9), OldPaper, Color(0xFFD7B77D))),
                        RoundedCornerShape(25.dp)
                    )
                    .border(3.dp, Color(0xFF8B592B), RoundedCornerShape(25.dp))
                    .padding(13.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.fillMaxSize().border(1.dp, Color(0xFFB88A4E), RoundedCornerShape(17.dp))) {
                    Text("✧", Modifier.align(Alignment.TopStart).padding(13.dp),
                        color = Leather, fontSize = 25.sp)
                    Text("✧", Modifier.align(Alignment.TopEnd).padding(13.dp),
                        color = Leather, fontSize = 25.sp)
                    Text("N  •  E  •  W  •  S", Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                        color = Leather.copy(alpha = 0.75f), fontSize = 9.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("YOUR PERSONAL AI", color = Leather, fontSize = 10.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 2.2.sp)
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier.size(205.dp).background(
                            Brush.radialGradient(listOf(Color(0xFFFFE8A8), Color(0xFFB77A32), Color(0xFF59351D))),
                            CircleShape
                        ).border(5.dp, Treasure, CircleShape).padding(8.dp)
                            .border(2.dp, Color(0xFF3C2518), CircleShape).padding(8.dp)
                            .background(Brush.verticalGradient(listOf(Color(0xFFB52E26), Color(0xFF641C1B))), CircleShape)
                            .clickable(onClick = onOpenChat),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("👒", fontSize = 55.sp)
                            Text("ONE PIECE", color = Color.White, fontSize = 16.sp,
                                fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                            Text("ASSISTANT", color = Treasure, fontSize = 12.sp,
                                fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                            Text("TAP TO TALK", color = Color.White, fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                        }
                    }
                    Spacer(Modifier.height(13.dp))
                    Text("ASK • CREATE • EXPLORE", color = Leather, fontSize = 10.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 1.7.sp)
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to ONE PIECE ASSISTANT")
                    }
                    try { voiceInput.launch(intent) } catch (_: Exception) {
                        Toast.makeText(context, "Voice input is not available on this device.", Toast.LENGTH_LONG).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Treasure, contentColor = MapInk)
            ) {
                Text("🎙  SPEAK TO YOUR ASSISTANT", fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
            }

            Spacer(Modifier.height(20.dp))
            // Main navigation: keep every core destination visible on the home dashboard.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeNavCard("◷", "HISTORY", "Past conversations", Modifier.weight(1f), onOpenHistory)
                HomeNavCard("⚙", "SETTINGS", "AI key & updates", Modifier.weight(1f), onOpenSettings)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeNavCard("ⓘ", "ABOUT", "About this voyage", Modifier.weight(1f), onOpenAbout)
                HomeNavCard("👤", "PROFILE", "Captain details", Modifier.weight(1f), onOpenProfile)
            }
            Spacer(Modifier.height(17.dp))
            Text("THE ADVENTURE NEVER ENDS", color = Treasure, fontSize = 10.sp,
                fontWeight = FontWeight.Black, letterSpacing = 2.sp,
                modifier = Modifier.padding(bottom = 20.dp))
        }
    }
}

@Composable
private fun HomeNavCard(icon: String, title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(91.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF4A2D1C),
        border = BorderStroke(2.dp, Color(0xFFC08A43)),
        shadowElevation = 5.dp
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(icon, color = Treasure, fontSize = 21.sp)
            Text(title, color = PaperLight, fontSize = 11.sp, fontWeight = FontWeight.Black,
                letterSpacing = 1.sp)
            Text(subtitle, color = Color(0xFFD9BE91), fontSize = 9.sp)
        }
    }
}
