package com.example.ui.screens.home

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.SizeF
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.LauncherUiShapes

/**
 * ContextWrapper that safely intercepts and swallows IllegalArgumentException during unregisterReceiver.
 *
 * Some third-party widgets (e.g. com.android.alarmclock.WidgetParentRelativeLayout from DeskClock)
 * attempt to unregister a BroadcastReceiver in onDetachedFromWindow that was either already
 * unregistered or never registered on the host context, causing LoadedApk.forgetReceiverDispatcher
 * to throw an unhandled IllegalArgumentException.
 */
class SafeWidgetContextWrapper(base: Context) : ContextWrapper(base) {
    override fun unregisterReceiver(receiver: BroadcastReceiver?) {
        try {
            super.unregisterReceiver(receiver)
        } catch (e: IllegalArgumentException) {
            Log.w("SafeWidgetContext", "Swallowed unregisterReceiver IllegalArgumentException from widget: ${e.message}")
        } catch (e: Exception) {
            Log.w("SafeWidgetContext", "Swallowed unregisterReceiver exception from widget: ${e.message}")
        }
    }
}

/**
 * Displays an Android system AppWidget inside the DMR Launcher Home Screen.
 *
 * Measures exact container dimensions per slot (full-width, half-width, grid cell, or carousel page),
 * passes responsive Android 12+ SizeF bounds and Home host category metadata, and configures
 * touch/swipe isolation on [InterceptingWidgetLayout].
 */
@Composable
fun WidgetHostDisplay(
    appWidgetHost: AppWidgetHost,
    appWidgetId: Int,
    widgetHeightDp: Int,
    maxWidgetHeightDp: Dp = Dp.Unspecified,
    widgetPadding: String = "LARGE",
    uiStyle: String = "Rounded",
    allowLauncherSwipeInterception: Boolean = true,
    refreshTrigger: Int = 0,
    onLongClickWidget: () -> Unit,
    onLongPressReleased: () -> Unit = {},
    onSwipeUp: () -> Unit = {},
    onSwipeDown: () -> Unit = {},
    onCancelLongPress: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val safeContext = remember(context) { SafeWidgetContextWrapper(context) }
    val appWidgetManager = remember(context) { AppWidgetManager.getInstance(context) }
    var retryEpoch by remember(appWidgetId) { mutableIntStateOf(0) }
    val effectiveRefreshKey = refreshTrigger + retryEpoch

    val appWidgetInfo = remember(appWidgetId, effectiveRefreshKey) {
        if (appWidgetId != -1) {
            try {
                appWidgetManager.getAppWidgetInfo(appWidgetId)
            } catch (_: Exception) {
                null
            }
        } else null
    }

    val hostView = remember(appWidgetId, appWidgetInfo, effectiveRefreshKey) {
        if (appWidgetId != -1 && appWidgetInfo != null) {
            try {
                appWidgetHost.createView(safeContext, appWidgetId, appWidgetInfo).apply {
                    setAppWidget(appWidgetId, appWidgetInfo)
                }
            } catch (_: Exception) {
                null
            }
        } else null
    }

    // Automatically retry briefly if a widget provider or binder wasn't ready on initial mount
    LaunchedEffect(appWidgetId, appWidgetInfo, hostView, refreshTrigger, retryEpoch) {
        if (appWidgetId != -1 && (appWidgetInfo == null || hostView == null) && retryEpoch < 2) {
            delay(350L)
            retryEpoch++
        }
    }

    if (appWidgetId != -1 && appWidgetInfo != null) {

        val paddingDp = when (widgetPadding) {
            "SMALL" -> 0.dp
            "MEDIUM" -> 6.dp
            else -> 12.dp
        }

        val widgetShape = LauncherUiShapes.getWidgetShape(uiStyle)

        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            val containerWidthDp = if (maxWidth.value.isFinite() && maxWidth > 0.dp) {
                (maxWidth - paddingDp * 2).coerceAtLeast(40.dp)
            } else {
                val displayMetrics = context.resources.displayMetrics
                ((displayMetrics.widthPixels / displayMetrics.density).dp - paddingDp * 2).coerceAtLeast(40.dp)
            }

            val effectiveHeight = if (maxWidgetHeightDp != Dp.Unspecified && maxWidgetHeightDp > 0.dp) {
                val maxAllowed = (maxWidgetHeightDp - paddingDp * 2).coerceAtLeast(40.dp)
                minOf(widgetHeightDp.dp, maxAllowed)
            } else {
                widgetHeightDp.dp.coerceAtLeast(40.dp)
            }

            LaunchedEffect(appWidgetId, hostView, containerWidthDp, effectiveHeight, uiStyle, effectiveRefreshKey) {
                if (effectiveRefreshKey > 0) {
                    // Re-sync pending RemoteViews updates from system AppWidgetService
                    try {
                        appWidgetHost.startListening()
                    } catch (_: Exception) {}
                }
                if (hostView != null) {
                    try {
                        val wDp = containerWidthDp.value.toInt().coerceAtLeast(40)
                        val hDp = effectiveHeight.value.toInt().coerceAtLeast(40)

                        val options = Bundle().apply {
                            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, wDp)
                            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, wDp)
                            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, hDp)
                            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, hDp)
                            putInt(
                                AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,
                                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
                            )
                        }

                        appWidgetManager.updateAppWidgetOptions(appWidgetId, options)

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val size = SizeF(wDp.toFloat(), hDp.toFloat())
                            hostView.updateAppWidgetSize(options, listOf(size))
                            hostView.clipToOutline = false
                        } else {
                            @Suppress("DEPRECATION")
                            hostView.updateAppWidgetSize(options, wDp, hDp, wDp, hDp)
                        }
                        hostView.requestLayout()
                        hostView.invalidate()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }

            Surface(
                shape = widgetShape,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(paddingDp)
                    .graphicsLayer {
                        shape = widgetShape
                        clip = true
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(effectiveHeight)
                        .graphicsLayer {
                            shape = widgetShape
                            clip = true
                        }
                ) {
                    if (hostView != null) {
                        AndroidView(
                            factory = { _ ->
                                InterceptingWidgetLayout(safeContext).apply {
                                    this.uiStyle = uiStyle
                                    this.allowLauncherSwipeInterception = allowLauncherSwipeInterception
                                    this.onLongClickListener = onLongClickWidget
                                    this.onLongPressReleasedListener = onLongPressReleased
                                    this.onSwipeUpListener = onSwipeUp
                                    this.onSwipeDownListener = onSwipeDown
                                    this.onCancelLongPressListener = onCancelLongPress
                                    if (hostView.parent != null) {
                                        try {
                                            (hostView.parent as? ViewGroup)?.removeView(hostView)
                                        } catch (e: Exception) {
                                            Log.w("HomeWidgetHost", "Swallowed removeView exception: ${e.message}")
                                        }
                                    }
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        hostView.clipToOutline = false
                                    }
                                    addView(
                                        hostView,
                                        FrameLayout.LayoutParams(
                                            FrameLayout.LayoutParams.MATCH_PARENT,
                                            FrameLayout.LayoutParams.MATCH_PARENT
                                        )
                                    )
                                    updateShapeClipping()
                                }
                            },
                            update = { container ->
                                container.uiStyle = uiStyle
                                container.allowLauncherSwipeInterception = allowLauncherSwipeInterception
                                container.onLongClickListener = onLongClickWidget
                                container.onLongPressReleasedListener = onLongPressReleased
                                container.onSwipeUpListener = onSwipeUp
                                container.onSwipeDownListener = onSwipeDown
                                container.onCancelLongPressListener = onCancelLongPress
                                if (hostView.parent != container) {
                                    if (hostView.parent != null) {
                                        try {
                                            (hostView.parent as? ViewGroup)?.removeView(hostView)
                                        } catch (e: Exception) {
                                            Log.w("HomeWidgetHost", "Swallowed removeView exception: ${e.message}")
                                        }
                                    }
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        hostView.clipToOutline = false
                                    }
                                    try {
                                        container.removeAllViews()
                                    } catch (e: Exception) {
                                        Log.w("HomeWidgetHost", "Swallowed removeAllViews exception: ${e.message}")
                                    }
                                    container.addView(
                                        hostView,
                                        FrameLayout.LayoutParams(
                                            FrameLayout.LayoutParams.MATCH_PARENT,
                                            FrameLayout.LayoutParams.MATCH_PARENT
                                        )
                                    )
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    hostView.clipToOutline = false
                                }
                                container.updateShapeClipping()
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    shape = widgetShape
                                    clip = true
                                }
                        )
                    }
                }
            }
        }
    }
}
