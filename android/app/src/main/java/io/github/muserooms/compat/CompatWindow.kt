package io.github.muserooms.compat

import android.annotation.TargetApi
import android.app.Activity
import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager

/** Window, fullscreen, display bounds, and settings-intent helpers for Android 6.0+ (API 23+). */
internal object CompatWindow {
    fun applyImmersiveFullscreen(window: Window) {
        if (Build.VERSION.SDK_INT >= 30) {
            Api30.hideBars(window)
            return
        }
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
            )
    }

    fun areSystemBarsVisible(rootView: View): Boolean {
        if (Build.VERSION.SDK_INT >= 30) {
            return Api30.areSystemBarsVisible(rootView)
        }
        @Suppress("DEPRECATION")
        val flags = rootView.windowSystemUiVisibility
        val hidden = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        return (flags and hidden) != hidden
    }

    fun ensureScreenUnlockedAndAwake(activity: Activity) {
        if (Build.VERSION.SDK_INT >= 27) {
            Api27.showAndTurnOn(activity)
        } else {
            @Suppress("DEPRECATION")
            activity.window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    or WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD,
            )
        }
        if (Build.VERSION.SDK_INT >= 26) {
            Api26.requestDismissKeyguard(activity)
        }
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    fun notificationListenerSettingsIntent(service: ComponentName): Intent =
        if (Build.VERSION.SDK_INT >= 30) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                service.flattenToString(),
            )
        } else {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }

    fun maximumBounds(wm: WindowManager?): Rect? {
        if (wm == null) return null
        if (Build.VERSION.SDK_INT >= 30) {
            return Api30.maximumBounds(wm)
        }
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay?.getRealMetrics(dm) ?: return null
        return if (dm.widthPixels > 0 && dm.heightPixels > 0) Rect(0, 0, dm.widthPixels, dm.heightPixels) else null
    }

    fun usableSize(wm: WindowManager?): Pair<Int, Int>? {
        if (wm == null) return null
        if (Build.VERSION.SDK_INT >= 30) {
            return Api30.usableSize(wm)
        }
        val bounds = maximumBounds(wm) ?: return null
        return bounds.width() to bounds.height()
    }

    @TargetApi(26)
    private object Api26 {
        fun requestDismissKeyguard(activity: Activity) {
            activity.getSystemService(KeyguardManager::class.java)?.requestDismissKeyguard(activity, null)
        }
    }

    @TargetApi(27)
    private object Api27 {
        fun showAndTurnOn(activity: Activity) {
            activity.setShowWhenLocked(true)
            activity.setTurnScreenOn(true)
        }
    }

    @TargetApi(30)
    private object Api30 {
        fun hideBars(window: Window) {
            window.insetsController?.let { ctrl ->
                ctrl.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                ctrl.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }

        fun areSystemBarsVisible(rootView: View): Boolean =
            rootView.rootWindowInsets?.isVisible(WindowInsets.Type.systemBars()) ?: true

        fun maximumBounds(wm: WindowManager): Rect = wm.maximumWindowMetrics.bounds

        fun usableSize(wm: WindowManager): Pair<Int, Int>? {
            val metrics = wm.maximumWindowMetrics
            val cut = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.displayCutout())
            val w = metrics.bounds.width() - (cut.left + cut.right)
            val h = metrics.bounds.height() - (cut.top + cut.bottom)
            return if (w > 0 && h > 0) w to h else null
        }
    }
}
