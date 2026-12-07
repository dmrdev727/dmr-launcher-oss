package com.example.data.manager

import com.example.data.model.AppCategoryEntity
import com.example.data.model.LauncherSettings
import com.example.data.repository.LauncherRepository

/**
 * Handles Category CRUD operations and Uncategorised tab positioning logic.
 */
class CategoryManager(
    private val repository: LauncherRepository
) {
    companion object {
        const val UNCATEGORISED_CATEGORY_ID = -1L
        const val UNCATEGORISED_CATEGORY_NAME = "Uncategorised"

        /**
         * Resolves the user-facing category name. For the built-in Uncategorised entity
         * ([UNCATEGORISED_CATEGORY_ID]), honours any custom rename stored on either the
         * entity or [LauncherSettings], falling back to the localised default label when unset.
         */
        fun resolveDisplayName(
            category: AppCategoryEntity,
            settings: LauncherSettings,
            defaultUncategorisedLabel: String
        ): String {
            if (category.id != UNCATEGORISED_CATEGORY_ID) {
                return category.name
            }
            return category.name.trim()
                .takeIf { it.isNotEmpty() && it != UNCATEGORISED_CATEGORY_NAME }
                ?: settings.uncategorisedCategoryName.trim()
                    .takeIf { it.isNotEmpty() && it != UNCATEGORISED_CATEGORY_NAME }
                ?: defaultUncategorisedLabel
        }
    }

    suspend fun addCategory(name: String, currentMaxOrder: Int, assignTargetKey: String? = null) {
        val catId = repository.addCategoryWithOrder(name, currentMaxOrder + 1)
        if (!assignTargetKey.isNullOrBlank()) {
            if (assignTargetKey.startsWith("pinned_")) {
                val pId = assignTargetKey.removePrefix("pinned_").toLongOrNull()
                if (pId != null) {
                    repository.setPinnedShortcutCategory(pId, catId)
                }
            }
            repository.setCategoryMapping(assignTargetKey, catId)
        }
    }

    suspend fun renameCategory(id: Long, newName: String) {
        if (id == UNCATEGORISED_CATEGORY_ID) {
            val safeName = newName.trim().ifBlank { UNCATEGORISED_CATEGORY_NAME }
            repository.updateSettings { it.copy(uncategorisedCategoryName = safeName) }
            return
        }
        repository.renameCategory(id, newName)
    }

    suspend fun deleteCategory(id: Long) {
        if (id == UNCATEGORISED_CATEGORY_ID) return
        repository.deleteCategory(id)
    }

    suspend fun setAppCategory(packageName: String, categoryId: Long?) {
        repository.setCategoryMapping(packageName, categoryId)
    }

    suspend fun setWebShortcutCategory(webId: Long, categoryId: Long?) {
        repository.setWebShortcutCategory(webId, categoryId)
    }

    suspend fun setPinnedShortcutCategory(pinnedId: Long, categoryId: Long?) {
        repository.setPinnedShortcutCategory(pinnedId, categoryId)
    }
}
