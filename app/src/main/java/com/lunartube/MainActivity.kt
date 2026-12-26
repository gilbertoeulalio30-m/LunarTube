package com.lunartube

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val searchView: SearchView = findViewById(R.id.search_view)
        webView = findViewById(R.id.web_view)

        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectAdBlock()
            }
        }

        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String): Boolean {
                webView.loadUrl("https://m.youtube.com/results?search_query=${query.replace(" ", "+")}")
                return true
            }

            override fun onQueryTextChange(newText: String): Boolean = false
        })

        webView.loadUrl("https://m.youtube.com")
    }

    private fun injectAdBlock() {
        val css = """
            |.ad-display, .ytp-ad-module, [id*="ad"], [class*="ad-display"], .ytd-ad-slot-renderer, .video-ads, .ytp-ad-overlay-container { display: none !important; }
        """.trimMargin()
        webView.evaluateJavascript("javascript:(function(){ var s = document.createElement('style'); s.innerHTML = `$css`; document.head.appendChild(s); })();", null)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
}
