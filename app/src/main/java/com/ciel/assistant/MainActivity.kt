package com.ciel.assistant

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private val cielUrl = "https://cielcom.vercel.app"

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        // Permissions handled cleanly at runtime
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.cielWebView)
        val btnOrb: Button = findViewById(R.id.btnToggleOrb)
        val btnUsage: Button = findViewById(R.id.btnUsageAccess)
        val btnReload: Button = findViewById(R.id.btnReload)

        requestBasicPermissions()

        val ws: WebSettings = webView.settings
        ws.javaScriptEnabled = true
        ws.domStorageEnabled = true
        ws.databaseEnabled = true
        ws.mediaPlaybackRequiresUserGesture = false
        ws.cacheMode = WebSettings.LOAD_DEFAULT
        ws.userAgentString = ws.userAgentString + " CIELAndroid/1.0"

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url ?: return false
                val host = url.host ?: ""
                if (host.contains("vercel.app") || host.contains("github.io") || host.contains("supabase.co")) {
                    return false
                }
                startActivity(Intent(Intent.ACTION_VIEW, url))
                return true
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest?) {
                runOnUiThread {
                    request?.grant(request.resources)
                }
            }
        }

        webView.loadUrl(cielUrl)

        btnOrb.setOnClickListener { toggleFloatingOrb() }
        btnUsage.setOnClickListener { openUsageAccessSettings() }
        btnReload.setOnClickListener { webView.reload() }
    }

    private fun requestBasicPermissions() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    private fun toggleFloatingOrb() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Разрешите «Поверх других окон» для плавающей сферы Сиэль",
                Toast.LENGTH_LONG
            ).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            return
        }

        val serviceIntent = Intent(this, FloatingOrbService::class.java)
        if (FloatingOrbService.isRunning) {
            stopService(serviceIntent)
            Toast.makeText(this, "Плавающая сфера Сиэль скрыта", Toast.LENGTH_SHORT).show()
        } else {
            ContextCompat.startForegroundService(this, serviceIntent)
            Toast.makeText(this, "Плавающая сфера Сиэль активна!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openUsageAccessSettings() {
        if (FocusMonitor.hasUsagePermission(this)) {
            val topApp = FocusMonitor.getRecentForegroundApp(this) ?: "не определён"
            val distracted = FocusMonitor.isDistractingApp(topApp)
            Toast.makeText(
                this,
                if (distracted) "Внимание! Отвлекающее приложение: $topApp"
                else "Доступ активен. Последнее приложение: $topApp",
                Toast.LENGTH_LONG
            ).show()
        } else {
            Toast.makeText(
                this,
                "Включите «Доступ к данным об использовании» для контроля фокуса",
                Toast.LENGTH_LONG
            ).show()
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
