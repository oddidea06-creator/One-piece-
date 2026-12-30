package com.onepiece.ai

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
fun MessageItem(message: ChatMessage) {
    val colors = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val isUser = message.isUser
    var speechEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var speechReady by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            speechEngine?.stop()
            speechEngine?.shutdown()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Text(
            if (isUser) "You" else "ONE PIECE AI",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
        Surface(
            modifier = Modifier.widthIn(max = 340.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 5.dp,
                bottomEnd = if (isUser) 5.dp else 18.dp
            ),
            color = if (isUser) colors.primary else colors.surfaceVariant
        ) {
            Column(Modifier.padding(horizontal = 15.dp, vertical = 12.dp)) {
                Text(
                    text = message.text,
                    color = if (isUser) colors.onPrimary else colors.onSurface,
                    fontSize = 15.sp,
                    lineHeight = 23.sp
                )
                if (!isUser && message.text.isNotBlank()) {
                    Spacer(Modifier.height(7.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { clipboard.setText(AnnotatedString(message.text)) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) { Text("Copy", fontSize = 11.sp) }

                        TextButton(
                            onClick = {
                                if (speechEngine == null) {
                                    speechEngine = TextToSpeech(context) { status ->
                                        speechReady = status == TextToSpeech.SUCCESS
                                        if (speechReady) {
                                            speechEngine?.language = Locale.getDefault()
                                            speechEngine?.speak(
                                                message.text,
                                                TextToSpeech.QUEUE_FLUSH,
                                                null,
                                                "one-piece-" + message.timestamp
                                            )
                                        }
                                    }
                                } else if (speechReady) {
                                    speechEngine?.speak(
                                        message.text,
                                        TextToSpeech.QUEUE_FLUSH,
                                        null,
                                        "one-piece-" + message.timestamp
                                    )
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) { Text("Listen", fontSize = 11.sp) }
                    }
                }
            }
        }
    }
}
