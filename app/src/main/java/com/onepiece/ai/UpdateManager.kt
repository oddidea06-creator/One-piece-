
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

    private const val UPDATE_URL =
        "https://raw.githubusercontent.com/oddidea06-creator/One-piece-/main/update.json"

    fun checkForUpdates(context: Context) {

        Toast.makeText(
            context,
            "Checking for updates...",
            Toast.LENGTH_SHORT
        ).show()

        CoroutineScope(Dispatchers.IO).launch {

            try {
                val connection =
                    URL(UPDATE_URL).openConnection() as HttpURLConnection

                val updateData: JSONObject

                try {
                    connection.requestMethod = "GET"
                    connection.connectTimeout = 15000
                    connection.readTimeout = 15000
                    connection.setRequestProperty(
                        "Accept",
                        "application/json"
                    )

                    val responseCode = connection.responseCode

                    if (responseCode !in 200..299) {
                        throw Exception(
                            "Update server error: $responseCode"
                        )
                    }

                    val response = connection.inputStream
                        .bufferedReader()
                        .use { it.readText() }

                    updateData = JSONObject(response)

                } finally {
                    connection.disconnect()
                }

                val latestVersionCode =
                    updateData.optInt("versionCode", -1)

                val latestVersionName =
                    updateData.optString("versionName", "")

                val changelog =
                    updateData.optString(
                        "changelog",
                        "No changelog available."
                    )

                val apkUrl =
                    updateData.optString("apkUrl", "")

                if (latestVersionCode <= 0 ||
                    latestVersionName.isBlank()
                ) {
                    throw Exception("Invalid update information.")
                }

                if (!apkUrl.startsWith("https://")) {
                    throw Exception("Invalid APK download URL.")
                }

                val currentVersionCode =
                    BuildConfig.VERSION_CODE

                val currentVersionName =
                    BuildConfig.VERSION_NAME

                withContext(Dispatchers.Main) {

                    if (latestVersionCode > currentVersionCode) {

                        AlertDialog.Builder(context)
                            .setTitle("Update Available")
                            .setMessage(
                                "A new version of ONE PIECE AI is available.\n\n" +
                                "Installed: $currentVersionName\n" +
                                "Latest: $latestVersionName\n\n" +
                                "What's New:\n$changelog"
                            )
                            .setPositiveButton("Download") { _, _ ->

                                try {
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(apkUrl)
                                    )

                                    context.startActivity(intent)

                                } catch (_: Exception) {
                                    Toast.makeText(
                                        context,
                                        "Unable to open download link.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                            .setNegativeButton("Later", null)
                            .show()

                    } else {

                        AlertDialog.Builder(context)
                            .setTitle("You're Up to Date")
                            .setMessage(
                                "Installed version: $currentVersionName\n" +
                                "Latest version: $latestVersionName\n\n" +
                                "You are using the latest version."
                            )
                            .setPositiveButton("OK", null)
                            .show()
                    }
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
}
