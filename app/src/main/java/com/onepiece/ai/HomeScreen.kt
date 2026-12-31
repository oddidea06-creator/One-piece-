package com.onepiece.ai

import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import kotlinx.coroutines.launch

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
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val apiConnected = remember(context) {
        mutableStateOf(ApiKeyStorage.getApiKey(context).isNotBlank())
    }
    val voiceInput = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        if (!spoken.isNullOrBlank()) onStartChat(spoken)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xFF111827),
                drawerContentColor = Color.White
            ) {
                Spacer(Modifier.height(24.dp))
                Text(
                    "ONE PIECE ASSISTANT",
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                    color = Color(0xFFB8A2FF),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                HorizontalDivider(color = Color(0xFF30384A))
                DrawerEntry("⌂", "Home") { scope.launch { drawerState.close() } }
                DrawerEntry("✦", "Talk to Assistant") {
                    scope.launch { drawerState.close() }
                    onOpenChat()
                }
                DrawerEntry("◷", "Activity & History") {
                    scope.launch { drawerState.close() }
                    onOpenHistory()
                }
                DrawerEntry("◈", "AI Brain & Settings") {
                    scope.launch { drawerState.close() }
                    onOpenSettings()
                }
                DrawerEntry("ⓘ", "About") {
                    scope.launch { drawerState.close() }
                    onOpenAbout()
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "Your assistant. Your control.",
                    modifier = Modifier.padding(22.dp),
                    color = Color(0xFF8B93A7),
                    fontSize = 12.sp
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF080B14))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                    Text("☰", color = Color.White, fontSize = 24.sp)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "ONE PIECE",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.5.sp
                )
                Text(
                    " ASSISTANT",
                    color = Color(0xFF9D83FF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onOpenProfile) {
                    Text("●", color = Color(0xFFB8A2FF), fontSize = 21.sp)
                }
                IconButton(onClick = onOpenSettings) {
                    Text("⚙", color = Color(0xFFCBD5E1), fontSize = 21.sp)
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                "YOUR PERSONAL ASSISTANT",
                color = Color(0xFF9D83FF),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(7.dp))
            Text(
                if (userName.isNotBlank()) "Ready, $userName." else "Ready when you are.",
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "One place to think, plan, create, and get things done.",
                color = Color(0xFF9AA4B8),
                fontSize = 14.sp,
                lineHeight = 21.sp
            )

            Spacer(Modifier.height(24.dp))
            BrainStatusCard(
                connected = apiConnected.value,
                onClick = onOpenSettings
            )

            Spacer(Modifier.height(28.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(174.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xFF6D55D9).copy(alpha = 0.42f),
                                    Color(0xFF253B78).copy(alpha = 0.18f),
                                    Color.Transparent
                                ),
                                radius = 280f
                            ),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF6F65E8), Color(0xFF2C8BCB))
                                ),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✦", color = Color.White, fontSize = 48.sp)
                    }
                }
            }
            Text(
                "How can I help?",
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(7.dp))
            Text(
                "Start with a voice command or open your assistant workspace.",
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF9AA4B8),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onOpenChat,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF705CE6))
            ) {
                Text("Open Assistant", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.width(8.dp))
                Text("→", fontSize = 19.sp)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                        )
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to ONE PIECE ASSISTANT")
                    }
                    try {
                        voiceInput.launch(intent)
                    } catch (_: Exception) {
                        Toast.makeText(
                            context,
                            "Voice input is not available on this device.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Text("🎙  Speak to Assistant")
            }

            Spacer(Modifier.height(30.dp))
            Text(
                "YOUR WORKSPACE",
                color = Color(0xFF9D83FF),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.8.sp
            )
            Spacer(Modifier.height(13.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WorkspaceCard(
                    modifier = Modifier.weight(1f),
                    icon = "◷",
                    title = "Activity",
                    subtitle = "Your conversations",
                    onClick = onOpenHistory
                )
                WorkspaceCard(
                    modifier = Modifier.weight(1f),
                    icon = "◈",
                    title = "AI Brain",
                    subtitle = "Gemini connection",
                    onClick = onOpenSettings
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WorkspaceCard(
                    modifier = Modifier.weight(1f),
                    icon = "⚙",
                    title = "Preferences",
                    subtitle = "Assistant settings",
                    onClick = onOpenSettings
                )
                WorkspaceCard(
                    modifier = Modifier.weight(1f),
                    icon = "ⓘ",
                    title = "About",
                    subtitle = "App information",
                    onClick = onOpenAbout
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                "More assistant tools will appear here as they are safely added.",
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                color = Color(0xFF68748B),
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BrainStatusCard(connected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF141B2B),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF29344C))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(42.dp).background(Color(0xFF28234B), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("✦", color = Color(0xFFB9A7FF), fontSize = 22.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("GEMINI BRAIN", color = Color(0xFF9AA4B8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (connected) "API key saved" else "Not connected yet",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (connected) Color(0xFF173B35) else Color(0xFF44311E)
            ) {
                Text(
                    if (connected) "SAVED" else "CONNECT",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    color = if (connected) Color(0xFF72E0B5) else Color(0xFFFFC078),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun WorkspaceCard(
    modifier: Modifier = Modifier,
    icon: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.height(112.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(17.dp),
        color = Color(0xFF141B2B),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF29344C))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(icon, color = Color(0xFFB9A7FF), fontSize = 22.sp)
            Spacer(Modifier.height(8.dp))
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color(0xFF8F9AB0), fontSize = 10.sp)
        }
    }
}

@Composable
private fun DrawerEntry(icon: String, label: String, onClick: () -> Unit) {
    NavigationDrawerItem(
        icon = { Text(icon, fontSize = 20.sp, color = Color(0xFFB8A2FF)) },
        label = { Text(label, color = Color.White, fontSize = 14.sp) },
        selected = false,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            selectedContainerColor = Color(0xFF292033)
        )
    )
}
