package com.furry.pawbrowser.util

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import com.furry.pawbrowser.model.BrowserStorage

object SmartArtDownloader {

    fun classifyFolder(sourceUrl: String, pageUrl: String): String {
        val combined = "$pageUrl $sourceUrl".lowercase()
        return when {
            "furaffinity" in combined -> "FurAffinity"
            "bsky.app" in combined || "bsky.network" in combined -> "Bluesky"
            "toyhou.se" in combined -> "Toyhouse"
            "e621" in combined || "e926" in combined -> "e621"
            "inkbunny" in combined -> "Inkbunny"
            "weasyl" in combined -> "Weasyl"
            "deviantart" in combined -> "DeviantArt"
            "twitter.com" in combined || "x.com" in combined || "twimg" in combined -> "Twitter_X"
            else -> {
                val host = runCatching { Uri.parse(pageUrl.ifBlank { sourceUrl }).host }
                    .getOrNull()
                    ?.removePrefix("www.")
                    ?.substringBefore(".")
                    ?.replace(Regex("[^a-zA-Z0-9_-]"), "")
                    ?.replaceFirstChar { it.uppercase() }
                if (host.isNullOrBlank()) "General" else host
            }
        }
    }

    fun enqueueDownload(
        context: Context,
        storage: BrowserStorage,
        downloadUrl: String,
        pageUrl: String,
        mimeType: String? = null
    ): Result<String> {
        return runCatching {
            val folder = classifyFolder(downloadUrl, pageUrl)
            val guessed = URLUtil.guessFileName(downloadUrl, null, mimeType)
            val safeName = guessed.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val relativeSubPath = "PawBrowser/$folder/$safeName"

            val request = DownloadManager.Request(Uri.parse(downloadUrl)).apply {
                setTitle(safeName)
                setDescription("PawBrowser • $folder")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, relativeSubPath)
                if (!mimeType.isNullOrBlank()) {
                    setMimeType(mimeType)
                }
            }

            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)

            storage.recordDownload(
                fileName = safeName,
                folder = "Downloads/PawBrowser/$folder",
                sourceUrl = downloadUrl,
                pageUrl = pageUrl
            )
            "Téléchargé dans Downloads/PawBrowser/$folder/$safeName"
        }
    }
}
