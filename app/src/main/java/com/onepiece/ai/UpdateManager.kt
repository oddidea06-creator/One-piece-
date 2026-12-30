
package com.onepiece.ai

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object UpdateManager {

    private const val GITHUB_OWNER = "oddidea06-creator"
    private const val GITHUB_REPO = "One-piece-"

    private const val RELEASES_API =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    private const val RELEASES_PAGE =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    fun checkForUpdates(context: Context) {

        Toast.makeText(
            context,
            "Checking for updates...",
            Toast.LENGTH_SHORT
        ).show()

        CoroutineScope(Dispatchers.IO).launch {

            try {
                val connection =
                    URL(RELEASES_API).openConnection() as HttpURLConnection

                try {
                    connection.requestMethod = "GET"
                    connection.connectTimeout = 15000
                    connection.readTimeout = 15000

                    connection.setRequestProperty(
                        "Accept",
                        "application/vnd.github+json"
                    )

                    val responseCode = connection.responseCode

                    if (responseCode !in 200..299) {
                        throw Exception("Unable to check GitHub releases.")
                    }

                    val response = connection.inputStream
                        .bufferedReader()
                        .use { it.readText() }

                    val release = JSONObject(response)

                    val latestVersion =
                        release.optString("tag_name", "")

                    val releaseName =
                        release.optString("name", "New Version")

                    val releaseNotes =
                        release.optString(
                            "body",
                            "No release notes available."
                        )

                    if (latestVersion.isBlank()) {
                        throw Exception("Release version not found.")
                    }

                    val currentVersion =
                        context.packageManager
                            .getPackageInfo(
                                context.packageName,
                                0
                            ).versionName ?: "0.0.0"

                    val updateAvailable =
                        compareVersions(
                            latestVersion,
                            currentVersion
                        ) > 0

                    withContext(Dispatchers.Main) {

                        if (updateAvailable) {
                            AlertDialog.Builder(context)
                                .setTitle("Update Available")
                                .setMessage(
                                    "$releaseName\n\n" +
                                    "Installed: $currentVersion\n" +
                                    "Latest: $latestVersion\n\n" +
                                    releaseNotes
                                )
                                .setPositiveButton("Download") { _, _ ->
                                    openReleasePage(context)
                                }
                                .setNegativeButton("Later", null)
                                .show()
                        } else {
                            AlertDialog.Builder(context)
                                .setTitle("You're Up to Date")
                                .setMessage(
                                    "Installed version: $currentVersion\n" +
                                    "Latest version: $latestVersion"
                                )
                                .setPositiveButton("OK", null)
                                .show()
                        }
                    }

                } finally {
                    connection.disconnect()
                }

            } catch (e: Exception) {

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        "Update check failed: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun compareVersions(
        latest: String,
        current: String
    ): Int {

        val latestParts = latest
            .removePrefix("v")
            .split(".")
            .map { it.toIntOrNull() ?: 0 }

        val currentParts = current
            .removePrefix("v")
            .split(".")
            .map { it.toIntOrNull() ?: 0 }

        val maxLength = maxOf(
            latestParts.size,
            currentParts.size
        )

        for (i in 0 until maxLength) {

            val latestNumber = latestParts.getOrElse(i) { 0 }
            val currentNumber = currentParts.getOrElse(i) { 0 }

            if (latestNumber > currentNumber) return 1
            if (latestNumber < currentNumber) return -1
        }

        return 0
    }

    private fun openReleasePage(context: Context) {

        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(RELEASES_PAGE)
        )

        context.startActivity(intent)
    }
}
