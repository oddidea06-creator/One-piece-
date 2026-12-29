
package com.onepiece.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ChatMessage(val text: String, val isUser: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OnePieceApp(
                onUpdateClick = {
                    android.widget.Toast.makeText(
                        this,
                        "Update system setup is not connected yet.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            )
        }
    }
}

@Composable
fun OnePieceApp(onUpdateClick: () -> Unit) {
    val bg = Color(0xFF10121A)
    val panel = Color(0xFF1B1E2B)
    val accent = Color(0xFF8B70FF)

    val messages = remember { mutableStateListOf<ChatMessage>() }
    var input by remember { mutableStateOf("") }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = bg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "O",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column {
                        Text(
                            "ONE PIECE AI",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Your Personal AI Assistant",
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    TextButton(onClick = onUpdateClick) {
                        Text(
                            "UPDATE",
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 18.dp),
                    color = Color(0xFF303344)
                )

                if (messages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("✦", color = accent, fontSize = 48.sp)

                        Spacer(Modifier.height(12.dp))

                        Text(
                            "What can I help you with?",
                            color = Color.White,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "Ask anything. Your AI journey starts here.",
                            color = Color.LightGray,
                            fontSize = 13.sp
                        )

                        Spacer(Modifier.height(28.dp))

                        listOf(
                            "Explain something to me",
                            "Help me write something",
                            "Give me creative ideas"
                        ).forEach { prompt ->
                            OutlinedButton(
                                onClick = { input = prompt },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White
                                )
                            ) {
                                Text(prompt)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(messages) { message ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (message.isUser)
                                    Arrangement.End else Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 290.dp)
                                        .background(
                                            if (message.isUser) accent else panel,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .padding(14.dp)
                                ) {
                                    Text(
                                        message.text,
                                        color = Color.White,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(panel, RoundedCornerShape(20.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                "Message ONE PIECE AI...",
                                color = Color.Gray
                            )
                        },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = accent
                        ),
                        maxLines = 4
                    )

                    Button(
                        onClick = {
                            val question = input.trim()
                            if (question.isNotEmpty()) {
                                messages.add(ChatMessage(question, true))
                                messages.add(
                                    ChatMessage(
                                        "Gemini AI connection will be added next.",
                                        false
                                    )
                                )
                                input = ""
                            }
                        },
                        enabled = input.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("➤", fontSize = 18.sp)
                    }
                }

                Text(
                    "ONE PIECE AI • Update system setup pending",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    color = Color.Gray,
                    fontSize = 10.sp
                )
            }
        }
    }
}
