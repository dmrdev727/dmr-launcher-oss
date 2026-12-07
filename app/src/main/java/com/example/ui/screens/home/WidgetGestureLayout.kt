package com.example.ui.screens.home

import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.AttributeSet
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import com.example.ui.theme.LauncherUiShapes
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Custom [FrameLayout] container hosting third-party AppWidget views.
 *
 * Provides:
 * 1. Shape clipping matching LauncherUiShapes (square, rounded, hexagonal, petal).
 * 2. Gesture interception supporting home screen swipe up (app drawer), swipe down (search/notifications),
 *    and long-press (widget/home context menu) without interfering with internal widget touches.
 * 3. Defensive lifecycle overrides (removeAllViewsInLayout, removeView, onDetachedFromWindow)
 *    preventing crashes caused by poorly implemented third-party widget unregister callbacks.
 * 4. Memory-efficient drawing without persistent hardware layer allocations.
 *
 * All code functionality is verbosely described in comments.
 * All user-visible strings are in British English.
 */
class InterceptingWidgetLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    var onLongClickListener: (() -> Unit)? = null
    var onLongPressReleasedListener: (() -> Unit)? = null
    var onSwipeUpListener: (() -> Unit)? = null
    var onSwipeDownListener: (() -> Unit)? = null
    var onCancelLongPressListener: (() -> Unit)? = null

    /**
     * When false (user disabled launcher swipes on widgets or Carousel layout is active),
     * vertical and horizontal drags pass cleanly to internal scrollable widgets or parent pager.
     */
    var allowLauncherSwipeInterception: Boolean = true

    private val clipPath = Path()
    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = -0x1000000 // Opaque black for alpha masking
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }

    var uiStyle: String = LauncherUiShapes.STYLE_ROUNDED
        set(value) {
            if (field != value) {
                field = value
                updateShapeClipping()
            }
        }

    init {
        setWillNotDraw(false)
        // Note: Persistent LAYER_TYPE_HARDWARE removed to minimise GPU VRAM allocation.
        // Canvas.saveLayer is used on demand in dispatchDraw when custom shape mask is applied.
    }

    override fun removeAllViewsInLayout() {
        try {
            super.removeAllViewsInLayout()
        } catch (e: IllegalArgumentException) {
            Log.w("InterceptingWidget", "Swallowed removeAllViewsInLayout IllegalArgumentException: ${e.message}")
        } catch (e: Exception) {
            Log.w("InterceptingWidget", "Swallowed removeAllViewsInLayout exception: ${e.message}")
        }
    }

    override fun removeView(view: View?) {
        try {
            super.removeView(view)
        } catch (e: IllegalArgumentException) {
            Log.w("InterceptingWidget", "Swallowed removeView IllegalArgumentException: ${e.message}")
        } catch (e: Exception) {
            Log.w("InterceptingWidget", "Swallowed removeView exception: ${e.message}")
        }
    }

    private fun stripSystemClipToOutline(view: View?) {
        if (view == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            view.clipToOutline = false
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                stripSystemClipToOutline(view.getChildAt(i))
            }
        }
    }

    override fun onViewAdded(child: View?) {
        super.onViewAdded(child)
        stripSystemClipToOutline(child)
        updateShapeClipping()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateShapeClipping()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (changed) {
            updateShapeClipping()
        }
        for (i in 0 until childCount) {
            stripSystemClipToOutline(getChildAt(i))
        }
    }

    fun updateShapeClipping() {
        val w = width.toFloat()
        val h = height.toFloat()
        val density = context.resources.displayMetrics.density

        for (i in 0 until childCount) {
            stripSystemClipToOutline(getChildAt(i))
        }

        clipPath.reset()
        if (w > 0f && h > 0f) {
            when (LauncherUiShapes.normalizeStyle(uiStyle)) {
                LauncherUiShapes.STYLE_SQUARE -> {
                    clipPath.addRect(0f, 0f, w, h, Path.Direction.CW)
                    outlineProvider = object : ViewOutlineProvider() {
                        override fun getOutline(view: View, outline: Outline) {
                            outline.setRect(0, 0, view.width, view.height)
                        }
                    }
                    clipToOutline = true
                }
                LauncherUiShapes.STYLE_SLIGHTLY_ROUNDED -> {
                    val radiusPx = 8f * density
                    clipPath.addRoundRect(0f, 0f, w, h, radiusPx, radiusPx, Path.Direction.CW)
                    outlineProvider = object : ViewOutlineProvider() {
                        override fun getOutline(view: View, outline: Outline) {
                            outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
                        }
                    }
                    clipToOutline = true
                }
                LauncherUiShapes.STYLE_HEXAGONAL -> {
                    val cutPx = (16f * density).coerceAtMost(minOf(w, h) / 2f)
                    clipPath.moveTo(cutPx, 0f)
                    clipPath.lineTo(w - cutPx, 0f)
                    clipPath.lineTo(w, cutPx)
                    clipPath.lineTo(w, h - cutPx)
                    clipPath.lineTo(w - cutPx, h)
                    clipPath.lineTo(cutPx, h)
                    clipPath.lineTo(0f, h - cutPx)
                    clipPath.lineTo(0f, cutPx)
                    clipPath.close()
                    outlineProvider = object : ViewOutlineProvider() {
                        override fun getOutline(view: View, outline: Outline) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                try {
                                    outline.setPath(clipPath)
                                } catch (_: Exception) {
                                    outline.setRect(0, 0, view.width, view.height)
                                }
                            } else {
                                outline.setRect(0, 0, view.width, view.height)
                            }
                        }
                    }
                    clipToOutline = true
                }
                LauncherUiShapes.STYLE_PETAL -> {
                    val rLarge = 24f * density
                    val rSmall = 6f * density
                    val radii = floatArrayOf(
                        rLarge, rLarge, // Top-left
                        rSmall, rSmall, // Top-right
                        rLarge, rLarge, // Bottom-right
                        rSmall, rSmall  // Bottom-left
                    )
                    clipPath.addRoundRect(0f, 0f, w, h, radii, Path.Direction.CW)
                    outlineProvider = object : ViewOutlineProvider() {
                        override fun getOutline(view: View, outline: Outline) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                try {
                                    outline.setPath(clipPath)
                                } catch (_: Exception) {
                                    outline.setRect(0, 0, view.width, view.height)
                                }
                            } else {
                                outline.setRect(0, 0, view.width, view.height)
                            }
                        }
                    }
                    clipToOutline = true
                }
                else -> { // STYLE_ROUNDED
                    val radiusPx = 16f * density
                    clipPath.addRoundRect(0f, 0f, w, h, radiusPx, radiusPx, Path.Direction.CW)
                    outlineProvider = object : ViewOutlineProvider() {
                        override fun getOutline(view: View, outline: Outline) {
                            outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
                        }
                    }
                    clipToOutline = true
                }
            }
        }
        invalidate()
    }

    override fun dispatchDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) {
            super.dispatchDraw(canvas)
            return
        }

        if (!clipPath.isEmpty) {
            val count = canvas.saveLayer(0f, 0f, w, h, null)
            super.dispatchDraw(canvas)
            canvas.drawPath(clipPath, maskPaint)
            canvas.restoreToCount(count)
        } else {
            super.dispatchDraw(canvas)
        }
    }

    override fun draw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) {
            super.draw(canvas)
            return
        }

        if (!clipPath.isEmpty) {
            val count = canvas.saveLayer(0f, 0f, w, h, null)
            super.draw(canvas)
            canvas.drawPath(clipPath, maskPaint)
            canvas.restoreToCount(count)
        } else {
            super.draw(canvas)
        }
    }

    private var downX = 0f
    private var downY = 0f
    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var cumulativeRawDistance = 0f
    private var hasMovedSignificantly = false
    private var isLongPressHandled = false
    private var isSwipeHandled = false
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    // Cancel pending long press once the finger moves beyond ~6dp (or scaledTouchSlop on low-dpi
    // displays), ensuring even gradual/slow swipes abort long-press detection cleanly while still
    // tolerating micro-wobble from a stationary thumb.
    private val longPressCancelSlopPx = minOf(
        touchSlop.toFloat(),
        6f * context.resources.displayMetrics.density
    ).coerceAtLeast(touchSlop * 0.65f)

    private val mainHandler = Handler(Looper.getMainLooper())

    private val longPressRunnable = Runnable {
        // Guard against race conditions where movement already occurred right around timeout
        if (hasMovedSignificantly || isSwipeHandled) {
            return@Runnable
        }
        isLongPressHandled = true
        cancelChildTouchSequence()
        onLongClickListener?.invoke()
    }

    private fun cancelChildTouchSequence() {
        val now = SystemClock.uptimeMillis()
        val cancelEvent = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0f, 0f, 0)
        for (i in 0 until childCount) {
            getChildAt(i).dispatchTouchEvent(cancelEvent)
        }
        cancelEvent.recycle()
    }

    override fun onDetachedFromWindow() {
        try {
            super.onDetachedFromWindow()
        } catch (e: IllegalArgumentException) {
            Log.w("InterceptingWidget", "Swallowed onDetachedFromWindow IllegalArgumentException from widget: ${e.message}")
        } catch (e: Exception) {
            Log.w("InterceptingWidget", "Swallowed onDetachedFromWindow exception from widget: ${e.message}")
        }
        resetGestureState()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) {
            resetGestureState()
        }
    }

    private fun resetGestureState() {
        mainHandler.removeCallbacks(longPressRunnable)
        if (isLongPressHandled) {
            onLongPressReleasedListener?.invoke()
        }
        isLongPressHandled = false
        isSwipeHandled = false
        hasMovedSignificantly = false
        cumulativeRawDistance = 0f
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isLongPressHandled = false
                isSwipeHandled = false
                hasMovedSignificantly = false
                cumulativeRawDistance = 0f
                downX = ev.x
                downY = ev.y
                downRawX = ev.rawX
                downRawY = ev.rawY
                lastRawX = ev.rawX
                lastRawY = ev.rawY
                mainHandler.removeCallbacks(longPressRunnable)
                mainHandler.postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())

                // Always dispatch ACTION_DOWN to children, and return true so Compose
                // PointerInteropFilter continues forwarding MOVE/UP/CANCEL even when touching
                // a non-clickable region of the widget (preventing orphaned longPressRunnable fires).
                super.dispatchTouchEvent(ev)
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                // Multi-touch gesture is not a single-finger long press
                hasMovedSignificantly = true
                mainHandler.removeCallbacks(longPressRunnable)
                if (isLongPressHandled) {
                    isLongPressHandled = false
                    onCancelLongPressListener?.invoke()
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = ev.x - downX
                val dy = ev.y - downY
                val localDistance = hypot(dx.toDouble(), dy.toDouble()).toFloat()

                // Track raw screen coordinates as well as cumulative path so slow drags inside
                // moving containers (e.g. Carousel HorizontalPager) are still detected accurately.
                val rawDx = ev.rawX - downRawX
                val rawDy = ev.rawY - downRawY
                val rawDistance = hypot(rawDx.toDouble(), rawDy.toDouble()).toFloat()
                val stepRaw = hypot(
                    (ev.rawX - lastRawX).toDouble(),
                    (ev.rawY - lastRawY).toDouble()
                ).toFloat()
                lastRawX = ev.rawX
                lastRawY = ev.rawY
                cumulativeRawDistance += stepRaw

                val movedDistance = maxOf(localDistance, rawDistance, cumulativeRawDistance)
                val effectiveDy = if (abs(rawDy) > abs(dy)) rawDy else dy
                val effectiveDx = if (abs(rawDx) > abs(dx)) rawDx else dx
                val effectiveAbsX = abs(effectiveDx)
                val effectiveAbsY = abs(effectiveDy)

                if (ev.pointerCount > 1 || movedDistance > longPressCancelSlopPx) {
                    hasMovedSignificantly = true
                    mainHandler.removeCallbacks(longPressRunnable)
                }

                // If the user has moved their finger significantly while performing a long press
                // in ANY direction (horizontal, vertical, or diagonal, regardless of swipe
                // isolation settings), treat the gesture as a swipe/drag and cancel long press.
                if (isLongPressHandled && (ev.pointerCount > 1 || movedDistance > touchSlop)) {
                    isLongPressHandled = false
                    hasMovedSignificantly = true
                    cancelChildTouchSequence()
                    onCancelLongPressListener?.invoke()
                }

                if (allowLauncherSwipeInterception && !isSwipeHandled &&
                    effectiveAbsY > effectiveAbsX && abs(effectiveDy) > touchSlop * 2
                ) {
                    isSwipeHandled = true
                    hasMovedSignificantly = true
                    mainHandler.removeCallbacks(longPressRunnable)
                    if (isLongPressHandled) {
                        isLongPressHandled = false
                        onCancelLongPressListener?.invoke()
                    }
                    cancelChildTouchSequence()
                    if (effectiveDy < 0f) {
                        onSwipeUpListener?.invoke()
                    } else {
                        onSwipeDownListener?.invoke()
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                mainHandler.removeCallbacks(longPressRunnable)
                if (isLongPressHandled) {
                    onLongPressReleasedListener?.invoke()
                }
                val wasSwiped = isSwipeHandled
                val wasLongPressed = isLongPressHandled
                isLongPressHandled = false
                isSwipeHandled = false
                hasMovedSignificantly = false
                cumulativeRawDistance = 0f

                if (wasSwiped || wasLongPressed) {
                    return true
                }
            }
        }

        if (isLongPressHandled || isSwipeHandled) {
            return true
        }

        return super.dispatchTouchEvent(ev)
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (isLongPressHandled || isSwipeHandled) {
            return true
        }
        return super.onInterceptTouchEvent(ev)
    }
}
