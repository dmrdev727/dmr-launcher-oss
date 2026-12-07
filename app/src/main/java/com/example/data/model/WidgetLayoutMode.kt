package com.example.data.model

/**
 * Defines supported Home Screen AppWidget container layouts and their capacity rules.
 */
enum class WidgetLayoutMode(
    val key: String,
    val maxVisibleSlots: Int
) {
    SINGLE("SINGLE", 1),
    CAROUSEL("CAROUSEL", 8),
    STACKED("STACKED", 4),
    SIDE_BY_SIDE("SIDE_BY_SIDE", 2),
    GRID_2X2("GRID_2X2", 4),
    GRID_1_PLUS_2("GRID_1_PLUS_2", 3);

    val forcesSwipeIsolation: Boolean
        get() = this == CAROUSEL

    val maxManagedWidgets: Int
        get() = maxOf(8, maxVisibleSlots)

    companion object {
        fun fromKey(raw: String?): WidgetLayoutMode {
            if (raw.isNullOrBlank()) return SINGLE
            return entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: SINGLE
        }
    }
}
