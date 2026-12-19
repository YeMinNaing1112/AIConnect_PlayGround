package dev.portfolio.tensorpass.domain

import org.junit.Assert.*
import org.junit.Test

class AiConnectDemoUrlTest {
    @Test fun acceptsOnlyExplicitHttpsEndpoints() {
        assertEquals("https://demo.example/demo/", AiConnectDemoUrl.validated("https://demo.example/demo/"))
        assertEquals("https://127.0.0.1:8443/", AiConnectDemoUrl.validated("https://127.0.0.1:8443/"))
    }

    @Test fun rejectsUnconfiguredAndAmbiguousAddresses() {
        listOf("", "demo.example", "http://demo.example", "file:///secret",
            "javascript:alert(1)", "https://user:secret@demo.example", "https://demo.example/?token=secret",
            "https://demo.example/#draft", "https://demo.example/#", "https://demo.example/?",
            "https://demo.example:0", "https://demo.example:65536", "https://demo.example:",
            " https://demo.example", "https://demo.example\n", "https://demo.example\\@evil.example"
        ).forEach { assertNull(it, AiConnectDemoUrl.validated(it)) }
    }
}
