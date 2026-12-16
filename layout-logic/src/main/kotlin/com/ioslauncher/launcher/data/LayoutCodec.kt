package com.ioslauncher.launcher.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Reads and writes the on-disk home layout.
 *
 * A document is a layout only when it declares version 1 and every present
 * collection has the expected shape. Unrelated JSON such as `{"a":1}` is
 * rejected so a clipboard restore cannot replace a saved arrangement with
 * an empty one.
 */
object LayoutCodec {
    const val VERSION = 1

    fun toJson(layout: SavedLayout): String {
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("apps", JSONArray(layout.appOrder))
        root.put("dock", JSONArray(layout.dock))
        val foldersJson = JSONArray()
        layout.folders.forEach { folder ->
            foldersJson.put(
                JSONObject().apply {
                    put("id", folder.id)
                    put("name", folder.name)
                    put("apps", JSONArray(folder.apps))
                }
            )
        }
        root.put("folders", foldersJson)
        return root.toString()
    }

    fun parse(json: String): SavedLayout {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) {
            throw IllegalArgumentException("Layout JSON must be an object")
        }
        val root = try {
            JSONObject(trimmed)
        } catch (e: Exception) {
            throw IllegalArgumentException("Layout JSON is not an object", e)
        }
        val version = root.opt("version")
        if (version !is Number || version.toInt() != VERSION) {
            throw IllegalArgumentException("Unsupported layout version")
        }
        return SavedLayout(
            appOrder = readPackages(root, "apps"),
            dock = readPackages(root, "dock"),
            folders = readFolders(root)
        )
    }

    private fun readPackages(root: JSONObject, name: String): List<String> {
        if (!root.has(name)) return emptyList()
        val array = root.optJSONArray(name)
            ?: throw IllegalArgumentException("$name must be an array of package names")
        return readStringArray(array, name)
    }

    private fun readStringArray(array: JSONArray, name: String): List<String> {
        val values = ArrayList<String>(array.length())
        for (i in 0 until array.length()) {
            val value = array.opt(i)
            if (value !is String || value.isBlank()) {
                throw IllegalArgumentException("$name must contain only package names")
            }
            values.add(value)
        }
        return values
    }

    private fun readFolders(root: JSONObject): List<SavedFolder> {
        if (!root.has("folders")) return emptyList()
        val array = root.optJSONArray("folders")
            ?: throw IllegalArgumentException("folders must be an array")
        val folders = ArrayList<SavedFolder>(array.length())
        for (i in 0 until array.length()) {
            val folder = array.optJSONObject(i)
                ?: throw IllegalArgumentException("folders must contain objects")
            val id = folder.opt("id")
            if (id !is String || id.isBlank()) {
                throw IllegalArgumentException("folder id must be a non-blank string")
            }
            val name = when (val raw = if (folder.has("name")) folder.opt("name") else "") {
                is String -> raw
                else -> throw IllegalArgumentException("folder name must be a string")
            }
            val apps = if (folder.has("apps")) {
                val appsArray = folder.optJSONArray("apps")
                    ?: throw IllegalArgumentException("folder apps must be an array")
                readStringArray(appsArray, "folder apps")
            } else {
                emptyList()
            }
            folders.add(SavedFolder(id = id, name = name, apps = apps))
        }
        return folders
    }
}
