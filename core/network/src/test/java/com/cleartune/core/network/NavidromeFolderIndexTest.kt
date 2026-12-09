package com.cleartune.core.network

import com.cleartune.core.model.ServerCredentials
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class NavidromeFolderIndexTest {
    @Test fun scansPagesOnceWithNativeTokenAndUsesActualPaths() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        var logins = 0
        val queries = mutableListOf<String>()
        server.createContext("/nd/") { request ->
            val body = when (request.requestURI.path) {
                "/nd/auth/login" -> { logins++; """{"token":"test"}""" }
                else -> {
                    queries += request.requestURI.query
                    val offset = Regex("_start=([0-9]+)").find(queries.last())!!.groupValues[1].toInt()
                    if (request.requestHeaders.getFirst("x-nd-authorization") != "Bearer test") {
                        request.sendResponseHeaders(403,-1); request.close(); return@createContext
                    }
                    when (offset) {
                        0 -> """[{"id":"1","path":"/data/music/现场/a.flac","libraryPath":"/data/music","libraryId":3}]"""
                        1 -> """[{"id":"2","path":"游戏/b.flac","libraryId":4},{"id":"3","missing":true}]"""
                        else -> "[]"
                    }
                }
            }.toByteArray()
            request.sendResponseHeaders(200,body.size.toLong())
            request.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val client = NavidromeFileClient(ServerCredentials("http://127.0.0.1:${server.address.port}/nd", "u", "p", true))
            assertEquals(listOf(NavidromeSongPath("1","3","现场/a.flac"), NavidromeSongPath("2","4","游戏/b.flac")),
                client.libraryPaths(setOf("3","4")))
            assertEquals(1,logins)
            assertEquals(3,queries.size)
        } finally { server.stop(0) }
    }

    @Test fun relativePathsRespectComponentBoundaries() {
        assertEquals("Jazz/a.flac", navidromeRelativePath("D:\\Music\\Jazz\\a.flac", "D:\\Music"))
        assertEquals("a.flac", navidromeRelativePath("/a.flac", "/"))
        assertEquals("a.flac", navidromeRelativePath("./a.flac", ""))
        assertTrue(runCatching { navidromeRelativePath("/music2/a.flac","/music") }.isFailure)
        assertTrue(runCatching { navidromeRelativePath("../a.flac","") }.isFailure)
    }
}
