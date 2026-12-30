
package com.onepiece.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(
    onOpenChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit
) {

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        // =================================
        // HEADER
        // =================================

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column {
                Text(
                    text = "ONE PIECE",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.primary
                )

                Text(
                    text = "AI ASSISTANT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    color = colors.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("⚙ Settings")
            }
        }

        // =================================
        // WELCOME SECTION
        // =================================

        Text(
            text = "Your AI,\nYour World.",
            fontSize = 36.sp,
            lineHeight = 43.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colors.onBackground
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Ask anything. Explore ideas. Create something amazing.",
            fontSize = 15.sp,
            lineHeight = 23.sp,
            color = colors.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(28.dp))

        // =================================
        // MAIN CHAT CARD
        // =================================

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = colors.primary
            )
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {

                Text(
                    text = "✦",
                    fontSize = 34.sp,
                    color = colors.onPrimary
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Start a New Chat",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Talk with your AI assistant and get help with your questions, ideas and daily tasks.",
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = colors.onPrimary
                )

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onOpenChat,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surface,
                        contentColor = colors.primary
                    )
                ) {
                    Text(
                        text = "Start Chat  →",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // =================================
        // QUICK ACCESS
        // =================================

        Text(
            text = "Quick Access",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(125.dp),
                onClick = onOpenHistory,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = colors.surface
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 2.dp
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "◷",
                        fontSize = 27.sp,
                        color = colors.primary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Chat History",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colors.onSurface
                    )

                    Text(
                        text = "Previous chats",
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(125.dp),
                onClick = onOpenSettings,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = colors.surface
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 2.dp
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "⚙",
                        fontSize = 27.sp,
                        color = colors.primary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Settings",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colors.onSurface
                    )

                    Text(
                        text = "Manage your app",
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // =================================
        // ABOUT SECTION
        // =================================

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = colors.surfaceVariant
            )
        ) {

            Column(
                modifier = Modifier.padding(18.dp)
            ) {

                Text(
                    text = "About ONE PIECE AI",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "A personal AI assistant designed to help you think, learn, write and explore new possibilities.",
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = colors.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // =================================
        // FOOTER
        // =================================

        Text(
            text = "ONE PIECE AI • Your Personal Assistant",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = 11.sp,
            color = colors.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}
