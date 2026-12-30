
package com.onepiece.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import android.speech.tts.TextToSpeech\nimport androidx.compose.runtime.*\nimport androidx.compose.ui.platform.LocalContext\nimport androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString

@Composable
fun MessageItem(
    message: ChatMessage,
    showLabel: Boolean = true
) {

    val colors = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val tts = remember { TextToSpeech(context, null) }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val isUser = message.isUser

    val bubbleColor = if (isUser) {
        colors.primary
    } else {
        colors.surfaceVariant
    }

    val textColor = if (isUser) {
        colors.onPrimary
    } else {
        colors.onSurface
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) {
            Alignment.End
        } else {
            Alignment.Start
        }
    ) {

        // =================================
        // MESSAGE LABEL
        // =================================

        if (showLabel) {

            Text(
                text = if (isUser) "You" else "ONE PIECE AI",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = 8.dp,
                    vertical = 5.dp
                )
            )
        }

        // =================================
        // MESSAGE BUBBLE
        // =================================

        Surface(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 5.dp,
                bottomEnd = if (isUser) 5.dp else 18.dp
            ),
            color = bubbleColor
        ) {

            Column(
                modifier = Modifier.padding(
                    horizontal = 15.dp,
                    vertical = 12.dp
                )
            ) {

                Text(
                    text = message.text,
                    color = textColor,
                    fontSize = 15.sp,
                    lineHeight = 23.sp
                )

                // =================================
                // MESSAGE ACTIONS
                // =================================

                if (!isUser && message.text.isNotBlank()) {

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        TextButton(
                            onClick = {
                                clipboard.setText(
                                    AnnotatedString(message.text)
                                )
                            },
                            contentPadding = PaddingValues(
                                horizontal = 5.dp,
                                vertical = 0.dp
                            )
                        ) {

                            Text(
                                text = "Copy",
                                fontSize = 11.sp,
                                color = textColor
                            )
                        }
                    }
                }
            }
        }
    }
}
