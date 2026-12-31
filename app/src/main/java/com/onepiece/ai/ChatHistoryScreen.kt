package com.onepiece.ai

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatHistoryScreen(onBack: () -> Unit, onOpenChat: (ChatSession) -> Unit) {
    val context = LocalContext.current
    var chats by remember { mutableStateOf<List<ChatSession>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var chatToDelete by remember { mutableStateOf<ChatSession?>(null) }
    var chatToRename by remember { mutableStateOf<ChatSession?>(null) }
    var renameText by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }

    fun loadChats() {
        chats = ChatStorage.getChats(context).sortedByDescending { it.updatedAt }
        isLoading = false
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val result = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(ChatStorage.exportChats(context)) }
                    ?: error("Could not open the selected file.")
            }
            Toast.makeText(context, if (result.isSuccess) "Chat backup exported." else "Export failed: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val result = runCatching {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read the selected file.")
                ChatStorage.importChats(context, json)
            }
            if (result.isSuccess) {
                loadChats()
                Toast.makeText(context, "Backup restored. Existing chats were kept.", Toast.LENGTH_LONG).show()
            } else Toast.makeText(context, "Restore failed: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) { loadChats() }

    chatToDelete?.let { session ->
        AlertDialog(
            onDismissRequest = { chatToDelete = null },
            title = { Text("Delete Chat?") },
            text = { Text("Are you sure you want to delete this conversation?") },
            confirmButton = {
                TextButton(onClick = {
                    runCatching { ChatStorage.deleteChat(context, session.id) }
                        .onFailure { Toast.makeText(context, it.message ?: "Could not delete chat.", Toast.LENGTH_LONG).show() }
                    chatToDelete = null
                    loadChats()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { chatToDelete = null }) { Text("Cancel") } }
        )
    }
    chatToRename?.let { session ->
        AlertDialog(
            onDismissRequest = { chatToRename = null },
            title = { Text("Rename conversation") },
            text = {
                OutlinedTextField(value = renameText, onValueChange = { renameText = it.take(80) },
                    singleLine = true, label = { Text("Chat name") })
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = renameText.trim()
                    if (clean.isNotBlank()) {
                        runCatching { ChatStorage.renameChat(context, session.id, clean) }
                            .onFailure { Toast.makeText(context, it.message ?: "Could not rename chat.", Toast.LENGTH_LONG).show() }
                        loadChats()
                    }
                    chatToRename = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { chatToRename = null }) { Text("Cancel") } }
        )
    }

    val filteredChats = chats.filter {
        it.title.contains(searchText, ignoreCase = true) ||
            it.messages.lastOrNull()?.text.orEmpty().contains(searchText, ignoreCase = true)
    }

    Scaffold(topBar = {
        CenterAlignedTopAppBar(
            title = { Text("Chat History", fontWeight = FontWeight.Bold) },
            navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text("Your Conversations", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("${chats.size} saved conversations", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = searchText, onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Search chats") }, placeholder = { Text("Search by title or latest message") })
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { exportLauncher.launch("one-piece-chat-backup.json") },
                    modifier = Modifier.weight(1f), enabled = chats.isNotEmpty()) { Text("Export Backup") }
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                    modifier = Modifier.weight(1f)) { Text("Restore Backup") }
            }
            Spacer(Modifier.height(14.dp))
            when {
                isLoading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                chats.isEmpty() -> Column(Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No Chat History Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Your saved conversations will appear here.", style = MaterialTheme.typography.bodyMedium)
                }
                filteredChats.isEmpty() -> Text("No chats match your search.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(items = filteredChats, key = { it.id }) { session ->
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(session.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(5.dp))
                                Text("${session.messageCount} messages", style = MaterialTheme.typography.bodySmall)
                                Text(formatChatDate(session.updatedAt), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { chatToRename = session; renameText = session.title }) { Text("Rename") }
                                    TextButton(onClick = { onOpenChat(session) }) { Text("Open") }
                                    TextButton(onClick = { chatToDelete = session }) {
                                        Text("Delete", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
private fun formatChatDate(timestamp: Long): String =
    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(timestamp))
