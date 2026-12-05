package com.example.ads

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Message
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.YellowGold
import kotlinx.coroutines.delay

enum class AdsterraBannerFormat(
    val widthDp: Int,
    val heightDp: Int,
    val zoneKey: String,
    val scriptUrl: String,
) {
    BANNER_320X50(
        widthDp = 320,
        heightDp = 50,
        zoneKey = "bdaf98ce8de129e1c2a6e5caa3b9c326",
        scriptUrl = "https://bancadeltempoidea.org/22/bdaf98ce8de129e1c2a6e5caa3b9c326",
    ),
    MREC_300X250(
        widthDp = 300,
        heightDp = 250,
        zoneKey = "fe8b882e8e7f49200b2e06fc44e1d2ac",
        scriptUrl = "https://bancadeltempoidea.org/22/fe8b882e8e7f49200b2e06fc44e1d2ac",
    ),
}

private const val ADSTERRA_REGISTERED_BASE_URL = "https://njogutechfx.github.io/"
private const val TAG = "AdsterraBanner"

private fun buildAdsterraBannerHtml(format: AdsterraBannerFormat): String = """
    <!DOCTYPE html>
    <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
      <style>
        html, body {
          margin: 0;
          padding: 0;
          width: ${format.widthDp}px;
          height: ${format.heightDp}px;
          background-color: #141417;
          overflow: hidden;
        }
        #ad-slot-frame {
          width: ${format.widthDp}px;
          height: ${format.heightDp}px;
          margin: 0;
          padding: 0;
          overflow: hidden;
          text-align: center;
        }
      </style>
    </head>
    <body>
      <div id="ad-slot-frame">
        <script type="text/javascript" data-cfasync="false">
          try {
            if (navigator && navigator.requestMediaKeySystemAccess) {
              navigator.requestMediaKeySystemAccess = function() {
                return Promise.reject(new DOMException('Key system not supported', 'NotSupportedError'));
              };
            }
          } catch (e) {}
          window.atOptions = {
            'key' : '${format.zoneKey}',
            'format' : 'iframe',
            'height' : ${format.heightDp},
            'width' : ${format.widthDp},
            'params' : {}
          };
          var atOptions = window.atOptions;
        </script>
        <script type="text/javascript" data-cfasync="false" src="${format.scriptUrl}"></script>
      </div>
    </body>
    </html>
""".trimIndent()

private fun launchExternalAdUrl(context: Context, uri: Uri) {
    val scheme = uri.scheme?.lowercase().orEmpty()
    if (scheme != "http" && scheme != "https") return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private const val BANNER_DRM_SHIM_JS = """
    (function() {
      try {
        if (navigator && navigator.requestMediaKeySystemAccess) {
          navigator.requestMediaKeySystemAccess = function() {
            return Promise.reject(new DOMException('Key system not supported', 'NotSupportedError'));
          };
        }
      } catch (e) {}
    })();
"""

private fun safelyDestroyBannerWebView(webView: WebView?) {
    if (webView == null) return
    runCatching {
        webView.stopLoading()
        webView.onPause()
        webView.clearHistory()
        webView.webChromeClient = null
        webView.webViewClient = WebViewClient()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.removeAllViews()
        webView.destroy()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SponsoredBannerSlot(
    format: AdsterraBannerFormat,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var pageFinished by remember(format) { mutableStateOf(false) }
    var showSpinner by remember(format) { mutableStateOf(true) }
    var webViewRef by remember(format) { mutableStateOf<WebView?>(null) }
    var recoveryAttempt by remember(format) { mutableIntStateOf(0) }
    var renderFallback by remember(format) { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, format) {
        val observer = LifecycleEventObserver { _, event ->
            val current = webViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching { current.onPause() }
                Lifecycle.Event.ON_RESUME -> runCatching { current.onResume() }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            webViewRef = null
        }
    }

    LaunchedEffect(format, pageFinished, recoveryAttempt, renderFallback) {
        if (!pageFinished || renderFallback) return@LaunchedEffect
        for (attempt in 0 until 10) {
            delay(450L)
            val view = webViewRef ?: break
            if (!view.isAttachedToWindow) break
            var rendered = false
            runCatching {
                view.evaluateJavascript(
                    "(function(){var c=document.getElementById('ad-slot-frame');if(!c)return '0';var el=c.querySelector('iframe,img,a,ins');return (el && (el.offsetWidth>0 || el.offsetHeight>0))?'1':'0';})();",
                ) { result ->
                    if (result?.trim('"') == "1") {
                        rendered = true
                        showSpinner = false
                    }
                }
            }
            delay(150L)
            if (rendered) break
        }
        showSpinner = false
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DeepCharcoal,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.sponsored_badge),
                style = MaterialTheme.typography.labelSmall,
                color = MutedSilver,
            )

            Box(
                modifier = Modifier
                    .width(format.widthDp.dp)
                    .height(format.heightDp.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (renderFallback) {
                    Text(
                        text = stringResource(R.string.sponsored_compact_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                } else {
                    key(format, recoveryAttempt) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    )
                                    setBackgroundColor(DeepCharcoal.toArgb())
                                    setLayerType(View.LAYER_TYPE_NONE, null)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_BOUND, false)
                                    }
                                    isVerticalScrollBarEnabled = false
                                    isHorizontalScrollBarEnabled = false

                                    val adWebView = this
                                    CookieManager.getInstance().apply {
                                        setAcceptCookie(true)
                                        setAcceptThirdPartyCookies(adWebView, true)
                                    }

                                    if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                                        runCatching {
                                            WebViewCompat.addDocumentStartJavaScript(
                                                adWebView,
                                                BANNER_DRM_SHIM_JS,
                                                setOf("*"),
                                            )
                                        }
                                    }

                                    settings.apply {
                                        javaScriptEnabled = true
                                        domStorageEnabled = true
                                        databaseEnabled = false
                                        allowFileAccess = false
                                        allowContentAccess = false
                                        mediaPlaybackRequiresUserGesture = true
                                        loadsImagesAutomatically = true
                                        blockNetworkImage = false
                                        useWideViewPort = false
                                        loadWithOverviewMode = false
                                        textZoom = 100
                                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                        setSupportMultipleWindows(true)
                                        javaScriptCanOpenWindowsAutomatically = true
                                        userAgentString = userAgentString?.replace("; wv", "") ?: userAgentString
                                    }

                                    webChromeClient = object : WebChromeClient() {
                                        override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                            if (consoleMessage != null) {
                                                Log.d(TAG, "${format.name}: ${consoleMessage.message()}")
                                            }
                                            return true
                                        }

                                        override fun onCreateWindow(
                                            view: WebView?,
                                            isDialog: Boolean,
                                            isUserGesture: Boolean,
                                            resultMsg: Message?,
                                        ): Boolean {
                                            if (!isUserGesture || resultMsg == null) return false
                                            val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
                                            val popupWebView = WebView(ctx).apply {
                                                webViewClient = object : WebViewClient() {
                                                    override fun shouldOverrideUrlLoading(
                                                        popupView: WebView?,
                                                        request: WebResourceRequest?,
                                                    ): Boolean {
                                                        request?.url?.let { launchExternalAdUrl(ctx, it) }
                                                        popupView?.post { safelyDestroyBannerWebView(popupView) }
                                                        return true
                                                    }

                                                    override fun onRenderProcessGone(
                                                        popupView: WebView?,
                                                        detail: RenderProcessGoneDetail?,
                                                    ): Boolean {
                                                        safelyDestroyBannerWebView(popupView)
                                                        return true
                                                    }
                                                }
                                                postDelayed({ safelyDestroyBannerWebView(this) }, 10_000L)
                                            }
                                            transport.webView = popupWebView
                                            resultMsg.sendToTarget()
                                            return true
                                        }

                                        override fun onJsAlert(
                                            view: WebView?,
                                            url: String?,
                                            message: String?,
                                            result: JsResult?,
                                        ): Boolean {
                                            result?.cancel()
                                            return true
                                        }

                                        override fun onJsConfirm(
                                            view: WebView?,
                                            url: String?,
                                            message: String?,
                                            result: JsResult?,
                                        ): Boolean {
                                            result?.cancel()
                                            return true
                                        }
                                    }

                                    webViewClient = object : WebViewClient() {
                                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                            pageFinished = false
                                            showSpinner = true
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            pageFinished = true
                                        }

                                        override fun onReceivedError(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                            error: WebResourceError?,
                                        ) {
                                            Log.w(TAG, "${format.name} error: ${error?.description}")
                                            if (request?.isForMainFrame == true) {
                                                showSpinner = false
                                            }
                                        }

                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                        ): Boolean {
                                            val uri = request?.url ?: return false
                                            if (request.hasGesture()) {
                                                launchExternalAdUrl(ctx, uri)
                                                return true
                                            }
                                            return false
                                        }

                                        override fun onRenderProcessGone(
                                            view: WebView?,
                                            detail: RenderProcessGoneDetail?,
                                        ): Boolean {
                                            val didCrash = detail?.didCrash() == true
                                            Log.w(
                                                TAG,
                                                "${format.name} renderer gone (didCrash=$didCrash)",
                                            )
                                            if (webViewRef === view) {
                                                webViewRef = null
                                            }
                                            safelyDestroyBannerWebView(view)
                                            pageFinished = false
                                            showSpinner = false
                                            if (!didCrash && recoveryAttempt < 1) {
                                                recoveryAttempt += 1
                                            } else {
                                                renderFallback = true
                                            }
                                            return true
                                        }
                                    }

                                    loadDataWithBaseURL(
                                        ADSTERRA_REGISTERED_BASE_URL,
                                        buildAdsterraBannerHtml(format),
                                        "text/html",
                                        "UTF-8",
                                        ADSTERRA_REGISTERED_BASE_URL,
                                    )
                                    webViewRef = this
                                }
                            },
                            onRelease = { releasedView ->
                                if (webViewRef === releasedView) {
                                    webViewRef = null
                                }
                                safelyDestroyBannerWebView(releasedView)
                            },
                            modifier = Modifier
                                .width(format.widthDp.dp)
                                .height(format.heightDp.dp),
                        )
                    }

                    if (showSpinner) {
                        CircularProgressIndicator(
                            color = YellowGold.copy(alpha = 0.7f),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
