package com.example.airgesture.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.example.airgesture.gesture.AppSettings

class AirAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: AirAccessibilityService? = null
    }

    private val main = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var pointer: PointerView? = null
    private var pointerParams: WindowManager.LayoutParams? = null
    private var sizePx = 0

    override fun onServiceConnected() {
        instance = this
        AppSettings.init(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        sizePx = wantedSizePx()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        hidePointer()
        instance = null
        return super.onUnbind(intent)
    }

    /** Pointer size from the settings. Tremor mode makes it larger. */
    private fun wantedSizePx(): Int {
        val dp = AppSettings.pointerDp.value
        val effective = if (AppSettings.tremor.value) maxOf(dp, 64) else dp
        return (effective * resources.displayMetrics.density).toInt()
    }

    // ---------- Short message on screen ----------
    fun toast(text: String) {
        main.post {
            Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
        }
    }

    // ---------- Global actions ----------
    fun goBack() = performGlobalAction(GLOBAL_ACTION_BACK)
    fun goHome() = performGlobalAction(GLOBAL_ACTION_HOME)
    fun openRecents() = performGlobalAction(GLOBAL_ACTION_RECENTS)
    fun openNotifications() = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    // ---------- Touch gestures ----------
    fun tap(x: Float, y: Float) {
        main.post {
            val path = Path().apply { moveTo(x, y) }
            val stroke = GestureDescription.StrokeDescription(path, 0, 50)
            dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
        }
    }

    fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long = 300) {
        main.post {
            val path = Path().apply {
                moveTo(x1, y1)
                lineTo(x2, y2)
            }
            val stroke = GestureDescription.StrokeDescription(path, 0, durationMs)
            dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
        }
    }

    // ---------- Click a button by its label ----------

    /**
     * Looks through the current screen for a view whose text or description
     * matches one of the labels and clicks it. Returns true if something was clicked.
     */
    fun clickByLabel(labels: List<String>): Boolean {
        val root = rootInActiveWindow ?: return false
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collect(root, nodes)

        for (label in labels) {
            val wanted = label.trim().lowercase()
            if (wanted.isEmpty()) continue

            // Exact match first, then partial match
            val node = nodes.firstOrNull { labelOf(it) == wanted }
                ?: nodes.firstOrNull { labelOf(it).contains(wanted) && labelOf(it).length <= wanted.length + 20 }

            if (node != null) return clickNodeOrParent(node)
        }
        return false
    }

    private fun labelOf(node: AccessibilityNodeInfo): String {
        val text = node.text?.toString().orEmpty()
        val desc = node.contentDescription?.toString().orEmpty()
        return (if (text.isNotBlank()) text else desc).trim().lowercase()
    }

    private fun collect(node: AccessibilityNodeInfo?, out: MutableList<AccessibilityNodeInfo>) {
        if (node == null) return
        if (node.isVisibleToUser) out.add(node)
        for (i in 0 until node.childCount) {
            collect(node.getChild(i), out)
        }
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var steps = 0
        while (current != null && steps < 6) {
            if (current.isClickable && current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
            current = current.parent
            steps++
        }
        // Fallback: tap in the middle of the view
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (!rect.isEmpty) {
            tap(rect.exactCenterX(), rect.exactCenterY())
            return true
        }
        return false
    }

    // ---------- Pointer overlay ----------
    private fun createPointer() {
        val wm = windowManager ?: return
        val view = PointerView(this)
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.START }
        try {
            wm.addView(view, params)
            pointer = view
            pointerParams = params
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun movePointer(x: Float, y: Float) {
        main.post {
            val wanted = wantedSizePx()
            if (pointer == null) {
                sizePx = wanted
                createPointer()
            } else if (wanted != sizePx) {
                sizePx = wanted
                pointerParams?.width = wanted
                pointerParams?.height = wanted
            }
            val p = pointerParams ?: return@post
            val v = pointer ?: return@post
            p.x = (x - sizePx / 2f).toInt()
            p.y = (y - sizePx / 2f).toInt()
            try {
                windowManager?.updateViewLayout(v, p)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setPinched(value: Boolean) {
        main.post { pointer?.pinched = value }
    }

    /** Fills the dwell click ring: 0 is empty, 1 is full. */
    fun setDwellProgress(value: Float) {
        main.post { pointer?.progress = value }
    }

    fun hidePointer() {
        main.post {
            pointer?.let {
                try {
                    windowManager?.removeView(it)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            pointer = null
            pointerParams = null
        }
    }
}