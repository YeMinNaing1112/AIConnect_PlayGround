package dev.portfolio.tensorpass.data.wallet

import dev.portfolio.tensorpass.domain.wallet.AiProvider
import dev.portfolio.tensorpass.domain.wallet.AiProvider.ChatGPT
import dev.portfolio.tensorpass.domain.wallet.AiProvider.Claude
import dev.portfolio.tensorpass.domain.wallet.AiProvider.Gemini
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class DemoWalletRepositoryTest {
    private val repository = DemoWalletRepository()

    @Test fun freshDemoHasNoApprovalsAndUsesOnlyExampleDomains() = runTest {
        val initial = repository.load()
        assertEquals(ChatGPT, initial.accounts.single().provider)
        assertEquals(ChatGPT, initial.selectedProvider)
        assertTrue(initial.selectedAccount!!.approvedSites.isEmpty())
        assertTrue(initial.availableSites.isNotEmpty())
        assertTrue(initial.availableSites.all { it.endsWith(".example") })
    }

    @Test fun providersAreUniqueAndAddingAnExistingOneSelectsIt() = runTest {
        AiProvider.entries.forEach { repository.add(it) }
        val wallet = repository.add(Claude)
        assertEquals(AiProvider.entries, wallet.accounts.map { it.provider })
        assertEquals(Claude, wallet.selectedProvider)
    }

    @Test fun removingInactiveThenActiveKeepsAValidSelection() = runTest {
        repository.add(Claude)
        repository.add(Gemini)
        assertEquals(Gemini, repository.remove(Claude).selectedProvider)
        assertEquals(ChatGPT, repository.remove(Gemini).selectedProvider)
        val empty = repository.remove(ChatGPT)
        assertTrue(empty.accounts.isEmpty())
        assertNull(empty.selectedAccount)
        assertEquals(Claude, repository.add(Claude).selectedProvider)
    }

    @Test fun approvalsAreIsolatedRevocableAndDiscardedWithAccount() = runTest {
        val before = repository.load()
        val site = before.availableSites.first()
        repository.setSiteApproval(ChatGPT, site, true)
        assertTrue(before.selectedAccount!!.approvedSites.isEmpty())
        assertTrue(repository.add(Claude).selectedAccount!!.approvedSites.isEmpty())
        assertEquals(setOf(site), repository.select(ChatGPT).selectedAccount!!.approvedSites)
        assertTrue(repository.setSiteApproval(ChatGPT, site, false).selectedAccount!!.approvedSites.isEmpty())
        repository.setSiteApproval(ChatGPT, site, true)
        repository.remove(ChatGPT)
        assertTrue(repository.add(ChatGPT).selectedAccount!!.approvedSites.isEmpty())
    }

    @Test fun unknownAccountsAndArbitraryWebsitesCannotChangeTheWallet() = runTest {
        val initial = repository.load()
        val missing = runCatching { repository.select(Gemini) }
        val invalid = runCatching { repository.setSiteApproval(ChatGPT, "not-a-sample.com", true) }
        assertTrue(missing.exceptionOrNull() is IllegalArgumentException)
        assertTrue(invalid.exceptionOrNull() is IllegalArgumentException)
        assertEquals(initial, repository.load())
    }
}
