
package com.onepiece.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    apiKey: String,
    onBack: () -> Unit,
    onChangeApiKey: () -> Unit,
    onCheckUpdates: () -> Unit
) {

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {

        // =================================
        // HEADER
        // =================================

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            TextButton(onClick = onBack) {
                Text("‹ Back")
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "Settings",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
        }

        HorizontalDivider()

        // =================================
        // SETTINGS CONTENT
        // =================================

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {

            // =================================
            // AI CONNECTION
            // =================================

            SettingsSectionTitle(
                title = "AI Connection"
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = colors.surface
                )
            ) {

                Column(
                    modifier = Modifier.padding(17.dp)
                ) {

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {

                            Text(
                                text = "Gemini API",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )

                            Spacer(
                                modifier = Modifier.height(5.dp)
                            )

                            Text(
                                text = if (apiKey.isNotBlank()) {
                                    "API Key saved"
                                } else {
                                    "API Key not connected"
                                },
                                fontSize = 13.sp,
                                color = colors.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (apiKey.isNotBlank()) {
                                colors.primaryContainer
                            } else {
                                colors.errorContainer
                            }
                        ) {

                            Text(
                                text = if (apiKey.isNotBlank()) {
                                    "Saved"
                                } else {
                                    "Missing"
                                },
                                modifier = Modifier.padding(
                                    horizontal = 12.dp,
                                    vertical = 7.dp
                                ),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (apiKey.isNotBlank()) {
                                    colors.onPrimaryContainer
                                } else {
                                    colors.onErrorContainer
                                }
                            )
                        }
                    }

                    Spacer(
                        modifier = Modifier.height(15.dp)
                    )

                    OutlinedButton(
                        onClick = onChangeApiKey,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {

                        Text(
                            text = if (apiKey.isNotBlank()) {
                                "Change API Key"
                            } else {
                                "Connect API Key"
                            }
                        )
                    }
                }
            }

            // =================================
            // APP UPDATES
            // =================================

            SettingsSectionTitle(
                title = "Application"
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = colors.surface
                )
            ) {

                Column(
                    modifier = Modifier.padding(17.dp)
                ) {

                    Text(
                        text = "App Updates",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )

                    Spacer(
                        modifier = Modifier.height(5.dp)
                    )

                    Text(
                        text = "Check whether a newer version of ONE PIECE ASSISTANT is available.",
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = colors.onSurfaceVariant
                    )

                    Spacer(
                        modifier = Modifier.height(14.dp)
                    )

                    Button(
                        onClick = onCheckUpdates,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {

                        Text(
                            text = "Check for Updates",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // =================================
            // ABOUT APP
            // =================================

            SettingsSectionTitle(
                title = "About"
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = colors.surfaceVariant
                )
            ) {

                Column(
                    modifier = Modifier.padding(17.dp)
                ) {

                    Text(
                        text = "ONE PIECE ASSISTANT",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.primary
                    )

                    Spacer(
                        modifier = Modifier.height(7.dp)
                    )

                    Text(
                        text = "Your Personal AI Assistant",
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariant
                    )

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )

                    HorizontalDivider()

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )

                    Text(
                        text = "Android Application",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "ONE PIECE ASSISTANT",
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                fontSize = 11.sp,
                color = colors.onSurfaceVariant
            )
        }
    }
}

// =====================================
// REUSABLE SECTION TITLE
// =====================================

@Composable
private fun SettingsSectionTitle(
    title: String
) {

    Text(
        text = title,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
}
