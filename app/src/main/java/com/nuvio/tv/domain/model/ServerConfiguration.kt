package com.nuvio.tv.domain.model

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

data class ServerCapabilities(
    val emailPasswordAuth: Boolean,
    val tvLogin: Boolean,
    val watchParty: Boolean = false
)

data class ServerConfiguration(
    val backendUrl: String,
    val publishableKey: String,
    val capabilities: ServerCapabilities,
    val isCustom: Boolean,
    val discoveryUrl: String? = null,
    val fallbackBackendUrl: String? = null,
    val tvLoginWebBaseUrl: String? = null,
    val deviceLoginWebBaseUrl: String? = null,
    val avatarPublicBaseUrl: String? = null
) {
    val isSecure: Boolean
        get() = backendUrl.startsWith("https://", ignoreCase = true)

    val isPublicHost: Boolean
        get() = isPublicServerHost(backendUrl)
}

// fork: the server a build connects to before the user picks one (FORK_DEFAULT_SERVER_URL in local.properties).
// The capabilities match what the self-host discovery document announces, so the QR login works on first launch.
internal fun forkDefaultServerConfiguration(url: String, publishableKey: String): ServerConfiguration? {
    val backendUrl = url.trim().trimEnd('/')
    val key = publishableKey.trim()
    if (backendUrl.isBlank() || key.isBlank()) return null
    val parsed = backendUrl.toHttpUrlOrNull() ?: return null
    if (parsed.scheme != "https" || parsed.query != null || parsed.fragment != null) return null
    return ServerConfiguration(
        backendUrl = backendUrl,
        publishableKey = key,
        capabilities = ServerCapabilities(emailPasswordAuth = true, tvLogin = true, watchParty = false),
        isCustom = true,
        discoveryUrl = "$backendUrl/.well-known/nuvio",
        tvLoginWebBaseUrl = "$backendUrl/tv-login",
        deviceLoginWebBaseUrl = "$backendUrl/link",
        avatarPublicBaseUrl = "$backendUrl/storage/v1/object/public/avatars"
    )
}

internal fun isPublicServerHost(url: String): Boolean {
    val host = url.toHttpUrlOrNull()?.host?.lowercase() ?: return true
    if (host == "localhost" || host.endsWith(".local") || host == "::1") return false
    if (host.startsWith("127.")) return false
    if (host.startsWith("10.")) return false
    if (host.startsWith("192.168.")) return false
    val parts = host.split('.')
    if (parts.size == 4) {
        val first = parts[0].toIntOrNull()
        val second = parts[1].toIntOrNull()
        if (first == 172 && second != null && second in 16..31) return false
        if (first == 169 && second == 254) return false
    }
    return true
}
