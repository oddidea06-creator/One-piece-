
package com.onepiece.ai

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ChatScreen(
    apiKey: String,
    onBack: () -> Unit,
    onChangeApiKey: () -> Unit
) {

    var messages by remember {
        mutableStateOf<List<ChatMessage>>(emptyList())
    }

    var inputText by remember {
        mutableStateOf("")
    }

    var isGenerating by remember {
        mutableStateOf(false)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val colors = MaterialTheme.colorScheme

    // =================================
    // SEND MESSAGE
    // =================================

    fun sendMessage() {

        val prompt = inputText.trim()

        if (prompt.isBlank() || isGenerating) return

        if (apiKey.isBlank()) {
            onChangeApiKey()
            return
        }

        val userMessage = ChatMessage(
            text = prompt,
            isUser = true
        )

        val requestHistory = messages + userMessage

        messages = requestHistory + ChatMessage(
            text = "",
            isUser = false
        )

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

                messages = requestHistory + ChatMessage(
                    text = response,
                    isUser = false
                )

            } catch (e: Exception) {

                messages = requestHistory

                errorMessage = e.message
                    ?: "Unable to connect. Please try again."

            } finally {

                isGenerating = false
            }
        }
    }

    // =================================
    // AUTOMATIC SCROLL
    // =================================

    LaunchedEffect(messages.size, isGenerating) {

        if (messages.isNotEmpty()) {

            listState.animateScrollToItem(
                messages.lastIndex
            )
        }
    }

    // =================================
    // MAIN CHAT LAYOUT
    // =================================

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {

        // HEADER

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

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

            TextButton(
                onClick = onChangeApiKey
            ) {
                Text("API Key")
            }
        }

        HorizontalDivider()

        // =================================
        // MESSAGE LIST
        // =================================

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

                    Text(
                        text = "✦",
                        fontSize = 48.sp,
                        color = colors.primary
                    )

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
                    contentPadding = PaddingValues(
                        vertical = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    itemsIndexed(messages) { _, message ->

                        MessageBubble(
                            message = message
                        )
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

                                Spacer(
                                    modifier = Modifier.width(10.dp)
                                )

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

        // =================================
        // ERROR MESSAGE
        // =================================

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

        // =================================
        // MESSAGE INPUT
        // =================================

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
                    onValueChange = {
                        inputText = it
                    },
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            colors.surfaceVariant,
                            RoundedCornerShape(24.dp)
                        )
                        .padding(
                            horizontal = 16.dp,
                            vertical = 14.dp
                        ),
                    enabled = !isGenerating,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = colors.onSurface,
                        fontSize = 15.sp
                    ),
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            sendMessage()
                        }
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

                Button(
                    onClick = {
                        sendMessage()
                    },
                    enabled = inputText.isNotBlank() &&
                        !isGenerating,
                    modifier = Modifier.size(52.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp)
                ) {

                    Text(
                        text = "➤",
                        fontSize = 22.sp
                    )
                }
            }
        }
    }
}

// =====================================
// MESSAGE BUBBLE
// =====================================

@Composable
private fun MessageBubble(
    message: ChatMessage
) {

    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) {
            Arrangement.End
        } else {
            Arrangement.Start
        }
    ) {

        Surface(
            modifier = Modifier.widthIn(max = 300.dp),
            shape = RoundedCornerShape(18.dp),
            color = if (message.isUser) {
                colors.primary
            } else {
                colors.surfaceVariant
            }
        ) {

            Text(
                text = message.text,
                modifier = Modifier.padding(14.dp),
                color = if (message.isUser) {
                    colors.onPrimary
                } else {
                    colors.onSurface
                },
                fontSize = 15.sp,
                lineHeight = 22.sp
            )
        }
    }
}
