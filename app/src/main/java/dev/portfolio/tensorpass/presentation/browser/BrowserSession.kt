package dev.portfolio.tensorpass.presentation.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import dev.portfolio.tensorpass.R
import dev.portfolio.tensorpass.domain.BrowserAddress

/** Owned by the shell, above the NavHost. Never retain an Activity or a View in the ViewModel. */
@Composable
internal fun rememberBrowserSession(model: BrowserViewModel): BrowserSession {
    val session = remember(model) { BrowserSession(model) }
    DisposableEffect(session) {
        onDispose { session.destroy() }
    }
    return session
}

internal class BrowserSession(private val model: BrowserViewModel) {
    private var webView: WebView? = null

    // AndroidView hosts come and go as tabs change. Keep the same page, scroll and history.
    fun attach(host: ViewGroup) {
        val page = webView ?: createWebView(host.context).also { webView = it }
        (page.parent as? ViewGroup)?.removeView(page)
        host.addView(page)
    }

    fun resume() {
        webView?.onResume()
    }

    fun pause() {
        webView?.clearFocus()
        webView?.onPause()
    }

    fun destroy() {
        webView?.run {
            (parent as? ViewGroup)?.removeView(this)
            stopLoading()
            webChromeClient = null
            webViewClient = WebViewClient()
            this.destroy()
        }
        webView = null
    }

    fun back() {
        webView?.goBack()
    }

    fun forward() {
        webView?.goForward()
    }

    fun navigate(url: String) {
        if (BrowserAddress.isAllowed(url)) webView?.loadUrl(url)
    }

    fun reload() {
        val state = model.uiState.value
        if (state.error != null) navigate(state.url) else webView?.reload()
    }

    fun stop() {
        val view = webView ?: return
        view.stopLoading()
        restoreCommittedPage(view, model)
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    private fun createWebView(context: Context) = WebView(context).apply {
        isSaveEnabled = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
        settings.apply {
            // The live site needs JS. No native bridge, popup windows or local file access.
            javaScriptEnabled = true
            javaScriptCanOpenWindowsAutomatically = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) safeBrowsingEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setGeolocationEnabled(false)
            saveFormData = false
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
        webViewClient = PageClient(model)
        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                model.progressChanged(newProgress)
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                model.titleChanged(title.orEmpty())
            }
        }
        loadUrl(model.uiState.value.url)
    }
}

private fun restoreCommittedPage(view: WebView, model: BrowserViewModel) {
    val item = view.copyBackForwardList().currentItem
    model.stopped(item?.url?.takeIf(BrowserAddress::isAllowed), item?.title)
    model.historyChanged(null, view.canGoBack(), view.canGoForward())
}

private class PageClient(private val model: BrowserViewModel) : WebViewClient() {
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        if (!request.isForMainFrame || BrowserAddress.isAllowed(request.url.toString())) return false
        if (model.uiState.value.isLoading) restoreCommittedPage(view, model)
        Toast.makeText(view.context, R.string.browser_link_blocked, Toast.LENGTH_SHORT).show()
        return true
    }

    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
        if (!BrowserAddress.isAllowed(url)) {
            view.stopLoading()
            restoreCommittedPage(view, model)
            return
        }
        model.started(url)
    }

    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
        model.historyChanged(url.takeIf(BrowserAddress::isAllowed), view.canGoBack(), view.canGoForward())
    }

    override fun onPageFinished(view: WebView, url: String) {
        model.historyChanged(null, view.canGoBack(), view.canGoForward())
        model.finished(url, view.certificate != null)
    }

    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        if (!request.isForMainFrame) return
        val cause = if (error.errorCode == ERROR_FAILED_SSL_HANDSHAKE) {
            BrowserError.Certificate
        } else BrowserError.Network
        fail(view, request.url.toString(), cause)
    }

    override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
        if (request.isForMainFrame) fail(view, request.url.toString(), BrowserError.Http(response.statusCode))
    }

    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
        handler.cancel()
        // SSL callbacks also cover subresources. Never replace a good page for a failed image.
        if (error.url == model.uiState.value.url || error.url == view.url) {
            fail(view, error.url, BrowserError.Certificate)
        }
    }

    private fun fail(view: WebView, url: String, cause: BrowserError) {
        if (!BrowserAddress.isAllowed(url)) return
        if (url != model.uiState.value.url && url != view.url) return
        model.historyChanged(null, view.canGoBack(), view.canGoForward())
        model.failed(url, cause)
    }
}
