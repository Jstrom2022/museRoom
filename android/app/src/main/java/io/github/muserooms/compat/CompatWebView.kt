package io.github.muserooms.compat

import android.annotation.TargetApi
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.webkit.RenderProcessGoneDetail
import android.webkit.ServiceWorkerClient
import android.webkit.ServiceWorkerController
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * Isolates API 24+ (ServiceWorkerController) and API 26+ (RenderProcessGoneDetail) WebView types
 * behind version-gated classes so Android 6.0 (API 23) ART verification never sees missing classes.
 */
internal object CompatWebView {
    fun blockLocalServiceWorkers(onIntercept: (WebResourceRequest) -> WebResourceResponse?) {
        if (Build.VERSION.SDK_INT < 24) return
        runCatching { Api24.setServiceWorkerClient(onIntercept) }
    }

    fun browserClient(
        shouldOverride: (WebView, Uri, Boolean) -> Boolean,
        onStarted: (WebView, String, Bitmap?) -> Unit,
        onCrash: (WebView, Boolean) -> Unit,
        onHistory: (WebView, String, Boolean) -> Unit,
        onFinished: (WebView, String) -> Unit,
    ): WebViewClient {
        open class Base : WebViewClient() {
            @Deprecated("API 23 fallback")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean =
                shouldOverride(view, Uri.parse(url), true)

            override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean =
                shouldOverride(view, req.url, req.isForMainFrame)

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) = onStarted(view, url, favicon)
            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) = onHistory(view, url, isReload)
            override fun onPageFinished(view: WebView, url: String) = onFinished(view, url)
        }
        return if (Build.VERSION.SDK_INT >= 26) {
            object : Base() {
                @TargetApi(26)
                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                    onCrash(view, detail.didCrash())
                    return true
                }
            }
        } else {
            Base()
        }
    }

    fun widgetClient(
        onIntercept: (WebView, WebResourceRequest) -> WebResourceResponse?,
        onCrash: (WebView, Boolean) -> Unit,
        onHttpError: (WebView, WebResourceRequest, WebResourceResponse) -> Unit,
        onError: (WebView, WebResourceRequest, WebResourceError) -> Unit,
    ): WebViewClient {
        open class Base : WebViewClient() {
            @Deprecated("API 23 fallback")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean = true

            override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean = true

            override fun shouldInterceptRequest(view: WebView, req: WebResourceRequest): WebResourceResponse? =
                onIntercept(view, req)

            override fun onReceivedHttpError(view: WebView, req: WebResourceRequest, res: WebResourceResponse) =
                onHttpError(view, req, res)

            override fun onReceivedError(view: WebView, req: WebResourceRequest, err: WebResourceError) =
                onError(view, req, err)
        }
        return if (Build.VERSION.SDK_INT >= 26) {
            object : Base() {
                @TargetApi(26)
                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                    onCrash(view, detail.didCrash())
                    return true
                }
            }
        } else {
            Base()
        }
    }

    @TargetApi(24)
    private object Api24 {
        fun setServiceWorkerClient(onIntercept: (WebResourceRequest) -> WebResourceResponse?) {
            ServiceWorkerController.getInstance().setServiceWorkerClient(object : ServiceWorkerClient() {
                override fun shouldInterceptRequest(request: WebResourceRequest): WebResourceResponse? =
                    onIntercept(request)
            })
        }
    }
}
