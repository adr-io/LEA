package com.ioslauncher.launcher.data

/**
 * Older versions persisted the German or English placeholder as the real
 * folder name. Treat these as untitled so the label follows the UI language,
 * while user-chosen names stay untouched.
 */
object FolderNames {
    private val placeholders = setOf("", "Untitled", "Unbenannt", "Ordner", "Folder")

    fun isPlaceholder(raw: String): Boolean = raw.trim() in placeholders
}
