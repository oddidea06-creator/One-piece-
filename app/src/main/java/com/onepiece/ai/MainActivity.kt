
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

data class ChatMessage(val text: String, val isUser: Boolean)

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val currentKey = connectedApiKey

            if (currentKey == null) {
                GeminiKeyLoginScreen { enteredKey ->
                    lifecycleScope.launch {
                        val result = withContext(Dispatchers.IO) {
                            GeminiApi.generateReply(
                                enteredKey,
                                "Reply with exactly: OK"
                            )
                        }

                        if (result.startsWith("Error:")) {
                            Toast.makeText(
                                this@MainActivity,
                                "Connection failed: ${result.removePrefix("Error:").trim()}",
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
            } else {
                OnePieceApp(
                    onUpdateClick = { checkForUpdate() },
                    updateState = updateUiState,
                    onConfirmUpdate = { startApkDownload() },
                    onDismissUpdate = { updateUiState = null },
                    onSendMessage = { question ->
                        withContext(Dispatchers.IO) {
                            GeminiApi.generateReply(currentKey, question)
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
                        val json = connection.inputStream.bufferedReader().use {
                            it.readText()
                        }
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

        if (android.os.Build.VERSION.SDK_INT >= 26 &&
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
    onSendMessage: suspend (String) -> String
) {
    val bg = Color(0xFF080A12)
    val panel = Color(0xFF171A2A)
    val accent = Color(0xFF9B70FF)
    val secondary = Color(0xFF25213D)

    val messages = remember { mutableStateListOf<ChatMessage>() }
    var input by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = bg,
            surface = panel,
            primary = accent
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = bg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "O",
                            color = Color.White,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Black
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

                Spacer(Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(secondary, RoundedCornerShape(24.dp))
                        .padding(22.dp)
                ) {
                    Column {
                        Text("🏴‍☠️", fontSize = 42.sp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "WELCOME TO",
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "ONE PIECE AI",
                            color = Color.White,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Your world of creativity starts here.",
                            color = Color.LightGray,
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                Text(
                    "EXPLORE FEATURES",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                val features = listOf(
                    "✦" to ("AI Chat" to "Chat with your AI assistant"),
                    "🎨" to ("Generate Image" to "Create images from ideas"),
                    "🎙" to ("Voice Chat" to "Talk with your assistant"),
                    "💬" to ("Chat History" to "Your conversations"),
                    "⚙" to ("Settings" to "Customize your experience"),
                    "ⓘ" to ("About App" to "About ONE PIECE AI")
                )

                features.forEach { feature ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .background(panel, RoundedCornerShape(18.dp))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(
                                    secondary,
                                    RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(feature.first, fontSize = 23.sp)
                        }

                        Spacer(Modifier.width(14.dp))

                        Column {
                            Text(
                                feature.second.first,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                feature.second.second,
                                color = Color.LightGray,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                Text(
                    "AI CHAT",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(10.dp))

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

                if (isSending) {
                    Text(
                        "Gemini is thinking...",
                        color = accent,
                        fontSize = 13.sp
                    )
                }

                if (messages.isEmpty()) {
                    Text(
                        "Ask anything. Your AI journey starts here.",
                        color = Color.LightGray,
                        fontSize = 13.sp
                    )
                }

                Spacer(Modifier.height(12.dp))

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

                            if (question.isNotEmpty() && !isSending) {
                                messages.add(ChatMessage(question, true))
                                input = ""
                                isSending = true

                                scope.launch {
                                    val answer = try {
                                        onSendMessage(question)
                                    } catch (e: Exception) {
                                        "Error: ${e.message ?: "Request failed"}"
                                    }

                                    messages.add(ChatMessage(answer, false))
                                    isSending = false
                                }
                            }
                        },
                        enabled = input.isNotBlank() && !isSending,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("➤", fontSize = 18.sp)
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    "ONE PIECE AI",
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.Gray,
                    fontSize = 11.sp
                )

                Text(
                    "Version information and app updates",
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.Gray,
                    fontSize = 10.sp
                )
            }
        }

        updateState?.let { state ->
            AlertDialog(
                onDismissRequest = {
                    if (!state.downloading) onDismissUpdate()
                },
                title = {
                    Text(
                        when {
                            state.error != null -> "Update Error"
                            state.downloading -> "Checking / Downloading"
                            else -> "Update Available"
                        }
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when {
                            state.error != null -> Text(state.error)

                            state.downloading -> {
                                Text(
                                    if (state.changelog.isNotEmpty()) {
                                        state.changelog
                                    } else {
                                        "Downloading ONE PIECE AI... ${state.progress}%"
                                    }
                                )

                                if (state.changelog.isEmpty()) {
                                    LinearProgressIndicator(
                                        progress = { state.progress / 100f },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            else -> {
                                Text("Version ${state.versionName} is available.")
                                Text("What's new:\n${state.changelog}")
                            }
                        }
                    }
                },
                confirmButton = {
                    when {
                        state.error != null -> {
                            TextButton(onClick = onDismissUpdate) {
                                Text("OK")
                            }
                        }

                        state.downloading -> Unit

                        else -> {
                            TextButton(onClick = onConfirmUpdate) {
                                Text("DOWNLOAD & INSTALL")
                            }
                        }
                    }
                },
                dismissButton = {
                    if (!state.downloading && state.error == null) {
                        TextButton(onClick = onDismissUpdate) {
                            Text("LATER")
                        }
                    }
                }
            )
        }
    }
}
