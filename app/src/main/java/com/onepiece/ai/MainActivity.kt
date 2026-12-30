package com.onepiece.ai

import android.content.Context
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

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
                                Toast.LENGTH_LONG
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
                            .bufferedReader().use { it.readText() }
                        JSONObject(json)
                    } finally {
                        connection.disconnect()
                    }
                }

                val latestVersion = result.getInt("versionCode")
                val versionName = result.optString(
                    "versionName", latestVersion.toString()
                )
                val changelog = result.optString(
                    "changelog", "Performance improvements."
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
                        Toast.LENGTH_LONG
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
        lifecycleScope.launch { downloadApk(url) }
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
                        directory, "one-piece-ai-update.apk"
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
                                } else 0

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
fun OnePieceApp(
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

    val savedChats = remember {
        mutableStateListOf<ChatSession>().apply {
            addAll(ChatStorage.getChats(context))
        }
    }

    var activeChatId by remember {
        mutableStateOf(System.currentTimeMillis().toString())
    }

    val messages = remember {
        mutableStateListOf<ChatMessage>()
    }

    var messageInput by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var chatError by remember { mutableStateOf<String?>(null) }
    var failedConversation by remember {
        mutableStateOf<List<ChatMessage>?>(null)
    }

    val scope = rememberCoroutineScope()

    fun saveCurrentChat() {
        if (messages.isEmpty()) return

        val firstMessage = messages.firstOrNull { it.isUser }
            ?.text ?: "New Chat"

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

        ChatStorage.saveChat(context, session)

        val oldIndex = savedChats.indexOfFirst {
            it.id == activeChatId
        }

        if (oldIndex >= 0) {
            savedChats.removeAt(oldIndex)
        }

        savedChats.add(0, session)
    }

    fun createNewChat() {
        if (isSending) return

        saveCurrentChat()
        messages.clear()
        messageInput = ""
        chatError = null
        failedConversation = null
        activeChatId = System.currentTimeMillis().toString()
        showHistory = false
    }

    fun openChat(chat: ChatSession) {
        if (isSending) return

        saveCurrentChat()
        activeChatId = chat.id
        messages.clear()
        messages.addAll(chat.messages)
        messageInput = ""
        chatError = null
        failedConversation = null
        showHistory = false
    }

    fun deleteChat(chat: ChatSession) {
        ChatStorage.deleteChat(context, chat.id)
        savedChats.removeAll { it.id == chat.id }

        if (activeChatId == chat.id) {
            messages.clear()
            activeChatId = System.currentTimeMillis().toString()
            chatError = null
            failedConversation = null
        }
    }

    fun sendConversation(conversation: List<ChatMessage>) {
        if (isSending) return

        isSending = true
        chatError = null
        failedConversation = null

        val responseIndex = messages.size
        messages.add(ChatMessage("", false))
        saveCurrentChat()

        scope.launch {
            try {
                val answer = onSendMessage(conversation) { chunk ->
                    scope.launch {
                        if (responseIndex < messages.size) {
                            val old = messages[responseIndex]
                            messages[responseIndex] = old.copy(
                                text = old.text + chunk
                            )
                        }
                    }
                }

                if (answer.startsWith("Error:")) {
                    if (responseIndex < messages.size) {
                        messages.removeAt(responseIndex)
                    }
                    chatError = answer
                    failedConversation = conversation
                } else {
                    if (responseIndex < messages.size) {
                        messages[responseIndex] = ChatMessage(
                            answer, false
                        )
                    }
                    failedConversation = null
                }

                saveCurrentChat()

            } catch (e: Exception) {
                if (responseIndex < messages.size) {
                    messages.removeAt(responseIndex)
                }
                chatError = e.message ?: "Please try again."
                failedConversation = conversation
                saveCurrentChat()
            } finally {
                isSending = false
            }
        }
    }
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = AppBlack,
            surface = AppSurface,
            primary = Color.White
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

                // TOP BAR
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "☰",
                        color = AppText,
                        fontSize = 25.sp,
                        modifier = Modifier
                            .clickable { showHistory = true }
                            .padding(8.dp)
                    )

                    Spacer(Modifier.width(10.dp))

                    Text(
                        text = "ONE PIECE",
                        color = AppText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "＋",
                        color = AppText,
                        fontSize = 27.sp,
                        modifier = Modifier
                            .clickable { createNewChat() }
                            .padding(horizontal = 10.dp)
                    )
                }

                HorizontalDivider(color = AppBorder)

                // CHAT AREA
                if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "What can I help you with?",
                            color = Color(0xFFBDBDBD),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            horizontal = 16.dp,
                            vertical = 18.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        items(messages) { message ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (message.isUser) {
                                    Alignment.End
                                } else {
                                    Alignment.Start
                                }
                            ) {
                                if (message.isUser) {
                                    Surface(
                                        color = Color(0xFF242424),
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Text(
                                            text = message.text,
                                            color = AppText,
                                            fontSize = 15.sp,
                                            lineHeight = 23.sp,
                                            modifier = Modifier.padding(
                                                horizontal = 15.dp,
                                                vertical = 11.dp
                                            )
                                        )
                                    }
                                } else {
                                    Text(
                                        text = message.text.ifBlank {
                                            if (isSending) "..." else ""
                                        },
                                        color = AppText,
                                        fontSize = 15.sp,
                                        lineHeight = 24.sp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(end = 8.dp)
                                    )
                                }
                            }
                        }

                        if (chatError != null) {
                            item {
                                Column {
                                    Text(
                                        text = chatError ?: "",
                                        color = Color(0xFFFF7777),
                                        fontSize = 13.sp
                                    )

                                    Spacer(Modifier.height(8.dp))

                                    TextButton(
                                        onClick = {
                                            val failed = failedConversation
                                            if (failed != null && !isSending) {
                                                sendConversation(failed)
                                            }
                                        }
                                    ) {
                                        Text(
                                            "Retry",
                                            color = AppText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // MESSAGE INPUT
                Surface(
                    color = AppBlack,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 12.dp,
                                end = 12.dp,
                                top = 8.dp,
                                bottom = 10.dp
                            )
                            .background(
                                AppSurface,
                                RoundedCornerShape(26.dp)
                            )
                            .padding(
                                horizontal = 15.dp,
                                vertical = 9.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = messageInput,
                            onValueChange = {
                                messageInput = it
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 32.dp, max = 110.dp)
                                .padding(vertical = 7.dp),
                            enabled = !isSending,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = AppText,
                                fontSize = 15.sp
                            ),
                            decorationBox = { innerTextField ->
                                Box {
                                    if (messageInput.isEmpty()) {
                                        Text(
                                            "Message ONE PIECE...",
                                            color = AppMuted,
                                            fontSize = 15.sp
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )

                        Spacer(Modifier.width(10.dp))

                        Surface(
                            color = if (
                                messageInput.isNotBlank() && !isSending
                            ) Color.White else Color(0xFF444444),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(38.dp)
                                .clickable(
                                    enabled = messageInput.isNotBlank() &&
                                        !isSending
                                ) {
                                    val typed = messageInput.trim()

                                    if (typed.isNotEmpty()) {
                                        messages.add(
                                            ChatMessage(typed, true)
                                        )

                                        messageInput = ""

                                        sendConversation(messages.toList())
                                    }
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "↑",
                                    color = Color.Black,
                                    fontSize = 25.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // SMALL BOTTOM FOOTER
                Text(
                    text = "ONE PIECE AI",
                    color = Color(0xFF666666),
                    fontSize = 10.sp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 5.dp)
                )
            }

            // CHAT HISTORY SIDE PANEL
            if (showHistory) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x99000000))
                        .clickable { showHistory = false }
                )

                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.82f)
                        .background(Color(0xFF111111))
                        .padding(15.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "ONE PIECE",
                            color = AppText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            "✕",
                            color = AppText,
                            fontSize = 22.sp,
                            modifier = Modifier.clickable {
                                showHistory = false
                            }
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    Surface(
                        color = Color(0xFF252525),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { createNewChat() }
                    ) {
                        Text(
                            "+  New Chat",
                            color = AppText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(15.dp)
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    Text(
                        "RECENT CHATS",
                        color = AppMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(10.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(
                            savedChats,
                            key = { it.id }
                        ) { chat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (activeChatId == chat.id) {
                                            Color(0xFF292929)
                                        } else {
                                            Color.Transparent
                                        },
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(
                                        start = 12.dp,
                                        top = 10.dp,
                                        bottom = 10.dp,
                                        end = 6.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = chat.title,
                                    color = AppText,
                                    fontSize = 13.sp,
                                    maxLines = 2,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            openChat(chat)
                                        }
                                        .padding(vertical = 5.dp)
                                )

                                Text(
                                    text = "×",
                                    color = AppMuted,
                                    fontSize = 20.sp,
                                    modifier = Modifier
                                        .clickable {
                                            deleteChat(chat)
                                        }
                                        .padding(horizontal = 10.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    HorizontalDivider(color = AppBorder)

                    TextButton(
                        onClick = {
                            showHistory = false
                            onUpdateClick()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Check for Updates",
                            color = AppMuted
                        )
                    }

                    Text(
                        "ONE PIECE AI • VERSION 1.8",
                        color = Color(0xFF666666),
                        fontSize = 10.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }

            // UPDATE DIALOG
            if (updateState != null) {
                AlertDialog(
                    onDismissRequest = onDismissUpdate,
                    title = {
                        Text(
                            "ONE PIECE AI UPDATE",
                            color = AppText
                        )
                    },
                    text = {
                        Column {
                            if (updateState.downloading) {
                                Text(
                                    "Downloading ${updateState.progress}%",
                                    color = AppMuted
                                )

                                Spacer(Modifier.height(10.dp))

                                LinearProgressIndicator(
                                    progress = {
                                        updateState.progress / 100f
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text(
                                    updateState.error
                                        ?: updateState.changelog,
                                    color = AppMuted
                                )

                                if (updateState.versionName.isNotBlank()) {
                                    Text(
                                        "Version ${updateState.versionName}",
                                        color = AppText
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        if (!updateState.downloading &&
                            updateState.error == null
                        ) {
                            TextButton(onClick = onConfirmUpdate) {
                                Text("UPDATE", color = AppText)
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = onDismissUpdate) {
                            Text("CLOSE", color = AppMuted)
                        }
                    },
                    containerColor = AppSurface
                )
            }
        }
    }
}