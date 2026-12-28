package app.dewtype.service

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import app.dewtype.ui.theme.HdColors
import kotlin.math.abs

/**
 * Draggable, non-focusable floating subtitle bar displayed during dictation or internal audio capture.
 */
class SubtitleOverlay(
    private val context: Context,
    private val windowManager: WindowManager
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var rootView: LinearLayout? = null
    private var statusView: TextView? = null
    private var textView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var hideRunnable: Runnable? = null

    fun show(status: String, text: String = "") {
        mainHandler.post {
            cancelPendingHide()
            if (rootView == null) {
                createOverlay()
            }
            statusView?.text = status
            textView?.text = text.ifBlank { "等待语音输入…" }
            rootView?.let { v ->
                v.animate().cancel()
                v.alpha = 1f
            }
        }
    }

    fun update(status: String, text: String) {
        mainHandler.post {
            if (rootView == null) return@post
            cancelPendingHide()
            statusView?.text = status
            if (text.isNotBlank()) {
                textView?.text = text
            }
        }
    }

    fun showFinalAndAutoHide(status: String, finalText: String, delayMs: Long = 2600L) {
        mainHandler.post {
            cancelPendingHide()
            if (rootView == null) {
                createOverlay()
            }
            statusView?.text = status
            textView?.text = finalText
            val runnable = Runnable { hideImmediate() }
            hideRunnable = runnable
            mainHandler.postDelayed(runnable, delayMs)
        }
    }

    fun hide() {
        mainHandler.post {
            cancelPendingHide()
            hideImmediate()
        }
    }

    private fun cancelPendingHide() {
        hideRunnable?.let { mainHandler.removeCallbacks(it) }
        hideRunnable = null
    }

    private fun hideImmediate() {
        val view = rootView ?: return
        runCatching { windowManager.removeView(view) }
        rootView = null
        statusView = null
        textView = null
        layoutParams = null
    }

    private fun createOverlay() {
        val density = context.resources.displayMetrics.density
        val screenWidth = context.resources.displayMetrics.widthPixels
        val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val hd = if (night) HdColors.Dark else HdColors.Light

        val bgColor = if (night) Color.argb(232, 24, 26, 32) else Color.argb(238, 250, 251, 253)
        val borderColor = hd.glassBorderTop.toArgb()

        val cardBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 18 * density
            setColor(bgColor)
            setStroke((1 * density).toInt(), borderColor)
        }

        val padH = (14 * density).toInt()
        val padV = (10 * density).toInt()

        val statusTv = TextView(context).apply {
            setTextColor(hd.accent.toArgb())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        val bodyTv = TextView(context).apply {
            setTextColor(hd.textPrimary.toArgb())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setLineSpacing(2 * density, 1.05f)
            maxLines = 3
            ellipsize = TextUtils.TruncateAt.START
            setPadding(0, (4 * density).toInt(), 0, 0)
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg
            elevation = 10 * density
            setPadding(padH, padV, padH, padV)
            addView(statusTv)
            addView(bodyTv)
        }

        val targetWidth = (screenWidth * 0.88f).toInt().coerceAtMost((420 * density).toInt())
        val params = WindowManager.LayoutParams(
            targetWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            x = 0
            y = (96 * density).toInt()
        }

        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var dragging = false

        container.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        dragging = true
                    }
                    if (dragging) {
                        params.x = startX + dx
                        // Gravity is BOTTOM, so moving finger up (negative dy) increases y offset.
                        params.y = (startY - dy).coerceAtLeast(0)
                        runCatching { windowManager.updateViewLayout(container, params) }
                    }
                    true
                }
                else -> true
            }
        }

        runCatching {
            windowManager.addView(container, params)
            rootView = container
            statusView = statusTv
            textView = bodyTv
            layoutParams = params
        }
    }
}
