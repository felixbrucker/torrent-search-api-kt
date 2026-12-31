package com.felixbrucker.torrent_search_api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.io.IOException
import java.time.Instant

class NekoBtProvider: TorrentProvider {
    private val baseUrl = "https://nekobt.to/api/v1"
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun search(
        term: String,
        category: Category?,
        page: Int?,
        orderBy: OrderBy?
    ): Result<PaginatedSearchResult> = runCatching {
        val nekoPage = page ?: 1
        val limit = 50
        val offset = (nekoPage - 1) * limit
        val sort = mapSort(orderBy)

        val httpUrl = "$baseUrl/torrents/search".toHttpUrl().newBuilder()
            .addQueryParameter("query", term)
            .addQueryParameter("limit", limit.toString())
            .addQueryParameter("offset", offset.toString())
            .addQueryParameter("sort_by", sort)
            .addQueryParameter("category", "0")

        if (category == Category.ANIME_ENGLISH_TRANSLATED) {
            httpUrl.addQueryParameter("sub_lang", "en")
        }

        val jsonString = ApiUtils.fetchJson(httpUrl.build().toString())
        val response = json.decodeFromString<NekoBtResponse>(jsonString)

        if (response.error) {
            val message = response.message ?: "NekoBT API returned an error"
            throw IOException(message)
        }

        val data = response.data ?: throw IOException("Invalid NekoBT response: missing data field")

        val results = data.results.mapNotNull { item ->
            val magnetUri = item.magnet.takeIf { it.isNotBlank() }?.toUri() ?: return@mapNotNull null
            val uploadedAt = Instant.ofEpochMilli(item.uploadedAt)

            SearchResultItem(
                name = item.title,
                uploadedAt = uploadedAt,
                uri = magnetUri,
                sizeInBytes = item.filesize ?: 0L,
                seeder = item.seeders ?: 0,
                leecher = item.leechers ?: 0,
                uploadedBy = item.uploader?.displayName?.takeIf { it.isNotBlank() }
            )
        }

        PaginatedSearchResult(
            results = results,
            page = nekoPage,
            hasNextPage = data.more
        )
    }

    override suspend fun isAvailable(): Result<Unit> = search("One Piece").map { }

    private fun mapSort(orderBy: OrderBy?): String = when (orderBy) {
        OrderBy.SeederDescending -> "seeders"
        OrderBy.SeederAscending -> "seeders_asc"
        OrderBy.DateDescending -> "latest"
        OrderBy.DateAscending -> "oldest"
        OrderBy.SizeDescending -> "filesize"
        OrderBy.SizeAscending -> "filesize_asc"
        null -> "best"
    }

    @Serializable
    private data class NekoBtResponse(
        val error: Boolean = false,
        val message: String? = null,
        val data: NekoBtData? = null
    )

    @Serializable
    private data class NekoBtData(
        val results: List<NekoBtTorrent> = emptyList(),
        val more: Boolean = false
    )

    @Serializable
    private data class NekoBtTorrent(
        val id: String,
        val title: String,
        val magnet: String,
        @SerialName("uploaded_at") val uploadedAt: Long,
        val filesize: Long? = null,
        val seeders: Int? = null,
        val leechers: Int? = null,
        val uploader: NekoBtUploader? = null
    )

    @Serializable
    private data class NekoBtUploader(
        @SerialName("display_name") val displayName: String
    )
}
