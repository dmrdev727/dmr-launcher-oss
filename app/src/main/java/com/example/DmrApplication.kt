package com.example

import android.app.Application
import android.util.Log

/**
 * Custom Application class for DMR Launcher.
 *
 * Implements a defensive UncaughtExceptionHandler to gracefully handle known
 * upstream Android OS / Jetpack Compose framework bugs (such as IME
 * LegacyCursorAnchorInfoController NullPointerException on Android 14 and
 * LayoutNodeSubcompositionsState IllegalArgumentException during subcompose layout passes)
 * without terminating the launcher process.
 *
 * Code functionality is verbosely described in comments.
 * All user-visible strings are in British English.
 */
class DmrApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        setupCrashGuards()
    }

    /**
     * Installs global uncaught exception handlers to intercept known upstream
     * framework race conditions from crashing the user's home screen launcher.
     */
    private fun setupCrashGuards() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            if (isKnownComposeFrameworkIssue(throwable)) {
                Log.w(
                    "DmrApplication",
                    "Swallowed known Compose framework exception on thread ${thread.name}: ${throwable.javaClass.simpleName} - ${throwable.message}"
                )
                return@setDefaultUncaughtExceptionHandler
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    /**
     * Inspects the exception cause chain and stack traces to detect known upstream
     * Compose bugs that are safe to ignore rather than crashing the launcher.
     */
    private fun isKnownComposeFrameworkIssue(throwable: Throwable?): Boolean {
        var current: Throwable? = throwable
        while (current != null) {
            val stackTrace = current.stackTrace

            // 1. Check for LegacyCursorAnchorInfoController NPE (known Android 14 IME issue b/313010266)
            if (current is NullPointerException) {
                val hasCursorAnchorFrame = stackTrace.any { frame ->
                    frame.className.contains("CursorAnchorInfoController") ||
                            frame.className.contains("LegacyCursorAnchorInfoController") ||
                            frame.className.contains("CursorAnchorInfoBuilder")
                }
                if (hasCursorAnchorFrame) {
                    return true
                }
            }

            // 2. Check for LayoutNodeSubcompositionsState IllegalArgumentException
            if (current is IllegalArgumentException) {
                val hasSubcomposeFrame = stackTrace.any { frame ->
                    frame.className.contains("LayoutNodeSubcompositionsState") ||
                            frame.className.contains("SubcomposeLayout")
                }
                if (hasSubcomposeFrame) {
                    return true
                }

                // 3. Check for LoadedApk.forgetReceiverDispatcher IllegalArgumentException (third-party widget unregisterReceiver bug on detach)
                val hasReceiverDispatcherFrame = stackTrace.any { frame ->
                    (frame.className.contains("LoadedApk") && frame.methodName.contains("forgetReceiverDispatcher")) ||
                            (frame.className.contains("ContextImpl") && frame.methodName.contains("unregisterReceiver")) ||
                            frame.className.contains("WidgetParentRelativeLayout")
                }
                if (hasReceiverDispatcherFrame) {
                    return true
                }
            }

            current = current.cause
        }
        return false
    }
}
