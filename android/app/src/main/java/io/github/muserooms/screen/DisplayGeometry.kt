package io.github.muserooms.screen

import android.content.Context
import android.graphics.Rect
import android.view.WindowManager
import io.github.muserooms.compat.CompatWindow

/**
 * Reads this device's screen into [ScreenGeometry.current] and returns it. The app runs full
 * screen with no system bars, so the largest window is the whole screen, less the strip of a phone's
 * camera, which Android keeps the app out of. If the screen cannot be read, the geometry stays as it was (the Echo Show 5's at first).
 */
fun readScreenGeometry(context: Context): ScreenGeometry {
    val read = runCatching {
        val wm = context.getSystemService(WindowManager::class.java)
        val bounds = CompatWindow.maximumBounds(wm)
        fitted?.takeIf { it.screen == bounds }?.let { return@runCatching it.geometry }
        val (w, h) = CompatWindow.usableSize(wm) ?: return@runCatching null
        ScreenGeometry.landscape(w, h, context.resources.displayMetrics.density)
    }.getOrNull()
    if (read != null) ScreenGeometry.current = read
    return ScreenGeometry.current
}

/** The size the app really got on a screen, where that is not what Android told before. */
private class Fitted(val screen: Rect, val geometry: ScreenGeometry)
@Volatile private var fitted: Fitted? = null

/**
 * The app's window turned out to be [w]x[h] px: Android does not always know the camera's strip yet when the
 * app starts. True when the geometry was another one, so that the layout has to be made anew.
 */
fun fitScreenGeometry(context: Context, w: Int, h: Int): Boolean {
    if (!ScreenGeometry.current.misses(w, h)) return false
    val screen = CompatWindow.maximumBounds(context.getSystemService(WindowManager::class.java)) ?: return false
    val next = ScreenGeometry.landscape(w, h, context.resources.displayMetrics.density)
    fitted = Fitted(Rect(screen), next)
    ScreenGeometry.current = next
    return true
}
