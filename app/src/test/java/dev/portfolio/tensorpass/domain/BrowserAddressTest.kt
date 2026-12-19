package dev.portfolio.tensorpass.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserAddressTest {
    @Test fun bareHostsAndPastedHttpUseHttps() {
        assertEquals("https://example.com", BrowserAddress.resolve("  example.com  "))
        assertEquals("https://example.com/a", BrowserAddress.resolve("HTTP://example.com/a"))
        assertEquals("https://example.com/path", BrowserAddress.resolve("//example.com/path"))
        assertEquals(BrowserAddress.HOME, BrowserAddress.resolve(BrowserAddress.HOME))
    }

    @Test fun preservesPathQueryAndFragmentWithoutDoubleEscaping() {
        assertEquals(
            "https://example.org:8443/Two%20words?q=a%2Bb&next=a+b#intro",
            BrowserAddress.resolve("example.org:8443/Two words?q=a%2Bb&next=a+b#intro")
        )
    }

    @Test fun handlesLocalAddressesAndInternationalDomains() {
        assertEquals("https://localhost:9000", BrowserAddress.resolve("localhost:9000"))
        assertEquals("https://127.0.0.1:443/a", BrowserAddress.resolve("127.0.0.1:443/a"))
        assertEquals("https://[::1]:8443", BrowserAddress.resolve("[::1]:8443"))
        assertEquals("https://xn--bcher-kva.de", BrowserAddress.resolve("bücher.de"))
    }

    @Test fun searchEncodesAllTermsAsOneParameter() {
        assertEquals("https://duckduckgo.com/?q=android", BrowserAddress.resolve("android"))
        assertEquals(
            "https://duckduckgo.com/?q=C%2B%2B+%26+caf%C3%A9%3F%23",
            BrowserAddress.resolve(" C++ & café?# ")
        )
        assertEquals("https://duckduckgo.com/?q=what+is+example.org", BrowserAddress.resolve("what is example.org"))
    }

    @Test fun refusesBlankMalformedOrCredentialBearingAddresses() {
        listOf("", "   ", "https://", "https:///missing", "http:/broken.com", "https://bad host/",
            "https://example.com:65536", "example.com:0", "example.com:bad", "https://a@b.example",
            "user:pass@example.com", "https://host.example\\@evil.com", "https://bad%2Fhost",
            "https://example.com/\nabc", "https://example.com/%xx").forEach {
            assertNull(it, BrowserAddress.resolve(it))
        }
    }

    @Test fun rejectsNonWebSchemesFromInputAndFromPages() {
        listOf("JaVaScRiPt:alert(1)", "javascript:123", "file:///etc/hosts", "content://app/x",
            "data:text/html,hello", "intent://example.com", "mailto:test@example.com",
            "tel:12345", "about:blank", "ftp://host.example").forEach {
            assertNull(it, BrowserAddress.resolve(it))
            assertFalse(it, BrowserAddress.isAllowed(it))
        }
    }

    @Test fun linksNeverInitiateSearchOrDowngrade() {
        assertTrue(BrowserAddress.isAllowed("https://example.com/page?q=hello#world"))
        assertFalse(BrowserAddress.isAllowed("http://example.com"))
        assertFalse(BrowserAddress.isAllowed("example.com"))
        assertFalse(BrowserAddress.isAllowed("search this"))
        assertFalse(BrowserAddress.isAllowed("https://user:secret@example.com"))
        assertFalse(BrowserAddress.isAllowed("https://"))
    }
}
