package com.felixbrucker.torrent_search_api

import java.net.URI

/**
 * Extension function to convert a String to a java.net.URI.
 */
fun String.toUri(): URI = URI.create(this)
