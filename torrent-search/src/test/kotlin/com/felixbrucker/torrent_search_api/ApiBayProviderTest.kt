package com.felixbrucker.torrent_search_api

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Test

class ApiBayProviderTest {

    private val provider = ApiBayProvider()
    private val isCi = System.getenv("CI") != null || System.getenv("GITHUB_ACTIONS") != null

    @Before
    fun skipOnCi() {
        assumeFalse("Skipping ApiBay tests on CI because apibay.org domain is blocked", isCi)
    }

    @Test
    fun `search ubuntu on ApiBay returns results`() = runTest {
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
    fun `search with category and ordering on ApiBay`() = runTest {
        val result = provider.search("Terminator", category = Category.VIDEO, orderBy = OrderBy.SeederDescending)

        assertTrue("Search with category should be successful. Error: ${result.exceptionOrNull()?.message}", result.isSuccess)
        val searchResult = result.getOrThrow()
        assertTrue("Results should not be empty for category search", searchResult.results.isNotEmpty())
    }

    @Test
    fun `search ubuntu on ApiBay includes default trackers in magnet URI`() = runTest {
        val result = provider.search("ubuntu")

        assertTrue("Search should be successful", result.isSuccess)
        val searchResult = result.getOrThrow()
        val firstItem = searchResult.results.first()
        val uriString = firstItem.uri.toString()

        assertTrue("URI should contain tracker parameters", uriString.contains("tr=udp"))
        assertTrue("URI should contain opentrackr", uriString.contains("tracker.opentrackr.org"))
    }

    @Test
    fun `isAvailable on ApiBay returns success`() = runTest {
        val result = provider.isAvailable()

        assertTrue("isAvailable should be successful. Error: ${result.exceptionOrNull()?.message}", result.isSuccess)
    }
}
