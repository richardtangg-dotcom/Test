package se.bilbio

/**
 * Kopplar ihop mobilappen och bilskärmen (samma process).
 * Länkar som delas på mobilen skickas hit och laddas på bilskärmen, eller sparas tills bilen ansluter.
 * Anropas bara från huvudtråden.
 */
object CarBridge {
    private var listener: ((String) -> Unit)? = null
    private var pendingUrl: String? = null

    val carConnected: Boolean get() = listener != null

    /** Returnerar true om länken visades direkt, false om den sparades till nästa gång bilen ansluter. */
    fun open(url: String): Boolean {
        val l = listener
        return if (l != null) {
            l(url); true
        } else {
            pendingUrl = url; false
        }
    }

    fun attach(l: (String) -> Unit) {
        listener = l
        pendingUrl?.let { pendingUrl = null; l(it) }
    }

    fun detach(l: (String) -> Unit) {
        if (listener === l) listener = null
    }

    /** Plockar ut en webblänk ur delad text, t.ex. "Kolla här: https://youtu.be/abc?si=x". */
    fun extractUrl(text: String?): String? =
        text?.let { Regex("""https?://\S+""").find(it)?.value }
}
