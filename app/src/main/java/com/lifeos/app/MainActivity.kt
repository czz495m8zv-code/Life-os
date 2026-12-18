package com.lifeos.app

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : Activity() {
    private lateinit var web: WebView
    private val stepsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val count = intent?.getLongExtra("steps", 0L) ?: 0L
            if (::web.isInitialized) web.evaluateJavascript("window.lifeOSNativeSteps && window.lifeOSNativeSteps($count)", null)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        web.webChromeClient = WebChromeClient()
        web.webViewClient = WebViewClient()
        web.addJavascriptInterface(AndroidBridge(this), "LifeOSAndroid")
        setContentView(web)
        val filter = IntentFilter(StepTrackingService.ACTION_STEPS)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(stepsReceiver, filter, RECEIVER_NOT_EXPORTED) else registerReceiver(stepsReceiver, filter)
        web.loadUrl("https://czz495m8zv-code.github.io/Life-os/")
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 12)
        }
    }

    inner class AndroidBridge(private val context: Context) {
        @JavascriptInterface fun startStepTracking() {
            if (Build.VERSION.SDK_INT >= 29 && ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
                runOnUiThread { ActivityCompat.requestPermissions(this@MainActivity, arrayOf(Manifest.permission.ACTIVITY_RECOGNITION), 13) }
                return
            }
            ContextCompat.startForegroundService(context, Intent(context, StepTrackingService::class.java))
        }
        @JavascriptInterface fun stopStepTracking() { context.stopService(Intent(context, StepTrackingService::class.java)) }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 13 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            ContextCompat.startForegroundService(this, Intent(this, StepTrackingService::class.java))
        }
    }

    override fun onDestroy() {
        try { unregisterReceiver(stepsReceiver) } catch (_: Exception) {}
        super.onDestroy()
    }
}
