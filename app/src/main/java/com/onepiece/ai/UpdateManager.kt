package com.onepiece.ai

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import android.app.AlertDialog
import androidx.core.content.ContextCompat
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
        Toast.makeText(context, "Checking for updates...", Toast.LENGTH_SHORT).show()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val connection = URL(UPDATE_URL).openConnection() as HttpURLConnection
                val updateData: JSONObject
                try {
                    connection.requestMethod = "GET"
                    connection.connectTimeout = 15000
                    connection.readTimeout = 15000
                    connection.setRequestProperty("Accept", "application/json")
                    val responseCode = connection.responseCode
                    if (responseCode !in 200..299) {
                        throw Exception("Update server error: $responseCode")
                    }
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    updateData = JSONObject(response)
                } finally {
                    connection.disconnect()
                }

                val latestVersionCode = updateData.optInt("versionCode", -1)
                val latestVersionName = updateData.optString("versionName", "")
                val changelog = updateData.optString("changelog", "No changelog available.")
                val apkUrl = updateData.optString("apkUrl", "")

                if (latestVersionCode <= 0 || latestVersionName.isBlank()) {
                    throw Exception("Invalid update information.")
                }
                val parsedApkUrl = URL(apkUrl)
                val allowedReleasePath =
                    "/oddidea06-creator/One-piece-/releases/download/"
                if (parsedApkUrl.protocol != "https" ||
                    parsedApkUrl.host != "github.com" ||
                    (parsedApkUrl.port != -1 && parsedApkUrl.port != 443) ||
                    !parsedApkUrl.path.startsWith(allowedReleasePath) ||
                    parsedApkUrl.path.endsWith("/")
                ) {
                    throw Exception("APK must come from the official ONE PIECE AI GitHub release.")
                }

                withContext(Dispatchers.Main) {
                    if (latestVersionCode > BuildConfig.VERSION_CODE) {
                        AlertDialog.Builder(context)
                            .setTitle("Update Available")
                            .setMessage(
                                "A new version of ONE PIECE AI is available.\n\n" +
                                    "Installed: ${BuildConfig.VERSION_NAME}\n" +
                                    "Latest: $latestVersionName\n\n" +
                                    "What's New:\n$changelog"
                            )
                            .setPositiveButton("Download & Install") { _, _ ->
                                downloadAndInstall(context, apkUrl)
                            }
                            .setNegativeButton("Later", null)
                            .show()
                    } else {
                        AlertDialog.Builder(context)
                            .setTitle("You're Up to Date")
                            .setMessage(
                                "Installed version: ${BuildConfig.VERSION_NAME}\n" +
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
                        "Update check failed: ${e.message ?: "Please try again."}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun downloadAndInstall(context: Context, apkUrl: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            Toast.makeText(
                context,
                "Allow ONE PIECE AI to install updates, then tap Check for Updates again.",
                Toast.LENGTH_LONG
            ).show()
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            return
        }

        try {
            val downloadManager =
                context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(apkUrl))
                .setTitle("ONE PIECE AI update")
                .setDescription("Downloading the latest version...")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .setDestinationInExternalFilesDir(
                    context,
                    Environment.DIRECTORY_DOWNLOADS,
                    "one-piece-ai-update.apk"
                )

            val downloadId = downloadManager.enqueue(request)
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(receiverContext: Context?, intent: Intent?) {
                    if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE ||
                        intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) != downloadId
                    ) return

                    try {
                        val query = DownloadManager.Query().setFilterById(downloadId)
                        downloadManager.query(query).use { cursor ->
                            if (!cursor.moveToFirst()) {
                                throw Exception("Download record not found.")
                            }
                            val statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                            val status = cursor.getInt(statusIndex)
                            if (status != DownloadManager.STATUS_SUCCESSFUL) {
                                val reasonIndex = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
                                val reason = if (reasonIndex >= 0) cursor.getInt(reasonIndex) else -1
                                throw Exception("Download failed (code $reason).")
                            }
                        }

                        val apkUri = downloadManager.getUriForDownloadedFile(downloadId)
                            ?: throw Exception("Downloaded APK could not be opened.")
                        val installIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(apkUri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(installIntent)
                    } catch (e: Exception) {
                        Toast.makeText(
                            context,
                            "Could not start installer: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    } finally {
                        try {
                            context.unregisterReceiver(this)
                        } catch (_: Exception) {
                        }
                    }
                }
            }

            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            Toast.makeText(
                context,
                "Download started. Check the notification for progress.",
                Toast.LENGTH_LONG
            ).show()
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Could not download update: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
