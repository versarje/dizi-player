package com.versarje.diziplayer

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Message
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.io.ByteArrayInputStream

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var urlInput: EditText
    private lateinit var playStreamBtn: Button
    private lateinit var openExternalBtn: Button
    private lateinit var actionBar: LinearLayout
    private lateinit var playerContainer: FrameLayout
    private lateinit var videoView: VideoView
    private var lastCapturedStreamUrl: String? = null

    private val adKeywords = listOf(
        "doubleclick", "googlesyndication", "popads", "propellerads",
        "exoclick", "adsterra", "vast", "preroll", "midroll",
        "reklam", "bahis", "casino", "bet", "bonus", "slot"
    )

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val mainFrame = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.parseColor("#0F172A"))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Üst Adres Çubuğu
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#1E293B"))
            setPadding(16, 16, 16, 16)
        }

        urlInput = EditText(this).apply {
            hint = "Dizi sitesi adresi yapıştır..."
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(Color.WHITE)
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(24, 16, 24, 16)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val goBtn = Button(this).apply {
            text = "GİT"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#10B981"))
        }

        topBar.addView(urlInput)
        topBar.addView(goBtn)

        // Video linki yakalandığında beliren reklam-free oynatma çubuğu
        actionBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#064E3B"))
            setPadding(16, 12, 16, 12)
            visibility = View.GONE
        }

        playStreamBtn = Button(this).apply {
            text = "▶ REKLAMSIZ OYNAT"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#10B981"))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = 8
            }
        }

        openExternalBtn = Button(this).apply {
            text = "DIŞARIDA AÇ (VLC)"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#0284C7"))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 8
            }
        }

        actionBar.addView(playStreamBtn)
        actionBar.addView(openExternalBtn)

        // Sayfa tarayıcı
        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            setBackgroundColor(Color.BLACK)
        }

        root.addView(topBar)
        root.addView(actionBar)
        root.addView(webView)

        // Tam ekran reklamsız yerel oynatıcı katmanı
        playerContainer = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
        }

        videoView = VideoView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
        }

        val mediaController = MediaController(this)
        mediaController.setAnchorView(videoView)
        videoView.setMediaController(mediaController)

        val closePlayerBtn = Button(this).apply {
            text = "✕ KAPAT"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#80000000"))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            ).apply { setMargins(24, 24, 24, 24) }
        }

        playerContainer.addView(videoView)
        playerContainer.addView(closePlayerBtn)

        mainFrame.addView(root)
        mainFrame.addView(playerContainer)
        setContentView(mainFrame)

        // WebView Ayarları
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            userAgentString = "Mozilla/5.0 (Linux; Android 14; Honor 600) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val url = request?.url?.toString() ?: return super.shouldInterceptRequest(view, request)
                val lowerUrl = url.lowercase()

                // Reklam isteklerini doğrudan kes
                if (adKeywords.any { lowerUrl.contains(it) }) {
                    return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                }

                // Ham .m3u8 veya .mp4 video akışını yakala
                if ((lowerUrl.contains(".m3u8") || lowerUrl.contains(".mp4")) &&
                    !lowerUrl.contains("preview") && !lowerUrl.contains("trailer")
                ) {
                    runOnUiThread {
                        lastCapturedStreamUrl = url
                        actionBar.visibility = View.VISIBLE
                    }
                }

                return super.shouldInterceptRequest(view, request)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val targetUrl = request?.url?.toString()?.lowercase() ?: return false
                // Reklam/bahis yönlendirmelerini engelle
                return adKeywords.any { targetUrl.contains(it) }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                urlInput.setText(url ?: "")
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean = false // Pop-up sekmeleri tamamen reddet
        }

        val loadAction = {
            var input = urlInput.text.toString().trim()
            if (input.isNotEmpty()) {
                if (!input.startsWith("http://") && !input.startsWith("https://")) {
                    input = "https://$input"
                }
                actionBar.visibility = View.GONE
                lastCapturedStreamUrl = null
                webView.loadUrl(input)
            }
        }

        goBtn.setOnClickListener { loadAction() }
        urlInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO) {
                loadAction()
                true
            } else false
        }

        playStreamBtn.setOnClickListener {
            val streamUrl = lastCapturedStreamUrl ?: return@setOnClickListener
            playerContainer.visibility = View.VISIBLE
            root.visibility = View.GONE
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            videoView.setVideoURI(Uri.parse(streamUrl))
            videoView.start()
        }

        openExternalBtn.setOnClickListener {
            val streamUrl = lastCapturedStreamUrl ?: return@setOnClickListener
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(streamUrl), "video/*")
                }
                startActivity(Intent.createChooser(intent, "Oynatıcı Seç"))
            } catch (_: Exception) {
                Toast.makeText(this, "VLC veya MX Player bulunamadı", Toast.LENGTH_SHORT).show()
            }
        }

        closePlayerBtn.setOnClickListener {
            videoView.stopPlayback()
            playerContainer.visibility = View.GONE
            root.visibility = View.VISIBLE
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    override fun onBackPressed() {
        if (playerContainer.visibility == View.VISIBLE) {
            videoView.stopPlayback()
            playerContainer.visibility = View.GONE
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            findViewById<ViewGroup>(android.R.id.content).getChildAt(0).let { frame ->
                if (frame is FrameLayout && frame.childCount > 0) {
                    frame.getChildAt(0).visibility = View.VISIBLE
                }
            }
        } else if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
