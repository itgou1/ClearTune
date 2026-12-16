package com.cleartune.app.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GenrePolicyTest {
    @Test
    fun cardsCountMatchingLocalSongsAndPutOtherLast() {
        val summaries = genreSummaries(
            listOf("流行", "BlUeGrAsS", "无本地歌曲"),
            sequenceOf("Other", "其他", "Other", "Pop", "流行", "bluegrass", "106212_10497", null),
            java.util.Locale.CHINA,
        )
        assertEquals(
            listOf(GenreSummary("流行", 2), GenreSummary("BlUeGrAsS", 1), GenreSummary("其他", 3)),
            summaries,
        )
    }

    @Test
    fun hidesIdentifierShapedMetadata() {
        assertNull(normalizeGenreLabel("106212_10497"))
        assertNull(normalizeGenreLabel("4154790_420001"))
        assertNull(normalizeGenreLabel("e"))
    }

    @Test
    fun mergesKnownAliasesIntoStableChineseLabels() {
        assertEquals(
            listOf("流行", "华语流行", "蓝调"),
            normalizeGenreLabels(
                listOf("Pop", "流行", "华语流行音乐 【Chinese Pop Music】", "Blues"),
            ),
        )
        assertTrue(genreLabelsMatch("Pop", "流行"))
        assertFalse(genreLabelsMatch("Pop", "摇滚"))
    }
}
