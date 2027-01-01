package com.onepiece.ai

import com.onepiece.ai.auth.AuthUiState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val WelcomeNavy = Color(0xFF073650)
private val WelcomeGold = Color(0xFFFFC65A)
private val WelcomeRed = Color(0xFFB92D27)
private val WelcomeWhite = Color(0xFFF8E9C9)
private val WelcomePaper = Color(0xFFE9D4A8)
private val WelcomeLeather = Color(0xFF6B3B20)

@Composable
fun WelcomeScreen(
    authState: AuthUiState,
    onEmailChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onSignInOrRegister: () -> Unit,
    onToggleMode: () -> Unit,
    onResetPassword: () -> Unit,
    onContinue: () -> Unit
) {
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF063B59), Color(0xFF031F33), Color(0xFF020F1D)))
        ).windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("THE GRAND LINE", color = WelcomeGold, fontSize = 10.sp,
                fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.size(150.dp).background(
                    Brush.radialGradient(listOf(Color(0xFFFFD879), Color(0xFF9B5B28), Color(0xFF4B2818))),
                    CircleShape
                ).border(4.dp, WelcomeGold, CircleShape).padding(8.dp)
                    .border(2.dp, WelcomeLeather, CircleShape).padding(8.dp)
                    .background(Brush.verticalGradient(listOf(WelcomeRed, Color(0xFF681E1B))), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("👒", fontSize = 54.sp)
                    Text("ONE PIECE", color = Color.White, fontSize = 13.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                }
            }
            Spacer(Modifier.height(17.dp))
            Text("ONE PIECE ASSISTANT", color = WelcomeWhite, fontSize = 22.sp,
                fontWeight = FontWeight.Black, letterSpacing = 0.7.sp, textAlign = TextAlign.Center)
            Text("YOUR VOYAGE. YOUR AI.", color = WelcomeGold, fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
            Spacer(Modifier.height(20.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = WelcomePaper,
                border = BorderStroke(3.dp, Color(0xFF9B6B32)),
                shadowElevation = 12.dp
            ) {
                Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (authState.isRegisterMode) "JOIN THE CREW" else "WELCOME ABOARD",
                        color = WelcomeLeather, fontSize = 19.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Text(if (authState.isRegisterMode) "Create your captain account" else "Sign in to your adventure",
                        color = Color(0xFF77502C), fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = authState.email, onValueChange = onEmailChanged,
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Email address") }, placeholder = { Text("captain@example.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF382313), unfocusedTextColor = Color(0xFF382313),
                            focusedBorderColor = WelcomeLeather, unfocusedBorderColor = Color(0xFFB58B55),
                            focusedLabelColor = WelcomeLeather, unfocusedLabelColor = Color(0xFF77502C),
                            cursorColor = WelcomeLeather
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = authState.password, onValueChange = onPasswordChanged,
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF382313), unfocusedTextColor = Color(0xFF382313),
                            focusedBorderColor = WelcomeLeather, unfocusedBorderColor = Color(0xFFB58B55),
                            focusedLabelColor = WelcomeLeather, unfocusedLabelColor = Color(0xFF77502C),
                            cursorColor = WelcomeLeather
                        )
                    )
                    if (!authState.isRegisterMode) {
                        TextButton(onClick = onResetPassword, enabled = !authState.isLoading,
                            modifier = Modifier.align(Alignment.End)) {
                            Text("Forgot password?", color = WelcomeLeather, fontSize = 11.sp)
                        }
                    } else {
                        Text("Use at least 8 characters.", color = Color(0xFF76502E),
                            fontSize = 10.sp, modifier = Modifier.align(Alignment.Start).padding(top = 6.dp))
                    }
                    authState.errorMessage?.let {
                        Text(it, color = Color(0xFF9B1C1C), fontSize = 11.sp,
                            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 5.dp))
                    }
                    authState.successMessage?.let {
                        Text(it, color = Color(0xFF28613A), fontSize = 11.sp,
                            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 5.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onSignInOrRegister,
                        enabled = !authState.isLoading,
                        modifier = Modifier.fillMaxWidth().height(51.dp),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WelcomeRed)
                    ) {
                        if (authState.isLoading) CircularProgressIndicator(
                            modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp
                        ) else Text(if (authState.isRegisterMode) "CREATE ACCOUNT  →" else "SIGN IN  →",
                            fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    }
                    TextButton(onClick = onToggleMode, enabled = !authState.isLoading) {
                        Text(
                            if (authState.isRegisterMode) "Already have an account? Sign in"
                            else "New here? Create an account",
                            color = WelcomeLeather, fontSize = 11.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HorizontalDivider(Modifier.weight(1f), color = Color(0xFFB58B55))
                        Text("  OR  ", color = WelcomeLeather, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        HorizontalDivider(Modifier.weight(1f), color = Color(0xFFB58B55))
                    }
                    Spacer(Modifier.height(13.dp))
                    OutlinedButton(
                        onClick = onContinue,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(2.dp, WelcomeLeather),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WelcomeLeather)
                    ) {
                        Text("CONTINUE AS GUEST", fontWeight = FontWeight.Black, letterSpacing = 0.6.sp)
                    }
                }
            }
            Spacer(Modifier.height(15.dp))
            Text("A NEW ADVENTURE IS WAITING", color = Color(0xFFD6E2E7),
                fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        }
    }
}

@Composable
fun ProfileSetupScreen(
    initialProfile: AssistantProfile,
    onSave: (AssistantProfile) -> Unit
) {
    var displayName by remember { mutableStateOf(initialProfile.displayName) }
    var callName by remember { mutableStateOf(initialProfile.callName) }
    var language by remember { mutableStateOf(initialProfile.language.ifBlank { "English" }) }
    var voiceReplies by remember { mutableStateOf(initialProfile.voiceReplies) }
    var error by remember { mutableStateOf<String?>(null) }
    val languages = listOf("English", "Hindi", "Urdu", "Hinglish")

    Column(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(WelcomeNavy, Color(0xFF031F33)))
        ).windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Text("CAPTAIN REGISTRATION", color = WelcomeGold, fontSize = 10.sp,
            fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text("Who is joining the crew?", color = WelcomeWhite, fontSize = 27.sp,
            fontWeight = FontWeight.Black)
        Text("Personalize your assistant before setting sail.",
            color = Color(0xFFD6E2E7), fontSize = 13.sp)
        OutlinedTextField(
            value = displayName, onValueChange = { displayName = it; error = null },
            modifier = Modifier.fillMaxWidth(), label = { Text("Your name") },
            placeholder = { Text("Enter your name") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            shape = RoundedCornerShape(14.dp)
        )
        OutlinedTextField(
            value = callName, onValueChange = { callName = it; error = null },
            modifier = Modifier.fillMaxWidth(), label = { Text("What should I call you?") },
            placeholder = { Text("Captain, Boss, or your name") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            shape = RoundedCornerShape(14.dp)
        )
        Text("YOUR LANGUAGE", color = WelcomeGold, fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            languages.forEach { option ->
                FilterChip(selected = language == option, onClick = { language = option },
                    label = { Text(option, fontSize = 10.sp) })
            }
        }
        Surface(color = Color(0xFF123B58), shape = RoundedCornerShape(15.dp),
            border = BorderStroke(1.dp, Color(0xFF315B75))) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Voice replies", color = WelcomeWhite, fontWeight = FontWeight.Bold)
                    Text("Read assistant answers aloud", color = Color(0xFFD6E2E7), fontSize = 11.sp)
                }
                Switch(checked = voiceReplies, onCheckedChange = { voiceReplies = it })
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        Button(
            onClick = {
                if (displayName.isBlank() || callName.isBlank()) error = "Please fill in both name fields."
                else onSave(AssistantProfile(displayName.trim(), callName.trim(), language, voiceReplies))
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(containerColor = WelcomeRed)
        ) { Text("SAVE PROFILE & SET SAIL", fontWeight = FontWeight.Black, color = Color.White) }
        Text(
            "Your profile and chat history stay on this device. Account sign-in does not sync local data to the cloud.",
            color = Color(0xFFD6E2E7), fontSize = 10.sp, lineHeight = 16.sp,
            textAlign = TextAlign.Center
        )
    }
}
