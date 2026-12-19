package dev.portfolio.tensorpass.domain

import java.net.URI

/** A build-time trusted endpoint. Page navigation and user input cannot replace it. */
object AiConnectDemoUrl {
    fun validated(value: String): String? = runCatching {
        if (value.isBlank() || value != value.trim() || value.any { it.isWhitespace() || it.isISOControl() }) return null
        val uri = URI(value)
        if (uri.scheme != "https" || uri.host.isNullOrBlank() || uri.rawUserInfo != null ||
            uri.rawQuery != null || uri.rawFragment != null || uri.port != -1 && uri.port !in 1..65535 ||
            '\\' in value || uri.rawAuthority.endsWith(':')
        ) return null
        uri.toASCIIString()
    }.getOrNull()
}
