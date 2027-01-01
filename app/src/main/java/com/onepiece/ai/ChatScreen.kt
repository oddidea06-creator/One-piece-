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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    apiKey: String,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAbout: () -> Unit,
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
    var streamingText by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var thinkingLevel by rememberSaveable { mutableStateOf("MEDIUM") }
    var useGoogleSearch by rememberSaveable { mutableStateOf(false) }
    var modeMenuExpanded by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val colors = MaterialTheme.colorScheme
    var generationJob by remember { mutableStateOf<Job?>(null) }

    val voiceInput = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            inputText = listOf(inputText, spoken).filter { it.isNotBlank() }.joinToString(" ")
        }
    }

    suspend fun persistChat(
        chatMessages: List<ChatMessage>,
        targetSessionId: String,
        targetSessionTitle: String
    ) {
        if (chatMessages.isEmpty()) return
        val session = ChatSession(
            id = targetSessionId,
            title = targetSessionTitle,
            messages = chatMessages,
            updatedAt = System.currentTimeMillis()
        )
        withContext(Dispatchers.IO) { ChatStorage.saveChat(context, session) }
    }

    fun startNewChat() {
        generationJob?.cancel()
        messages = emptyList()
        sessionId = UUID.randomUUID().toString()
        sessionTitle = "New Chat"
        inputText = ""
        streamingText = ""
        errorMessage = null
        isGenerating = false
    }

    fun sendMessage() {
        val prompt = inputText.trim()
        if (prompt.isBlank() || isGenerating) return
        if (apiKey.isBlank()) {
            onOpenSettings()
            return
        }

        if (messages.isEmpty()) sessionTitle = prompt.take(48)
        val requestSessionId = sessionId
        val requestSessionTitle = sessionTitle
        val requestHistory = messages + ChatMessage(text = prompt, isUser = true)
        messages = requestHistory
        inputText = ""
        streamingText = ""
        errorMessage = null
        isGenerating = true

        generationJob = scope.launch {
            val responseBuffer = StringBuilder()
            try {
                persistChat(requestHistory, requestSessionId, requestSessionTitle)
                GeminiApi.streamReply(
                    apiKey = apiKey,
                    history = requestHistory,
                    thinkingLevel = thinkingLevel,
                    useGoogleSearch = useGoogleSearch,
                    onDelta = { delta ->
                        responseBuffer.append(delta)
                        if (sessionId == requestSessionId) {
                            streamingText = responseBuffer.toString()
                        }
                    }
                )
                val finalText = responseBuffer.toString().trim()
                val finalMessages = requestHistory + ChatMessage(text = finalText, isUser = false)
                if (sessionId == requestSessionId) {
                    messages = finalMessages
                    streamingText = ""
                }
                persistChat(finalMessages, requestSessionId, requestSessionTitle)
            } catch (cancelled: CancellationException) {
                val partialText = responseBuffer.toString().trim()
                if (partialText.isNotBlank()) {
                    val partial = requestHistory + ChatMessage(text = partialText, isUser = false)
                    if (sessionId == requestSessionId) {
                        messages = partial
                        streamingText = ""
                    }
                    withContext(NonCancellable) {
                        runCatching {
                            persistChat(partial, requestSessionId, requestSessionTitle)
                        }
                    }
                }
                throw cancelled
            } catch (e: Exception) {
                val partialText = responseBuffer.toString().trim()
                if (sessionId == requestSessionId) {
                    errorMessage = e.message ?: "Something went wrong. Please try again."
                    if (partialText.isNotBlank()) {
                        messages = requestHistory + ChatMessage(text = partialText, isUser = false)
                    } else {
                        messages = requestHistory
                    }
                    streamingText = ""
                }
                if (partialText.isNotBlank()) {
                    val partial = requestHistory + ChatMessage(text = partialText, isUser = false)
                    runCatching {
                        persistChat(partial, requestSessionId, requestSessionTitle)
                    }
                }
            } finally {
                if (sessionId == requestSessionId) {
                    isGenerating = false
                    generationJob = null
                }
            }
        }
    }

    val visibleMessages = if (streamingText.isNotEmpty()) {
        messages + ChatMessage(text = streamingText, isUser = false)
    } else messages

    LaunchedEffect(visibleMessages.size, isGenerating) {
        if (visibleMessages.isNotEmpty()) listState.animateScrollToItem(visibleMessages.lastIndex)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.72f),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = colors.surface,
                drawerContentColor = colors.onSurface
            ) {
                Spacer(Modifier.height(22.dp))
                Text(
                    "ONE PIECE ASSISTANT",
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                    color = colors.primary,
                    fontSize = 21.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold
                )
                HorizontalDivider(color = colors.outline)
                NavigationDrawerItem(
                    label = { Text("New Chat") },
                    icon = { Text("＋", color = colors.primary, fontSize = 20.sp) },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; startNewChat() },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                NavigationDrawerItem(
                    label = { Text("Home") },
                    icon = { Text("⌂", color = colors.primary, fontSize = 20.sp) },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; onBack() },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                NavigationDrawerItem(
                    label = { Text("Chat History") },
                    icon = { Text("◷", color = colors.primary, fontSize = 20.sp) },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; onOpenHistory() },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                NavigationDrawerItem(
                    label = { Text("Settings & API Key") },
                    icon = { Text("⚙", color = colors.primary, fontSize = 20.sp) },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; onOpenSettings() },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                NavigationDrawerItem(
                    label = { Text("About") },
                    icon = { Text("ⓘ", color = colors.primary, fontSize = 20.sp) },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; onOpenAbout() },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "Your chat history stays on this device.",
                    modifier = Modifier.padding(20.dp),
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .background(colors.surface)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                    Text("☰", fontSize = 24.sp, color = colors.onSurface)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "ONE PIECE ASSISTANT",
                        fontSize = 16.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                        color = colors.onSurface
                    )
                    Text(GeminiApi.MODEL_NAME, fontSize = 10.sp, color = colors.onSurfaceVariant)
                }
                Box {
                    TextButton(onClick = { modeMenuExpanded = true }) {
                        Text(
                            when (thinkingLevel) {
                                "LOW" -> "QUICK"
                                "HIGH" -> "DEEP"
                                else -> "SMART"
                            },
                            color = colors.primary,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    }
                    DropdownMenu(
                        expanded = modeMenuExpanded,
                        onDismissRequest = { modeMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Quick · Faster replies") },
                            onClick = { thinkingLevel = "LOW"; modeMenuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Smart · Balanced") },
                            onClick = { thinkingLevel = "MEDIUM"; modeMenuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Deep · More reasoning") },
                            onClick = { thinkingLevel = "HIGH"; modeMenuExpanded = false }
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.outline)

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (visibleMessages.isEmpty()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(shape = RoundedCornerShape(24.dp), color = colors.surfaceVariant) {
                            Text("✦", modifier = Modifier.padding(18.dp), color = colors.primary, fontSize = 34.sp)
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            "What can I help with?",
                            color = colors.onBackground,
                            fontSize = 23.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Ask a question, solve a problem, or explore an idea.",
                            color = colors.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(22.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SuggestionChip(
                                onClick = { inputText = "Explain a difficult topic in simple words." },
                                label = { Text("Explain") }
                            )
                            SuggestionChip(
                                onClick = { inputText = "Help me solve this step by step: " },
                                label = { Text("Solve") }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsIndexed(visibleMessages, key = { index, _ -> index }) { _, message ->
                            MessageItem(message = message)
                        }
                        if (isGenerating && streamingText.isBlank()) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Thinking…", color = colors.onSurfaceVariant, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            errorMessage?.let {
                Text(
                    it,
                    color = colors.error,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                )
            }

            Surface(color = colors.surface, shadowElevation = 8.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = useGoogleSearch,
                            onClick = { useGoogleSearch = !useGoogleSearch },
                            label = { Text("Web Search", fontSize = 11.sp) },
                            leadingIcon = { Text("◎", fontSize = 14.sp) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Live sources when enabled", color = colors.onSurfaceVariant, fontSize = 10.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            modifier = Modifier.weight(1f),
                            enabled = !isGenerating,
                            placeholder = { Text("Message ONE PIECE ASSISTANT…") },
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 5,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { sendMessage() })
                        )
                        Spacer(Modifier.width(5.dp))
                        IconButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your message")
                                }
                                try { voiceInput.launch(intent) } catch (_: Exception) {
                                    errorMessage = "Voice input is not available on this device."
                                }
                            },
                            enabled = !isGenerating
                        ) {
                            Text("🎙", fontSize = 20.sp)
                        }
                        Button(
                            onClick = { if (isGenerating) generationJob?.cancel() else sendMessage() },
                            enabled = isGenerating || inputText.isNotBlank(),
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                if (isGenerating) "■" else "↑",
                                fontSize = 20.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
