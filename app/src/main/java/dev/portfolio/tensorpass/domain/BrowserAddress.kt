package dev.portfolio.tensorpass.domain

import java.net.IDN
import java.net.URI
import java.net.URLEncoder

/** The address bar can initiate a search. A link from a page can only navigate to HTTPS. */
object BrowserAddress {
    const val HOME = "https://tensorpass.app/"
    private const val SEARCH = "https://duckduckgo.com/?q="
    private val scheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")
    private val hostWithPort = Regex("^(?:localhost|[^/?#\\s:]+\\.[^/?#\\s:]+):[0-9]+(?:[/?#]|$)", RegexOption.IGNORE_CASE)
    private val separator = Regex("[/?#]")

    fun resolve(input: String): String? {
        val text = input.trim()
        if (text.isEmpty() || text.any { it.isISOControl() }) return null
        val explicit = text.startsWith("https://", true) || text.startsWith("http://", true)
        if (!explicit && scheme.containsMatchIn(text) && !hostWithPort.containsMatchIn(text)) {
            return null
        }

        val address = if (explicit) text.substringAfter("://") else text.removePrefix("//")
        val authority = address.takeWhile { it !in "/?#" }
        val looksLikeHost = '.' in authority || authority.startsWith('[') ||
            authority.substringBefore(':').equals("localhost", true)
        if (!explicit && !text.startsWith("//") && (!looksLikeHost || authority.any { it.isWhitespace() })) {
            return SEARCH + URLEncoder.encode(text, "UTF-8")
        }

        // Upgrade typed HTTP addresses without ever attempting a cleartext connection.
        return normalize("https://" + address.replace(" ", "%20"))
    }

    fun isAllowed(url: String): Boolean = url.startsWith("https://", true) && normalize(url) != null

    private fun normalize(url: String): String? {
        val address = url.substringAfter("://")
        val boundary = separator.find(address)?.range?.first ?: address.length
        val authority = address.take(boundary)
        if (authority.isBlank() || authority.endsWith(':') || authority.any { it in "@\\%" }) return null
        return try {
            val host = authority.substringBefore(':')
            val asciiAuthority = if (authority.startsWith('[')) authority else {
                IDN.toASCII(host, IDN.USE_STD3_ASCII_RULES) + authority.removePrefix(host)
            }
            val uri = URI("https://" + asciiAuthority + address.substring(boundary))
            if (uri.host.isNullOrBlank() || uri.rawUserInfo != null ||
                (uri.port != -1 && uri.port !in 1..65535)
            ) null else uri.toASCIIString()
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: java.net.URISyntaxException) {
            null
        }
    }
}
