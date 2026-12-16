package com.ioslauncher.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LayoutMergeTest {
    private val installed = listOf(
        "com.android.dialer",
        "com.google.android.apps.messaging",
        "com.android.chrome",
        "com.android.camera",
        "org.mozilla.firefox",
        "com.example.notes"
    )

    @Test
    fun missingLayoutBuildsDefaultDockAndKeepsTheRest() {
        val arranged = LayoutMerge.apply(installed, null)
        assertEquals(
            listOf(
                "com.android.dialer",
                "com.google.android.apps.messaging",
                "com.android.chrome",
                "org.mozilla.firefox"
            ),
            arranged.dock
        )
        assertEquals(listOf("com.android.camera", "com.example.notes"), arranged.home)
        assertEquals(emptyList<SavedFolder>(), arranged.folders)
    }

    @Test
    fun savedLayoutDropsMissingPackagesAndAppendsNewOnes() {
        val saved = SavedLayout(
            appOrder = listOf("com.example.notes", "com.example.gone", "org.mozilla.firefox"),
            dock = listOf("com.android.chrome", "com.example.missing"),
            folders = listOf(
                SavedFolder(
                    "f1",
                    "Work",
                    listOf("com.android.dialer", "com.google.android.apps.messaging", "com.example.gone")
                )
            )
        )
        val arranged = LayoutMerge.apply(installed, saved)
        assertEquals(listOf("com.android.chrome"), arranged.dock)
        assertEquals(
            listOf("com.example.notes", "org.mozilla.firefox", "com.android.camera"),
            arranged.home
        )
        assertEquals(
            listOf(
                SavedFolder(
                    "f1",
                    "Work",
                    listOf("com.android.dialer", "com.google.android.apps.messaging")
                )
            ),
            arranged.folders
        )
    }

    @Test
    fun singletonFolderDissolvesOntoTheHomeList() {
        val saved = SavedLayout(
            appOrder = listOf("com.example.notes"),
            dock = listOf("com.android.chrome"),
            folders = listOf(SavedFolder("f1", "Work", listOf("com.android.camera", "com.example.gone")))
        )
        val arranged = LayoutMerge.apply(installed, saved)
        assertEquals(
            listOf(
                "com.example.notes",
                "com.android.camera",
                "com.android.dialer",
                "com.google.android.apps.messaging",
                "org.mozilla.firefox"
            ),
            arranged.home
        )
        assertEquals(emptyList<SavedFolder>(), arranged.folders)
    }

    @Test
    fun mergeKeepsOrderDropsUninstalledAndAppendsNewApps() {
        val current = ArrangedHome(
            home = listOf("com.example.notes", "com.example.gone"),
            dock = listOf("com.android.chrome"),
            folders = listOf(
                SavedFolder("f1", "Work", listOf("com.android.dialer", "org.mozilla.firefox"))
            )
        )
        val fresh = listOf(
            "com.android.dialer",
            "com.android.chrome",
            "com.android.camera",
            "org.mozilla.firefox",
            "com.example.notes",
            "com.example.newapp"
        )
        val arranged = LayoutMerge.merge(current, fresh)
        assertEquals(listOf("com.android.chrome"), arranged.dock)
        assertEquals(listOf("com.example.notes", "com.android.camera", "com.example.newapp"), arranged.home)
        assertEquals(
            listOf(SavedFolder("f1", "Work", listOf("com.android.dialer", "org.mozilla.firefox"))),
            arranged.folders
        )
    }

    @Test
    fun mergeDissolvesAFolderThatDropsBelowTwoApps() {
        val current = ArrangedHome(
            home = listOf("com.example.notes"),
            dock = listOf("com.android.chrome"),
            folders = listOf(SavedFolder("f1", "Work", listOf("com.android.dialer", "com.example.gone")))
        )
        val arranged = LayoutMerge.merge(
            current,
            listOf("com.android.dialer", "com.android.chrome", "com.example.notes")
        )
        assertEquals(listOf("com.example.notes", "com.android.dialer"), arranged.home)
        assertEquals(emptyList<SavedFolder>(), arranged.folders)
    }

    @Test
    fun emptyDockAfterUninstallRebuildsTheDefaultDock() {
        val current = ArrangedHome(
            home = listOf("com.example.notes", "org.mozilla.firefox"),
            dock = listOf("com.example.gone"),
            folders = emptyList()
        )
        val arranged = LayoutMerge.merge(
            current,
            listOf("com.android.dialer", "com.example.notes", "org.mozilla.firefox", "com.android.camera")
        )
        assertEquals(
            listOf("com.android.dialer", "org.mozilla.firefox", "com.android.camera", "com.example.notes"),
            arranged.dock
        )
        assertEquals(emptyList<String>(), arranged.home)
    }
}
