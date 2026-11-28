package ai.antigem.ui.browser

import android.app.Activity
import android.app.AlertDialog
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import ai.antigem.i18n.L
import java.io.ByteArrayInputStream

/**
 * Experimental app-owned viewer. It is not registered in BrowserSessionManager or MCP.
 * Separate process/profile prevents accidental cookie sharing; the Android UID is still shared
 * with AntiGem's terminal, so use browser-owned sessions for sensitive accounts.
 */
class OfficialWebChatActivity : Activity() {
    companion object {
        const val EXTRA_PROVIDER = "official_web_provider"
    }

    private var web: WebView? = null
    private lateinit var provider: AiWebProvider
    private lateinit var address: TextView
    private lateinit var progress: ProgressBar
    private var blockedDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val selected = AiWebProviders.all.firstOrNull { it.name == intent.getStringExtra(EXTRA_PROVIDER) }
        if (selected == null || selected.name == "Gemini" || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            finish()
            return
        }
        provider = selected
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val toolbar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun action(label: String, callback: () -> Unit) {
            toolbar.addView(Button(this).apply {
                text = label
                isAllCaps = false
                setOnClickListener { callback() }
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        action(L.aiWebHub.exitViewer) { finish() }
        action(L.aiWebHub.webBack) { if (web?.canGoBack() == true) web?.goBack() else finish() }
        action(L.aiWebHub.webReload) { web?.reload() }
        action(L.aiWebHub.secureBrowser) { openSecure() }
        root.addView(toolbar)
        address = TextView(this).apply {
            text = provider.name + " · " + Uri.parse(provider.url).host
            setPadding(16, 8, 16, 8)
            setTextIsSelectable(true)
        }
        root.addView(address)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100 }
        root.addView(progress, LinearLayout.LayoutParams(-1, 4))
        val view = try { WebView(this) } catch (_: RuntimeException) {
            Toast.makeText(this, L.aiWebHub.noViewer, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        web = view
        WebView.setWebContentsDebuggingEnabled(false)
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            safeBrowsingEnabled = true
            mediaPlaybackRequiresUserGesture = true
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, false)
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                if (!request.isForMainFrame) return !publicHttps(uri)
                if (allowedMainFrame(uri)) return false
                if (publicHttps(uri)) showBlocked()
                return true
            }

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                if (publicHttps(request.url)) return null
                return WebResourceResponse("text/plain", "UTF-8", 403, "Blocked",
                    emptyMap(), ByteArrayInputStream(ByteArray(0)))
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                val uri = Uri.parse(url)
                if (!allowedMainFrame(uri)) {
                    view.stopLoading()
                    if (publicHttps(uri)) showBlocked()
                    return
                }
                address.text = provider.name + " · " + uri.host
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                (view.parent as? ViewGroup)?.removeView(view)
                view.destroy()
                web = null
                Toast.makeText(this@OfficialWebChatActivity, L.aiWebHub.noViewer, Toast.LENGTH_LONG).show()
                finish()
                return true
            }
        }
        view.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress >= 100) android.view.View.GONE else android.view.View.VISIBLE
            }
        }
        root.addView(view, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        view.loadUrl(provider.url)
    }

    private fun publicHttps(uri: Uri): Boolean {
        val host = uri.host?.lowercase(java.util.Locale.ROOT) ?: return false
        return uri.scheme == "https" && uri.userInfo == null && (uri.port == -1 || uri.port == 443) &&
            host.contains('.') && !host.endsWith(".local") && !host.endsWith(".localhost") &&
            !host.endsWith(".internal") && !host.endsWith(".lan") && !host.matches(Regex("[0-9.]+")) &&
            !host.contains(':')
    }

    private fun allowedMainFrame(uri: Uri): Boolean {
        if (!publicHttps(uri)) return false
        val host = uri.host!!.lowercase(java.util.Locale.ROOT)
        val roots = when (provider.name) {
            "ChatGPT" -> listOf("chatgpt.com", "auth.openai.com", "auth0.openai.com")
            "Claude" -> listOf("claude.ai", "anthropic.com")
            "DeepSeek" -> listOf("deepseek.com")
            "Grok" -> listOf("grok.com", "x.ai")
            "Qwen" -> listOf("qwen.ai")
            else -> emptyList()
        }
        return roots.any { host == it || host.endsWith(".$it") }
    }

    private fun showBlocked() {
        if (isFinishing || blockedDialog?.isShowing == true) return
        blockedDialog = AlertDialog.Builder(this)
            .setTitle(L.aiWebHub.externalAuthTitle)
            .setMessage(L.aiWebHub.externalAuthMessage)
            .setNegativeButton(L.common.cancel, null)
            .setPositiveButton(L.aiWebHub.secureBrowser) { _, _ -> openSecure() }
            .show()
    }

    private fun openSecure() {
        if (!openOfficialBrowserTab(this, provider)) {
            Toast.makeText(this, L.aiWebHub.noBrowser, Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Android legacy back callback")
    override fun onBackPressed() {
        if (web?.canGoBack() == true) web?.goBack() else finish()
    }

    override fun onPause() {
        web?.onPause()
        if (web != null) CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        web?.onResume()
    }

    override fun onDestroy() {
        blockedDialog?.dismiss()
        blockedDialog = null
        web?.let { view ->
            (view.parent as? ViewGroup)?.removeView(view)
            view.stopLoading()
            view.destroy()
        }
        web = null
        super.onDestroy()
    }
}
