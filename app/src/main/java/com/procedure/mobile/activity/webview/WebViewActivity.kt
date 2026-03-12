package com.procedure.mobile.activity.webview

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import com.procedure.mobile.R


class WebViewActivity : AppCompatActivity() {
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        return true
    }

    override fun onBackPressed() {
        showBackDialog()
    }

    private fun showBackDialog() {
        onBackPressedDispatcher.onBackPressed()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }

        return super.onOptionsItemSelected(item)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_web_view)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        val title = intent.getStringExtra("TITLE")
        val url = intent.getStringExtra("URL")

        supportActionBar?.title = title ?: "목록"

        val webView = findViewById<WebView>(R.id.webView);

        webView.apply {
            webViewClient = WebViewClient()
            webChromeClient =
                FullScreenableChromeClient(this@WebViewActivity)

            settings.javaScriptEnabled = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = true
            settings.useWideViewPort = true
            settings.domStorageEnabled = true
        }

        webView.loadUrl(url ?: "");
    }


    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}