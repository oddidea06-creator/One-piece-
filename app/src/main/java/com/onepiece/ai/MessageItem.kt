package com.onepiece.ai

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
    var isSpeaking by remember { mutableStateOf(false) }
    var speechError by remember { mutableStateOf<String?>(null) }

    fun speakMessage(engine: TextToSpeech) {
        val result = engine.speak(message.text, TextToSpeech.QUEUE_FLUSH, null, "one-piece-${message.timestamp}")
        if (result == TextToSpeech.ERROR) {
            isSpeaking = false
            speechError = "Voice playback could not start."
        } else speechError = null
    }

    DisposableEffect(Unit) {
        onDispose {
            speechEngine?.stop()
            speechEngine?.shutdown()
            speechEngine = null
        }
    }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
        Text(if (isUser) "You" else "ONE PIECE ASSISTANT", fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        Surface(
            modifier = Modifier.widthIn(max = 340.dp),
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 5.dp, bottomEnd = if (isUser) 5.dp else 18.dp),
            color = if (isUser) colors.primary else colors.surfaceVariant
        ) {
            Column(Modifier.padding(horizontal = 15.dp, vertical = 12.dp)) {
                Text(message.text, color = if (isUser) colors.onPrimary else colors.onSurface, fontSize = 15.sp, lineHeight = 23.sp)
                if (!isUser && message.text.isNotBlank()) {
                    Spacer(Modifier.height(7.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { clipboard.setText(AnnotatedString(message.text)) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("Copy", fontSize = 11.sp) }
                        TextButton(
                            onClick = {
                                speechError = null
                                val current = speechEngine
                                if (current?.isSpeaking == true) {
                                    current.stop()
                                    isSpeaking = false
                                } else if (speechReady && current != null) {
                                    speakMessage(current)
                                } else if (current == null) {
                                    speechEngine = TextToSpeech(context) { status ->
                                        if (status == TextToSpeech.SUCCESS) {
                                            speechEngine?.let { engine ->
                                                val languageResult = engine.setLanguage(Locale.getDefault())
                                                if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
                                                    languageResult == TextToSpeech.LANG_NOT_SUPPORTED) engine.setLanguage(Locale.US)
                                                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                                    override fun onStart(utteranceId: String?) { isSpeaking = true }
                                                    override fun onDone(utteranceId: String?) { isSpeaking = false }
                                                    @Deprecated("Deprecated in Java")
                                                    override fun onError(utteranceId: String?) {
                                                        isSpeaking = false
                                                        speechError = "Voice playback failed."
                                                    }
                                                    override fun onError(utteranceId: String?, errorCode: Int) {
                                                        isSpeaking = false
                                                        speechError = "Voice playback failed."
                                                    }
                                                })
                                                speechReady = true
                                                speakMessage(engine)
                                            }
                                        } else speechError = "Text-to-speech is unavailable on this device."
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) { Text(if (isSpeaking) "Stop" else "Listen", fontSize = 11.sp) }
                    }
                    speechError?.let { Text(it, color = colors.error, fontSize = 11.sp) }
                }
            }
        }
    }
}