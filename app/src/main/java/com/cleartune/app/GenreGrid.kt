package com.cleartune.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale as ComposeLocale
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cleartune.app.library.GenreSummary
import com.cleartune.app.library.genreSummaries
import com.cleartune.core.model.Song
import java.util.Locale

@Composable
internal fun GenreGrid(labels: List<String>, songs: List<Song>, onGenre: (String) -> Unit) {
    val locale = Locale.forLanguageTag(ComposeLocale.current.toLanguageTag())
    val genres = remember(labels, songs, locale) {
        genreSummaries(labels, songs.asSequence().map(Song::genre), locale)
    }
    if (genres.isEmpty()) {
        ClearTuneEmptyState(
            title = stringResource(R.string.empty_genres_title),
            description = stringResource(R.string.empty_genres_hint),
            icon = Icons.Rounded.MusicNote,
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(genres, key = { it.name }) { genre ->
            GenreCard(genre, onClick = { onGenre(genre.name) })
        }
    }
}

@Composable
private fun GenreCard(genre: GenreSummary, onClick: () -> Unit) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val ink = if (dark) Color.White else Color(0xFF282442)
    val shade = if (dark) Color(0xFF161427) else Color.White
    val veil = remember(dark) {
        Brush.horizontalGradient(
            0f to shade.copy(alpha = if (dark) 0.89f else 0.48f),
            0.64f to shade.copy(alpha = if (dark) 0.78f else 0.28f),
            1f to shade.copy(alpha = if (dark) 0.22f else 0f),
        )
    }
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp)) {
        Box {
            Spacer(Modifier.fillMaxWidth().aspectRatio(1.5f))
            Image(
                painter = painterResource(genreArtwork(genre.name)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(Modifier.matchParentSize().background(veil))
            Column(Modifier.fillMaxWidth(0.79f).padding(start = 14.dp, top = 15.dp, bottom = 14.dp)) {
                Text(
                    genre.name,
                    color = ink,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 20.sp,
                        lineHeight = 25.sp,
                        lineBreak = LineBreak.Heading,
                    ),
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    stringResource(R.string.song_count_compact, genre.count),
                    color = ink.copy(alpha = 0.86f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

private fun genreArtwork(name: String): Int = when (val key = name.lowercase(Locale.ROOT)) {
    "流行" -> R.drawable.genre_pop
    "蓝调", "摇滚" -> R.drawable.genre_blues
    "华语流行", "mandopop" -> R.drawable.genre_mandopop
    "民谣", "乡村与民谣", "乡村", "country" -> R.drawable.genre_folk
    "电影原声与器乐配乐", "电影原声", "原声", "soundtrack", "film score" -> R.drawable.genre_soundtrack
    "金属", "重金属", "metal", "heavy metal" -> R.drawable.genre_metal
    "其他" -> R.drawable.genre_vinyl
    else -> if (key.hashCode() and 1 == 0) R.drawable.genre_vinyl else R.drawable.genre_vinyl_mint
}
