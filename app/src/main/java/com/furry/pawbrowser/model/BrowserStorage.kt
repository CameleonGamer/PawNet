package com.furry.pawbrowser.model

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class BookmarkItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class HistoryItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

data class ArtDownloadItem(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val folder: String,
    val sourceUrl: String,
    val pageUrl: String,
    val downloadedAt: Long = System.currentTimeMillis()
)

class BrowserStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("pawbrowser_library", Context.MODE_PRIVATE)

    val bookmarks = mutableStateListOf<BookmarkItem>()
    val history = mutableStateListOf<HistoryItem>()
    val downloads = mutableStateListOf<ArtDownloadItem>()

    init {
        loadAll()
    }

    fun isBookmarked(url: String): Boolean = bookmarks.any { it.url == url }

    fun toggleBookmark(title: String, url: String): Boolean {
        val existing = bookmarks.indexOfFirst { it.url == url }
        return if (existing >= 0) {
            bookmarks.removeAt(existing)
            saveBookmarks()
            false
        } else {
            bookmarks.add(0, BookmarkItem(title = title.ifBlank { url }, url = url))
            saveBookmarks()
            true
        }
    }

    fun removeBookmark(id: String) {
        bookmarks.removeAll { it.id == id }
        saveBookmarks()
    }

    fun recordHistory(title: String, url: String) {
        if (url.isBlank() || url == "about:blank") return
        // Avoid consecutive duplicates
        if (history.firstOrNull()?.url == url) {
            if (title.isNotBlank() && history.first().title != title) {
                history[0] = history[0].copy(title = title)
                saveHistory()
            }
            return
        }
        history.add(0, HistoryItem(title = title.ifBlank { url }, url = url))
        if (history.size > 200) {
            history.removeRange(200, history.size)
        }
        saveHistory()
    }

    fun clearHistory() {
        history.clear()
        saveHistory()
    }

    fun recordDownload(fileName: String, folder: String, sourceUrl: String, pageUrl: String) {
        downloads.add(
            0,
            ArtDownloadItem(
                fileName = fileName,
                folder = folder,
                sourceUrl = sourceUrl,
                pageUrl = pageUrl
            )
        )
        if (downloads.size > 150) {
            downloads.removeRange(150, downloads.size)
        }
        saveDownloads()
    }

    private fun loadAll() {
        runCatching {
            val arr = JSONArray(prefs.getString("bookmarks", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                bookmarks.add(
                    BookmarkItem(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        title = o.optString("title", ""),
                        url = o.optString("url", ""),
                        createdAt = o.optLong("createdAt", 0L)
                    )
                )
            }
        }
        runCatching {
            val arr = JSONArray(prefs.getString("history", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                history.add(
                    HistoryItem(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        title = o.optString("title", ""),
                        url = o.optString("url", ""),
                        visitedAt = o.optLong("visitedAt", 0L)
                    )
                )
            }
        }
        runCatching {
            val arr = JSONArray(prefs.getString("downloads", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                downloads.add(
                    ArtDownloadItem(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        fileName = o.optString("fileName", ""),
                        folder = o.optString("folder", "General"),
                        sourceUrl = o.optString("sourceUrl", ""),
                        pageUrl = o.optString("pageUrl", ""),
                        downloadedAt = o.optLong("downloadedAt", 0L)
                    )
                )
            }
        }
    }

    private fun saveBookmarks() {
        val arr = JSONArray()
        bookmarks.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("url", it.url)
                put("createdAt", it.createdAt)
            })
        }
        prefs.edit().putString("bookmarks", arr.toString()).apply()
    }

    private fun saveHistory() {
        val arr = JSONArray()
        history.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("url", it.url)
                put("visitedAt", it.visitedAt)
            })
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }

    private fun saveDownloads() {
        val arr = JSONArray()
        downloads.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("fileName", it.fileName)
                put("folder", it.folder)
                put("sourceUrl", it.sourceUrl)
                put("pageUrl", it.pageUrl)
                put("downloadedAt", it.downloadedAt)
            })
        }
        prefs.edit().putString("downloads", arr.toString()).apply()
    }
}
