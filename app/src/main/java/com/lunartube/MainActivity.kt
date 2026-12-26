// language: Kotlin, file: app/src/main/java/com/lunartube/MainActivity.kt, target: Android API 24+
package com.lunartube

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var downloadManager: DownloadManager

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webview)
        downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false

        webView.addJavascriptInterface(WebAppInterface(this), "LunarTube")
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectAdBlock()
                injectDownloadHooks()
            }
        }

        requestPermissions()
        webView.loadUrl("https://m.youtube.com")
    }

    private fun requestPermissions() {
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE,
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            ), 1)
        }
    }

    private fun injectAdBlock() {
        val css = """
            .ad-display, .ytp-ad-module, [id*="ad"], [class*="ad-display"], .ytd-ad-slot-renderer,
            .video-ads, .ytp-ad-overlay-container, .ytp-ad-text, .ytp-ad-preview,
            [aria-label*="Anúncio"], [aria-label*="ad"], .ytp-ad-player-overlay {
                display: none !important;
                visibility: hidden !important;
            }
        """.trimIndent()
        webView.evaluateJavascript("javascript:(function(){var s=document.createElement('style');s.innerHTML=`$css`;document.head.appendChild(s);})();", null)
    }

    private fun injectDownloadHooks() {
        val js = """
            javascript:(function(){
                document.querySelectorAll('button, a, ytd-button-renderer, iron-icon').forEach(function(el){
                    var t = (el.innerText || el.title || '').toLowerCase();
                    if (/download|baixar|save/i.test(t)) {
                        el.onclick = function(e){ e.preventDefault(); LunarTube.requestDownload(window.location.href); };
                    }
                });
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    inner class WebAppInterface(val context: Context) {
        @JavascriptInterface
        fun requestDownload(videoUrl: String) {
            runOnUiThread {
                AlertDialog.Builder(context)
                    .setTitle("Baixar vídeo")
                    .setMessage("Salvar este vídeo para assistir off-line?")
                    .setPositiveButton("Baixar") { _, _ -> startDownload(videoUrl) }
                    .setNegativeButton("Agora não", null)
                    .show()
            }
        }
    }

    private fun startDownload(url: String) {
        val request = DownloadManager.Request(Uri.parse(url))
        request.setTitle("LunarTube")
        request.setDescription("Baixando vídeo para off-line")
        request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "lunartube_video.mp4")
        downloadManager.enqueue(request)
    }

    override fun onUserLeaveHint() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enterPictureInPictureMode(PictureInPictureParams.Builder().build())
        }
        super.onUserLeaveHint()
    }

    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
}
