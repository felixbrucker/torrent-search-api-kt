package com.felixbrucker.torrent_search_api

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TpbProviderTest {

    private val provider = TpbProvider()

    @Test
    fun `search ubuntu on TPB returns results`() = runTest {
        val result = provider.search("ubuntu")

        assertTrue("Search should be successful. Error: ${result.exceptionOrNull()?.message}", result.isSuccess)
        val searchResult = result.getOrThrow()

        assertTrue("Results should not be empty", searchResult.results.isNotEmpty())

        val firstItem = searchResult.results.first()
        assertTrue("Name should not be blank", firstItem.name.isNotBlank())
        assertTrue("Name should contain 'ubuntu' (case insensitive). Found: ${firstItem.name}",
            firstItem.name.contains("ubuntu", ignoreCase = true))
        assertNotNull("URI should not be null", firstItem.uri)
        assertTrue("URI should be a magnet link. Found: ${firstItem.uri}",
            firstItem.uri.toString().startsWith("magnet:"))
        assertTrue("Size should be positive. Found: ${firstItem.sizeInBytes}", firstItem.sizeInBytes > 0)
        assertTrue("Seeders should be non-negative. Found: ${firstItem.seeder}", firstItem.seeder >= 0)
        assertTrue("Leechers should be non-negative. Found: ${firstItem.leecher}", firstItem.leecher >= 0)
        assertNotNull("UploadedAt should not be null", firstItem.uploadedAt)
    }

    @Test
    fun `search with category and ordering on TPB`() = runTest {
        val result = provider.search("Terminator", category = Category.VIDEO, orderBy = OrderBy.SeederDescending)

        assertTrue("Search with category should be successful. Error: ${result.exceptionOrNull()?.message}", result.isSuccess)
        val searchResult = result.getOrThrow()
        assertTrue("Results should not be empty for category search", searchResult.results.isNotEmpty())
    }

    @Test
    fun `isAvailable on TPB returns success`() = runTest {
        val result = provider.isAvailable()

        assertTrue("isAvailable should be successful. Error: ${result.exceptionOrNull()?.message}", result.isSuccess)
    }

    @Test
    fun `MIRRORS list contains expected mirror urls`() {
        assertTrue(TpbProvider.MIRRORS.contains("https://thepiratebay.xyz"))
        assertTrue(TpbProvider.MIRRORS.contains("https://thepiratebay.party"))
        assertTrue(TpbProvider.MIRRORS.contains("https://thepiratebay.foundation"))
        assertTrue(TpbProvider.MIRRORS.contains("https://piratebayproxy.live"))
        assertTrue(TpbProvider.MIRRORS.contains("https://pirateproxylive.org"))
        assertTrue(TpbProvider.MIRRORS.contains("https://thepiratebay11.com"))
    }
}
