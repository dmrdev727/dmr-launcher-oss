package com.example.ui.screens.settings

import android.view.KeyEvent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.accessibleFocusBorder
import com.example.ui.theme.LauncherUiShapes
import com.example.util.NavigationKeyHelper

/**
 * Header label for settings categories in DMR Launcher.
 */
@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp)
    )
}

/**
 * Blank space matching the height of the Settings Modified Confirmation dialogue so scrolling to
 * the bottom of any Settings screen leaves clean room for the banner to appear smoothly.
 */
@Composable
fun SettingsBottomSpacer(height: Dp) {
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .testTag("settings_bottom_spacer")
    )
}

/**
 * Clickable and focusable settings navigation item linking to a sub-screen / spoke.
 * Supports touchscreen tap, TalkBack accessibility, controller Button A / D-pad Center, and keyboard Enter.
 */
@Composable
fun SettingsNavigationItem(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    uiStyle: String = "ROUNDED",
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = LauncherUiShapes.getItemShape(uiStyle)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .onPreviewKeyEvent { event ->
                if (NavigationKeyHelper.isSelectKey(event)) {
                    if (event.type == KeyEventType.KeyDown) {
                        onClick()
                    }
                    true
                } else if (event.type == KeyEventType.KeyDown) {
                    val isDown = NavigationKeyHelper.isDirectionDown(event)
                    val isUp = NavigationKeyHelper.isDirectionUp(event)
                    if (isDown) {
                        focusManager.moveFocus(FocusDirection.Down)
                        true
                    } else if (isUp) {
                        focusManager.moveFocus(FocusDirection.Up)
                        true
                    } else {
                        false
                    }
                } else {
                    false
                }
            }
            .accessibleFocusBorder(shape = shape, isFocused = isFocused, highlightBackground = true)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier.size(32.dp),
            contentAlignment = Alignment.Center
        ) {
            iconContent()
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = stringResource(R.string.settings_navigate_cd),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SettingsNavigationItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    uiStyle: String = "ROUNDED",
    modifier: Modifier = Modifier
) {
    SettingsNavigationItem(
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        uiStyle = uiStyle,
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * Accessible, controller-friendly toggle switch row.
 * Activating the entire row toggles the setting via touch, keyboard Space/Enter, or controller Button A.
 */
@Composable
fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    uiStyle: String = "ROUNDED",
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = LauncherUiShapes.getItemShape(uiStyle)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .onPreviewKeyEvent { event ->
                if (NavigationKeyHelper.isSelectKey(event)) {
                    if (event.type == KeyEventType.KeyDown) {
                        onCheckedChange(!checked)
                    }
                    true
                } else if (event.type == KeyEventType.KeyDown) {
                    val isDown = NavigationKeyHelper.isDirectionDown(event)
                    val isUp = NavigationKeyHelper.isDirectionUp(event)
                    if (isDown) {
                        focusManager.moveFocus(FocusDirection.Down)
                        true
                    } else if (isUp) {
                        focusManager.moveFocus(FocusDirection.Up)
                        true
                    } else {
                        false
                    }
                } else {
                    false
                }
            }
            .accessibleFocusBorder(shape = shape, isFocused = isFocused, highlightBackground = true)
            .clip(shape)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = null // Handled uniformly by parent toggleable modifier
        )
    }
}

/**
 * High-performance, fully accessible settings slider component.
 *
 * Caters comprehensively to all input methods:
 * 1. Touchscreen: Smoothly touch, glide, or drag the slider track and thumb as usual.
 * 2. Controller & Keyboard:
 *    - Highlighted with [accessibleFocusBorder] when focused.
 *    - D-pad Left / Arrow Left / Minus key / L1 bumper decrements value by [stepIncrement].
 *    - D-pad Right / Arrow Right / Plus or Equals key / R1 bumper increments value by [stepIncrement].
 *    - D-pad Up / Down navigation flows smoothly to adjacent settings items.
 * 3. Accessibility / TalkBack:
 *    - Announces setting title and current discrete value.
 *    - Supports [setProgress] action for volume keys and vertical swipe gestures.
 *    - Includes dedicated, accessible step buttons (- and +) with 48dp touch targets.
 */
@Composable
fun SettingsSliderItem(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    stepIncrement: Float = 1f,
    displayValue: String = value.toInt().toString(),
    subtitle: String? = null,
    uiStyle: String = "ROUNDED",
    modifier: Modifier = Modifier
) {
    val decreaseActionLabel = stringResource(R.string.settings_slider_decrease)
    val increaseActionLabel = stringResource(R.string.settings_slider_increase)
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = LauncherUiShapes.getItemShape(uiStyle)

    // Helper to adjust value cleanly respecting step boundaries
    val adjustValue: (Boolean) -> Unit = { increment ->
        val delta = if (increment) stepIncrement else -stepIncrement
        val target = (value + delta).coerceIn(valueRange.start, valueRange.endInclusive)
        val adjusted = if (stepIncrement >= 1f) {
            val stepCount = Math.round((target - valueRange.start) / stepIncrement)
            (valueRange.start + stepCount * stepIncrement).coerceIn(valueRange.start, valueRange.endInclusive)
        } else {
            target
        }
        onValueChange(adjusted)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    val isLeft = NavigationKeyHelper.isDirectionLeft(event) ||
                            event.key == Key.Minus ||
                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_MINUS ||
                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_NUMPAD_SUBTRACT ||
                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BUTTON_L1

                    val isRight = NavigationKeyHelper.isDirectionRight(event) ||
                            event.key == Key.Plus ||
                            event.key == Key.Equals ||
                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_PLUS ||
                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_EQUALS ||
                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_NUMPAD_ADD ||
                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BUTTON_R1

                    if (isLeft) {
                        adjustValue(false)
                        true
                    } else if (isRight) {
                        adjustValue(true)
                        true
                    } else {
                        val isDown = NavigationKeyHelper.isDirectionDown(event)
                        val isUp = NavigationKeyHelper.isDirectionUp(event)
                        if (isDown) {
                            focusManager.moveFocus(FocusDirection.Down)
                            true
                        } else if (isUp) {
                            focusManager.moveFocus(FocusDirection.Up)
                            true
                        } else {
                            false
                        }
                    }
                } else {
                    false
                }
            }
            .accessibleFocusBorder(shape = shape, isFocused = isFocused, highlightBackground = true)
            .clip(shape)
            .focusable(interactionSource = interactionSource)
            .semantics(mergeDescendants = true) {
                contentDescription = "$title: $displayValue"
                stateDescription = displayValue
                setProgress { targetValue ->
                    val clamped = targetValue.coerceIn(valueRange.start, valueRange.endInclusive)
                    onValueChange(clamped)
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction(decreaseActionLabel) {
                        adjustValue(false)
                        true
                    },
                    CustomAccessibilityAction(increaseActionLabel) {
                        adjustValue(true)
                        true
                    }
                )
            }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = displayValue,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { adjustValue(false) },
                enabled = value > valueRange.start,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = stringResource(R.string.settings_slider_decrease_cd, title),
                    tint = if (value > valueRange.start) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                )
            }

            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                steps = steps,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp)
            )

            IconButton(
                onClick = { adjustValue(true) },
                enabled = value < valueRange.endInclusive,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.settings_slider_increase_cd, title),
                    tint = if (value < valueRange.endInclusive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                )
            }
        }
    }
}
