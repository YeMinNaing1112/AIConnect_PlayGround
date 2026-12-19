package dev.portfolio.tensorpass

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dev.portfolio.tensorpass.navigation.PassShell
import dev.portfolio.tensorpass.presentation.PreviewViewModel
import dev.portfolio.tensorpass.presentation.browser.BrowserViewModel
import dev.portfolio.tensorpass.presentation.wallet.WalletViewModel
import dev.portfolio.tensorpass.ui.theme.PassTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val model by viewModels<PreviewViewModel>()
    private val browser by viewModels<BrowserViewModel>()
    private val wallet by viewModels<WalletViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            PassTheme {
                PassShell(model.showNotice.collectAsStateWithLifecycle().value, model::dismissNotice, browser, wallet)
            }
        }
    }
}
