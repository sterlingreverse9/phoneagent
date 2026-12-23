package com.studyjolt.phoneagent

import android.accessibilityservice.AccessibilityService
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout

class Orb(private val ctx: AccessibilityService, private val tap: () -> Unit, private val hold: () -> Unit) {
    private var box: FrameLayout? = null
    private val dot = View(ctx)
    private val windows = ctx.getSystemService(AccessibilityService.WINDOW_SERVICE) as WindowManager

    fun show(color: Int) {
        dot.background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(color, Color.WHITE, color)).apply { shape = GradientDrawable.OVAL }
        if (box != null) return
        val frame = FrameLayout(ctx)
        (dot.parent as? FrameLayout)?.removeView(dot)
        frame.addView(dot, FrameLayout.LayoutParams(130, 130, Gravity.CENTER))
        frame.setOnClickListener { tap() }
        frame.setOnLongClickListener { hold(); true }
        val p = WindowManager.LayoutParams(180, 180,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        p.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        p.y = 150
        windows.addView(frame, p)
        box = frame
        ObjectAnimator.ofPropertyValuesHolder(dot,
            PropertyValuesHolder.ofFloat("scaleX", 0.8f, 1.2f),
            PropertyValuesHolder.ofFloat("scaleY", 0.8f, 1.2f)).apply {
            duration = 700
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
    }

    fun hide() {
        box?.let { windows.removeView(it) }
        box = null
    }
}