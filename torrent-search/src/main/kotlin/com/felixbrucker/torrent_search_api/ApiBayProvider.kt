package com.felixbrucker.torrent_search_api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.net.URLEncoder
import java.time.Instant

class ApiBayProvider(
    val baseUrl: String = DEFAULT_BASE_URL
) : TorrentProvider {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun search(
        term: String,
        category: Category?,
        page: Int?,
        orderBy: OrderBy?
    ): Result<PaginatedSearchResult> = runCatching {
        val cleanBaseUrl = baseUrl.removeSuffix("/")
        val apiCategory = mapCategory(category)

        val httpUrl = "$cleanBaseUrl/q.php".toHttpUrl().newBuilder()
            .addQueryParameter("q", term)
            .addQueryParameter("cat", apiCategory)
            .build()

        val jsonString = ApiUtils.fetchJson(httpUrl.toString())
        val items = json.decodeFromString<List<ApiBayItem>>(jsonString)

        val results = items.mapNotNull { item ->
            if (item.id == "0" || item.name == "No results returned") return@mapNotNull null

            val magnetUri = try {
                val encodedName = URLEncoder.encode(item.name, "UTF-8")
                val trackersQuery = DEFAULT_TRACKERS.joinToString("") { tracker ->
                    "&tr=" + URLEncoder.encode(tracker, "UTF-8")
                }
                "magnet:?xt=urn:btih:${item.infoHash}&dn=$encodedName$trackersQuery".toUri()
            } catch (_: Exception) {
                return@mapNotNull null
            }

            val uploadedAt = Instant.ofEpochSecond(item.added.toLongOrNull() ?: 0L)
            val size = item.size.toLongOrNull() ?: 0L
            val seeders = item.seeders.toIntOrNull() ?: 0
            val leechers = item.leechers.toIntOrNull() ?: 0
            val uploader = item.username.takeIf { it.isNotBlank() }

            SearchResultItem(
                name = item.name,
                uploadedAt = uploadedAt,
                uri = magnetUri,
                sizeInBytes = size,
                seeder = seeders,
                leecher = leechers,
                uploadedBy = uploader
            )
        }

        val sortedResults = sortResults(results, orderBy)

        PaginatedSearchResult(
            results = sortedResults,
            page = page ?: 1,
            hasNextPage = false
        )
    }

    override suspend fun isAvailable(): Result<Unit> = search("ubuntu").map { }

    private fun mapCategory(category: Category?): String = when (category) {
        Category.ANIME_ENGLISH_TRANSLATED, null -> "0"
        Category.VIDEO -> "200"
    }

    private fun sortResults(results: List<SearchResultItem>, orderBy: OrderBy?): List<SearchResultItem> {
        return when (orderBy) {
            OrderBy.SeederDescending, null -> results.sortedByDescending { it.seeder }
            OrderBy.SeederAscending -> results.sortedBy { it.seeder }
            OrderBy.DateDescending -> results.sortedByDescending { it.uploadedAt }
            OrderBy.DateAscending -> results.sortedBy { it.uploadedAt }
            OrderBy.SizeDescending -> results.sortedByDescending { it.sizeInBytes }
            OrderBy.SizeAscending -> results.sortedBy { it.sizeInBytes }
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://apibay.org"
        private val DEFAULT_TRACKERS: List<String> = listOf(
            "udp://tracker.opentrackr.org:1337",
            "udp://open.stealth.si:80/announce",
            "udp://tracker.torrent.eu.org:451/announce",
            "udp://tracker.bittor.pw:1337/announce",
            "udp://public.popcorn-tracker.org:6969/announce",
            "udp://tracker.dler.org:6969/announce",
            "udp://exodus.desync.com:6969",
            "udp://open.demonii.com:1337/announce",
            "udp://glotorrents.pw:6969/announce",
            "udp://tracker.coppersurfer.tk:6969",
            "udp://torrent.gresille.org:80/announce",
            "udp://p4p.arenabg.com:1337",
            "udp://tracker.internetwarriors.net:1337"
        )
    }

    @Serializable
    private data class ApiBayItem(
        val id: String = "",
        val name: String = "",
        @SerialName("info_hash") val infoHash: String = "",
        val leechers: String = "0",
        val seeders: String = "0",
        val size: String = "0",
        val username: String = "",
        val added: String = "0",
        val category: String = "0"
    )
}
