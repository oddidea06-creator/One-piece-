package com.onepiece.ai

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onOpenChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAbout: () -> Unit,
    onStartChat: (String) -> Unit
) {
    var prompt by remember { mutableStateOf("") }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val voiceInput = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            prompt = listOf(prompt, spoken).filter { it.isNotBlank() }.joinToString(" ")
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xFF101014),
                drawerContentColor = Color.White
            ) {
                Spacer(Modifier.height(26.dp))
                Text(
                    "ONE PIECE AI",
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                    color = Color(0xFFB794F6),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                HorizontalDivider(color = Color(0xFF30303A))
                DrawerEntry("＋", "New Chat") {
                    scope.launch { drawerState.close() }
                    prompt = ""
                    onOpenChat()
                }
                DrawerEntry("◷", "Chat History") {
                    scope.launch { drawerState.close() }
                    onOpenHistory()
                }
                DrawerEntry("⚙", "Settings & API Key") {
                    scope.launch { drawerState.close() }
                    onOpenSettings()
                }
                DrawerEntry("ⓘ", "About") {
                    scope.launch { drawerState.close() }
                    onOpenAbout()
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "Your ideas. One intelligent assistant.",
                    modifier = Modifier.padding(22.dp),
                    color = Color(0xFF888895),
                    fontSize = 12.sp
                )
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
                .background(Color.Black)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                    Text("☰", color = Color.White, fontSize = 25.sp)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "ONE PIECE AI",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onOpenChat) {
                    Text("＋", color = Color(0xFFB794F6), fontSize = 24.sp)
                }
            }

            Spacer(Modifier.weight(1f))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(shape = RoundedCornerShape(28.dp), color = Color(0xFF17131F)) {
                    Text("✦", modifier = Modifier.padding(20.dp), color = Color(0xFFB794F6), fontSize = 38.sp)
                }
                Spacer(Modifier.height(20.dp))
                Text("Ask anything.", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Think clearly. Create boldly. Learn something new.",
                    color = Color(0xFF92929D),
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)
                    .background(Color(0xFF17171D), RoundedCornerShape(28.dp))
                    .padding(start = 18.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    modifier = Modifier.weight(1f),
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = { if (prompt.isNotBlank()) onStartChat(prompt.trim()) }
                    ),
                    decorationBox = { inner ->
                        Box {
                            if (prompt.isEmpty()) {
                                Text("Message ONE PIECE AI…", color = Color(0xFF92929D), fontSize = 14.sp)
                            }
                            inner()
                        }
                    }
                )
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your message")
                        }
                        try { voiceInput.launch(intent) } catch (_: Exception) { }
                    }
                ) {
                    Text("🎙", color = Color.White, fontSize = 19.sp)
                }
                IconButton(
                    onClick = { if (prompt.isNotBlank()) onStartChat(prompt.trim()) },
                    enabled = prompt.isNotBlank(),
                    modifier = Modifier.size(44.dp).background(
                        if (prompt.isNotBlank()) Color(0xFF7C3AED) else Color(0xFF383841),
                        CircleShape
                    )
                ) {
                    Text("↑", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DrawerEntry(icon: String, label: String, onClick: () -> Unit) {
    NavigationDrawerItem(
        icon = { Text(icon, fontSize = 20.sp, color = Color(0xFFB794F6)) },
        label = { Text(label, color = Color.White, fontSize = 15.sp) },
        selected = false,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            selectedContainerColor = Color(0xFF292033)
        )
    )
}
