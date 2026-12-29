package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GrowthCatalog
import com.example.data.PerkCatalogItem
import com.example.data.PerkCategory
import com.example.data.UserProfile
import com.example.data.WalletTransactionItem
import com.example.ui.components.EditorialImage
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.SkillShareThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class WalletMode(val label: String) {
    OVERVIEW("Overview & Ledger"),
    REDEEM("Redeem Mode"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerkWalletSheet(
    user: UserProfile,
    ledger: List<WalletTransactionItem>,
    isBusy: Boolean,
    onRedeemPerk: (PerkCatalogItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended
    val clipboard = LocalClipboardManager.current

    var walletMode by remember { mutableStateOf(WalletMode.REDEEM) }
    var selectedCategory by remember { mutableStateOf<PerkCategory?>(null) }
    var copiedCode by remember { mutableStateOf<String?>(null) }

    val filteredPerks = remember(selectedCategory) {
        if (selectedCategory == null) GrowthCatalog.RedeemablePerks
        else GrowthCatalog.RedeemablePerks.filter { it.category == selectedCategory }
    }
    val redeemedCount = user.redeemedPerks.size

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            // Bright 3D Wallet Hero Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(ext.indigoContainer, Color(0xFFFFF4DC))
                            )
                        ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = ext.indigoAccent,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = "Perk Wallet",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "${user.perkBalance} Credits",
                                style = MaterialTheme.typography.headlineLarge,
                                color = cs.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "≈ ₹${user.perkBalance} value • $redeemedCount redeemed",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface.copy(alpha = 0.78f),
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Lifetime earned: ${user.lifetimePerkEarned} cr",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.onIndigoContainer,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        EditorialImage(
                            resId = R.drawable.img_3d_wallet,
                            contentDescription = "3D Perk Wallet illustration",
                            modifier = Modifier
                                .size(110.dp)
                                .clip(RoundedCornerShape(20.dp)),
                        )
                    }
                }
            }

            // Segmented switch: Overview & Ledger vs Redeem Mode
            item {
                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        WalletMode.entries.forEach { tab ->
                            val selected = walletMode == tab
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(if (selected) ext.indigoAccent else Color.Transparent)
                                    .testTag("wallet_mode_${tab.name.lowercase()}")
                                    .clickable { walletMode = tab },
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            if (walletMode == WalletMode.REDEEM) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All Perks") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.indigoAccent,
                                    selectedLabelColor = Color.White,
                                ),
                                modifier = Modifier.testTag("perk_cat_all"),
                            )
                        }
                        items(PerkCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text(cat.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.indigoAccent,
                                    selectedLabelColor = Color.White,
                                ),
                                modifier = Modifier.testTag("perk_cat_${cat.name.lowercase()}"),
                            )
                        }
                    }
                }

                items(filteredPerks, key = { it.id }) { perk ->
                    val owned = perk.id in user.redeemedPerks
                    val canAfford = user.perkBalance >= perk.costCredits
                    val code = remember(perk.id, user.id) { GrowthCatalog.voucherCodeFor(perk.id, user.id) }
                    val (catIcon, catBg, catTint) = when (perk.category) {
                        PerkCategory.DISCOUNTS -> Triple(Icons.Rounded.LocalOffer, ext.tutoringContainer, ext.tutoringAccent)
                        PerkCategory.VOUCHERS -> Triple(Icons.Rounded.CardGiftcard, ext.warningContainer, ext.warning)
                        PerkCategory.BOOSTS -> Triple(Icons.Rounded.AutoAwesome, ext.indigoContainer, ext.indigoAccent)
                    }

                    Surface(
                        color = cs.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (owned) ext.success.copy(alpha = 0.4f) else cs.outlineVariant,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(catBg),
                                ) {
                                    Icon(
                                        imageVector = catIcon,
                                        contentDescription = perk.category.displayName,
                                        tint = catTint,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = perk.tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = catTint,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        if (perk.isSimulatedPayout) {
                                            Surface(
                                                color = cs.surfaceContainerHigh,
                                                shape = RoundedCornerShape(999.dp),
                                            ) {
                                                Text(
                                                    text = "Simulated",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cs.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = perk.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = cs.onSurface,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = perk.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                if (owned) {
                                    Surface(
                                        color = ext.successContainer,
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Owned",
                                                tint = ext.success,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "Active",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.onSuccessContainer,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                } else {
                                    Button(
                                        enabled = canAfford && !isBusy,
                                        onClick = { onRedeemPerk(perk) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ext.indigoAccent),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("redeem_perk_${perk.id}"),
                                    ) {
                                        Text("${perk.costCredits} cr")
                                    }
                                }
                            }

                            if (owned) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    color = ext.indigoContainer,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            clipboard.setText(AnnotatedString(code))
                                            copiedCode = code
                                        },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = if (copiedCode == code) "Copied: $code" else "Voucher Code: $code",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ext.onIndigoContainer,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy voucher code",
                                            tint = ext.indigoAccent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = "Credit Ledger (Firestore)",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (ledger.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No wallet activity yet",
                            subtitle = "Complete a daily goal or refer a peer to earn your first perk credits.",
                        )
                    }
                } else {
                    items(ledger, key = { it.id }) { tx ->
                        val isCredit = tx.amount > 0
                        val dateLabel = if (tx.createdAt > 0L) {
                            SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(tx.createdAt))
                        } else {
                            "Just now"
                        }
                        Surface(
                            color = cs.surfaceContainerLow,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isCredit) ext.successContainer else ext.skillShareContainer),
                                ) {
                                    Icon(
                                        imageVector = if (isCredit) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                        contentDescription = tx.type.displayName,
                                        tint = if (isCredit) ext.success else ext.skillShareAccent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurface,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "${tx.type.displayName} • $dateLabel • Bal ${tx.balanceAfter} cr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = if (isCredit) "+${tx.amount}" else "${tx.amount}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCredit) ext.success else ext.skillShareAccent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
