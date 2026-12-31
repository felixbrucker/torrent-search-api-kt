package com.felixbrucker.torrent_search_api

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NekoBtProviderTest {

    private val provider = NekoBtProvider()

    @Test
    fun `search One Piece on NekoBT returns results`() = runTest {
        val result = provider.search("One Piece")

        assertTrue("Search should be successful. Error: ${result.exceptionOrNull()?.message}", result.isSuccess)
        val searchResult = result.getOrThrow()
        assertTrue("Results should not be empty", searchResult.results.isNotEmpty())

        val firstItem = searchResult.results.first()
        assertTrue("Name should not be blank", firstItem.name.isNotBlank())
        assertTrue("Name should contain 'One Piece' (case insensitive). Found: ${firstItem.name}",
            firstItem.name.contains("One Piece", ignoreCase = true))
        assertNotNull("URI should not be null", firstItem.uri)
        assertTrue("URI should be a magnet link. Found: ${firstItem.uri}",
            firstItem.uri.toString().startsWith("magnet:"))
        assertTrue("Size should be positive. Found: ${firstItem.sizeInBytes}", firstItem.sizeInBytes > 0)
        assertTrue("Seeders should be non-negative. Found: ${firstItem.seeder}", firstItem.seeder >= 0)
        assertTrue("Leechers should be non-negative. Found: ${firstItem.leecher}", firstItem.leecher >= 0)
        assertNotNull("UploadedAt should not be null", firstItem.uploadedAt)
    }

    @Test
    fun `search with category and ordering on NekoBT`() = runTest {
        val result = provider.search("One Piece", category = Category.ANIME_ENGLISH_TRANSLATED, orderBy = OrderBy.SeederDescending)

        assertTrue("Search with category should be successful. Error: ${result.exceptionOrNull()?.message}", result.isSuccess)
        val searchResult = result.getOrThrow()
        assertTrue("Results should not be empty for category search", searchResult.results.isNotEmpty())
    }

    @Test
    fun `isAvailable on NekoBT returns success`() = runTest {
        val result = provider.isAvailable()

        assertTrue("isAvailable should be successful. Error: ${result.exceptionOrNull()?.message}", result.isSuccess)
    }
}
