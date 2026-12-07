package com.example.ui.screens.home

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.LauncherSettings
import com.example.data.model.WidgetLayoutMode

/**
 * Controller holder for AppWidgetHost lifecycle, per-slot binding, reconfiguration,
 * and orphaned widget cleanup across single and multi-widget Home screen layouts.
 */
class HomeWidgetController(
    val appWidgetHost: AppWidgetHost,
    val appWidgetManager: AppWidgetManager,
    val onRequestSelectWidgetProvider: (AppWidgetProviderInfo, targetSlotIndex: Int?) -> Unit
)

@Composable
fun rememberHomeWidgetController(
    settings: LauncherSettings,
    onUpdateSettings: (((LauncherSettings) -> LauncherSettings) -> Unit)?,
    onWidgetConfigured: () -> Unit = {},
    externalAppWidgetHost: AppWidgetHost? = null
): HomeWidgetController {
    val context = LocalContext.current
    val latestSettings by rememberUpdatedState(settings)
    val latestOnUpdateSettings by rememberUpdatedState(onUpdateSettings)
    val latestOnWidgetConfigured by rememberUpdatedState(onWidgetConfigured)

    val managesOwnHost = externalAppWidgetHost == null
    val appWidgetHost = remember(context, externalAppWidgetHost) {
        externalAppWidgetHost ?: AppWidgetHost(context.applicationContext, 2048)
    }
    val appWidgetManager = remember(context) { AppWidgetManager.getInstance(context) }

    DisposableEffect(appWidgetHost, managesOwnHost) {
        if (managesOwnHost) {
            try {
                appWidgetHost.startListening()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        onDispose {
            if (managesOwnHost) {
                try {
                    appWidgetHost.stopListening()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    val onRequestSelectWidgetProvider = rememberWidgetProviderBinder(
        appWidgetHost = appWidgetHost,
        appWidgetManager = appWidgetManager,
        widgetHeightDp = settings.widgetHeightDp,
        widgetPadding = settings.widgetPadding,
        onWidgetBound = { boundId, targetSlotIndex ->
            val current = latestSettings
            val effectiveSlot = if (current.resolvedWidgetLayoutMode == WidgetLayoutMode.SINGLE) {
                0
            } else {
                targetSlotIndex
            }
            val displacedId = if (effectiveSlot != null) {
                current.resolvedAppWidgetIds.getOrNull(effectiveSlot)?.takeIf { it != boundId }
            } else {
                null
            }

            latestOnUpdateSettings?.invoke { latest ->
                val slotToApply = if (latest.resolvedWidgetLayoutMode == WidgetLayoutMode.SINGLE) {
                    0
                } else {
                    targetSlotIndex
                }
                if (slotToApply != null) {
                    latest.withReplacedAppWidgetId(slotToApply, boundId).first
                } else {
                    latest.withAddedAppWidgetId(boundId)
                }
            }

            if (displacedId != null) {
                try {
                    appWidgetHost.deleteAppWidgetId(displacedId)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            latestOnWidgetConfigured()
        }
    )

    // Auto-detect and prune any orphaned or uninstalled widget IDs across all active slots
    LaunchedEffect(settings.resolvedAppWidgetIds) {
        val currentIds = settings.resolvedAppWidgetIds
        if (currentIds.isNotEmpty()) {
            val deadIds = currentIds.filter { id ->
                try {
                    appWidgetManager.getAppWidgetInfo(id) == null
                } catch (_: Exception) {
                    true
                }
            }
            if (deadIds.isNotEmpty()) {
                deadIds.forEach { deadId ->
                    try {
                        appWidgetHost.deleteAppWidgetId(deadId)
                    } catch (_: Exception) {}
                }
                latestOnUpdateSettings?.invoke { latest ->
                    latest.withAppWidgetIds(latest.resolvedAppWidgetIds.filterNot { it in deadIds })
                }
            }
        }
    }

    return remember(appWidgetHost, appWidgetManager, onRequestSelectWidgetProvider) {
        HomeWidgetController(
            appWidgetHost = appWidgetHost,
            appWidgetManager = appWidgetManager,
            onRequestSelectWidgetProvider = onRequestSelectWidgetProvider
        )
    }
}

/**
 * Reusable Compose binder handling Android [AppWidgetHost] allocation, system permission
 * binding (`ACTION_APPWIDGET_BIND`), and mandatory initial configuration
 * (`ACTION_APPWIDGET_CONFIGURE`), invoking [onWidgetBound] only when a widget ID is ready
 * to be committed to launcher or draft state.
 */
@Composable
fun rememberWidgetProviderBinder(
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    widgetHeightDp: Int,
    widgetPadding: String,
    onWidgetBound: (allocatedId: Int, targetSlotIndex: Int?) -> Unit
): (AppWidgetProviderInfo, targetSlotIndex: Int?) -> Unit {
    val context = LocalContext.current
    val latestOnWidgetBound by rememberUpdatedState(onWidgetBound)

    var pendingWidgetId by rememberSaveable { mutableStateOf<Int?>(null) }
    var pendingWidgetProviderString by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingTargetSlotIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    val pendingWidgetInfo = remember(pendingWidgetProviderString, context) {
        pendingWidgetProviderString?.let { compStr ->
            val cn = ComponentName.unflattenFromString(compStr)
            if (cn != null) {
                appWidgetManager.installedProviders.firstOrNull { it.provider == cn }
            } else null
        }
    }

    val computeWidgetOptionsBundle = remember(context, widgetHeightDp, widgetPadding) {
        {
            val displayMetrics = context.resources.displayMetrics
            val density = displayMetrics.density
            val widthDp = (displayMetrics.widthPixels / density).toInt().coerceAtLeast(40)
            val paddingDp = when (widgetPadding) {
                "SMALL" -> 0
                "MEDIUM" -> 6
                else -> 12
            }
            val heightDp = (widgetHeightDp - paddingDp * 2).coerceAtLeast(40)

            Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
                putInt(
                    AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,
                    AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
                )
            }
        }
    }

    fun isOptionalInitialConfiguration(info: AppWidgetProviderInfo): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) != 0
    }

    // Launcher for Widget Configuration Activity
    val configureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val returnedId = result.data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val id = if (returnedId != null && returnedId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            returnedId
        } else {
            pendingWidgetId
        }
        val slotTarget = pendingTargetSlotIndex
        if (result.resultCode == Activity.RESULT_OK && id != null) {
            val options = computeWidgetOptionsBundle()
            try {
                appWidgetManager.updateAppWidgetOptions(id, options)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            latestOnWidgetBound(id, slotTarget)
        } else if (id != null) {
            try {
                appWidgetHost.deleteAppWidgetId(id)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        pendingWidgetId = null
        pendingWidgetProviderString = null
        pendingTargetSlotIndex = null
    }

    fun launchConfigureOrCommit(id: Int, info: AppWidgetProviderInfo, options: Bundle, slotTarget: Int?) {
        val needsRequiredConfig = info.configure != null && !isOptionalInitialConfiguration(info)
        if (!needsRequiredConfig) {
            latestOnWidgetBound(id, slotTarget)
            pendingWidgetId = null
            pendingWidgetProviderString = null
            pendingTargetSlotIndex = null
            return
        }

        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = info.configure
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS, options)
        }
        try {
            configureLauncher.launch(intent)
        } catch (e: Exception) {
            e.printStackTrace()
            // Commit safely if the third-party configuration activity cannot be started
            latestOnWidgetBound(id, slotTarget)
            pendingWidgetId = null
            pendingWidgetProviderString = null
            pendingTargetSlotIndex = null
        }
    }

    // Launcher for Widget Binding Permission Activity
    val bindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        val info = pendingWidgetInfo
        val slotTarget = pendingTargetSlotIndex
        if (result.resultCode == Activity.RESULT_OK && id != null && info != null) {
            val options = computeWidgetOptionsBundle()
            try {
                appWidgetManager.updateAppWidgetOptions(id, options)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            launchConfigureOrCommit(id, info, options, slotTarget)
        } else {
            if (id != null) {
                try {
                    appWidgetHost.deleteAppWidgetId(id)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            pendingWidgetId = null
            pendingWidgetProviderString = null
            pendingTargetSlotIndex = null
        }
    }

    return remember(appWidgetHost, appWidgetManager, computeWidgetOptionsBundle) {
        { providerInfo: AppWidgetProviderInfo, targetSlotIndex: Int? ->
            try {
                val allocatedId = appWidgetHost.allocateAppWidgetId()
                pendingWidgetId = allocatedId
                pendingWidgetProviderString = providerInfo.provider.flattenToString()
                pendingTargetSlotIndex = targetSlotIndex

                val options = computeWidgetOptionsBundle()
                val canBind = appWidgetManager.bindAppWidgetIdIfAllowed(
                    allocatedId,
                    providerInfo.profile,
                    providerInfo.provider,
                    options
                )

                if (canBind) {
                    launchConfigureOrCommit(allocatedId, providerInfo, options, targetSlotIndex)
                } else {
                    val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, allocatedId)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, providerInfo.provider)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, providerInfo.profile)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS, options)
                    }
                    try {
                        bindLauncher.launch(intent)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
