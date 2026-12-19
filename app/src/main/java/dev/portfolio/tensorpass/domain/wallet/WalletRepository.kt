package dev.portfolio.tensorpass.domain.wallet

enum class AiProvider { ChatGPT, Claude, Gemini, OpenRouter }

data class WalletAccount(
    val provider: AiProvider,
    val approvedSites: Set<String> = emptySet()
)

data class WalletSnapshot(
    val accounts: List<WalletAccount>,
    val selectedProvider: AiProvider?,
    val availableSites: List<String>
) {
    val selectedAccount = accounts.firstOrNull { it.provider == selectedProvider }

    init {
        require(accounts.distinctBy { it.provider }.size == accounts.size)
        require(if (accounts.isEmpty()) selectedProvider == null else selectedAccount != null)
    }
}

/** One account per provider. Each operation returns the complete, updated wallet. */
interface WalletRepository {
    suspend fun load(): WalletSnapshot
    suspend fun add(provider: AiProvider): WalletSnapshot
    suspend fun select(provider: AiProvider): WalletSnapshot
    suspend fun remove(provider: AiProvider): WalletSnapshot
    suspend fun setSiteApproval(provider: AiProvider, site: String, approved: Boolean): WalletSnapshot
}
