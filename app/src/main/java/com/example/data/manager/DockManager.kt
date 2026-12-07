package com.example.data.manager

import com.example.data.model.DockSlotContent
import com.example.data.model.DockSlotEntity
import com.example.data.model.FolderEntity
import com.example.data.model.FolderItemEntity
import com.example.data.model.LauncherSettings
import com.example.data.model.LauncherShortcut
import com.example.data.model.PinnedShortcutEntity
import com.example.data.model.WebsiteShortcutEntity
import com.example.data.repository.LauncherRepository

/**
 * Handles dock slots resolution, creation, item placement, and folder operations.
 */
class DockManager(
    private val repository: LauncherRepository
) {

    fun resolveDockSlots(
        slots: List<DockSlotEntity>,
        apps: List<LauncherShortcut.App>,
        webShortcuts: List<WebsiteShortcutEntity>,
        folders: List<FolderEntity>,
        folderItems: List<FolderItemEntity>,
        settings: LauncherSettings,
        desatKeys: Set<String>,
        pinnedShortcuts: List<PinnedShortcutEntity> = emptyList()
    ): List<DockSlotContent> {
        val maxSlots = settings.dockRowCount * settings.dockSlotCount
        val appById = apps.associateBy { it.id }
        val appByPkg = apps.groupBy { it.packageName }
        fun resolveApp(targetId: String): LauncherShortcut.App? =
            appById[targetId] ?: appByPkg[targetId]?.firstOrNull()
        val webMap = webShortcuts.associateBy { it.id }
        val pinnedMap = pinnedShortcuts.associateBy { it.id }
        val folderMap = folders.associateBy { it.id }

        return (0 until maxSlots).map { slotIndex ->
            val slotEntity = slots.find { it.slotIndex == slotIndex }
            if (slotEntity == null || slotEntity.itemType == "EMPTY") {
                DockSlotContent.Empty
            } else {
                when (slotEntity.itemType) {
                    "APP" -> {
                        val app = resolveApp(slotEntity.targetId)
                        if (app != null) {
                            DockSlotContent.SingleShortcut(
                                app.copy(isDesaturated = desatKeys.contains(app.id) || desatKeys.contains(app.packageName))
                            )
                        } else DockSlotContent.Empty
                    }
                    "WEBSITE" -> {
                        val webId = slotEntity.targetId.toLongOrNull()
                        val web = if (webId != null) webMap[webId] else null
                        if (web != null) {
                            val key = "web_${web.id}"
                            DockSlotContent.SingleShortcut(
                                LauncherShortcut.WebShortcut(
                                    id = key,
                                    label = web.title,
                                    webId = web.id,
                                    url = web.url,
                                    iconColorHex = web.iconColorHex,
                                    isDesaturated = desatKeys.contains(key)
                                )
                            )
                        } else DockSlotContent.Empty
                    }
                    "PINNED_SHORTCUT" -> {
                        val pId = slotEntity.targetId.toLongOrNull()
                        val p = if (pId != null) pinnedMap[pId] else null
                        if (p != null) {
                            val key = "pinned_${p.id}"
                            DockSlotContent.SingleShortcut(
                                LauncherShortcut.Pinned(
                                    id = key,
                                    label = p.label,
                                    pinnedId = p.id,
                                    shortcutId = p.shortcutId,
                                    packageName = p.packageName,
                                    appName = p.appName,
                                    iconPath = p.iconPath,
                                    folderId = p.folderId,
                                    isHidden = p.isHidden,
                                    isDesaturated = desatKeys.contains(key),
                                    categoryId = p.categoryId
                                )
                            )
                        } else DockSlotContent.Empty
                    }
                    "FOLDER" -> {
                        val folderId = slotEntity.targetId.toLongOrNull() ?: -1L
                        val folder = folderMap[folderId]
                        if (folder != null) {
                            val itemsInFolder = folderItems.filter { it.folderId == folderId }
                            val resolvedItems = itemsInFolder.mapNotNull { item ->
                                when (item.itemType) {
                                    "APP" -> resolveApp(item.targetId)?.let {
                                        it.copy(isDesaturated = desatKeys.contains(it.id) || desatKeys.contains(it.packageName))
                                    }
                                    "PINNED_SHORTCUT" -> {
                                        val pId = item.targetId.toLongOrNull() ?: -1L
                                        val p = pinnedMap[pId]
                                        if (p != null) {
                                            val key = "pinned_${p.id}"
                                            LauncherShortcut.Pinned(
                                                id = key,
                                                label = p.label,
                                                pinnedId = p.id,
                                                shortcutId = p.shortcutId,
                                                packageName = p.packageName,
                                                appName = p.appName,
                                                iconPath = p.iconPath,
                                                folderId = p.folderId,
                                                isHidden = p.isHidden,
                                                isDesaturated = desatKeys.contains(key),
                                                categoryId = p.categoryId
                                            )
                                        } else null
                                    }
                                    else -> {
                                        val wId = item.targetId.toLongOrNull() ?: -1L
                                        val w = webMap[wId]
                                        if (w != null) {
                                            val key = "web_${w.id}"
                                            LauncherShortcut.WebShortcut(
                                                id = key,
                                                label = w.title,
                                                webId = w.id,
                                                url = w.url,
                                                iconColorHex = w.iconColorHex,
                                                isDesaturated = desatKeys.contains(key)
                                            )
                                        } else null
                                    }
                                }
                            }
                            DockSlotContent.Folder(
                                folderId = folder.id,
                                name = folder.name,
                                items = resolvedItems
                            )
                        } else DockSlotContent.Empty
                    }
                    else -> DockSlotContent.Empty
                }
            }
        }
    }

    suspend fun createFolderInDockSlot(slotIndex: Int, folderName: String, initialShortcut: LauncherShortcut?) {
        if (initialShortcut == null) {
            repository.createFolderWithItems(
                folderName = folderName.ifBlank { "Folder" },
                dockSlotIndex = slotIndex,
                item1Type = "APP",
                item1Target = "",
                item2Type = "APP",
                item2Target = ""
            )
        } else {
            val itemType = when (initialShortcut) {
                is LauncherShortcut.App -> "APP"
                is LauncherShortcut.WebShortcut -> "WEBSITE"
                is LauncherShortcut.Pinned -> "PINNED_SHORTCUT"
            }
            val itemTarget = when (initialShortcut) {
                is LauncherShortcut.App -> initialShortcut.id
                is LauncherShortcut.WebShortcut -> initialShortcut.webId.toString()
                is LauncherShortcut.Pinned -> initialShortcut.pinnedId.toString()
            }
            repository.createFolderWithItems(
                folderName = folderName.ifBlank { "Folder" },
                dockSlotIndex = slotIndex,
                item1Type = itemType,
                item1Target = itemTarget,
                item2Type = "",
                item2Target = ""
            )
        }
    }

    suspend fun addItemToDock(slotIndex: Int, shortcut: LauncherShortcut, currentSlots: List<DockSlotContent>) {
        when (shortcut) {
            is LauncherShortcut.App -> {
                val currentSlot = currentSlots.getOrNull(slotIndex)
                if (currentSlot is DockSlotContent.SingleShortcut) {
                    val existing = currentSlot.shortcut
                    val exType = if (existing is LauncherShortcut.App) "APP" else "WEBSITE"
                    val exTarget = if (existing is LauncherShortcut.App) existing.id else (existing as LauncherShortcut.WebShortcut).webId.toString()

                    val newType = "APP"
                    val newTarget = shortcut.id

                    repository.createFolderWithItems("Folder", slotIndex, exType, exTarget, newType, newTarget)
                } else if (currentSlot is DockSlotContent.Folder) {
                    repository.addItemToFolder(currentSlot.folderId, "APP", shortcut.id)
                } else {
                    repository.setDockSlot(slotIndex, "APP", shortcut.id)
                }
            }
            is LauncherShortcut.WebShortcut -> {
                repository.setDockSlot(slotIndex, "WEBSITE", shortcut.webId.toString())
            }
            is LauncherShortcut.Pinned -> {
                val currentSlot = currentSlots.getOrNull(slotIndex)
                if (currentSlot is DockSlotContent.SingleShortcut) {
                    val existing = currentSlot.shortcut
                    val exType = when (existing) {
                        is LauncherShortcut.App -> "APP"
                        is LauncherShortcut.WebShortcut -> "WEBSITE"
                        is LauncherShortcut.Pinned -> "PINNED_SHORTCUT"
                    }
                    val exTarget = when (existing) {
                        is LauncherShortcut.App -> existing.id
                        is LauncherShortcut.WebShortcut -> existing.webId.toString()
                        is LauncherShortcut.Pinned -> existing.pinnedId.toString()
                    }
                    repository.createFolderWithItems("Folder", slotIndex, exType, exTarget, "PINNED_SHORTCUT", shortcut.pinnedId.toString())
                } else if (currentSlot is DockSlotContent.Folder) {
                    repository.addItemToFolder(currentSlot.folderId, "PINNED_SHORTCUT", shortcut.pinnedId.toString())
                } else {
                    repository.setDockSlot(slotIndex, "PINNED_SHORTCUT", shortcut.pinnedId.toString())
                }
            }
        }
    }

    suspend fun removeDockSlot(slotIndex: Int) {
        repository.clearDockSlot(slotIndex)
    }

    suspend fun removeFolderItem(folderId: Long, shortcut: LauncherShortcut) {
        repository.removeFolderItemByShortcut(folderId, shortcut)
    }

    suspend fun renameFolder(folderId: Long, newName: String) {
        repository.renameFolder(folderId, newName)
    }

    suspend fun reorderFolderItems(folderId: Long, newOrder: List<LauncherShortcut>) {
        repository.reorderFolderItems(folderId, newOrder)
    }

    suspend fun addShortcutToFolder(folderId: Long, shortcut: LauncherShortcut) {
        val (itemType, itemTarget) = when (shortcut) {
            is LauncherShortcut.App -> "APP" to shortcut.id
            is LauncherShortcut.WebShortcut -> "WEBSITE" to shortcut.webId.toString()
            is LauncherShortcut.Pinned -> "PINNED_SHORTCUT" to shortcut.pinnedId.toString()
        }
        repository.addItemToFolder(folderId, itemType, itemTarget)
    }
}
