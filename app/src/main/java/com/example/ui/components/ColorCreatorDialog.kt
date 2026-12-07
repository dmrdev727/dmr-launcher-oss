package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.LauncherUiShapes
import com.example.ui.theme.adjustRgbLightness
import com.example.ui.theme.normalizeSixDigitHexOrNull
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.parseRgbFromHex
import com.example.ui.theme.rgbToHex
import com.example.ui.theme.toHex

/**
 * Reusable Hex Colour input field with a live colour preview swatch and a trailing
 * DMR Colour Creator launch button.
 */
@Composable
fun HexColorInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    entityName: String,
    presets: List<Pair<String, String>>,
    recentColorsHex: List<String>,
    onColorCreated: (String) -> Unit,
    modifier: Modifier = Modifier,
    uiStyle: String = LauncherUiShapes.STYLE_ROUNDED,
    fallbackColor: Color = MaterialTheme.colorScheme.primary,
    shape: Shape = OutlinedTextFieldDefaults.shape,
    fieldTestTag: String? = null,
    creatorButtonTestTag: String? = null
) {
    var showColorCreator by remember { mutableStateOf(false) }
    val resolvedColor = parseHexColor(value, fallbackColor)
    val openCreatorCd = stringResource(R.string.colour_creator_open_cd, entityName)
    val swatchPreviewCd = stringResource(R.string.colour_creator_preview_cd, value.ifBlank { resolvedColor.toHex(includeAlpha = false) })
    val buttonInteraction = remember { MutableInteractionSource() }
    val isButtonFocused by buttonInteraction.collectIsFocusedAsState()

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = shape,
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(resolvedColor)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
                    .semantics { contentDescription = swatchPreviewCd }
            )
        },
        trailingIcon = {
            IconButton(
                onClick = { showColorCreator = true },
                interactionSource = buttonInteraction,
                modifier = Modifier
                    .accessibleFocusBorder(shape = CircleShape, isFocused = isButtonFocused)
                    .let { base ->
                        if (creatorButtonTestTag != null) base.testTag(creatorButtonTestTag) else base
                    }
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = openCreatorCd,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Done
        ),
        modifier = modifier
            .fillMaxWidth()
            .let { base ->
                if (fieldTestTag != null) base.testTag(fieldTestTag) else base
            }
    )

    if (showColorCreator) {
        val initialHex = normalizeSixDigitHexOrNull(value) ?: run {
            val (r, g, b) = parseRgbFromHex(value, fallbackColor)
            rgbToHex(r, g, b)
        }
        DmrColorCreatorDialog(
            entityName = entityName,
            initialColorHex = initialHex,
            presets = presets,
            recentColorsHex = recentColorsHex,
            uiStyle = uiStyle,
            onDismiss = { showColorCreator = false },
            onApply = { appliedHex ->
                showColorCreator = false
                onColorCreated(appliedHex)
            }
        )
    }
}

/**
 * Standardised DMR Colour Creator dialogue for customising colour options across the launcher.
 *
 * Layout:
 * - Header: "DMR Colour Creator - <Entity Name>" + live colour preview swatch (RGB & Hex readout)
 * - Row 1: Red slider with -/+ buttons and exact 0-255 numeric entry
 * - Row 2: Green slider with -/+ buttons and exact 0-255 numeric entry
 * - Row 3: Blue slider with -/+ buttons and exact 0-255 numeric entry
 * - Row 4: Brightness - and + buttons using proportional HSL lightness adjustment
 * - Row 5: Preset swatches from the entity being customised
 * - Row 6: Most recent custom colours created by the user
 * - Row 7: Editable HEX colour code (#RRGGBB)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DmrColorCreatorDialog(
    entityName: String,
    initialColorHex: String,
    presets: List<Pair<String, String>>,
    recentColorsHex: List<String>,
    uiStyle: String = LauncherUiShapes.STYLE_ROUNDED,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    val initialRgb = remember(initialColorHex) { parseRgbFromHex(initialColorHex) }

    var red by remember(initialColorHex) { mutableIntStateOf(initialRgb.first) }
    var green by remember(initialColorHex) { mutableIntStateOf(initialRgb.second) }
    var blue by remember(initialColorHex) { mutableIntStateOf(initialRgb.third) }

    var redText by remember(initialColorHex) { mutableStateOf(initialRgb.first.toString()) }
    var greenText by remember(initialColorHex) { mutableStateOf(initialRgb.second.toString()) }
    var blueText by remember(initialColorHex) { mutableStateOf(initialRgb.third.toString()) }

    var hexInput by remember(initialColorHex) {
        mutableStateOf(rgbToHex(initialRgb.first, initialRgb.second, initialRgb.third))
    }

    val currentHex = rgbToHex(red, green, blue)
    val currentColor = Color(red = red, green = green, blue = blue)
    val isHexValid = normalizeSixDigitHexOrNull(hexInput) != null
    val dialogShape = LauncherUiShapes.getDialogShape(uiStyle)
    val itemShape = LauncherUiShapes.getItemShape(uiStyle)

    fun updateRgb(newR: Int, newG: Int, newB: Int) {
        val r = newR.coerceIn(0, 255)
        val g = newG.coerceIn(0, 255)
        val b = newB.coerceIn(0, 255)
        red = r
        green = g
        blue = b
        redText = r.toString()
        greenText = g.toString()
        blueText = b.toString()
        hexInput = rgbToHex(r, g, b)
    }

    fun handleChannelTextChange(
        raw: String,
        setChannelInt: (Int) -> Unit,
        setChannelText: (String) -> Unit,
        buildHex: (Int) -> String
    ) {
        val digitsOnly = raw.filter { it.isDigit() }.take(3)
        if (digitsOnly.isEmpty()) {
            setChannelText("")
            return
        }
        val parsed = digitsOnly.toIntOrNull() ?: return
        val clamped = parsed.coerceIn(0, 255)
        setChannelInt(clamped)
        setChannelText(if (parsed > 255) "255" else digitsOnly)
        hexInput = buildHex(clamped)
    }

    val distinctPresets = remember(presets) {
        presets.distinctBy { (hex, _) ->
            normalizeSixDigitHexOrNull(hex) ?: hex.trim().uppercase()
        }
    }

    val distinctRecent = remember(recentColorsHex) {
        recentColorsHex.mapNotNull { normalizeSixDigitHexOrNull(it) }.distinct()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = dialogShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .testTag("colour_creator_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Pinned Header: Title + Live Preview Swatch
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.colour_creator_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("colour_creator_title")
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = entityName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("colour_creator_subtitle")
                        )
                    }

                    val previewCd = stringResource(R.string.colour_creator_preview_cd, currentHex)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(itemShape)
                            .background(currentColor)
                            .border(
                                width = 1.5.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = itemShape
                            )
                            .semantics { contentDescription = previewCd }
                            .testTag("colour_creator_preview_swatch")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                // Scrollable Body: Rows 1 to 7
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Row 1: Red
                    RgbChannelRow(
                        channelLabel = stringResource(R.string.colour_creator_channel_red),
                        value = red,
                        textValue = redText,
                        accentColor = Color(0xFFEF4444),
                        tagPrefix = "red",
                        itemShape = itemShape,
                        onValueChange = { newRed -> updateRgb(newRed, green, blue) },
                        onTextChange = { raw ->
                            handleChannelTextChange(
                                raw = raw,
                                setChannelInt = { red = it },
                                setChannelText = { redText = it },
                                buildHex = { r -> rgbToHex(r, green, blue) }
                            )
                        },
                        onFocusLost = {
                            if (redText.isBlank()) {
                                updateRgb(0, green, blue)
                            } else {
                                redText = red.toString()
                            }
                        }
                    )

                    // Row 2: Green
                    RgbChannelRow(
                        channelLabel = stringResource(R.string.colour_creator_channel_green),
                        value = green,
                        textValue = greenText,
                        accentColor = Color(0xFF10B981),
                        tagPrefix = "green",
                        itemShape = itemShape,
                        onValueChange = { newGreen -> updateRgb(red, newGreen, blue) },
                        onTextChange = { raw ->
                            handleChannelTextChange(
                                raw = raw,
                                setChannelInt = { green = it },
                                setChannelText = { greenText = it },
                                buildHex = { g -> rgbToHex(red, g, blue) }
                            )
                        },
                        onFocusLost = {
                            if (greenText.isBlank()) {
                                updateRgb(red, 0, blue)
                            } else {
                                greenText = green.toString()
                            }
                        }
                    )

                    // Row 3: Blue
                    RgbChannelRow(
                        channelLabel = stringResource(R.string.colour_creator_channel_blue),
                        value = blue,
                        textValue = blueText,
                        accentColor = Color(0xFF3B82F6),
                        tagPrefix = "blue",
                        itemShape = itemShape,
                        onValueChange = { newBlue -> updateRgb(red, green, newBlue) },
                        onTextChange = { raw ->
                            handleChannelTextChange(
                                raw = raw,
                                setChannelInt = { blue = it },
                                setChannelText = { blueText = it },
                                buildHex = { b -> rgbToHex(red, green, b) }
                            )
                        },
                        onFocusLost = {
                            if (blueText.isBlank()) {
                                updateRgb(red, green, 0)
                            } else {
                                blueText = blue.toString()
                            }
                        }
                    )

                    // Row 4: Brightness - and +
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.colour_creator_brightness_label),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )

                        val canDarken = !(red == 0 && green == 0 && blue == 0)
                        val canBrighten = !(red == 255 && green == 255 && blue == 255)
                        val darkenCd = stringResource(R.string.colour_creator_brightness_decrease_cd)
                        val brightenCd = stringResource(R.string.colour_creator_brightness_increase_cd)

                        FilledTonalButton(
                            onClick = {
                                val (nr, ng, nb) = adjustRgbLightness(red, green, blue, brighten = false)
                                updateRgb(nr, ng, nb)
                            },
                            enabled = canDarken,
                            shape = itemShape,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 60.dp, minHeight = 48.dp)
                                .semantics { contentDescription = darkenCd }
                                .testTag("colour_creator_brightness_decrease")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                val (nr, ng, nb) = adjustRgbLightness(red, green, blue, brighten = true)
                                updateRgb(nr, ng, nb)
                            },
                            enabled = canBrighten,
                            shape = itemShape,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 60.dp, minHeight = 48.dp)
                                .semantics { contentDescription = brightenCd }
                                .testTag("colour_creator_brightness_increase")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Row 5: Entity Presets
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.colour_creator_presets_label),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            distinctPresets.forEachIndexed { index, (presetHex, presetLabel) ->
                                val normalisedPreset = normalizeSixDigitHexOrNull(presetHex) ?: presetHex
                                val swatchColor = parseHexColor(presetHex, MaterialTheme.colorScheme.primary)
                                val isSelected = currentHex.equals(normalisedPreset, ignoreCase = true)
                                ColorSwatchCircle(
                                    color = swatchColor,
                                    label = presetLabel,
                                    isSelected = isSelected,
                                    onClick = {
                                        val (pr, pg, pb) = parseRgbFromHex(presetHex)
                                        updateRgb(pr, pg, pb)
                                    },
                                    modifier = Modifier.testTag("colour_creator_preset_$index")
                                )
                            }
                        }
                    }

                    // Row 6: Most Recent Custom Colours
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.colour_creator_recent_label),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (distinctRecent.isEmpty()) {
                            Text(
                                text = stringResource(R.string.colour_creator_recent_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("colour_creator_recent_empty")
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                distinctRecent.forEachIndexed { index, recentHex ->
                                    val swatchColor = parseHexColor(recentHex, MaterialTheme.colorScheme.primary)
                                    val isSelected = currentHex.equals(recentHex, ignoreCase = true)
                                    ColorSwatchCircle(
                                        color = swatchColor,
                                        label = recentHex,
                                        isSelected = isSelected,
                                        onClick = {
                                            val (rr, rg, rb) = parseRgbFromHex(recentHex)
                                            updateRgb(rr, rg, rb)
                                        },
                                        modifier = Modifier.testTag("colour_creator_recent_$index")
                                    )
                                }
                            }
                        }
                    }

                    // Row 7: HEX Colour Code
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw
                            normalizeSixDigitHexOrNull(raw)?.let { norm ->
                                val (hr, hg, hb) = parseRgbFromHex(norm)
                                red = hr
                                green = hg
                                blue = hb
                                redText = hr.toString()
                                greenText = hg.toString()
                                blueText = hb.toString()
                            }
                        },
                        label = { Text(stringResource(R.string.colour_creator_hex_label)) },
                        singleLine = true,
                        isError = hexInput.isNotBlank() && !isHexValid,
                        supportingText = if (hexInput.isNotBlank() && !isHexValid) {
                            { Text(stringResource(R.string.colour_creator_hex_invalid)) }
                        } else {
                            null
                        },
                        shape = itemShape,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("colour_creator_hex_input")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                // Pinned Footer Actions
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("colour_creator_cancel_button")
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val finalHex = normalizeSixDigitHexOrNull(hexInput) ?: currentHex
                            onApply(finalHex)
                        },
                        shape = itemShape,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("colour_creator_apply_button")
                    ) {
                        Text(stringResource(R.string.colour_creator_apply))
                    }
                }
            }
        }
    }
}

@Composable
private fun RgbChannelRow(
    channelLabel: String,
    value: Int,
    textValue: String,
    accentColor: Color,
    tagPrefix: String,
    itemShape: Shape,
    onValueChange: (Int) -> Unit,
    onTextChange: (String) -> Unit,
    onFocusLost: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var hadFocus by remember { mutableStateOf(false) }

    val decreaseCd = stringResource(R.string.colour_creator_channel_decrease_cd, channelLabel)
    val increaseCd = stringResource(R.string.colour_creator_channel_increase_cd, channelLabel)
    val inputCd = stringResource(R.string.colour_creator_channel_value_cd, channelLabel)

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = channelLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = accentColor
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilledTonalIconButton(
                onClick = { onValueChange((value - 1).coerceIn(0, 255)) },
                enabled = value > 0,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("colour_creator_${tagPrefix}_decrease")
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = decreaseCd,
                    modifier = Modifier.size(18.dp)
                )
            }

            Slider(
                value = value.toFloat(),
                onValueChange = { onValueChange(it.toInt().coerceIn(0, 255)) },
                valueRange = 0f..255f,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = accentColor.copy(alpha = 0.24f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("colour_creator_${tagPrefix}_slider")
            )

            FilledTonalIconButton(
                onClick = { onValueChange((value + 1).coerceIn(0, 255)) },
                enabled = value < 255,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("colour_creator_${tagPrefix}_increase")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = increaseCd,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(56.dp)
                    .height(40.dp)
                    .clip(itemShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = itemShape
                    )
                    .padding(horizontal = 4.dp)
            ) {
                BasicTextField(
                    value = textValue,
                    onValueChange = onTextChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                hadFocus = true
                            } else if (hadFocus) {
                                hadFocus = false
                                onFocusLost()
                            }
                        }
                        .semantics { contentDescription = inputCd }
                        .testTag("colour_creator_${tagPrefix}_input")
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchCircle(
    color: Color,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swatchCd = stringResource(R.string.colour_creator_swatch_cd, label)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .accessibleFocusBorder(shape = CircleShape, isFocused = isFocused)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = swatchCd,
                onClick = onClick
            )
            .semantics { contentDescription = swatchCd }
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (isSelected) 3.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                )
        )
    }
}
