package com.focusguard.app.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import com.focusguard.app.R

class ScrollOverlayManager(private val context: Context) {

    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var overlayView: View? = null
    private var tvCount: TextView? = null
    private var tvTimer: TextView? = null

    fun isShowing(): Boolean = overlayView != null

    fun show(count: Int, formattedTime: String) {
        if (overlayView != null) {
            update(count, formattedTime)
            return
        }

        val view = LayoutInflater.from(context).inflate(R.layout.overlay_brain_counter, null)
        tvCount = view.findViewById(R.id.tvCount)
        tvTimer = view.findViewById(R.id.tvTimer)
        tvCount?.text = count.toString()
        tvTimer?.text = formattedTime

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dpToPx(76f)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                if (windowManager.isCrossWindowBlurEnabled) {
                    params.flags = params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                    params.blurBehindRadius = dpToPx(18f)
                }
            } catch (_: Throwable) {
                // Fallback gracefully to translucent glass drawable
            }
        }

        try {
            windowManager.addView(view, params)
            overlayView = view
        } catch (_: Exception) {
            overlayView = null
            tvCount = null
            tvTimer = null
        }
    }

    fun update(count: Int, formattedTime: String) {
        tvCount?.text = count.toString()
        tvTimer?.text = formattedTime
    }

    fun hide() {
        val view = overlayView ?: return
        try {
            windowManager.removeViewImmediate(view)
        } catch (_: Exception) {
            // View already detached
        } finally {
            overlayView = null
            tvCount = null
            tvTimer = null
        }
    }

    private fun dpToPx(dp: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics
        ).toInt()
    }
}
