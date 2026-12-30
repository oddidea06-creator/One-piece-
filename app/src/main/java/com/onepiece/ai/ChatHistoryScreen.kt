
package com.onepiece.ai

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
fun ChatHistoryScreen(
    onBack: () -> Unit,
    onOpenChat: (ChatSession) -> Unit
) {
    val context = LocalContext.current

    var chats by remember {
        mutableStateOf<List<ChatSession>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var chatToDelete by remember {
        mutableStateOf<ChatSession?>(null)
    }

    fun loadChats() {
        chats = ChatStorage.getChats(context)
            .sortedByDescending { it.updatedAt }
        isLoading = false
    }

    LaunchedEffect(Unit) {
        loadChats()
    }

    chatToDelete?.let { session ->
        AlertDialog(
            onDismissRequest = {
                chatToDelete = null
            },
            title = {
                Text("Delete Chat?")
            },
            text = {
                Text("Are you sure you want to delete this conversation?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        ChatStorage.deleteChat(
                            context,
                            session.id
                        )
                        chatToDelete = null
                        loadChats()
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        chatToDelete = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Chat History",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Back")
                    }
                }
            )
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {

            Text(
                text = "Your Conversations",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${chats.size} saved conversations",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(
                            Alignment.CenterHorizontally
                        )
                    )
                }

                chats.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No Chat History Yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Your saved conversations will appear here.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = chats,
                            key = { it.id }
                        ) { session ->

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme
                                        .colorScheme.surfaceVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = session.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Spacer(
                                            modifier = Modifier.height(6.dp)
                                        )

                                        Text(
                                            text = "${session.messageCount} messages",
                                            style = MaterialTheme.typography.bodySmall
                                        )

                                        Text(
                                            text = formatChatDate(
                                                session.updatedAt
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme
                                                .colorScheme.onSurfaceVariant
                                        )
                                    }

                                    TextButton(
                                        onClick = {
                                            onOpenChat(session)
                                        }
                                    ) {
                                        Text("Open")
                                    }

                                    IconButton(
                                        onClick = {
                                            chatToDelete = session
                                        }
                                    ) {
                                        Text(
                                            text = "✕",
                                            color = MaterialTheme
                                                .colorScheme.error
                                        )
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

private fun formatChatDate(timestamp: Long): String {
    return SimpleDateFormat(
        "dd MMM yyyy, hh:mm a",
        Locale.getDefault()
    ).format(Date(timestamp))
}
