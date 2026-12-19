package dev.portfolio.tensorpass.presentation.wallet

import dev.portfolio.tensorpass.data.wallet.DemoWalletRepository
import dev.portfolio.tensorpass.domain.wallet.AiProvider.ChatGPT
import dev.portfolio.tensorpass.domain.wallet.AiProvider.Claude
import dev.portfolio.tensorpass.domain.wallet.AiProvider.Gemini
import dev.portfolio.tensorpass.domain.wallet.WalletRepository
import dev.portfolio.tensorpass.domain.wallet.WalletSnapshot
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WalletViewModelTest {
    private val repository = DemoWalletRepository()

    @Before fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun loadingBecomesAConnectedPreview() = runTest {
        val model = WalletViewModel(repository)
        assertEquals(WalletStatus.Loading, model.uiState.value.status)
        runCurrent()
        assertEquals(WalletStatus.ConnectedPreview, model.uiState.value.status)
        assertEquals(ChatGPT, model.uiState.value.wallet!!.selectedProvider)
    }

    @Test fun selectingAndAddingCloseTheSheetAndGuardAgainstRepeatedTaps() = runTest {
        val model = WalletViewModel(repository)
        runCurrent()
        model.showProviders()
        assertEquals(WalletPanel.Providers, model.uiState.value.panel)
        model.addAccount(Claude)
        model.addAccount(Gemini)
        runCurrent()
        assertEquals(Claude, model.uiState.value.wallet!!.selectedProvider)
        assertEquals(2, model.uiState.value.wallet!!.accounts.size)
        assertNull(model.uiState.value.panel)
        model.selectAccount(ChatGPT)
        runCurrent()
        assertEquals(ChatGPT, model.uiState.value.wallet!!.selectedProvider)
    }

    @Test fun removalRequiresConfirmationAndCancelKeepsTheAccount() = runTest {
        val model = WalletViewModel(repository)
        runCurrent()
        model.manageAccounts()
        model.requestRemoval(ChatGPT)
        assertEquals(WalletPanel.ConfirmRemoval(ChatGPT), model.uiState.value.panel)
        assertEquals(1, repository.load().accounts.size)
        model.dismiss()
        assertEquals(WalletPanel.Accounts, model.uiState.value.panel)
        model.confirmRemoval()
        runCurrent()
        assertEquals(1, repository.load().accounts.size)
        model.requestRemoval(ChatGPT)
        model.confirmRemoval()
        runCurrent()
        assertEquals(WalletStatus.Disconnected, model.uiState.value.status)
        assertNull(model.uiState.value.panel)
        model.manageSites()
        assertNull(model.uiState.value.panel)
        model.addAccount(Gemini)
        runCurrent()
        assertEquals(WalletStatus.ConnectedPreview, model.uiState.value.status)
    }

    @Test fun approvalChangesRetainTheSheetAndOnlyUpdateTheSelectedAccount() = runTest {
        val model = WalletViewModel(repository)
        runCurrent()
        val site = repository.load().availableSites.first()
        model.manageSites()
        model.setApproval(site, true)
        runCurrent()
        assertEquals(WalletPanel.Sites, model.uiState.value.panel)
        assertEquals(setOf(site), model.uiState.value.wallet!!.selectedAccount!!.approvedSites)
        model.dismiss()
        model.addAccount(Gemini)
        runCurrent()
        assertTrue(model.uiState.value.wallet!!.selectedAccount!!.approvedSites.isEmpty())
    }

    @Test fun failedReadCanBeRetriedWithoutLosingTheWallet() = runTest {
        val faulty = object : WalletRepository by repository {
            var fail = true
            override suspend fun load(): WalletSnapshot {
                if (fail) throw IOException("test failure")
                return repository.load()
            }
        }
        val model = WalletViewModel(faulty)
        runCurrent()
        assertEquals(WalletStatus.Error, model.uiState.value.status)
        assertFalse(model.uiState.value.updating)
        faulty.fail = false
        model.reload()
        assertEquals(WalletStatus.Loading, model.uiState.value.status)
        runCurrent()
        assertEquals(WalletStatus.ConnectedPreview, model.uiState.value.status)
    }
}
