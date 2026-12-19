package dev.portfolio.tensorpass.presentation.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.portfolio.tensorpass.domain.wallet.AiProvider
import dev.portfolio.tensorpass.domain.wallet.WalletRepository
import dev.portfolio.tensorpass.domain.wallet.WalletSnapshot
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class WalletViewModel @Inject constructor(private val repository: WalletRepository) : ViewModel() {
    private val state = MutableStateFlow(WalletUiState())
    val uiState = state.asStateFlow()

    init {
        reload()
    }

    fun reload() = execute { load() }

    fun showProviders() = show(WalletPanel.Providers)
    fun manageAccounts() = show(WalletPanel.Accounts)

    fun manageSites() {
        if (state.value.wallet?.selectedAccount != null) show(WalletPanel.Sites)
    }

    fun dismiss() {
        val target = if (state.value.panel is WalletPanel.ConfirmRemoval) WalletPanel.Accounts else null
        show(target)
    }

    fun addAccount(provider: AiProvider) = execute { add(provider) }
    fun selectAccount(provider: AiProvider) = execute { select(provider) }

    fun requestRemoval(provider: AiProvider) {
        if (state.value.wallet?.accounts?.any { it.provider == provider } == true) {
            show(WalletPanel.ConfirmRemoval(provider))
        }
    }

    fun confirmRemoval() {
        val pending = state.value.panel as? WalletPanel.ConfirmRemoval ?: return
        execute { remove(pending.provider) }
    }

    fun setApproval(site: String, approved: Boolean) {
        val provider = state.value.wallet?.selectedProvider ?: return
        execute(keepPanel = true) { setSiteApproval(provider, site, approved) }
    }

    private fun show(panel: WalletPanel?) {
        val current = state.value
        if (!current.updating && current.wallet != null) state.value = current.copy(panel = panel)
    }

    private fun execute(
        keepPanel: Boolean = false,
        operation: suspend WalletRepository.() -> WalletSnapshot
    ) {
        val current = state.value
        if (current.updating) return
        // Ignore repeated taps until this operation has produced a consistent snapshot.
        state.value = current.copy(updating = true, failed = false, panel = if (keepPanel) current.panel else null)
        viewModelScope.launch {
            try {
                val snapshot = repository.operation()
                state.value = WalletUiState(wallet = snapshot, panel = state.value.panel)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Never display exception text from a provider. Reload reads the latest state.
                state.value = WalletUiState(failed = true)
            }
        }
    }
}
