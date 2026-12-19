package com.example.ui.components

import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.webkit.WebView
import android.widget.FrameLayout
import kotlin.math.abs

/**
 * Lightweight pull-to-refresh wrapper for Android WebView without requiring SwipeRefreshLayout.
 * Activates only when the WebView is scrolled completely to the top and the drag is clearly downward.
 */
class PullToRefreshWebContainer(
    context: Context,
    val webView: WebView,
    private val onRefreshTriggered: () -> Unit,
) : FrameLayout(context) {

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val triggerThresholdPx = (96f * resources.displayMetrics.density)

    private var startX = 0f
    private var startY = 0f
    private var hasTriggeredThisGesture = false

    init {
        addView(
            webView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
        )
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = ev.rawX
                startY = ev.rawY
                hasTriggeredThisGesture = false
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = ev.rawX - startX
                val dy = ev.rawY - startY
                val atTop = !webView.canScrollVertically(-1) && webView.scrollY == 0
                if (!hasTriggeredThisGesture && atTop && dy > touchSlop * 2 && dy > abs(dx) * 1.5f) {
                    if (dy >= triggerThresholdPx) {
                        hasTriggeredThisGesture = true
                        onRefreshTriggered()
                        return false
                    }
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                hasTriggeredThisGesture = false
            }
        }
        return super.onInterceptTouchEvent(ev)
    }
}
