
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            OnePieceApp(
                onUpdateClick = { checkForUpdate() },
                updateState = updateUiState,
                onConfirmUpdate = { startApkDownload() },
                onDismissUpdate = { updateUiState = null }
            )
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
    onDismissUpdate: () -> Unit
) {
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
                    "ONE PIECE AI • Update system",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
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
                            state.error != null -> {
                                Text(state.error)
                            }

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
                                        progress = {
                                            state.progress / 100f
                                        },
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
