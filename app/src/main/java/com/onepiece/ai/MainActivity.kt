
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

    private var apkFile: File? = null
    private var pendingApkUrl: String? = null

    private var updateUiState by mutableStateOf<UpdateUiState?>(null)
    private var connectedApiKey by mutableStateOf<String?>(null)
    private var isConnecting by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val currentKey = connectedApiKey
            val connecting = isConnecting

            if (currentKey == null) {

                GeminiKeyLoginScreen(
                    onConnect = { enteredKey ->

                        if (!isConnecting) {
                            isConnecting = true

                            lifecycleScope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    GeminiApi.generateReply(
                                        enteredKey,
                                        listOf(
                                            ChatMessage(
                                                text = "Reply with exactly: OK",
                                                isUser = true
                                            )
                                        )
                                    )
                                }

                                isConnecting = false

                                if (result.startsWith("Error:")) {
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Connection failed: ${
                                            result.removePrefix("Error:").trim()
                                        }",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } else {
                                    connectedApiKey = enteredKey

                                    Toast.makeText(
                                        this@MainActivity,
                                        "Gemini connected successfully!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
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
                    onSendMessage = { conversation ->

                        withContext(Dispatchers.IO) {
                            GeminiApi.generateReply(
                                currentKey,
                                conversation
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
    onSendMessage: suspend (List<ChatMessage>) -> String
) {

    val background = Color(0xFF080A12)
    val surface = Color(0xFF141725)
    val purple = Color(0xFF9B70FF)
    val white = Color(0xFFF5F5FA)
    val muted = Color(0xFF9296A9)

    val messages = remember {
        mutableStateListOf<ChatMessage>()
    }

    var messageInput by remember {
        mutableStateOf("")
    }

    var isSending by remember {
        mutableStateOf(false)
    }

    var chatError by remember {
        mutableStateOf<String?>(null)
    }

    val scrollState = rememberScrollState()

    LaunchedEffect(messages.size, isSending) {
        scrollState.animateScrollTo(
            scrollState.maxValue
        )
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

                    Column(
                        modifier = Modifier.padding(22.dp)
                    ) {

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

                                    Spacer(
                                        modifier = Modifier.height(5.dp)
                                    )

                                    Text(
                                        text = feature.second,
                                        color = muted,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }

                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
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
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    TextButton(
                        onClick = {
                            if (!isSending) {
                                messages.clear()
                                chatError = null
                            }
                        },
                        enabled = !isSending
                    ) {
                        Text(
                            text = "Clear chat",
                            color = purple
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (messages.isEmpty()) {

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = surface
                        )
                    ) {

                        Column(
                            modifier = Modifier.padding(18.dp)
                        ) {

                            Text(
                                text = "Hello! I'm ONE PIECE AI.",
                                color = white,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )

                            Spacer(
                                modifier = Modifier.height(7.dp)
                            )

                            Text(
                                text = "Ask me anything. I can follow the conversation and use earlier messages in this chat to understand your follow-up questions.",
                                color = muted,
                                fontSize = 13.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }

                messages.forEach { message ->

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        horizontalArrangement = if (message.isUser) {
                            Arrangement.End
                        } else {
                            Arrangement.Start
                        }
                    ) {

                        Surface(
                            modifier = Modifier.widthIn(max = 310.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = if (message.isUser) {
                                Color(0xFF34245B)
                            } else {
                                surface
                            }
                        ) {

                            Text(
                                text = message.text,
                                modifier = Modifier.padding(14.dp),
                                color = white,
                                fontSize = 14.sp,
                                lineHeight = 21.sp
                            )
                        }
                    }
                }

                if (isSending) {

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = surface
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {

                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            CircularProgressIndicator(
                                modifier = Modifier.size(17.dp),
                                color = purple,
                                strokeWidth = 2.dp
                            )

                            Spacer(
                                modifier = Modifier.width(10.dp)
                            )

                            Text(
                                text = "ONE PIECE AI is thinking...",
                                color = muted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                chatError?.let { error ->

                    Text(
                        text = error,
                        color = Color(0xFFFF7777),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = messageInput,
                    onValueChange = {
                        messageInput = it
                        chatError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSending,
                    placeholder = {
                        Text(
                            "Message ONE PIECE AI...",
                            color = muted
                        )
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = white,
                        unfocusedTextColor = white,
                        focusedBorderColor = purple,
                        unfocusedBorderColor = Color(0xFF34384A),
                        cursorColor = purple,
                        focusedContainerColor = surface,
                        unfocusedContainerColor = surface
                    ),
                    maxLines = 5
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {

                        val question = messageInput.trim()

                        if (question.isNotBlank() && !isSending) {

                            messages.add(
                                ChatMessage(
                                    text = question,
                                    isUser = true
                                )
                            )

                            messageInput = ""
                            isSending = true
                            chatError = null

                            val conversationSnapshot = messages.toList()

                            kotlinx.coroutines.MainScope().launch {

                                try {

                                    val answer = onSendMessage(
                                        conversationSnapshot
                                    )

                                    if (answer.startsWith("Error:")) {
                                        chatError = answer
                                    } else {
                                        messages.add(
                                            ChatMessage(
                                                text = answer,
                                                isUser = false
                                            )
                                        )
                                    }

                                } catch (e: Exception) {

                                    chatError =
                                        "Something went wrong: ${e.message}"

                                } finally {

                                    isSending = false
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    enabled = messageInput.isNotBlank() && !isSending,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = purple,
                        disabledContainerColor = Color(0xFF393044)
                    )
                ) {

                    Text(
                        text = if (isSending) {
                            "PLEASE WAIT..."
                        } else {
                            "SEND MESSAGE"
                        },
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(30.dp))

                HorizontalDivider(
                    color = Color(0xFF292D3C)
                )

                Spacer(modifier = Modifier.height(15.dp))

                Text(
                    text = "ONE PIECE AI  •  Version 1.7",
                    color = muted,
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    updateState?.let { state ->

        AlertDialog(
            onDismissRequest = onDismissUpdate,
            containerColor = surface,
            title = {
                Text(
                    text = "App Update",
                    color = white,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {

                Column {

                    when {

                        state.error != null -> {

                            Text(
                                text = state.error,
                                color = Color(0xFFFF7777)
                            )
                        }

                        state.downloading -> {

                            Text(
                                text = state.changelog.ifBlank {
                                    "Downloading update..."
                                },
                                color = white
                            )

                            Spacer(
                                modifier = Modifier.height(14.dp)
                            )

                            LinearProgressIndicator(
                                progress = {
                                    state.progress / 100f
                                },
                                modifier = Modifier.fillMaxWidth(),
                                color = purple
                            )

                            Text(
                                text = "${state.progress}%",
                                color = muted,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        else -> {

                            Text(
                                text = "New version ${state.versionName} is available.",
                                color = white
                            )

                            Spacer(
                                modifier = Modifier.height(10.dp)
                            )

                            Text(
                                text = state.changelog,
                                color = muted
                            )
                        }
                    }
                }
            },
            confirmButton = {

                if (
                    !state.downloading &&
                    state.error == null
                ) {

                    TextButton(
                        onClick = onConfirmUpdate
                    ) {
                        Text(
                            text = "UPDATE",
                            color = purple
                        )
                    }
                }
            },
            dismissButton = {

                TextButton(
                    onClick = onDismissUpdate
                ) {
                    Text(
                        text = "CLOSE",
                        color = muted
                    )
                }
            }
        )
    }
}
