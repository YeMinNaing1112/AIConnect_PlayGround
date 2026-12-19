package dev.portfolio.tensorpass.presentation.aiconnect

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ChromeLaunchTest {
    @Test fun explicitlyOpensChromeWithoutSharingNativeData() {
        val intent = requireNotNull(chromeIntent("https://demo.example/"))
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("com.android.chrome", intent.`package`)
        assertEquals("https://demo.example/", intent.dataString)
        assertTrue(intent.hasCategory(Intent.CATEGORY_BROWSABLE))
        assertNull(intent.extras)
        assertNull(intent.clipData)
        assertNull(chromeIntent("https://demo.example/?message=private"))
    }

    @Test fun missingChromeOrInvalidConfigurationDoesNotCrashOrOpenAnotherApp() {
        var launches = 0
        val context = object : ContextWrapper(null) {
            override fun startActivity(intent: Intent) {
                launches++
                throw ActivityNotFoundException()
            }
        }
        assertFalse(openChrome(context, ""))
        assertEquals(0, launches)
        assertFalse(openChrome(context, "https://demo.example/"))
        assertEquals(1, launches)
    }
}
