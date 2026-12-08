package se.antigravitywidget

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/** De tre knapparna i widgeten och adresserna de öppnar. */
enum class LinkTarget(val key: String, val defaultUrl: String) {
    MAIN("url_main", "https://antigravity.google/"),
    CODE("url_code", "https://antigravity.google/docs"),
    SEARCH("url_search", "https://www.google.com/search?q=Google+Antigravity"),
}

object Links {
    private const val PREFS = "links"
    const val EDGE_PACKAGE = "com.microsoft.emmx"

    fun url(context: Context, target: LinkTarget): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(target.key, null)
            ?.takeIf { it.isNotBlank() }
            ?: target.defaultUrl

    fun save(context: Context, target: LinkTarget, url: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(target.key, normalize(url)).apply()
    }

    fun reset(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    fun normalize(url: String): String {
        val u = url.trim()
        if (u.isEmpty()) return u
        return if (u.contains("://")) u else "https://$u"
    }

    /** Öppnar adressen i Microsoft Edge, eller i standardwebbläsaren om Edge saknas. */
    fun open(context: Context, url: String) {
        val uri = Uri.parse(url)
        val edge = Intent(Intent.ACTION_VIEW, uri)
            .setPackage(EDGE_PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(edge)
        } catch (e: ActivityNotFoundException) {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: ActivityNotFoundException) {
            }
        }
    }
}
