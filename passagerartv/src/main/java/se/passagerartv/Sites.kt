package se.passagerartv

import android.net.Uri

/** Webbplatserna appen har genvägar till. */
enum class Site(val label: String, val home: String, private val searchPrefix: String) {
    SVT("SVT Play", "https://www.svtplay.se/", "https://www.svtplay.se/sok?q="),
    YOUTUBE("YouTube", "https://m.youtube.com/", "https://m.youtube.com/results?search_query="),
    BARN("Barnkanalen", "https://www.svtplay.se/kategori/barn", "https://www.svtplay.se/sok?q=");

    fun searchUrl(query: String): String = searchPrefix + Uri.encode(query.trim())

    companion object {
        fun of(url: String?): Site? {
            val host = url?.let { Uri.parse(it).host } ?: return null
            return when {
                host.contains("youtube") || host.contains("youtu.be") -> YOUTUBE
                host.contains("svtplay") || host.endsWith("svt.se") -> SVT
                else -> null
            }
        }

        /** Text som ser ut som en adress öppnas direkt, annat blir en sökning. */
        fun asUrlOrNull(text: String): String? {
            val t = text.trim()
            if (t.startsWith("http://") || t.startsWith("https://")) return t
            if (!t.contains(' ') && t.contains('.') && !t.endsWith('.')) return "https://$t"
            return null
        }
    }
}
