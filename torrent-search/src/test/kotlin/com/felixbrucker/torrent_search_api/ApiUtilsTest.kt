package com.felixbrucker.torrent_search_api

import org.junit.Assert.assertEquals
import org.junit.Test

class ApiUtilsTest {

    @Test
    fun `userAgent matches BuildConfig version`() {
        assertEquals("torrent-search-api/${BuildConfig.VERSION}", ApiUtils.USER_AGENT)
    }
}
