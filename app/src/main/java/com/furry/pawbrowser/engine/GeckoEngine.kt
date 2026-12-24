package com.furry.pawbrowser.engine

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebResponse
import java.util.UUID

object GeckoRuntimeProvider {
    @Volatile
    private var runtime: GeckoRuntime? = null

    fun get(context: Context): GeckoRuntime {
        return runtime ?: synchronized(this) {
            runtime ?: createRuntime(context.applicationContext).also { runtime = it }
        }
    }

    private fun createRuntime(appContext: Context): GeckoRuntime {
        val contentBlocking = ContentBlocking.Settings.Builder()
            .antiTracking(ContentBlocking.AntiTracking.DEFAULT)
            .safeBrowsing(ContentBlocking.SafeBrowsing.DEFAULT)
            .build()

        val settings = GeckoRuntimeSettings.Builder()
            .contentBlocking(contentBlocking)
            .consoleOutput(false)
            .build()

        return GeckoRuntime.create(appContext, settings)
    }
}

class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val isPrivate: Boolean = false,
    val session: GeckoSession
) {
    var title by mutableStateOf(if (isPrivate) "Onglet privé" else "Nouvel onglet")
    var url by mutableStateOf("")
    var isHome by mutableStateOf(true)
    var progress by mutableIntStateOf(100)
    var isLoading by mutableStateOf(false)
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)
}

class TabManager(
    private val runtime: GeckoRuntime,
    private val onPageVisited: (title: String, url: String, isPrivate: Boolean) -> Unit,
    private val onDownloadRequested: (downloadUrl: String, pageUrl: String, mimeType: String?) -> Unit
) {
    val tabs = mutableStateListOf<BrowserTab>()
    var activeTabIndex by mutableIntStateOf(0)
        private set

    val activeTab: BrowserTab
        get() = tabs[activeTabIndex.coerceIn(0, tabs.lastIndex)]

    init {
        createTab(isPrivate = false, select = true)
    }

    fun createTab(
        isPrivate: Boolean = false,
        initialUrl: String? = null,
        select: Boolean = true
    ): BrowserTab {
        val settings = GeckoSessionSettings.Builder()
            .usePrivateMode(isPrivate)
            .useTrackingProtection(true)
            .build()

        val session = GeckoSession(settings)
        val tab = BrowserTab(isPrivate = isPrivate, session = session)
        attachDelegates(tab)
        session.open(runtime)

        tabs.add(tab)
        if (select) {
            activeTabIndex = tabs.lastIndex
        }

        if (!initialUrl.isNullOrBlank()) {
            loadUrl(tab, initialUrl)
        }
        return tab
    }

    private fun attachDelegates(tab: BrowserTab) {
        tab.session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                if (url.isNotBlank() && url != "about:blank") {
                    tab.url = url
                    tab.isHome = false
                }
                tab.isLoading = true
                tab.progress = 10
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                tab.isLoading = false
                tab.progress = 100
                if (success && !tab.isHome && tab.url.isNotBlank()) {
                    onPageVisited(tab.title, tab.url, tab.isPrivate)
                }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                tab.progress = progress
            }
        }

        tab.session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                if (!title.isNullOrBlank()) {
                    tab.title = title
                }
            }

            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                val uri = response.uri
                if (uri.isNotBlank()) {
                    val mime = response.headers["Content-Type"] ?: response.headers["content-type"]
                    onDownloadRequested(uri, tab.url, mime)
                }
            }
        }

        tab.session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                tab.canGoBack = canGoBack
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                tab.canGoForward = canGoForward
            }

            override fun onNewSession(
                session: GeckoSession,
                uri: String
            ): GeckoResult<GeckoSession> {
                val newTab = createTab(isPrivate = tab.isPrivate, select = true)
                newTab.isHome = false
                newTab.url = uri
                return GeckoResult.fromValue(newTab.session)
            }
        }
    }

    fun loadUrl(tab: BrowserTab, url: String) {
        tab.isHome = false
        tab.url = url
        tab.session.loadUri(url)
    }

    fun goHome(tab: BrowserTab) {
        tab.isHome = true
    }

    fun selectTab(index: Int) {
        if (index in tabs.indices) {
            activeTabIndex = index
        }
    }

    fun closeTab(index: Int) {
        if (index !in tabs.indices) return
        val removed = tabs.removeAt(index)
        removed.session.close()

        if (tabs.isEmpty()) {
            createTab(isPrivate = false, select = true)
        } else {
            activeTabIndex = activeTabIndex.coerceIn(0, tabs.lastIndex)
        }
    }

    fun closeAllPrivateTabs() {
        val iterator = tabs.iterator()
        while (iterator.hasNext()) {
            val t = iterator.next()
            if (t.isPrivate) {
                t.session.close()
                iterator.remove()
            }
        }
        if (tabs.isEmpty()) {
            createTab(isPrivate = false, select = true)
        } else {
            activeTabIndex = activeTabIndex.coerceIn(0, tabs.lastIndex)
        }
    }
}
