package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * UI Style definitions and cached shape resolvers for DMR Launcher OSS.
 * Provides customisable corner rounding styles across background colour boxes,
 * settings cards, the app drawer, the search screen, overlay context menus,
 * and placed home screen widgets.
 *
 * Pre-allocated singleton shapes ensure minimal device resource overhead,
 * zero GC allocations during Compose recomposition, and lightning-fast rendering.
 */
object LauncherUiShapes {

    const val STYLE_ROUNDED = "Rounded"
    const val STYLE_SLIGHTLY_ROUNDED = "Slightly Rounded"
    const val STYLE_SQUARE = "Square"
    const val STYLE_HEXAGONAL = "Hexagonal"
    const val STYLE_PETAL = "Petal"

    /**
     * List of all supported UI Styles for user selection.
     */
    val ALL_STYLES = listOf(
        STYLE_ROUNDED,
        STYLE_SLIGHTLY_ROUNDED,
        STYLE_SQUARE,
        STYLE_HEXAGONAL,
        STYLE_PETAL
    )

    /**
     * Verbose British English description for each UI Style option.
     */
    fun getDescriptionForStyle(style: String): String = when (normalizeStyle(style)) {
        STYLE_SLIGHTLY_ROUNDED -> "Modern subtle rounded corners with clean, compact edges."
        STYLE_SQUARE -> "Sharp architectural 90-degree corners for a crisp, minimalist look."
        STYLE_HEXAGONAL -> "Geometric cut corners with angled chamfers for a futuristic aesthetic."
        STYLE_PETAL -> "Organic floral curves with soft asymmetric petal corners."
        else -> "Classic smooth rounded corners for standard UI cards, dialogs, and widgets."
    }

    /**
     * Localized string resource ID for each UI Style option.
     */
    fun getDescriptionResIdForStyle(style: String): Int = when (normalizeStyle(style)) {
        STYLE_SLIGHTLY_ROUNDED -> com.example.R.string.ui_style_desc_slightly_rounded
        STYLE_SQUARE -> com.example.R.string.ui_style_desc_square
        STYLE_HEXAGONAL -> com.example.R.string.ui_style_desc_hexagonal
        STYLE_PETAL -> com.example.R.string.ui_style_desc_petal
        else -> com.example.R.string.ui_style_desc_rounded
    }

    // --- Pre-allocated Shape Singletons to avoid memory allocations ---
    private val CONTAINER_ROUNDED: Shape = RoundedCornerShape(16.dp)
    private val CONTAINER_SLIGHTLY_ROUNDED: Shape = RoundedCornerShape(8.dp)
    private val CONTAINER_SQUARE: Shape = RectangleShape
    private val CONTAINER_HEXAGONAL: Shape = CutCornerShape(16.dp)
    private val CONTAINER_PETAL: Shape = RoundedCornerShape(topStart = 24.dp, topEnd = 6.dp, bottomEnd = 24.dp, bottomStart = 6.dp)

    private val PILL_ROUNDED: Shape = RoundedCornerShape(24.dp)
    private val PILL_SLIGHTLY_ROUNDED: Shape = RoundedCornerShape(12.dp)
    private val PILL_SQUARE: Shape = RectangleShape
    private val PILL_HEXAGONAL: Shape = CutCornerShape(20.dp)
    private val PILL_PETAL: Shape = RoundedCornerShape(topStart = 24.dp, topEnd = 10.dp, bottomEnd = 24.dp, bottomStart = 10.dp)

    private val ITEM_ROUNDED: Shape = RoundedCornerShape(12.dp)
    private val ITEM_SLIGHTLY_ROUNDED: Shape = RoundedCornerShape(6.dp)
    private val ITEM_SQUARE: Shape = RectangleShape
    private val ITEM_HEXAGONAL: Shape = CutCornerShape(8.dp)
    private val ITEM_PETAL: Shape = RoundedCornerShape(topStart = 14.dp, topEnd = 4.dp, bottomEnd = 14.dp, bottomStart = 4.dp)

    private val DIALOG_ROUNDED: Shape = RoundedCornerShape(20.dp)
    private val DIALOG_SLIGHTLY_ROUNDED: Shape = RoundedCornerShape(10.dp)
    private val DIALOG_SQUARE: Shape = RectangleShape
    private val DIALOG_HEXAGONAL: Shape = CutCornerShape(20.dp)
    private val DIALOG_PETAL: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 8.dp, bottomEnd = 28.dp, bottomStart = 8.dp)

    private val WIDGET_ROUNDED: Shape = RoundedCornerShape(16.dp)
    private val WIDGET_SLIGHTLY_ROUNDED: Shape = RoundedCornerShape(8.dp)
    private val WIDGET_SQUARE: Shape = RectangleShape
    private val WIDGET_HEXAGONAL: Shape = CutCornerShape(16.dp)
    private val WIDGET_PETAL: Shape = RoundedCornerShape(topStart = 24.dp, topEnd = 6.dp, bottomEnd = 24.dp, bottomStart = 6.dp)

    /**
     * Normalises style string safely for backwards compatibility and fallbacks.
     */
    fun normalizeStyle(style: String?): String {
        return when (style?.trim()?.lowercase()) {
            "slightly rounded", "slightly_rounded", "subtle" -> STYLE_SLIGHTLY_ROUNDED
            "square", "sharp", "flat" -> STYLE_SQUARE
            "hexagonal", "hexagon", "chamfered", "cut" -> STYLE_HEXAGONAL
            "petal", "flower", "floral" -> STYLE_PETAL
            else -> STYLE_ROUNDED
        }
    }

    /**
     * Resolves the container shape for main background colour boxes,
     * including settings cards, app drawer background card, and search result card.
     */
    fun getContainerShape(style: String?): Shape = when (normalizeStyle(style)) {
        STYLE_SLIGHTLY_ROUNDED -> CONTAINER_SLIGHTLY_ROUNDED
        STYLE_SQUARE -> CONTAINER_SQUARE
        STYLE_HEXAGONAL -> CONTAINER_HEXAGONAL
        STYLE_PETAL -> CONTAINER_PETAL
        else -> CONTAINER_ROUNDED
    }

    /**
     * Resolves the pill/search bar shape for input bars and floating horizontal controls.
     */
    fun getPillShape(style: String?): Shape = when (normalizeStyle(style)) {
        STYLE_SLIGHTLY_ROUNDED -> PILL_SLIGHTLY_ROUNDED
        STYLE_SQUARE -> PILL_SQUARE
        STYLE_HEXAGONAL -> PILL_HEXAGONAL
        STYLE_PETAL -> PILL_PETAL
        else -> PILL_ROUNDED
    }

    /**
     * Resolves the item shape for inner list items, buttons, chips, and sub-cards.
     */
    fun getItemShape(style: String?): Shape = when (normalizeStyle(style)) {
        STYLE_SLIGHTLY_ROUNDED -> ITEM_SLIGHTLY_ROUNDED
        STYLE_SQUARE -> ITEM_SQUARE
        STYLE_HEXAGONAL -> ITEM_HEXAGONAL
        STYLE_PETAL -> ITEM_PETAL
        else -> ITEM_ROUNDED
    }

    /**
     * Resolves the dialog shape for long-press context menus, widget selection dialog,
     * and overlay menus.
     */
    fun getDialogShape(style: String?): Shape = when (normalizeStyle(style)) {
        STYLE_SLIGHTLY_ROUNDED -> DIALOG_SLIGHTLY_ROUNDED
        STYLE_SQUARE -> DIALOG_SQUARE
        STYLE_HEXAGONAL -> DIALOG_HEXAGONAL
        STYLE_PETAL -> DIALOG_PETAL
        else -> DIALOG_ROUNDED
    }

    /**
     * Resolves the clipping shape for placed home screen widgets.
     */
    fun getWidgetShape(style: String?): Shape = when (normalizeStyle(style)) {
        STYLE_SLIGHTLY_ROUNDED -> WIDGET_SLIGHTLY_ROUNDED
        STYLE_SQUARE -> WIDGET_SQUARE
        STYLE_HEXAGONAL -> WIDGET_HEXAGONAL
        STYLE_PETAL -> WIDGET_PETAL
        else -> WIDGET_ROUNDED
    }
}
