
package com.onepiece.ai

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class ChatMessage(
    val text: String,
    val isUser: Boolean
)

data class UpdateUiState(
    val versionName: String = "",
    val changelog: String = "",
    val downloading: Boolean = false,
    val progress: Int = 0,
    val error: String? = null
)

class MainActivity : ComponentActivity() {

    private val updateInfoUrl =
        "https://raw.githubusercontent.com/oddidea06-creator/One-piece-/main/update.json"

    private val preferences by lazy {
        getSharedPreferences("one_piece_settings", MODE_PRIVATE)
    }

    private var apkFile: File? = null
    private var pendingApkUrl: String? = null

    private var updateUiState by mutableStateOf<UpdateUiState?>(null)
    private var connectedApiKey by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        connectedApiKey = preferences.getString("gemini_api_key", null)

        setContent {
            val currentKey = connectedApiKey

            if (currentKey.isNullOrBlank()) {
                GeminiKeyLoginScreen(
                    onConnect = { enteredKey ->
                        val cleanKey = enteredKey.trim()

                        if (cleanKey.isNotBlank()) {
                            preferences.edit()
                                .putString("gemini_api_key", cleanKey)
                                .apply()

                            connectedApiKey = cleanKey

                            Toast.makeText(
                                this@MainActivity,
                                "Gemini API key saved.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            } else {
                OnePieceApp(
                    onUpdateClick = { checkForUpdate() },
                    updateState = updateUiState,
                    onConfirmUpdate = { startApkDownload() },
                    onDismissUpdate = { updateUiState = null },
                    onSendMessage = { conversation, onChunk ->
                        withContext(Dispatchers.IO) {
                            GeminiApi.generateReply(
                                currentKey,
                                conversation,
                                onChunk
                            )
                        }
                    }
                )
            }
        }
    }

    private fun checkForUpdate() {
        updateUiState = UpdateUiState(
            downloading = true,
            changelog = "Checking for updates..."
        )

        lifecycleScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val connection =
                        URL(updateInfoUrl).openConnection() as HttpURLConnection

                    connection.connectTimeout = 15000
                    connection.readTimeout = 15000

                    try {
                        val json = connection.inputStream
                            .bufferedReader()
                            .use { it.readText() }

                        JSONObject(json)
                    } finally {
                        connection.disconnect()
                    }
                }

                val latestVersion = result.getInt("versionCode")
                val versionName = result.optString(
                    "versionName",
                    latestVersion.toString()
                )
                val changelog = result.optString(
                    "changelog",
                    "Performance improvements."
                )
                val apkUrl = result.getString("apkUrl")

                if (latestVersion > BuildConfig.VERSION_CODE) {
                    pendingApkUrl = apkUrl

                    updateUiState = UpdateUiState(
                        versionName = versionName,
                        changelog = changelog
                    )
                } else {
                    updateUiState = null

                    Toast.makeText(
                        this@MainActivity,
                        "Your app is already up to date.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: Exception) {
                updateUiState = UpdateUiState(
                    error = "Update check failed: ${e.message}"
                )
            }
        }
    }

    private fun startApkDownload() {
        val url = pendingApkUrl ?: return
        lifecycleScope.launch {
            downloadApk(url)
        }
    }

    private suspend fun downloadApk(apkUrl: String) {
        updateUiState = UpdateUiState(
            downloading = true,
            progress = 0
        )

        try {
            val file = withContext(Dispatchers.IO) {
                val connection =
                    URL(apkUrl).openConnection() as HttpURLConnection

                connection.connectTimeout = 20000
                connection.readTimeout = 30000

                try {
                    val directory = getExternalFilesDir(
                        Environment.DIRECTORY_DOWNLOADS
                    ) ?: filesDir

                    val outputFile = File(
                        directory,
                        "one-piece-ai-update.apk"
                    )

                    val totalBytes = connection.contentLengthLong

                    connection.inputStream.use { input ->
                        outputFile.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            var downloaded = 0L

                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break

                                output.write(buffer, 0, count)
                                downloaded += count

                                val percent = if (totalBytes > 0) {
                                    ((downloaded * 100) / totalBytes).toInt()
                                } else {
                                    0
                                }

                                withContext(Dispatchers.Main) {
                                    updateUiState = UpdateUiState(
                                        downloading = true,
                                        progress = percent
                                    )
                                }
                            }
                        }
                    }

                    outputFile
                } finally {
                    connection.disconnect()
                }
            }

            apkFile = file
            updateUiState = null
            installApk()

        } catch (e: Exception) {
            updateUiState = UpdateUiState(
                error = "Download failed: ${e.message}"
            )
        }
    }

    private fun installApk() {
        val file = apkFile ?: return

        if (
            android.os.Build.VERSION.SDK_INT >= 26 &&
            !packageManager.canRequestPackageInstalls()
        ) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:$packageName")
                )
            )

            Toast.makeText(
                this,
                "Allow installs from this app, then return.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        try {
            val apkUri = FileProvider.getUriForFile(
                this,
                "$packageName.provider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(
                    apkUri,
                    "application/vnd.android.package-archive"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            startActivity(intent)

        } catch (e: Exception) {
            updateUiState = UpdateUiState(
                error = "Installer error: ${e.message}"
            )
        }
    }
}

private val AppBlack = Color(0xFF000000)
private val AppSurface = Color(0xFF171717)
private val AppText = Color(0xFFF5F5F5)
private val AppMuted = Color(0xFF999999)
private val AppBorder = Color(0xFF303030)

@Composable
private fun OnePieceApp(
    onUpdateClick: () -> Unit,
    updateState: UpdateUiState?,
    onConfirmUpdate: () -> Unit,
    onDismissUpdate: () -> Unit,
    onSendMessage: suspend (
        List<ChatMessage>,
        (String) -> Unit
    ) -> String
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var chats by remember {
        mutableStateOf(ChatStorage.getChats(context))
    }

    var activeChatId by remember {
        mutableStateOf(chats.firstOrNull()?.id ?: UUID.randomUUID().toString())
    }

    var messages by remember {
        mutableStateListOf<ChatMessage>()
    }

    var inputText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf<String?>(null) }

    var requestJob by remember { mutableStateOf<Job?>(null) }

    fun saveCurrentChat() {
        if (messages.isEmpty()) return

        val firstMessage = messages.firstOrNull { it.isUser }?.text
            ?: "New Chat"

        val title = firstMessage
            .replace("\n", " ")
            .trim()
            .let {
                if (it.length > 35) it.take(35) + "..." else it
            }

        val session = ChatSession(
            id = activeChatId,
            title = title,
            messages = messages.toList(),
            updatedAt = System.currentTimeMillis()
        )

        val updated = chats
            .filterNot { it.id == activeChatId }
            .toMutableList()

        updated.add(0, session)

        chats = updated
        ChatStorage.saveChats(context, chats)
    }

    fun createNewChat() {
        if (isSending) return

        saveCurrentChat()

        activeChatId = UUID.randomUUID().toString()
        messages.clear()
        inputText = ""
        showHistory = false
    }

    fun openChat(chat: ChatSession) {
        if (isSending) return

        saveCurrentChat()

        activeChatId = chat.id
        messages.clear()
        messages.addAll(chat.messages)

        inputText = ""
        showHistory = false
    }

    fun deleteChat(chatId: String) {
        chats = chats.filterNot { it.id == chatId }
        ChatStorage.deleteChat(context, chatId)
        showDeleteDialog = null

        if (activeChatId == chatId) {
            activeChatId = UUID.randomUUID().toString()
            messages.clear()
        }
    }

    fun sendMessage() {
        val prompt = inputText.trim()

        if (prompt.isBlank() || isSending) return

        inputText = ""
        keyboard?.hide()

        messages.add(ChatMessage(prompt, true))

        val conversation = messages.toList()
        val requestChatId = activeChatId
        val responseIndex = messages.size

        messages.add(ChatMessage("", false))
        isSending = true

        requestJob = scope.launch {
            val channel = Channel<String>(Channel.UNLIMITED)

            val collector = launch {
                for (chunk in channel) {
                    if (activeChatId == requestChatId) {
                        if (responseIndex < messages.size) {
                            val old = messages[responseIndex]
                            messages[responseIndex] =
                                old.copy(text = old.text + chunk)
                        }
                    }
                }
            }

            try {
                val answer = onSendMessage(conversation) { chunk ->
                    channel.trySend(chunk)
                }

                channel.close()
                collector.join()

                if (activeChatId == requestChatId) {
                    if (responseIndex < messages.size) {
                        messages[responseIndex] =
                            ChatMessage(answer, false)
                    }

                    saveCurrentChat()
                }

            } catch (e: Exception) {
                channel.close()
                collector.join()

                if (activeChatId == requestChatId) {
                    if (responseIndex < messages.size) {
                        val existing = messages[responseIndex].text

                        messages[responseIndex] =
                            ChatMessage(
                                existing.ifBlank {
                                    "Error: ${e.message ?: "Something went wrong."}"
                                },
                                false
                            )
                    }

                    saveCurrentChat()
                }

            } finally {
                channel.close()
                isSending = false
                requestJob = null
            }
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.lastIndex)
        }
    }

    LaunchedEffect(messages.size) {
        saveCurrentChat()
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = AppBlack,
            surface = AppSurface,
            primary = Color.White,
            onBackground = AppText,
            onSurface = AppText
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppBlack)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                TopBar(
                    onHistoryClick = {
                        if (!isSending) showHistory = true
                    },
                    onNewChatClick = {
                        createNewChat()
                    }
                )

                if (messages.isEmpty()) {
                    WelcomeScreen()
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        items(
                            items = messages,
                            key = { message ->
                                messages.indexOf(message).toString()
                            }
                        ) { message ->
                            MessageBubble(
                                message = message,
                                onCopy = {
                                    val clipboard =
                                        context.getSystemService(
                                            android.content.Context.CLIPBOARD_SERVICE
                                        ) as android.content.ClipboardManager

                                    clipboard.setPrimaryClip(
                                        android.content.ClipData.newPlainText(
                                            "ONE PIECE AI",
                                            message.text
                                        )
                                    )

                                    Toast.makeText(
                                        context,
                                        "Copied",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }

                        if (isSending && messages.lastOrNull()?.text.isNullOrEmpty()) {
                            item {
                                Text(
                                    "Thinking...",
                                    color = AppMuted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                MessageInput(
                    text = inputText,
                    onTextChange = { inputText = it },
                    onSend = { sendMessage() },
                    enabled = !isSending
                )

                Text(
                    text = "ONE PIECE AI • Version 1.8",
                    color = AppMuted,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 7.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }

            if (showHistory) {
                HistoryPanel(
                    chats = chats,
                    activeChatId = activeChatId,
                    onClose = { showHistory = false },
                    onNewChat = { createNewChat() },
                    onOpenChat = { openChat(it) },
                    onDeleteChat = { showDeleteDialog = it }
                )
            }

            if (showDeleteDialog != null) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = null },
                    title = { Text("Delete chat?") },
                    text = { Text("This chat will be permanently deleted.") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                deleteChat(showDeleteDialog!!)
                            }
                        ) {
                            Text("Delete")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showDeleteDialog = null }
                        ) {
                            Text("Cancel")
                        }
                    },
                    containerColor = AppSurface,
                    titleContentColor = AppText,
                    textContentColor = AppMuted
                )
            }

            if (updateState != null) {
                UpdateDialog(
                    state = updateState,
                    onConfirm = onConfirmUpdate,
                    onDismiss = onDismissUpdate
                )
            }
        }
    }
}

@Composable
private fun TopBar(
    onHistoryClick: () -> Unit,
    onNewChatClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppBlack)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "☰",
                color = AppText,
                fontSize = 25.sp,
                modifier = Modifier.clickable { onHistoryClick() }
            )

            Text(
                text = "ONE PIECE",
                color = AppText,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = "+",
            color = AppText,
            fontSize = 30.sp,
            modifier = Modifier.clickable { onNewChatClick() }
        )
    }

    HorizontalDivider(color = AppBorder)
}

@Composable
private fun WelcomeScreen() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "ONE PIECE AI",
            color = AppText,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "What can I help you with?",
            color = AppMuted,
            fontSize = 16.sp
        )
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    onCopy: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) {
            Alignment.End
        } else {
            Alignment.Start
        }
    ) {
        if (message.isUser) {
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .background(
                        color = Color(0xFF292929),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = message.text,
                    color = AppText,
                    fontSize = 15.sp
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = message.text.ifBlank { " " },
                    color = AppText,
                    fontSize = 15.sp,
                    lineHeight = 23.sp
                )

                if (message.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(7.dp))

                    Text(
                        text = "Copy",
                        color = AppMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable {
                            onCopy()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageInput(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    enabled: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .background(
                AppSurface,
                RoundedCornerShape(26.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = text,
            onValueChange = onTextChange,
            enabled = enabled,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 35.dp, max = 120.dp)
                .padding(vertical = 8.dp),
            textStyle = androidx.compose.ui.text.TextStyle(
                color = AppText,
                fontSize = 15.sp
            ),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(AppText),
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Send
            ),
            keyboardActions = KeyboardActions(
                onSend = { onSend() }
            ),
            decorationBox = { innerTextField ->
                Box {
                    if (text.isEmpty()) {
                        Text(
                            "Message ONE PIECE AI...",
                            color = AppMuted,
                            fontSize = 14.sp
                        )
                    }
                    innerTextField()
                }
            }
        )

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .size(38.dp)
                .background(
                    if (enabled && text.isNotBlank()) {
                        Color.White
                    } else {
                        Color(0xFF444444)
                    },
                    RoundedCornerShape(50)
                )
                .clickable(
                    enabled = enabled && text.isNotBlank()
                ) {
                    onSend()
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "↑",
                color = Color.Black,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun HistoryPanel(
    chats: List<ChatSession>,
    activeChatId: String,
    onClose: () -> Unit,
    onNewChat: () -> Unit,
    onOpenChat: (ChatSession) -> Unit,
    onDeleteChat: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.82f)
                .background(AppSurface)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Chat History",
                    color = AppText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "✕",
                    color = AppMuted,
                    fontSize = 22.sp,
                    modifier = Modifier.clickable { onClose() }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onNewChat,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                )
            ) {
                Text("+  New Chat")
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                "Recent",
                color = AppMuted,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(
                    items = chats,
                    key = { it.id }
                ) { chat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (chat.id == activeChatId) {
                                    Color(0xFF303030)
                                } else {
                                    Color.Transparent
                                },
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = chat.title,
                            color = AppText,
                            fontSize = 14.sp,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenChat(chat) },
                            maxLines = 2
                        )

                        Text(
                            "×",
                            color = AppMuted,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .clickable {
                                    onDeleteChat(chat.id)
                                }
                                .padding(start = 12.dp)
                        )
                    }
                }
            }
        }

        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .clickable { onClose() }
        )
    }
}

@Composable
private fun UpdateDialog(
    state: UpdateUiState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!state.downloading) onDismiss()
        },
        title = {
            Text(
                text = when {
                    state.error != null -> "Update Error"
                    state.downloading -> "Please wait"
                    else -> "Update Available"
                }
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.error != null) {
                    Text(state.error)
                } else if (state.downloading) {
                    Text(
                        if (state.changelog == "Checking for updates...") {
                            state.changelog
                        } else {
                            "Downloading update: ${state.progress}%"
                        }
                    )

                    LinearProgressIndicator(
                        progress = { state.progress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text("Version ${state.versionName}")

                    Text(state.changelog)
                }
            }
        },
        confirmButton = {
            when {
                state.error != null -> {
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }

                state.downloading -> Unit

                else -> {
                    TextButton(onClick = onConfirm) {
                        Text("Download")
                    }
                }
            }
        },
        dismissButton = {
            if (!state.downloading && state.error == null) {
                TextButton(onClick = onDismiss) {
                    Text("Later")
                }
            }
        },
        containerColor = AppSurface,
        titleContentColor = AppText,
        textContentColor = AppText
    )
}
