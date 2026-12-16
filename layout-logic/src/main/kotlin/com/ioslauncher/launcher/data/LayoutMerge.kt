package com.ioslauncher.launcher.data

import java.util.Locale

/**
 * Turns a saved package-name layout into the home, dock and folders the
 * launcher shows, and folds a freshly scanned app list into an arrangement
 * the user already has on screen.
 *
 * Package order is the whole contract: icons are resolved by the caller.
 */
object LayoutMerge {
    private val dockTokens = listOf(
        "dialer", "phone", "messaging", "messages", "mms",
        "chrome", "browser", "vanadium", "firefox", "camera", "gallery"
    )

    fun apply(installedInOrder: List<String>, saved: SavedLayout?): ArrangedHome {
        if (saved == null) {
            return withDefaultDock(installedInOrder, emptyList(), emptyList())
        }
        val present = installedInOrder.toSet()
        val used = mutableSetOf<String>()
        val dock = mutableListOf<String>()
        saved.dock.forEach { pkg ->
            if (pkg in present && used.add(pkg)) dock.add(pkg)
        }
        val home = mutableListOf<String>()
        saved.appOrder.forEach { pkg ->
            if (pkg in present && used.add(pkg)) home.add(pkg)
        }
        val folders = mutableListOf<SavedFolder>()
        saved.folders.forEach { folder ->
            val apps = folder.apps.filter { it in present && used.add(it) }
            if (apps.size >= 2) {
                folders.add(folder.copy(apps = apps))
            } else {
                home.addAll(apps)
            }
        }
        installedInOrder.forEach { pkg ->
            if (used.add(pkg)) home.add(pkg)
        }
        val folderPackages = folders.flatMap { it.apps }.toSet()
        home.removeAll { it in folderPackages }
        return withDefaultDock(home, dock, folders)
    }

    fun merge(current: ArrangedHome, installedInOrder: List<String>): ArrangedHome {
        val present = installedInOrder.toSet()
        val dockPackages = current.dock.toSet()
        val newOrder = current.home
            .filter { it !in dockPackages && it in present }
            .toMutableList()
        installedInOrder.forEach { pkg ->
            if (pkg !in dockPackages && newOrder.none { it == pkg }) {
                newOrder.add(pkg)
            }
        }
        val dock = current.dock.filter { it in present }.toMutableList()
        val folders = mutableListOf<SavedFolder>()
        current.folders.forEach { folder ->
            val apps = folder.apps.filter { it in present }
            if (apps.size >= 2) {
                folders.add(folder.copy(apps = apps))
            } else {
                // The scan above already appends installed apps that are not on
                // the home list, including apps that only lived in this folder.
                // Add a dissolved app only when it is not already there.
                apps.forEach { pkg ->
                    if (newOrder.none { it == pkg }) newOrder.add(pkg)
                }
            }
        }
        val folderPackages = folders.flatMap { it.apps }.toSet()
        val dockNow = dock.toSet()
        val home = newOrder.filter { it !in folderPackages && it !in dockNow }
        return withDefaultDock(home, dock, folders)
    }

    private fun withDefaultDock(
        home: List<String>,
        dock: List<String>,
        folders: List<SavedFolder>
    ): ArrangedHome {
        if (dock.isNotEmpty()) return ArrangedHome(home, dock, folders)
        val (filledDock, remaining) = defaultDock(home)
        return ArrangedHome(remaining, filledDock, folders)
    }

    /** Up to four dock icons, preferring phone, messages, browser and camera. */
    fun defaultDock(home: List<String>): Pair<List<String>, List<String>> {
        val chosen = mutableListOf<String>()
        dockTokens.forEach { token ->
            if (chosen.size >= 4) return@forEach
            home.firstOrNull { pkg ->
                chosen.none { it == pkg } &&
                    pkg.lowercase(Locale.getDefault()).contains(token)
            }?.let { chosen.add(it) }
        }
        home.forEach { pkg ->
            if (chosen.size < 4 && chosen.none { it == pkg }) chosen.add(pkg)
        }
        val chosenSet = chosen.toSet()
        return chosen to home.filter { it !in chosenSet }
    }
}
