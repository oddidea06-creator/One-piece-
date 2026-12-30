
package com.onepiece.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GeminiKeyScreen(
    currentApiKey: String,
    onSave: (String) -> Unit,
    onBack: () -> Unit
) {

    var apiKey by remember(currentApiKey) {
        mutableStateOf(currentApiKey)
    }

    var showApiKey by remember {
        mutableStateOf(false)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // =================================
        // HEADER
        // =================================

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            TextButton(
                onClick = onBack
            ) {
                Text("‹ Back")
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "API Connection",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onBackground
            )
        }

        Spacer(modifier = Modifier.height(45.dp))

        // =================================
        // ICON
        // =================================

        Surface(
            modifier = Modifier.size(86.dp),
            shape = RoundedCornerShape(26.dp),
            color = colors.primaryContainer
        ) {

            Box(
                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = "✦",
                    fontSize = 45.sp,
                    color = colors.onPrimaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // =================================
        // TITLE
        // =================================

        Text(
            text = "Connect Gemini AI",
            fontSize = 25.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colors.onBackground
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Connect your Gemini API Key to start using ONE PIECE AI.",
            fontSize = 14.sp,
            lineHeight = 22.sp,
            color = colors.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(32.dp))

        // =================================
        // API KEY INPUT
        // =================================

        OutlinedTextField(
            value = apiKey,
            onValueChange = {
                apiKey = it
                errorMessage = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("Gemini API Key")
            },
            placeholder = {
                Text("Enter your API Key")
            },
            singleLine = true,
            shape = RoundedCornerShape(15.dp),
            visualTransformation = if (showApiKey) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),
            trailingIcon = {

                TextButton(
                    onClick = {
                        showApiKey = !showApiKey
                    }
                ) {
                    Text(
                        if (showApiKey) "Hide" else "Show"
                    )
                }
            }
        )

        // =================================
        // ERROR MESSAGE
        // =================================

        errorMessage?.let { error ->

            Text(
                text = error,
                color = colors.error,
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // =================================
        // CONNECT BUTTON
        // =================================

        Button(
            onClick = {

                val cleanKey = apiKey.trim()

                if (cleanKey.isBlank()) {
                    errorMessage = "Please enter your Gemini API Key."
                } else {
                    onSave(cleanKey)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(15.dp)
        ) {

            Text(
                text = "Connect Gemini",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // =================================
        // INFORMATION
        // =================================

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = colors.surfaceVariant
            )
        ) {

            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text(
                    text = "Where can I get an API Key?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = colors.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Create or manage your Gemini API Key through Google AI Studio.",
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = colors.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(
                    onClick = {
                        val intent = android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse(
                                "https://aistudio.google.com/apikey"
                            )
                        )

                        // Opening the official API key page
                        // is handled by the Android host Activity.
                    }
                ) {
                    Text("Google AI Studio API Keys")
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = "ONE PIECE AI",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onSurfaceVariant
        )
    }
}
