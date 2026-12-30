
package com.onepiece.ai

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun ChatScreen(
    apiKey: String,
    onBack: () -> Unit,
    onChangeApiKey: () -> Unit,
    initialSession: ChatSession? = null,
    initialPrompt: String = ""
) {
    var messages by remember(initialSession?.id) {
        mutableStateOf(initialSession?.messages ?: emptyList())
    }

    var sessionId by remember(initialSession?.id) {
        mutableStateOf(initialSession?.id ?: UUID.randomUUID().toString())
    }

    var sessionTitle by remember(initialSession?.id) {
        mutableStateOf(initialSession?.title ?: "New Chat")
    }

    var inputText by remember(initialSession?.id, initialPrompt) { mutableStateOf(initialPrompt) }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val colors = MaterialTheme.colorScheme
    val voiceInput = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            inputText = listOf(inputText, spoken).filter { it.isNotBlank() }.joinToString(" ")
        }
    }

    fun saveCurrentChat(chatMessages: List<ChatMessage>) {
        if (chatMessages.isEmpty()) return

        val session = ChatSession(
            id = sessionId,
            title = sessionTitle,
            messages = chatMessages,
            updatedAt = System.currentTimeMillis()
        )

        ChatStorage.saveChat(context, session)
    }

    fun sendMessage() {
        val prompt = inputText.trim()

        if (prompt.isBlank() || isGenerating) return

        if (apiKey.isBlank()) {
            onChangeApiKey()
            return
        }

        if (messages.isEmpty()) {
            sessionTitle = prompt.take(40)
        }

        val userMessage = ChatMessage(
            text = prompt,
            isUser = true
        )

        val requestHistory = messages + userMessage

        messages = requestHistory
        saveCurrentChat(requestHistory)

        inputText = ""
        errorMessage = null
        isGenerating = true

        scope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    GeminiApi.generateReply(
                        apiKey = apiKey,
                        history = requestHistory
                    )
                }

                val updatedMessages = requestHistory + ChatMessage(
                    text = response,
                    isUser = false
                )

                messages = updatedMessages
                saveCurrentChat(updatedMessages)

            } catch (e: Exception) {
                messages = requestHistory
                saveCurrentChat(requestHistory)

                errorMessage = e.message
                    ?: "Unable to connect. Please try again."

            } finally {
                isGenerating = false
            }
        }
    }

    LaunchedEffect(messages.size, isGenerating) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) {
                    Text("‹ Back")
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column {
                    Text(
                        text = "ONE PIECE AI",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                    Text(
                        text = "AI Assistant",
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            TextButton(onClick = onChangeApiKey) {
                Text("API Key")
            }
        }

        HorizontalDivider()

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("✦", fontSize = 48.sp, color = colors.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "How can I help you?",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Ask me anything and let's get started.",
                        fontSize = 14.sp,
                        color = colors.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(messages) { _, message ->
                        if (message.text.isNotBlank()) {
                            MessageItem(message = message)
                        }
                    }

                    if (isGenerating) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "ONE PIECE AI is thinking...",
                                    fontSize = 12.sp,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        errorMessage?.let { error ->
            Text(
                text = error,
                color = colors.error,
                fontSize = 12.sp,
                modifier = Modifier.padding(
                    horizontal = 16.dp,
                    vertical = 6.dp
                )
            )
        }

        Surface(
            color = colors.surface,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            colors.surfaceVariant,
                            RoundedCornerShape(24.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    enabled = !isGenerating,
                    textStyle = TextStyle(
                        color = colors.onSurface,
                        fontSize = 15.sp
                    ),
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = { sendMessage() }
                    ),
                    decorationBox = { innerTextField ->
                        Box {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = "Message ONE PIECE AI...",
                                    color = colors.onSurfaceVariant,
                                    fontSize = 14.sp
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your message")
                        }
                        try {
                            voiceInput.launch(intent)
                        } catch (_: Exception) {
                            errorMessage = "Voice input is not available on this device."
                        }
                    },
                    enabled = !isGenerating
                ) {
                    Text("🎙", fontSize = 20.sp)
                }

                Button(
                    onClick = { sendMessage() },
                    enabled = inputText.isNotBlank() && !isGenerating,
                    modifier = Modifier.size(52.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("➤", fontSize = 22.sp)
                }
            }
        }
    }
}
