package com.example.signhelper

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.KeyEvent
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.ValueCallback
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import java.util.Locale

/**
 * 手语助手 · 容器 Activity
 *
 * 职责只有三件事：
 *  1) 用 WebView 加载 assets/index.html（界面与识别逻辑都在 H5 里）
 *  2) 把 WebView 的摄像头请求转发给 Android 运行时权限，授权后放行 getUserMedia
 *  3) 提供原生 TTS 朗读能力（WebView 本身不支持 speechSynthesis）
 */
class MainActivity : Activity() {

    private lateinit var webView: WebView
    private var tts: TextToSpeech? = null
    private var pendingRequest: PermissionRequest? = null   // 等待权限授予的 Web 摄像头请求
    private var filePathCallback: ValueCallback<Array<Uri>>? = null   // 等待文件选择的回调

    private val cameraPermCode = 1001
    private val fileChooserCode = 1002

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        initTts()

        // 把 assets/ 映射到 https://appassets.androidplatform.net/assets/
        // 这样页面处于安全上下文，getUserMedia 才可用（file:// 在部分机型上会被拒绝）
        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        webView = WebView(this).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true                 // localStorage 保存 KNN 样本
                mediaPlaybackRequiresUserGesture = false  // 允许自动播放摄像头画面
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                cacheMode = WebSettings.LOAD_DEFAULT
                useWideViewPort = true
                loadWithOverviewMode = true
            }

            // 摄像头授权回调：H5 调 getUserMedia 时会走到这里
            webChromeClient = object : WebChromeClient() {
                override fun onPermissionRequest(request: PermissionRequest) {
                    val wantsVideo = request.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)
                    if (wantsVideo && hasCameraPermission()) {
                        request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
                    } else {
                        pendingRequest = request
                        requestCameraPermission()
                    }
                }

                // H5 里 <input type="file"> 选 JSON 词库时，由原生弹出文件选择器
                override fun onShowFileChooser(
                    webView: WebView,
                    callback: ValueCallback<Array<Uri>>,
                    params: FileChooserParams
                ): Boolean {
                    filePathCallback?.onReceiveValue(null)
                    filePathCallback = callback
                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                    startActivityForResult(Intent.createChooser(intent, "选择词库 JSON"), fileChooserCode)
                    return true
                }
            }

            // 注入 JS 桥：window.AndroidTTS.speak("你好")
            addJavascriptInterface(TtsBridge(), "AndroidTTS")

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)
            }

            loadUrl("https://appassets.androidplatform.net/assets/index.html")
        }

        setContentView(webView)
        requestCameraPermission()
    }

    /* ---------------- 权限 ---------------- */

    private fun hasCameraPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    private fun requestCameraPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !hasCameraPermission()) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), cameraPermCode)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != cameraPermCode) return

        val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
        if (granted) {
            pendingRequest?.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
        } else {
            pendingRequest?.deny()
            // 页面侧会显示「无法访问摄像头」，无需额外提示
        }
        pendingRequest = null
    }

    /* ---------------- 文件选择回调 ---------------- */

    @Deprecated("Activity 的旧回调，但 WebView 文件选择仍走这条链路")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != fileChooserCode) return
        val result = if (data == null || data.data == null) null else arrayOf(data.data!!)
        filePathCallback?.onReceiveValue(result)
        filePathCallback = null
    }

    /* ---------------- 原生 TTS ---------------- */

    private fun initTts() {
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.SIMPLIFIED_CHINESE
                tts?.setSpeechRate(0.95f)
            }
        }
    }

    /** 暴露给 H5 的朗读接口 */
    inner class TtsBridge {
        @JavascriptInterface
        fun speak(text: String) {
            if (text.isBlank()) return
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sign-tts")
        }
    }

    /* ---------------- 返回键 ---------------- */

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        // 页面用 hash 路由，历史栈里还有上一页时优先回退
        if (keyCode == KeyEvent.KEYCODE_BACK && webView.canGoBack()) {
            webView.goBack()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        webView.destroy()
        super.onDestroy()
    }
}
