package dev.portfolio.tensorpass.presentation.wallet

import dev.portfolio.tensorpass.domain.wallet.AiProvider
import dev.portfolio.tensorpass.domain.wallet.WalletSnapshot

enum class WalletStatus { Loading, Disconnected, ConnectedPreview, Error }

sealed interface WalletPanel {
    data object Providers : WalletPanel
    data object Accounts : WalletPanel
    data object Sites : WalletPanel
    data class ConfirmRemoval(val provider: AiProvider) : WalletPanel
}

data class WalletUiState(
    val wallet: WalletSnapshot? = null,
    val panel: WalletPanel? = null,
    val updating: Boolean = false,
    val failed: Boolean = false
) {
    val status get() = when {
        failed -> WalletStatus.Error
        wallet == null -> WalletStatus.Loading
        wallet.selectedAccount == null -> WalletStatus.Disconnected
        else -> WalletStatus.ConnectedPreview
    }
}
