package com.example.ui.viewmodel

/**
 * Represents an individual launchable activity on the device for fast search indexing.
 * Memory-efficient: stores only lightweight metadata strings to prevent holding large
 * graphic Drawables or Bitmaps in the JVM/native heap.
 */
data class AppActivitySearchItem(
    val label: String,
    val packageName: String,
    val className: String,
    val appName: String
)
