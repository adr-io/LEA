package com.ioslauncher.launcher.data

/** Layout as it is stored on disk: only package names, never serialized drawables. */
data class SavedFolder(val id: String, val name: String, val apps: List<String>)

data class SavedLayout(
    val appOrder: List<String> = emptyList(),
    val dock: List<String> = emptyList(),
    val folders: List<SavedFolder> = emptyList()
)

/** Package-name view of the home screen after a saved layout is applied or merged. */
data class ArrangedHome(
    val home: List<String> = emptyList(),
    val dock: List<String> = emptyList(),
    val folders: List<SavedFolder> = emptyList()
)
