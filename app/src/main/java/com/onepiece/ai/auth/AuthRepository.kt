package com.onepiece.ai.auth

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await

class AuthRepository(context: Context) {
    private val appContext = context.applicationContext

    private fun authOrNull(): FirebaseAuth? {
        val app = FirebaseApp.initializeApp(appContext) ?: return null
        return FirebaseAuth.getInstance(app)
    }

    fun isConfigured(): Boolean = authOrNull() != null

    fun currentUserEmail(): String? = authOrNull()?.currentUser?.email

    suspend fun signIn(email: String, password: String) {
        val auth = authOrNull() ?: error("Firebase is not configured. Add app/google-services.json and enable Email/Password sign-in.")
        auth.signInWithEmailAndPassword(email, password).await()
    }

    suspend fun register(email: String, password: String) {
        val auth = authOrNull() ?: error("Firebase is not configured. Add app/google-services.json and enable Email/Password sign-in.")
        auth.createUserWithEmailAndPassword(email, password).await()
    }

    suspend fun sendPasswordReset(email: String) {
        val auth = authOrNull() ?: error("Firebase is not configured. Add app/google-services.json and enable Email/Password sign-in.")
        auth.sendPasswordResetEmail(email).await()
    }

    fun signOut() {
        authOrNull()?.signOut()
    }
}
