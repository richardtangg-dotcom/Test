package se.passagerartv

import android.content.Context

object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("passagerartv", Context.MODE_PRIVATE)

    /** Rattens nästa/föregående: true = byt video, false = hoppa i videon. */
    fun nextChangesVideo(c: Context) = p(c).getBoolean("next_changes_video", false)
    fun setNextChangesVideo(c: Context, v: Boolean) = p(c).edit().putBoolean("next_changes_video", v).apply()

    /** Förstoring av webbsidan på bilskärmen (1.0 = bilens egen täthet). */
    fun carScale(c: Context) = p(c).getFloat("car_scale", 1.0f)
    fun setCarScale(c: Context, v: Float) = p(c).edit().putFloat("car_scale", v).apply()

    fun lastUrl(c: Context): String? = p(c).getString("last_url", null)
    fun setLastUrl(c: Context, v: String) = p(c).edit().putString("last_url", v).apply()
}
