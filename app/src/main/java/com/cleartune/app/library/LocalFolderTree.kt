package com.cleartune.app.library

import com.cleartune.core.database.IndexedLibrary
import com.cleartune.core.model.Song

internal data class FolderLocation(val library: String, val directory: String = "") {
    fun parent() = if (directory.isEmpty()) null else copy(directory = directory.substringBeforeLast('/', ""))
}

internal data class LocalFolder(val location: FolderLocation, val name: String, val count: Int)

internal data class FolderPage(
    val location: FolderLocation?,
    val name: String?,
    val canGoBack: Boolean,
    val folders: List<LocalFolder>,
    val songs: List<Song>,
    val subtree: List<Song>,
)

/** Descendants of a directory occupy a contiguous range in the library's path-sorted queue. */
internal class LocalFolderTree(libraries: List<IndexedLibrary>, songs: List<Song>) {
    private class Node(val location: FolderLocation, val name: String, val start: Int) {
        val children = sortedMapOf<String, Node>()
        val direct = mutableListOf<Song>()
        var count = 0
        fun row() = LocalFolder(location, name, count)
    }

    private val nodes = mutableMapOf<FolderLocation, Node>()
    private val roots = mutableListOf<Node>()
    private val ordered = mutableListOf<Song>()

    init {
        val byId = songs.associateBy(Song::id)
        for ((library, paths) in libraries) {
            val root = Node(FolderLocation(library.id), library.name, ordered.size)
            nodes[root.location] = root
            roots += root
            for (entry in paths.sortedWith(compareBy({ it.path }, { it.songId }))) {
                val song = byId[entry.songId] ?: continue
                var node = root
                node.count++
                for (name in entry.path.split('/').dropLast(1)) {
                    val parent = node
                    node = parent.children.getOrPut(name) {
                        val directory = if (parent.location.directory.isEmpty()) name else parent.location.directory + "/" + name
                        val key = FolderLocation(library.id, directory)
                        Node(key, name, ordered.size).also { nodes[key] = it }
                    }
                    node.count++
                }
                node.direct += song
                ordered += song
            }
        }
    }

    fun page(requested: FolderLocation?): FolderPage {
        // A refresh can remove the open directory. Keep the nearest surviving ancestor.
        var location = requested
        while (location != null && location !in nodes) location = location.parent()
        val node = nodes[location] ?: roots.singleOrNull()
            ?: return FolderPage(null, null, false, roots.map { it.row() }, emptyList(), emptyList())
        return FolderPage(node.location, node.name, node.location.directory.isNotEmpty() || roots.size > 1,
            node.children.values.map { it.row() }, node.direct, ordered.subList(node.start, node.start + node.count))
    }
}
