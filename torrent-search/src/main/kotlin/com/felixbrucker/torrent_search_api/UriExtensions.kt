package com.felixbrucker.torrent_search_api

import java.net.URI

internal fun String.toUri(): URI = URI.create(this)
