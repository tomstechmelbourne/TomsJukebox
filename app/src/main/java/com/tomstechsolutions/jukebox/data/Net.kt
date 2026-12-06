package com.tomstechsolutions.jukebox.data

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object Net {
    const val UA = "TomsJukebox/0.9.4 (Android; Tom's Technology Solutions)"
    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    fun get(url0: String, timeout: Int = 10000): String {
        var url = url0
        // 0.9.14: follow http ↔ https moves by hand too (Android does not), some podcast feeds have moved
        repeat(5) {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = timeout; c.readTimeout = timeout
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", UA)
            try {
                val code = c.responseCode
                if (code in 300..399) { val to = c.getHeaderField("Location"); if (!to.isNullOrBlank()) { url = URL(URL(url), to).toString(); return@repeat } }
                if (code >= 400) throw java.io.IOException("HTTP $code")
                return c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally { c.disconnect() }
        }
        throw java.io.IOException("too many redirects")
    }
}
