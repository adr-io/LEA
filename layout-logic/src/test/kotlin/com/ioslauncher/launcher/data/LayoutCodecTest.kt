package com.ioslauncher.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutCodecTest {
    @Test
    fun roundTripKeepsPackagesAndFolders() {
        val layout = SavedLayout(
            appOrder = listOf("com.example.maps", "com.example.mail"),
            dock = listOf("com.android.dialer"),
            folders = listOf(
                SavedFolder("folder-1", "Work", listOf("com.example.docs", "com.example.chat"))
            )
        )
        val parsed = LayoutCodec.parse(LayoutCodec.toJson(layout))
        assertEquals(layout, parsed)
    }

    @Test
    fun unrelatedObjectIsRejected() {
        assertRejected("""{"a":1}""")
    }

    @Test
    fun emptyObjectIsRejected() {
        assertRejected("{}")
    }

    @Test
    fun arrayRootIsRejected() {
        assertRejected("[1,2,3]")
    }

    @Test
    fun wrongVersionIsRejected() {
        assertRejected("""{"version":2,"apps":[],"dock":[],"folders":[]}""")
    }

    @Test
    fun stringVersionIsRejected() {
        assertRejected("""{"version":"1","apps":[]}""")
    }

    @Test
    fun nonStringPackagesAreRejected() {
        assertRejected("""{"version":1,"apps":[1]}""")
    }

    @Test
    fun malformedFolderIsRejected() {
        assertRejected("""{"version":1,"folders":[{"id":1,"name":"X","apps":[]}]}""")
    }

    @Test
    fun explicitEmptyLayoutIsAccepted() {
        val parsed = LayoutCodec.parse("""{"version":1,"apps":[],"dock":[],"folders":[]}""")
        assertEquals(SavedLayout(), parsed)
    }

    @Test
    fun placeholderNamesAreRecognized() {
        assertTrue(FolderNames.isPlaceholder("  Ordner "))
        assertTrue(FolderNames.isPlaceholder("Untitled"))
        assertFalse(FolderNames.isPlaceholder("Work"))
    }

    private fun assertRejected(json: String) {
        try {
            LayoutCodec.parse(json)
            throw AssertionError("expected rejection of $json")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.isNotBlank() == true)
        }
    }
}
