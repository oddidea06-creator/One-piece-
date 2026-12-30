
package com.onepiece.ai

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
                                "Gemini API key saved. Send a message to test it.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                )
            } else {
                OnePieceApp(
                    onUpdateClick = {
                        checkForUpdate()
                    },
                    updateState = updateUiState,
                    onConfirmUpdate = {
                        startApkDownload()
                    },
                    onDismissUpdate = {
                        updateUiState = null
                    },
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
                    "Performance improvements and bug fixes."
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
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:$packageName")
            )

            startActivity(settingsIntent)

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
    val background = Color(0xFF080A12)
    val surface = Color(0xFF141725)
    val purple = Color(0xFF9B70FF)
    val white = Color(0xFFF5F5FA)
    val muted = Color(0xFF9296A9)

    val messages = remember {
        mutableStateListOf<ChatMessage>()
    }

    var messageInput by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var chatError by remember { mutableStateOf<String?>(null) }
    var lastFailedConversation by remember {
        mutableStateOf<List<ChatMessage>?>(null)
    }

    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val mainHandler = remember {
        Handler(Looper.getMainLooper())
    }

    fun sendConversation(conversation: List<ChatMessage>) {
        if (isSending) return

        isSending = true
        chatError = null

        val responseIndex = messages.size
        messages.add(ChatMessage("", false))

        scope.launch {
            try {
                val answer = onSendMessage(conversation) { chunk ->
                    mainHandler.post {
                        if (
                            responseIndex < messages.size &&
                            isSending
                        ) {
                            val oldMessage = messages[responseIndex]
                            messages[responseIndex] = oldMessage.copy(
                                text = oldMessage.text + chunk
                            )
                        }
                    }
                }

                if (answer.startsWith("Error:")) {
                    if (responseIndex < messages.size) {
                        messages.removeAt(responseIndex)
                    }

                    chatError = answer
                    lastFailedConversation = conversation
                } else {
                    if (responseIndex < messages.size) {
                        messages[responseIndex] = ChatMessage(
                            text = answer,
                            isUser = false
                        )
                    }

                    lastFailedConversation = null
                }

            } catch (e: Exception) {
                if (responseIndex < messages.size) {
                    messages.removeAt(responseIndex)
                }

                chatError = "Something went wrong: ${e.message ?: "Please try again."}"
                lastFailedConversation = conversation

            } finally {
                isSending = false
            }
        }
    }

    LaunchedEffect(messages.size, isSending) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = purple,
            background = background,
            surface = surface
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ONE PIECE AI",
                            color = white,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Text(
                            text = "Your personal AI assistant",
                            color = muted,
                            fontSize = 12.sp
                        )
                    }

                    Surface(
                        color = Color(0xFF20243A),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "AI",
                            color = purple,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(
                                horizontal = 16.dp,
                                vertical = 11.dp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF19152B)
                    )
                ) {
                    Column(modifier = Modifier.padding(22.dp)) {
                        Text(
                            text = "WELCOME TO YOUR AI",
                            color = purple,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Think. Ask. Create.",
                            color = white,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Ask questions, explore ideas, learn new things and have natural conversations with your AI assistant.",
                            color = muted,
                            fontSize = 14.sp,
                            lineHeight = 21.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "EXPLORE",
                    color = muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                val features = listOf(
                    "AI Chat" to "Talk naturally with your AI",
                    "Smart Answers" to "Get detailed explanations",
                    "Creative Ideas" to "Explore new possibilities",
                    "Writing Assistant" to "Create and improve content",
                    "Learning Help" to "Understand difficult topics",
                    "Problem Solver" to "Work through questions"
                )

                features.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { feature ->
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(bottom = 10.dp),
                                shape = RoundedCornerShape(17.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = surface
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text(
                                        text = feature.first,
                                        color = white,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )

                                    Spacer(modifier = Modifier.height(5.dp))

                                    Text(
                                        text = feature.second,
                                        color = muted,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }


                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AI CONVERSATION",
                        color = white,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )

                    TextButton(
                        onClick = {
                            if (!isSending) {
                                messages.clear()
                                chatError = null
                                lastFailedConversation = null
                            }
                        },
                        enabled = !isSending
                    ) {
                        Text("CLEAR CHAT", color = muted)
                    }
                }

                if (messages.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Welcome to ONE PIECE AI",
                                color = white,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Ask anything. Your AI adventure starts here.",
                                color = muted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                messages.forEach { message ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (message.isUser) {
                            Arrangement.End
                        } else {
                            Arrangement.Start
                        }
                    ) {
                        Card(
                            modifier = Modifier.widthIn(max = 290.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (message.isUser) {
                                    Color(0xFF49347A)
                                } else {
                                    surface
                                }
                            )
                        ) {
                            Text(
                                text = message.text,
                                color = white,
                                modifier = Modifier.padding(14.dp),
                                fontSize = 14.sp,
                                lineHeight = 21.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (isSending) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = surface
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(19.dp),
                                color = purple,
                                strokeWidth = 2.dp
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Text(
                                text = "ONE PIECE AI is replying...",
                                color = muted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                if (chatError != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF351D29)
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = chatError ?: "",
                                color = Color(0xFFFF9EAA),
                                fontSize = 13.sp
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    val failed = lastFailedConversation
                                    if (failed != null && !isSending) {
                                        sendConversation(failed)
                                    }
                                },
                                enabled = !isSending &&
                                    lastFailedConversation != null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = purple
                                )
                            ) {
                                Text("RETRY")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = messageInput,
                    onValueChange = {
                        messageInput = it
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSending,
                    placeholder = {
                        Text(
                            "Type your message...",
                            color = muted
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = white,
                        unfocusedTextColor = white,
                        focusedBorderColor = purple,
                        unfocusedBorderColor = muted,
                        cursorColor = purple,
                        focusedContainerColor = surface,
                        unfocusedContainerColor = surface
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        val typedMessage = messageInput.trim()

                        if (typedMessage.isNotEmpty() && !isSending) {
                            messages.add(
                                ChatMessage(
                                    text = typedMessage,
                                    isUser = true
                                )
                            )

                            messageInput = ""

                            val conversation = messages.toList()
                            sendConversation(conversation)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    enabled = messageInput.isNotBlank() && !isSending,
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = purple,
                        disabledContainerColor = Color(0xFF393044)
                    )
                ) {
                    Text(
                        text = if (isSending) "PLEASE WAIT..." else "SEND MESSAGE",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ONE PIECE AI  •  VERSION 1.8",
                        color = muted,
                        fontSize = 10.sp
                    )

                    TextButton(
                        onClick = onUpdateClick
                    ) {
                        Text(
                            text = "CHECK FOR UPDATES",
                            color = purple,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        if (updateState != null) {
            AlertDialog(
                onDismissRequest = onDismissUpdate,
                title = {
                    Text(
                        text = "UPDATE AVAILABLE",
                        color = white
                    )
                },
                text = {
                    Text(
                        text = updateState.message,
                        color = muted
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = onConfirmUpdate
                    ) {
                        Text(
                            text = "UPDATE NOW",
                            color = purple
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = onDismissUpdate
                    ) {
                        Text(
                            text = "LATER",
                            color = muted
                        )
                    }
                },
                containerColor = surface
            )
        }
    }
}
