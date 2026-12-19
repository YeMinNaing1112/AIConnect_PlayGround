package dev.portfolio.tensorpass.presentation.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import dev.portfolio.tensorpass.R
import dev.portfolio.tensorpass.domain.wallet.AiProvider
import dev.portfolio.tensorpass.domain.wallet.WalletAccount
import dev.portfolio.tensorpass.domain.wallet.WalletSnapshot

@Composable
internal fun DemoBadge() {
    Surface(color = Color(0xFF103133), contentColor = Color(0xFF92F5D5), shape = CircleShape) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Spacer(Modifier.size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
            Text(stringResource(R.string.wallet_demo), style = MaterialTheme.typography.labelMedium)
        }
    }
}

private val AiProvider.cardColor get() = when (this) {
    AiProvider.ChatGPT -> Color(0xFFBDEBD8)
    AiProvider.Claude -> Color(0xFFFFC6A8)
    AiProvider.Gemini -> Color(0xFFB8D7FF)
    AiProvider.OpenRouter -> Color(0xFFD5C7FF)
}

@Composable
internal fun AccountSelector(
    wallet: WalletSnapshot,
    onSelect: (AiProvider) -> Unit,
    onAdd: () -> Unit,
    onManage: () -> Unit
) {
    val scroll = rememberLazyListState()
    LaunchedEffect(wallet.selectedProvider) {
        val index = wallet.accounts.indexOfFirst { it.provider == wallet.selectedProvider }
        if (index >= 0) scroll.animateScrollToItem(index)
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.wallet_default), Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        if (wallet.accounts.isNotEmpty()) {
            TextButton(onClick = onManage, contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text(stringResource(R.string.wallet_manage), textDecoration = TextDecoration.Underline,
                    color = MaterialTheme.colorScheme.onSurface)
            }
        } else Spacer(Modifier.height(48.dp))
    }
    LazyRow(
        state = scroll,
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(wallet.accounts, key = { it.provider.name }) { account ->
            val provider = account.provider
            val selected = wallet.selectedProvider == provider
            Column(
                Modifier.width(92.dp).clip(RoundedCornerShape(12.dp))
                    .selectable(selected, role = Role.RadioButton) { onSelect(provider) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val outline = if (selected) Modifier.border(2.dp, Color.White, RoundedCornerShape(14.dp))
                    else Modifier
                Box(Modifier.fillMaxWidth().height(60.dp).then(outline).padding(4.dp)
                    .clip(RoundedCornerShape(10.dp)).background(provider.cardColor)) {
                    Row(
                        Modifier.fillMaxWidth().padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ProviderIcon(provider, 21.dp)
                        if (selected) {
                            Icon(Icons.Filled.Check, null,
                                Modifier.size(17.dp).background(Color.White, CircleShape).padding(2.dp),
                                tint = Color.Black)
                        }
                    }
                    Spacer(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
                        .fillMaxWidth().height(8.dp).background(Color(0xFF101116)))
                }
                Text(provider.name, Modifier.padding(top = 5.dp), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
        }
        if (wallet.accounts.size < AiProvider.entries.size) {
            item(key = "add") {
                Column(
                    Modifier.width(92.dp).clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onAdd),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.fillMaxWidth().height(60.dp).padding(4.dp).dashedOutline(),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.AddCircle, null, Modifier.size(24.dp))
                    }
                    Text(stringResource(R.string.wallet_add), Modifier.padding(top = 5.dp),
                        style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private fun Modifier.dashedOutline() = drawBehind {
    val stroke = 1.25.dp.toPx()
    val dash = 4.dp.toPx()
    drawRoundRect(
        color = Color(0xFF555861), topLeft = Offset(stroke, stroke),
        size = Size(size.width - 2 * stroke, size.height - 2 * stroke),
        cornerRadius = CornerRadius(11.dp.toPx()),
        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
    )
}

@Composable
internal fun ApprovedWebsites(account: WalletAccount?, onEdit: () -> Unit) {
    val sites = account?.approvedSites.orEmpty()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val action = stringResource(R.string.wallet_edit_sites)
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
            .clickable(enabled = account != null, onClickLabel = action, onClick = onEdit)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.wallet_sites), Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(pluralStringResource(R.plurals.wallet_site_count, sites.size, sites.size),
                style = MaterialTheme.typography.bodySmall, color = muted)
            if (account != null) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                Modifier.size(19.dp), tint = muted)
        }
        if (sites.isEmpty()) {
            val text = if (account == null) R.string.wallet_sites_no_account else R.string.wallet_sites_empty
            Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = muted)
        } else {
            sites.forEach { host ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(painterResource(R.drawable.browser), null, Modifier.size(18.dp), tint = muted)
                    Text(host, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Icon(Icons.Filled.Check, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
internal fun AccountAction(allAdded: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).dashedOutline()
            .clickable(role = Role.Button, onClick = onClick).heightIn(min = 54.dp).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (allAdded) Icon(painterResource(R.drawable.wallet), null, Modifier.size(22.dp))
        else Icon(Icons.Filled.AddCircle, null, Modifier.size(22.dp))
        Text(stringResource(if (allAdded) R.string.wallet_manage_accounts else R.string.wallet_add_account),
            fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
internal fun RecoveryInfo() {
    val amber = Color(0xFFFFC75A)
    Surface(color = Color(0xFF32260F), shape = MaterialTheme.shapes.large) {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.Lock, null, Modifier.size(26.dp).background(Color(0xFF5B4316), CircleShape)
                .padding(5.dp), tint = amber)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(stringResource(R.string.wallet_backup), color = amber, fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.wallet_backup_body), color = Color(0xFFE5D7BB),
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
