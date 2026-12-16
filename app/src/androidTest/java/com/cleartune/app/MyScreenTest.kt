package com.cleartune.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewModelScope
import androidx.test.platform.app.InstrumentationRegistry
import com.cleartune.app.library.MusicViewModel
import com.cleartune.core.datastore.AppPreferences
import com.cleartune.core.designsystem.ClearTuneTheme
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MyScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun favoritesStayOnRightAndSharesCollapseWhenLastLinkIsRemoved() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        BatchPlaylistRepositoryTest.Fixture().use { fixture ->
            val model = ui.runOnIdle {
                MusicViewModel(fixture.repository, AppPreferences(context), fixture.session, context)
            }
            var links by mutableIntStateOf(2)
            val opened = mutableListOf<String>()
            try {
                ui.setContent {
                    ClearTuneTheme {
                        MyScreen(
                            profile = fixture.session.profile, playlists = emptyList(), viewModel = model,
                            likedCount = 3, offlineCount = 3, downloadCount = 2, shareCount = links,
                            isConnecting = false, connectionError = null,
                            onFavorites = { opened += "favorites" }, onListeningProfile = { opened += "profile" },
                            onDownloads = { opened += "downloads" }, onMyShares = { opened += "shares" },
                            onPlaylist = {}, onCreatePlaylist = {}, onSettings = {},
                        )
                    }
                }
                fun bounds(text: String) = ui.onNodeWithText(text).fetchSemanticsNode().boundsInRoot
                val profile = context.getString(R.string.listening_profile)
                val favorites = context.getString(R.string.favorites)
                assertTrue(bounds(profile).right <= bounds(favorites).left)
                val downloads = context.getString(R.string.my_downloads)
                val shares = context.getString(R.string.my_shares)
                val playlists = context.getString(R.string.playlists)
                assertTrue(bounds(downloads).bottom <= bounds(shares).top)
                val playlistTopWithShares = bounds(playlists).top
                assertTrue(bounds(shares).bottom <= playlistTopWithShares)
                ui.onNodeWithText("2 条分享链接").assertIsDisplayed()
                for (entry in listOf(profile, favorites, downloads, shares)) {
                    ui.onNodeWithText(entry).performClick()
                }
                ui.runOnIdle {
                    assertEquals(listOf("profile", "favorites", "downloads", "shares"), opened)
                    links = 0
                }
                ui.onNodeWithText(shares).assertDoesNotExist()
                ui.onNodeWithText(downloads).assertIsDisplayed()
                assertTrue(bounds(playlists).top < playlistTopWithShares)
                ui.onNodeWithText(context.getString(R.string.empty_playlists)).assertIsDisplayed()
            } finally {
                ui.runOnIdle { model.viewModelScope.cancel() }
            }
        }
    }
}
