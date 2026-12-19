package dev.portfolio.tensorpass.data.wallet

import dev.portfolio.tensorpass.domain.wallet.AiProvider
import dev.portfolio.tensorpass.domain.wallet.WalletAccount
import dev.portfolio.tensorpass.domain.wallet.WalletRepository
import dev.portfolio.tensorpass.domain.wallet.WalletSnapshot
import javax.inject.Inject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class DemoWalletRepository @Inject constructor() : WalletRepository {
    private val mutex = Mutex()
    private var wallet = WalletSnapshot(
        accounts = listOf(WalletAccount(AiProvider.ChatGPT)),
        selectedProvider = AiProvider.ChatGPT,
        availableSites = listOf("notes.example", "studio.example", "research.example")
    )

    override suspend fun load() = mutex.withLock { wallet }

    override suspend fun add(provider: AiProvider) = update {
        val next = if (accounts.any { it.provider == provider }) accounts else accounts + WalletAccount(provider)
        copy(accounts = next, selectedProvider = provider)
    }

    override suspend fun select(provider: AiProvider) = update {
        require(accounts.any { it.provider == provider })
        copy(selectedProvider = provider)
    }

    override suspend fun remove(provider: AiProvider) = update {
        val remaining = accounts.filterNot { it.provider == provider }
        val selection = if (selectedProvider == provider) remaining.firstOrNull()?.provider else selectedProvider
        copy(accounts = remaining, selectedProvider = selection)
    }

    override suspend fun setSiteApproval(provider: AiProvider, site: String, approved: Boolean) = update {
        require(site in availableSites && accounts.any { it.provider == provider })
        copy(accounts = accounts.map { account ->
            if (account.provider != provider) account else {
                val sites = account.approvedSites
                account.copy(approvedSites = if (approved) sites + site else sites - site)
            }
        })
    }

    private suspend fun update(change: WalletSnapshot.() -> WalletSnapshot): WalletSnapshot =
        mutex.withLock {
            wallet = wallet.change()
            wallet
        }
}
