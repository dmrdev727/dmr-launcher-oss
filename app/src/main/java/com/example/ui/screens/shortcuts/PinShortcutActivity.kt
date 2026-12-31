package com.example.ui.screens.shortcuts

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.data.database.DmrDatabase
import com.example.data.model.PinnedShortcutEntity
import com.example.ui.theme.DMRLauncherTheme
import com.example.util.PinnedShortcutHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Activity handling [android.content.pm.action.CONFIRM_PIN_SHORTCUT] intents from
 * external applications (such as Chrome PWA or "Add to Home" shortcut creation).
 *
 * Displays a Material 3 confirmation dialogue allowing the user to inspect the shortcut
 * and add it directly to DMR Launcher.
 */
class PinShortcutActivity : ComponentActivity() {

    private data class PinRequestPayload(
        val shortcutId: String,
        val packageName: String,
        val label: String,
        val hostAppName: String,
        val iconBitmap: Bitmap?,
        val acceptRequest: () -> Unit
    )

    @RequiresApi(Build.VERSION_CODES.O)
    private object Api26PinHelper {
        fun extractPayload(activity: PinShortcutActivity, intent: Intent?): PinRequestPayload? {
            if (intent == null) return null
            val launcherApps = activity.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                ?: return null
            val pinItemRequest = launcherApps.getPinItemRequest(intent)
            if (pinItemRequest == null || pinItemRequest.requestType != LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT) {
                return null
            }

            val shortcutInfo: ShortcutInfo = pinItemRequest.shortcutInfo ?: return null
            val shortcutId = shortcutInfo.id
            val packageName = shortcutInfo.`package`
            val label = (shortcutInfo.shortLabel ?: shortcutInfo.longLabel ?: shortcutId).toString()

            val hostAppName = try {
                val appInfo = activity.packageManager.getApplicationInfo(packageName, 0)
                activity.packageManager.getApplicationLabel(appInfo).toString()
            } catch (_: Throwable) {
                packageName
            }

            val density = activity.resources.displayMetrics.densityDpi
            val shortcutDrawable: Drawable? = try {
                launcherApps.getShortcutBadgedIconDrawable(shortcutInfo, density)
                    ?: launcherApps.getShortcutIconDrawable(shortcutInfo, density)
            } catch (_: Throwable) {
                null
            }

            val iconBitmap: Bitmap? = shortcutDrawable?.let { drawable ->
                try {
                    if (drawable is BitmapDrawable && drawable.bitmap != null) {
                        drawable.bitmap
                    } else {
                        drawable.toBitmap(96, 96)
                    }
                } catch (_: Throwable) {
                    null
                }
            }

            return PinRequestPayload(
                shortcutId = shortcutId,
                packageName = packageName,
                label = label,
                hostAppName = hostAppName,
                iconBitmap = iconBitmap,
                acceptRequest = {
                    try {
                        pinItemRequest.accept()
                    } catch (e: Throwable) {
                        e.printStackTrace()
                    }
                }
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            finish()
            return
        }

        val payload = try {
            Api26PinHelper.extractPayload(this, intent)
        } catch (_: Throwable) {
            null
        }

        if (payload == null) {
            finish()
            return
        }

        setContent {
            DMRLauncherTheme {
                PinShortcutConfirmDialog(
                    label = payload.label,
                    hostAppName = payload.hostAppName,
                    iconBitmap = payload.iconBitmap,
                    onDismiss = { finish() },
                    onConfirm = {
                        acceptAndSaveShortcut(payload)
                    }
                )
            }
        }
    }

    private fun acceptAndSaveShortcut(payload: PinRequestPayload) {
        val coroutineScope = kotlinx.coroutines.CoroutineScope(Dispatchers.Main)
        coroutineScope.launch {
            try {
                // 1. Accept the pinning request to notify the host application
                payload.acceptRequest()

                // 2. Persist icon to private storage
                var savedIconPath: String? = null
                val iconBitmap = payload.iconBitmap
                if (iconBitmap != null) {
                    savedIconPath = PinnedShortcutHelper.saveShortcutIconToDisk(
                        context = applicationContext,
                        packageName = payload.packageName,
                        shortcutId = payload.shortcutId,
                        bitmap = iconBitmap
                    )
                }

                // 3. Insert or relink in Room Database
                val wasRelinked = withContext(Dispatchers.IO) {
                    val db = DmrDatabase.getInstance(applicationContext)
                    val dao = db.dmrDao()
                    val exactExisting = dao.getPinnedShortcut(payload.shortcutId, payload.packageName)
                    val relinkCandidate = if (exactExisting == null) {
                        PinnedShortcutHelper.findUnavailableRelinkCandidate(
                            context = applicationContext,
                            existingShortcuts = dao.getAllPinnedShortcutsList(),
                            packageName = payload.packageName,
                            label = payload.label
                        )
                    } else null
                    val target = exactExisting ?: relinkCandidate
                    val entity = PinnedShortcutEntity(
                        id = target?.id ?: 0L,
                        shortcutId = payload.shortcutId,
                        packageName = payload.packageName,
                        label = target?.label ?: payload.label,
                        appName = payload.hostAppName,
                        iconPath = savedIconPath ?: target?.iconPath,
                        categoryId = target?.categoryId,
                        folderId = target?.folderId,
                        isHidden = target?.isHidden ?: false,
                        createdTimestamp = target?.createdTimestamp ?: System.currentTimeMillis()
                    )
                    dao.insertPinnedShortcut(entity)
                    relinkCandidate != null
                }

                try {
                    val toastRes = if (wasRelinked) {
                        R.string.toast_shortcut_relinked
                    } else {
                        R.string.toast_shortcut_added_to_home
                    }
                    Toast.makeText(
                        this@PinShortcutActivity,
                        getString(toastRes, payload.label),
                        Toast.LENGTH_SHORT
                    ).show()
                } catch (_: Throwable) {}
            } catch (e: Throwable) {
                e.printStackTrace()
                try {
                    Toast.makeText(
                        this@PinShortcutActivity,
                        getString(R.string.toast_failed_to_add_shortcut),
                        Toast.LENGTH_SHORT
                    ).show()
                } catch (_: Throwable) {}
            } finally {
                finish()
            }
        }
    }
}

@Composable
fun PinShortcutConfirmDialog(
    label: String,
    hostAppName: String,
    iconBitmap: Bitmap?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .testTag("pin_shortcut_dialog_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.pin_shortcut_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                Spacer(modifier = Modifier.height(20.dp))

                // Shortcut preview icon
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap.asImageBitmap(),
                            contentDescription = label,
                            modifier = Modifier.size(56.dp)
                        )
                    } else {
                        Text(
                            text = label.take(1).uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.pin_shortcut_from_app, hostAppName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.pin_shortcut_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_pin_shortcut_button")
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }

                    Button(
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_pin_shortcut_button")
                    ) {
                        Text(stringResource(R.string.action_add))
                    }
                }
            }
        }
    }
}
