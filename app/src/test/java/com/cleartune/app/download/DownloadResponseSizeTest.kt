package com.cleartune.app.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DownloadResponseSizeTest {
    @Test fun rangeEndAndSongEndCanDiffer() {
        assertEquals(DownloadResponseSize(200, 1000), downloadResponseSize(206, 100, 100, "bytes 100-199/1000", null))
        assertEquals(DownloadResponseSize(200, 1000), downloadResponseSize(206, 100, -1, "bytes 100-199/*", 1000))
    }

    @Test fun rangeMustMatchLocalPrefixBodyAndOriginalLength() {
        for (header in listOf("bytes 0-99/1000", "bytes 100-200/1000", "bytes 100-199/200", "bytes 100-99/1000", null)) {
            assertThrows(IllegalArgumentException::class.java) { downloadResponseSize(206, 100, 100, header, 1000) }
        }
        assertThrows(IllegalArgumentException::class.java) { downloadResponseSize(206, 0, 100, "bytes 0-99/*", null) }
    }

    @Test fun fullResponseRetainsKnownSongSizeWithoutContentLength() {
        assertEquals(DownloadResponseSize(1000, 1000), downloadResponseSize(200, 0, -1, null, 1000))
        assertThrows(IllegalArgumentException::class.java) { downloadResponseSize(200, 0, 200, null, 1000) }
    }
}
