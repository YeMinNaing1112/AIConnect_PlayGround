package dev.portfolio.tensorpass.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import dev.portfolio.tensorpass.R
import dev.portfolio.tensorpass.domain.Feature
import dev.portfolio.tensorpass.presentation.agents.AgentChatScreen
import dev.portfolio.tensorpass.presentation.agents.AgentsScreen
import dev.portfolio.tensorpass.presentation.browser.BrowserScreen
import dev.portfolio.tensorpass.presentation.browser.BrowserViewModel
import dev.portfolio.tensorpass.presentation.browser.rememberBrowserSession
import dev.portfolio.tensorpass.presentation.wallet.WalletScreen
import dev.portfolio.tensorpass.presentation.wallet.WalletViewModel

private const val CHAT = "chat/{agentId}"

private data class Tab(val feature: Feature, val label: Int, val icon: Int)

private val tabs = listOf(
    Tab(Feature.Agents, R.string.agents, R.drawable.agents),
    Tab(Feature.Browser, R.string.browser, R.drawable.browser),
    Tab(Feature.Wallet, R.string.wallet, R.drawable.wallet)
)

@Composable
fun PassShell(showNotice: Boolean, onDismiss: () -> Unit, browser: BrowserViewModel, wallet: WalletViewModel) {
    val session = rememberBrowserSession(browser)
    val controller = rememberNavController()
    val entry by controller.currentBackStackEntryAsState()
    val inChat = entry?.destination?.route == CHAT
    fun openTab(feature: Feature) {
        if (feature == Feature.Agents && inChat) {
            controller.popBackStack()
        } else if (entry?.destination?.route != feature.name) {
            controller.navigate(feature.name) {
                popUpTo(controller.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    val route = tab.feature.name
                    val selected = entry?.destination?.route == route || (inChat && tab.feature == Feature.Agents)
                    NavigationBarItem(
                        selected = selected,
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(stringResource(tab.label)) },
                        onClick = { openTab(tab.feature) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            controller,
            startDestination = Feature.Agents.name,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding)
        ) {
            composable(Feature.Agents.name) {
                AgentsScreen(
                    hiltViewModel(), wallet, showNotice, onDismiss,
                    onChat = { id -> controller.navigate("chat/$id") { launchSingleTop = true } },
                    onWallet = { openTab(Feature.Wallet) }
                )
            }
            composable(CHAT, arguments = listOf(navArgument("agentId") { type = NavType.LongType })) {
                AgentChatScreen(
                    hiltViewModel(), wallet,
                    onBack = { controller.popBackStack() },
                    onWallet = { openTab(Feature.Wallet) }
                )
            }
            composable(Feature.Browser.name) { BrowserScreen(browser, session) }
            composable(Feature.Wallet.name) { WalletScreen(wallet) }
        }
    }
}
