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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SeaNavy = Color(0xFF061629)
private val DeepOcean = Color(0xFF0B2D4A)
private val PirateRed = Color(0xFFE4473F)
private val TreasureGold = Color(0xFFFFC857)
private val FoamWhite = Color(0xFFF4F7FA)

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

    Column(
        modifier = Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(SeaNavy, DeepOcean, Color(0xFF071B2B))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("THE GRAND LINE", color = TreasureGold, fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
                Text("ONE PIECE ASSISTANT", color = FoamWhite, fontSize = 17.sp,
                    fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }
            IconButton(onClick = onOpenProfile) {
                Text("◉", color = TreasureGold, fontSize = 27.sp)
            }
            IconButton(onClick = onOpenSettings) {
                Text("⚙", color = FoamWhite, fontSize = 23.sp)
            }
        }

        Surface(
            color = Color(0xFF123B58).copy(alpha = 0.75f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Color(0xFF4C7891).copy(alpha = 0.5f))
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).background(
                    if (apiConnected.value) Color(0xFF5BE0A0) else TreasureGold, CircleShape))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("GEMINI BRAIN", color = Color(0xFFA9C5D7), fontSize = 9.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
                    Text(if (apiConnected.value) "AI core ready" else "Connect your AI core",
                        color = FoamWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onOpenSettings) {
                    Text(if (apiConnected.value) "MANAGE" else "CONNECT",
                        color = TreasureGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(30.dp))
        Text(if (userName.isNotBlank()) "AHOY, ${userName.uppercase()}!" else "AHOY, CAPTAIN!",
            modifier = Modifier.fillMaxWidth(), color = FoamWhite, fontSize = 25.sp,
            fontWeight = FontWeight.Black, textAlign = TextAlign.Center, letterSpacing = 1.sp)
        Spacer(Modifier.height(5.dp))
        Text("Your next idea is waiting beyond the horizon.",
            modifier = Modifier.fillMaxWidth(), color = Color(0xFFA9C0D1), fontSize = 13.sp,
            textAlign = TextAlign.Center)

        Spacer(Modifier.height(25.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(254.dp)
                    .background(Brush.radialGradient(listOf(
                        TreasureGold.copy(alpha = 0.18f),
                        PirateRed.copy(alpha = 0.10f),
                        Color.Transparent
                    )), CircleShape)
                    .border(1.dp, TreasureGold.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(218.dp).border(2.dp, TreasureGold.copy(alpha = 0.75f), CircleShape)
                        .padding(9.dp).border(1.dp, Color(0xFF6E9CB5), CircleShape)
                        .padding(9.dp).background(
                            Brush.linearGradient(listOf(Color(0xFF174D70), Color(0xFF071B30))),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        onClick = onOpenChat,
                        modifier = Modifier.size(148.dp),
                        shape = CircleShape,
                        color = PirateRed,
                        border = BorderStroke(4.dp, TreasureGold),
                        shadowElevation = 16.dp
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center) {
                            Text("☠", color = FoamWhite, fontSize = 43.sp)
                            Text("ONE PIECE", color = FoamWhite, fontSize = 14.sp,
                                fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                            Text("TAP TO AWAKEN", color = TreasureGold, fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("TOUCH THE LOG POSE", modifier = Modifier.fillMaxWidth(),
            color = TreasureGold, fontSize = 10.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp, textAlign = TextAlign.Center)
        Text("Open your JARVIS-style assistant",
            modifier = Modifier.fillMaxWidth(), color = Color(0xFFA9C0D1),
            fontSize = 12.sp, textAlign = TextAlign.Center)

        Spacer(Modifier.height(27.dp))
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
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TreasureGold, contentColor = SeaNavy)
        ) {
            Text("🎙  SPEAK TO YOUR ASSISTANT", fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
        }

        Spacer(Modifier.height(28.dp))
        Text("CAPTAIN'S DECK", color = TreasureGold, fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            DeckCard("◷", "VOYAGE LOG", "Chat history", Modifier.weight(1f), onOpenHistory)
            DeckCard("⚙", "SHIP CONTROLS", "Settings", Modifier.weight(1f), onOpenSettings)
        }
        Spacer(Modifier.height(11.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            DeckCard("◎", "CAPTAIN", "Your profile", Modifier.weight(1f), onOpenProfile)
            DeckCard("ⓘ", "ABOUT SHIP", "App details", Modifier.weight(1f), onOpenAbout)
        }
        Spacer(Modifier.height(28.dp))
        Text("SET SAIL. STAY CURIOUS.", modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp),
            color = Color(0xFF7294A9), fontSize = 9.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DeckCard(icon: String, title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(104.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF10334E),
        border = BorderStroke(1.dp, Color(0xFF315B75))
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.Center) {
            Text(icon, color = TreasureGold, fontSize = 21.sp)
            Spacer(Modifier.height(6.dp))
            Text(title, color = FoamWhite, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.7.sp)
            Text(subtitle, color = Color(0xFFA9C0D1), fontSize = 10.sp)
        }
    }
}
