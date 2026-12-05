package com.nuvio.tv.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ForkDefaultServerConfigurationTest {
    @Test
    fun buildsCustomServerWithBothSignInMethods() {
        val configuration = forkDefaultServerConfiguration(
            url = " https://backend.example.com/ ",
            publishableKey = " key "
        )!!

        assertEquals("https://backend.example.com", configuration.backendUrl)
        assertEquals("key", configuration.publishableKey)
        assertTrue(configuration.isCustom)
        assertTrue(configuration.capabilities.emailPasswordAuth)
        assertTrue(configuration.capabilities.tvLogin)
        assertFalse(configuration.capabilities.watchParty)
        assertEquals("https://backend.example.com/.well-known/nuvio", configuration.discoveryUrl)
        assertEquals("https://backend.example.com/link", configuration.deviceLoginWebBaseUrl)
        assertEquals("https://backend.example.com/tv-login", configuration.tvLoginWebBaseUrl)
        assertEquals(
            "https://backend.example.com/storage/v1/object/public/avatars",
            configuration.avatarPublicBaseUrl
        )
    }

    @Test
    fun returnsNullWhenUrlOrKeyIsMissing() {
        assertNull(forkDefaultServerConfiguration(url = "", publishableKey = "key"))
        assertNull(forkDefaultServerConfiguration(url = "https://backend.example.com", publishableKey = " "))
    }

    @Test
    fun rejectsInsecureOrMalformedUrls() {
        assertNull(forkDefaultServerConfiguration(url = "http://backend.example.com", publishableKey = "key"))
        assertNull(forkDefaultServerConfiguration(url = "backend.example.com", publishableKey = "key"))
        assertNull(forkDefaultServerConfiguration(url = "https://backend.example.com/?a=1", publishableKey = "key"))
    }
}
