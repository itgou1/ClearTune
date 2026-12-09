package com.cleartune.app.library

import com.cleartune.core.database.*
import com.cleartune.core.model.Song
import org.junit.Assert.*
import org.junit.Test

class LocalFolderTreeTest {
    private fun lib(id: String, vararg pairs: Pair<String, String>) = IndexedLibrary(
        FolderLibraryEntity(id, "音乐库$id"), pairs.map { FolderPathEntity(it.first, id, it.second) })
    private val first = lib("1", "a" to "原声带/02.flac", "b" to "原声带/电影/01.flac",
        "c" to "原声带/游戏/01.flac", "d" to "原声带2/03.flac", "e" to "根目录.flac",
        "uncached" to "无对应歌曲/01.flac")
    private val second = lib("2", "f" to "原声带/01.flac")
    private val songs = ('a'..'f').map { Song(it.toString(), "同名歌曲") }

    @Test fun libraryBoundariesDirectSongsAndSubtreeQueues() {
        val tree = LocalFolderTree(listOf(first, second), songs)
        assertEquals(listOf(5, 1), tree.page(null).folders.map { it.count })
        val root = tree.page(FolderLocation("1"))
        assertTrue(root.canGoBack)
        assertEquals(listOf("e"), root.songs.map { it.id })
        val page = tree.page(root.folders.first().location)
        assertEquals(listOf("a"), page.songs.map { it.id })
        assertEquals(setOf("b","c","a"), page.subtree.map { it.id }.toSet())
        assertEquals(2, page.folders.size)
        assertEquals(1, tree.page(FolderLocation("2", "原声带")).subtree.size)
    }

    @Test fun singleRootIsAutomaticAndRemovedDirectoryReturnsToSurvivingParent() {
        val tree = LocalFolderTree(listOf(first), songs)
        assertEquals("音乐库1", tree.page(null).name)
        assertFalse(tree.page(null).canGoBack)
        assertEquals("原声带", tree.page(FolderLocation("1", "原声带/已删除")).name)
        assertTrue(tree.page(FolderLocation("1","原声带")).canGoBack)
    }
}
