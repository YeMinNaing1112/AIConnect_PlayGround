package dev.portfolio.tensorpass.presentation.browser

import dev.portfolio.tensorpass.domain.BrowserAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserViewModelTest {
    private val model = BrowserViewModel()
    private val state get() = model.uiState.value
    private val home = BrowserAddress.HOME
    private val next = "https://example.org/"

    @Test fun anOlderFinishCannotCompleteANewLoad() {
        model.started(home)
        model.titleChanged("Previous page")
        model.started(next)
        model.progressChanged(35)
        model.finished(home, hasCertificate = true)

        assertEquals(next, state.url)
        assertEquals("", state.title)
        assertEquals(35, state.progress)
        assertTrue(state.isLoading)
        assertFalse(state.hasCertificate)
        model.titleChanged("Example")
        model.finished(next, hasCertificate = true)
        assertEquals("Example", state.title)
        assertEquals(100, state.progress)
        assertTrue(state.hasCertificate)
        assertFalse(state.isLoading)
    }

    @Test fun certificateErrorsSurviveGenericFailureAndCompletionUntilRetry() {
        model.started(home)
        model.failed(home, BrowserError.Certificate)
        model.failed(home, BrowserError.Network)
        model.titleChanged("Webpage unavailable")
        model.finished(home, hasCertificate = true)
        assertEquals(BrowserError.Certificate, state.error)
        assertFalse(state.isLoading)
        assertFalse(state.hasCertificate)
        assertEquals("", state.title)

        model.started(home)
        assertNull(state.error)
        assertTrue(state.isLoading)
        model.finished(home, hasCertificate = true)
        assertTrue(state.hasCertificate)
    }

    @Test fun failedAddressSurvivesHistoryUpdatesForRetry() {
        model.started(next)
        model.failed(next, BrowserError.Http(503))
        model.historyChanged(home, back = true, forward = false)
        assertEquals(next, state.url)
        assertTrue(state.canGoBack)
        assertEquals(BrowserError.Http(503), state.error)
        assertFalse(state.isLoading)
    }

    @Test fun stoppingBeforeCommitRestoresTheVisiblePage() {
        model.started(next)
        model.stopped(home, "Original")
        model.progressChanged(90)
        model.finished(next, hasCertificate = true)
        assertEquals(home, state.url)
        assertEquals("Original", state.title)
        assertEquals(0, state.progress)
        assertFalse(state.isLoading)
        assertFalse(state.hasCertificate)
    }

    @Test fun sameDocumentHistoryUpdatesDoNotRestartTheLoader() {
        model.started(home)
        model.finished(home, hasCertificate = true)
        model.historyChanged(home + "#details", back = true, forward = false)
        assertEquals(home + "#details", state.url)
        assertTrue(state.canGoBack)
        assertFalse(state.isLoading)
        model.historyChanged(home, back = false, forward = true)
        assertFalse(state.canGoBack)
        assertTrue(state.canGoForward)
        assertTrue(state.hasCertificate)
    }
}
