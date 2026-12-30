
package com.onepiece.ai

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.UUID

// --------------------------------------------------
// ONE PIECE AI - DATA MODELS
// --------------------------------------------------

data class ChatMessage(
    val text: String,
    val isUser: Boolean
)

data class UpdateUiState(
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val progress: Int = 0,
    val message: String = "",
    val error: String? = null,
    val apkFile: File? = null
)

// --------------------------------------------------
// MAIN ACTIVITY
// --------------------------------------------------

class MainActivity : ComponentActivity() {

    private val preferencesName = "one_piece_settings"
    private val apiKeyPreference = "gemini_api_key"

    private var savedApiKey by mutableStateOf("")

    private val installPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            checkInstallPermission()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        savedApiKey = loadApiKey()

        setContent {
            OnePieceTheme {
                OnePieceApp(
                    apiKey = savedApiKey,
                    onApiKeySaved = { key ->
                        saveApiKey(key)
                    },
                    onUpdateClick = {
                        startUpdateCheck()
                    }
                )
            }
        }
    }

    // --------------------------------------------------
    // API KEY STORAGE
    // --------------------------------------------------

    private fun loadApiKey(): String {
        return getSharedPreferences(
            preferencesName,
            Context.MODE_PRIVATE
        ).getString(apiKeyPreference, "") ?: ""
    }

    private fun saveApiKey(key: String) {
        val cleanKey = key.trim()

        getSharedPreferences(
            preferencesName,
            Context.MODE_PRIVATE
        ).edit()
            .putString(apiKeyPreference, cleanKey)
            .apply()

        savedApiKey = cleanKey
    }

    // --------------------------------------------------
    // UPDATE SYSTEM ENTRY POINT
    // --------------------------------------------------

    private fun startUpdateCheck() {
        // Update implementation will be added in Part 4.
        // This method is intentionally kept inside MainActivity.
    }

    private fun checkInstallPermission() {
        // Installer permission handling will be added in Part 4.
    }
}

// --------------------------------------------------
// CHAT ENGINE AND HISTORY
// PART 2
// --------------------------------------------------

@Composable
fun OnePieceApp(
    apiKey: String,
    onApiKeySaved: (String) -> Unit,
    onUpdateClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentApiKey by remember(apiKey) {
        mutableStateOf(apiKey)
    }

    var showLogin by remember {
        mutableStateOf(apiKey.isBlank())
    }

    val messages = remember {
        mutableStateListOf<ChatMessage>()
    }

    var chatId by remember {
        mutableStateOf(UUID.randomUUID().toString())
    }

    var chatTitle by remember {
        mutableStateOf("New Chat")
    }

    var isGenerating by remember {
        mutableStateOf(false)
    }

    var inputText by remember {
        mutableStateOf("")
    }

    var showHistory by remember {
        mutableStateOf(false)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    var generationJob by remember {
        mutableStateOf<Job?>(null)
    }

    var savedChats by remember {
        mutableStateOf(ChatStorage.getChats(context))
    }

    fun saveCurrentChat() {
        if (messages.isEmpty()) return

        val session = ChatSession(
            id = chatId,
            title = chatTitle,
            messages = messages.toList(),
            updatedAt = System.currentTimeMillis()
        )

        ChatStorage.saveChat(context, session)
        savedChats = ChatStorage.getChats(context)
    }

    fun createNewChat() {
        if (isGenerating) return

        saveCurrentChat()

        messages.clear()
        chatId = UUID.randomUUID().toString()
        chatTitle = "New Chat"
        inputText = ""
        errorMessage = null
        showHistory = false
    }

    fun openChat(session: ChatSession) {
        if (isGenerating) return

        messages.clear()
        messages.addAll(session.messages)

        chatId = session.id
        chatTitle = session.title
        inputText = ""
        errorMessage = null
        showHistory = false
    }

    fun deleteSavedChat(session: ChatSession) {
        ChatStorage.deleteChat(context, session.id)
        savedChats = ChatStorage.getChats(context)

        if (chatId == session.id) {
            messages.clear()
            chatId = UUID.randomUUID().toString()
            chatTitle = "New Chat"
        }
    }

    fun sendMessage() {
        val question = inputText.trim()

        if (question.isBlank()) return
        if (isGenerating) return

        if (currentApiKey.isBlank()) {
            showLogin = true
            return
        }

        inputText = ""
        errorMessage = null

        if (messages.isEmpty()) {
            chatTitle = question
                .replace("\n", " ")
                .take(35)
        }

        messages.add(
            ChatMessage(
                text = question,
                isUser = true
            )
        )

        val requestHistory = messages.toList()
        val assistantIndex = messages.size

        messages.add(
            ChatMessage(
                text = "",
                isUser = false
            )
        )

        isGenerating = true

        val requestChatId = chatId

        generationJob = scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    GeminiApi.generateReply(
                        apiKey = currentApiKey,
                        history = requestHistory,
                        onChunk = { chunk ->
                            // UI streaming is handled in Part 3.
                        }
                    )
                }

                if (requestChatId == chatId &&
                    assistantIndex < messages.size
                ) {
                    messages[assistantIndex] =
                        ChatMessage(
                            text = result,
                            isUser = false
                        )

                    saveCurrentChat()
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                if (requestChatId == chatId &&
                    assistantIndex < messages.size
                ) {
                    messages[assistantIndex] =
                        ChatMessage(
                            text = "Error: ${e.message ?: "Something went wrong."}",
                            isUser = false
                        )
                }

            } finally {
                isGenerating = false
                generationJob = null
            }
        }
    }

    // --------------------------------------------------
    // MAIN SCREEN CONNECTION
    // UI WILL BE ADDED IN PART 3
    // --------------------------------------------------

    if (showLogin) {
        GeminiKeyLoginScreen(
            onConnect = { key ->
                currentApiKey = key
                onApiKeySaved(key)
                showLogin = false
            }
        )
    } else {
        OnePieceChatScreen(
            messages = messages,
            inputText = inputText,
            isGenerating = isGenerating,
            errorMessage = errorMessage,
            showHistory = showHistory,
            savedChats = savedChats,
            chatTitle = chatTitle,
            onInputChange = { inputText = it },
            onSend = { sendMessage() },
            onNewChat = { createNewChat() },
            onHistoryClick = {
                savedChats = ChatStorage.getChats(context)
                showHistory = !showHistory
            },
            onHistoryClose = {
                showHistory = false
            },
            onOpenChat = { openChat(it) },
            onDeleteChat = { deleteSavedChat(it) },
            onUpdateClick = onUpdateClick,
            onChangeApiKey = {
                if (!isGenerating) showLogin = true
            }
        )
    }
}


// --------------------------------------------------
// CHAT SCREEN UI
// PART 3
// --------------------------------------------------

private val AppBackground = Color(0xFF080A12)
private val AppSurface = Color(0xFF121522)
private val AppSurfaceLight = Color(0xFF1B2030)
private val AppPurple = Color(0xFF9B70FF)
private val AppText = Color(0xFFF4F1FF)
private val AppMuted = Color(0xFFAAA5BA)
private val AppGreen = Color(0xFF62D6A5)

@Composable
private fun OnePieceTheme(
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = AppPurple,
        background = AppBackground,
        surface = AppSurface,
        onPrimary = Color.White,
        onBackground = AppText,
        onSurface = AppText
    )

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

@Composable
private fun OnePieceChatScreen(
    messages: List<ChatMessage>,
    inputText: String,
    isGenerating: Boolean,
    errorMessage: String?,
    showHistory: Boolean,
    savedChats: List<ChatSession>,
    chatTitle: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onNewChat: () -> Unit,
    onHistoryClick: () -> Unit,
    onHistoryClose: () -> Unit,
    onOpenChat: (ChatSession) -> Unit,
    onDeleteChat: (ChatSession) -> Unit,
    onUpdateClick: () -> Unit,
    onChangeApiKey: () -> Unit
) {
    BackHandler(enabled = showHistory) {
        onHistoryClose()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        ChatTopBar(
            chatTitle = chatTitle,
            onNewChat = onNewChat,
            onHistoryClick = onHistoryClick,
            onUpdateClick = onUpdateClick,
            onChangeApiKey = onChangeApiKey
        )

        if (showHistory) {
            ChatHistoryPanel(
                chats = savedChats,
                onOpenChat = onOpenChat,
                onDeleteChat = onDeleteChat,
                onClose = onHistoryClose
            )
        } else {
            if (messages.isEmpty()) {
                WelcomeScreen(
                    modifier = Modifier.weight(1f)
                )
            } else {
                MessageList(
                    messages = messages,
                    isGenerating = isGenerating,
                    modifier = Modifier.weight(1f)
                )
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = Color(0xFFFF7777),
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 6.dp
                    ),
                    fontSize = 13.sp
                )
            }

            MessageInput(
                value = inputText,
                isGenerating = isGenerating,
                onValueChange = onInputChange,
                onSend = onSend
            )
        }
    }
}

// --------------------------------------------------
// TOP BAR
// --------------------------------------------------

@Composable
private fun ChatTopBar(
    chatTitle: String,
    onNewChat: () -> Unit,
    onHistoryClick: () -> Unit,
    onUpdateClick: () -> Unit,
    onChangeApiKey: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppSurface)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "☠",
            color = AppPurple,
            fontSize = 27.sp
        )

        Spacer(Modifier.width(10.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "ONE PIECE AI",
                color = AppText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = chatTitle,
                color = AppMuted,
                fontSize = 11.sp,
                maxLines = 1
            )
        }

        TextButton(onClick = onHistoryClick) {
            Text("HISTORY", color = AppPurple, fontSize = 10.sp)
        }

        TextButton(onClick = onNewChat) {
            Text("NEW", color = AppGreen, fontSize = 10.sp)
        }

        Box {
            var expanded by remember { mutableStateOf(false) }

            TextButton(onClick = { expanded = true }) {
                Text("⋮", color = AppText, fontSize = 22.sp)
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Check for updates") },
                    onClick = {
                        expanded = false
                        onUpdateClick()
                    }
                )

                DropdownMenuItem(
                    text = { Text("Change API key") },
                    onClick = {
                        expanded = false
                        onChangeApiKey()
                    }
                )
            }
        }
    }

    HorizontalDivider(color = AppSurfaceLight)
}

// --------------------------------------------------
// WELCOME SCREEN
// --------------------------------------------------

@Composable
private fun WelcomeScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "☠",
            color = AppPurple,
            fontSize = 65.sp
        )

        Spacer(Modifier.height(18.dp))

        Text(
            text = "WELCOME TO ONE PIECE AI",
            color = AppText,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Your AI assistant is ready.\nAsk anything and start a conversation.",
            color = AppMuted,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(Modifier.height(20.dp))

        Text(
            text = "⚡ Powered by Gemini",
            color = AppGreen,
            fontSize = 13.sp
        )
    }
}

// --------------------------------------------------
// MESSAGE LIST
// --------------------------------------------------

@Composable
private fun MessageList(
    messages: List<ChatMessage>,
    isGenerating: Boolean,
    modifier: Modifier = Modifier
) {
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        state = listState,
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(
            items = messages,
            key = { index, _ -> index }
        ) { _, message ->
            MessageBubble(message)
        }

        if (isGenerating) {
            item {
                TypingIndicator()
            }
        }
    }
}

// --------------------------------------------------
// MESSAGE BUBBLE
// --------------------------------------------------

@Composable
private fun MessageBubble(
    message: ChatMessage
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) {
            Arrangement.End
        } else {
            Arrangement.Start
        }
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (message.isUser) 18.dp else 4.dp,
                        bottomEnd = if (message.isUser) 4.dp else 18.dp
                    )
                )
                .background(
                    if (message.isUser) AppPurple else AppSurfaceLight
                )
                .padding(14.dp)
        ) {
            Text(
                text = if (message.isUser) "YOU" else "ONE PIECE AI",
                color = if (message.isUser) Color.White else AppGreen,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = message.text.ifBlank {
                    if (!message.isUser) "Thinking..." else ""
                },
                color = Color.White,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )
        }
    }
}

// --------------------------------------------------
// TYPING INDICATOR
// --------------------------------------------------

@Composable
private fun TypingIndicator() {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AppSurfaceLight)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(15.dp),
            color = AppPurple,
            strokeWidth = 2.dp
        )

        Spacer(Modifier.width(10.dp))

        Text(
            text = "ONE PIECE AI is thinking...",
            color = AppMuted,
            fontSize = 12.sp
        )
    }
}

// --------------------------------------------------
// MESSAGE INPUT
// --------------------------------------------------

@Composable
private fun MessageInput(
    value: String,
    isGenerating: Boolean,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Surface(
        color = AppSurface,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(AppSurfaceLight)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                enabled = !isGenerating,
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = AppText,
                    fontSize = 14.sp
                ),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (!isGenerating) onSend()
                    }
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = "Message ONE PIECE AI...",
                                color = AppMuted,
                                fontSize = 14.sp
                            )
                        }
                        innerTextField()
                    }
                }
            )

            Spacer(Modifier.width(9.dp))

            Button(
                onClick = onSend,
                enabled = value.isNotBlank() && !isGenerating,
                shape = CircleShape,
                contentPadding = PaddingValues(
                    horizontal = 17.dp,
                    vertical = 13.dp
                )
            ) {
                Text("➤", fontSize = 18.sp)
            }
        }
    }
}

// --------------------------------------------------
// CHAT HISTORY PANEL
// --------------------------------------------------

@Composable
private fun ChatHistoryPanel(
    chats: List<ChatSession>,
    onOpenChat: (ChatSession) -> Unit,
    onDeleteChat: (ChatSession) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CHAT HISTORY",
                color = AppText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            TextButton(onClick = onClose) {
                Text("CLOSE", color = AppPurple)
            }
        }

        Spacer(Modifier.height(12.dp))

        if (chats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No saved conversations yet.",
                    color = AppMuted
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = chats,
                    key = { it.id }
                ) { session ->
                    HistoryItem(
                        session = session,
                        onOpen = { onOpenChat(session) },
                        onDelete = { onDeleteChat(session) }
                    )
                }
            }
        }
    }
}

// --------------------------------------------------
// HISTORY ITEM
// --------------------------------------------------

@Composable
private fun HistoryItem(
    session: ChatSession,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AppSurface)
            .clickable(onClick = onOpen)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = session.title,
                color = AppText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )

            Spacer(Modifier.height(5.dp))

            Text(
                text = "${session.messages.size} messages",
                color = AppMuted,
                fontSize = 11.sp
            )
        }

        TextButton(onClick = onDelete) {
            Text("DELETE", color = Color(0xFFFF7777), fontSize = 10.sp)
        }
    }
}

// --------------------------------------------------
// APK UPDATE SYSTEM
// PART 4
// --------------------------------------------------

private const val UPDATE_JSON_URL =
    "https://raw.githubusercontent.com/oddidea06-creator/One-piece-/main/update.json"

private const val TRUSTED_APK_HOST =
    "github.com"

private const val MAX_APK_SIZE =
    150L * 1024L * 1024L

private fun MainActivity.downloadUpdate(
    apkUrl: String,
    expectedSha256: String?
) {
    // Full download implementation will be connected
    // after the update UI and metadata format are verified.
}

private fun MainActivity.installApk(
    apkFile: File
) {
    try {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!packageManager.canRequestPackageInstalls()) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:$packageName")
                )

                startActivity(intent)
                return
            }
        }

        val apkUri = FileProvider.getUriForFile(
            this,
            "$packageName.provider",
            apkFile
        )

        val installIntent = Intent(
            Intent.ACTION_VIEW
        ).apply {
            setDataAndType(
                apkUri,
                "application/vnd.android.package-archive"
            )

            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        startActivity(installIntent)

    } catch (e: Exception) {
        e.printStackTrace()
    }
}

// --------------------------------------------------
// UPDATE METADATA MODEL
// --------------------------------------------------

private data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val changelog: String,
    val apkUrl: String,
    val sha256: String?
)

// --------------------------------------------------
// UPDATE JSON PARSER
// --------------------------------------------------

private fun parseUpdateInfo(
    json: String
): UpdateInfo {
    val objectJson = JSONObject(json)

    return UpdateInfo(
        versionCode = objectJson.getInt("versionCode"),
        versionName = objectJson.getString("versionName"),
        changelog = objectJson.optString(
            "changelog",
            "New improvements."
        ),
        apkUrl = objectJson.getString("apkUrl"),
        sha256 = objectJson.optString(
            "sha256",
            ""
        ).takeIf { it.isNotBlank() }
    )
}

// --------------------------------------------------
// APK URL VALIDATION
// --------------------------------------------------

private fun isTrustedApkUrl(
    url: String
): Boolean {
    return try {
        val uri = Uri.parse(url)

        uri.scheme == "https" &&
            uri.host == TRUSTED_APK_HOST &&
            uri.path.orEmpty().endsWith(".apk")
    } catch (_: Exception) {
        false
    }
}

// --------------------------------------------------
// SHA-256 VERIFICATION
// --------------------------------------------------

private fun calculateSha256(
    file: File
): String {
    val digest = MessageDigest.getInstance("SHA-256")

    file.inputStream().use { input ->
        val buffer = ByteArray(8192)

        while (true) {
            val count = input.read(buffer)
            if (count <= 0) break

            digest.update(buffer, 0, count)
        }
    }

    return digest.digest().joinToString("") {
        "%02x".format(it)
    }
}

private fun verifySha256(
    file: File,
    expectedSha256: String
): Boolean {
    if (expectedSha256.isBlank()) return false

    return calculateSha256(file).equals(
        expectedSha256.trim(),
        ignoreCase = true
    )
}

// --------------------------------------------------
// UPDATE DOWNLOAD HELPER
// --------------------------------------------------

private suspend fun downloadApkFile(
    context: Context,
    apkUrl: String,
    onProgress: (Int) -> Unit
): File = withContext(Dispatchers.IO) {

    if (!isTrustedApkUrl(apkUrl)) {
        throw IOException("Untrusted APK download URL.")
    }

    val connection = URL(apkUrl)
        .openConnection() as HttpURLConnection

    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 15000
        connection.readTimeout = 60000
        connection.instanceFollowRedirects = true

        connection.connect()

        if (connection.responseCode !in 200..299) {
            throw IOException(
                "Download failed: HTTP ${connection.responseCode}"
            )
        }

        val finalHost = URL(connection.url.toString()).host

        if (
            finalHost != TRUSTED_APK_HOST &&
            !finalHost.endsWith(".githubusercontent.com")
        ) {
            throw IOException("Unexpected download host.")
        }

        val fileLength = connection.contentLengthLong

        if (fileLength > MAX_APK_SIZE) {
            throw IOException("APK file is too large.")
        }

        val outputFile = File(
            context.cacheDir,
            "one_piece_update.apk"
        )

        var downloaded = 0L

        connection.inputStream.use { input ->
            outputFile.outputStream().use { output ->
                val buffer = ByteArray(8192)

                while (true) {
                    val count = input.read(buffer)
                    if (count == -1) break

                    downloaded += count

                    if (downloaded > MAX_APK_SIZE) {
                        throw IOException("APK exceeds size limit.")
                    }

                    output.write(buffer, 0, count)

                    if (fileLength > 0L) {
                        val progress =
                            ((downloaded * 100) / fileLength)
                                .toInt()
                                .coerceIn(0, 100)

                        withContext(Dispatchers.Main) {
                            onProgress(progress)
                        }
                    }
                }
            }
        }

        if (!outputFile.exists() || outputFile.length() == 0L) {
            throw IOException("Downloaded APK is empty.")
        }

        outputFile

    } finally {
        connection.disconnect()
    }
}
