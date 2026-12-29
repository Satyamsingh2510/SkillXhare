package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GrowthCatalog
import com.example.data.JobReferralItem
import com.example.data.ReferralRequestItem
import com.example.data.ReferralStatus
import com.example.data.UserProfile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PerkBalanceChip
import com.example.ui.components.SampleBadge
import com.example.ui.components.UserAvatar
import com.example.ui.theme.SkillShareThemeTokens

private enum class ReferralTabMode(val label: String) {
    DISCOVER("Open Roles"),
    MY_REFERRALS("My Referrals"),
}

@Composable
fun ReferralsScreen(
    activeUser: UserProfile,
    referrals: List<JobReferralItem>,
    referralRequests: List<ReferralRequestItem>,
    onOpenWallet: () -> Unit,
    onOpenProfileToEnablePro: () -> Unit,
    onRequestReferral: (JobReferralItem) -> Unit,
    onDeleteReferral: (JobReferralItem) -> Unit,
    onTransitionRequest: (ReferralRequestItem, ReferralStatus) -> Unit,
    contentPadding: PaddingValues,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended
    var mode by remember { mutableStateOf(ReferralTabMode.DISCOVER) }
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val filteredReferrals = remember(referrals, search, selectedCategory) {
        val q = search.trim().lowercase()
        referrals.filter { item ->
            val matchesCat = selectedCategory == null || item.category.equals(selectedCategory, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                item.companyName.lowercase().contains(q) ||
                item.jobTitle.lowercase().contains(q) ||
                item.location.lowercase().contains(q) ||
                item.ownerName.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = contentPadding.calculateTopPadding() + 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 92.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Job Referrals",
                            style = MaterialTheme.typography.headlineMedium,
                            color = cs.onBackground,
                        )
                        Text(
                            text = "Company openings & work perk credits",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    PerkBalanceChip(balance = activeUser.perkBalance, onClick = onOpenWallet)
                }
            }

            // Working Professional opt-in prompt when disabled
            if (!activeUser.workingProfessional) {
                item {
                    Surface(
                        color = ext.tutoringContainer,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, ext.tutoringAccent.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("enable_working_pro_banner")
                            .clickable(onClick = onOpenProfileToEnablePro),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Work,
                                contentDescription = null,
                                tint = ext.tutoringAccent,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Work at a company hiring right now?",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ext.onTutoringContainer,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Turn on Working Professional in Profile to post referrals and earn perk credits.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.onTutoringContainer.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }

            // Mode segmented switcher
            item {
                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        ReferralTabMode.entries.forEach { tab ->
                            val selected = mode == tab
                            val label = if (tab == ReferralTabMode.MY_REFERRALS && referralRequests.isNotEmpty()) {
                                "${tab.label} (${referralRequests.size})"
                            } else {
                                tab.label
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(if (selected) ext.tutoringAccent else Color.Transparent)
                                    .testTag("referral_mode_${tab.name.lowercase()}")
                                    .clickable { mode = tab },
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else cs.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            if (mode == ReferralTabMode.DISCOVER) {
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search company, role, or city...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                IconButton(onClick = { search = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("referrals_search_input"),
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.tutoringAccent,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                        items(GrowthCatalog.ReferralCategories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.tutoringAccent,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }
                }

                if (filteredReferrals.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No open referrals yet",
                            subtitle = if (activeUser.workingProfessional) {
                                "Tap Post Referral below to share an opening at ${activeUser.companyName.ifBlank { "your company" }}."
                            } else {
                                "Enable Working Professional on your Profile to post openings and earn perk credits."
                            },
                        )
                    }
                } else {
                    items(filteredReferrals, key = { it.id }) { referral ->
                        ReferralListingCard(
                            activeUser = activeUser,
                            referral = referral,
                            onRequest = { onRequestReferral(referral) },
                            onDelete = { onDeleteReferral(referral) },
                        )
                    }
                }
            } else {
                if (referralRequests.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No referral activity yet",
                            subtitle = "Request a referral from Open Roles or review incoming requests for your company posts.",
                        )
                    }
                } else {
                    items(referralRequests, key = { it.id }) { req ->
                        ReferralRequestRow(
                            activeUser = activeUser,
                            request = req,
                            onTransition = { status -> onTransitionRequest(req, status) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferralListingCard(
    activeUser: UserProfile,
    referral: JobReferralItem,
    onRequest: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended
    val isOwner = referral.ownerId == activeUser.id

    Surface(
        color = cs.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, cs.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("referral_card_${referral.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = ext.warningContainer,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = ext.onWarningContainer,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = referral.perkBonusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.onWarningContainer,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = referral.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                if (referral.isShowcase) {
                    SampleBadge()
                }
                Spacer(Modifier.weight(1f))
                if (isOwner) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_referral_${referral.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete referral",
                            tint = cs.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = referral.jobTitle,
                style = MaterialTheme.typography.titleLarge,
                color = cs.onSurface,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Business, contentDescription = null, tint = cs.primary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = referral.companyName,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "${referral.location} • ${referral.workMode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = referral.description,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = cs.outlineVariant)
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                UserAvatar(
                    initials = referral.ownerName.split(" ").take(2).joinToString("") { it.take(1) },
                    colorIndex = referral.ownerAvatarColorIndex,
                    size = 32.dp,
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isOwner) "${referral.ownerName} (You)" else referral.ownerName,
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface,
                    )
                    Text(
                        text = "${referral.experienceLevel} • +${referral.perkCreditsReward} cr perk",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                if (!isOwner) {
                    Button(
                        onClick = onRequest,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.tutoringAccent),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("request_referral_${referral.id}"),
                    ) {
                        Text(if (referral.isShowcase) "Preview" else "Request Referral")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferralRequestRow(
    activeUser: UserProfile,
    request: ReferralRequestItem,
    onTransition: (ReferralStatus) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended
    val isOwner = request.ownerId == activeUser.id

    val (pillBg, pillFg) = when (request.status) {
        ReferralStatus.PENDING -> ext.warningContainer to ext.onWarningContainer
        ReferralStatus.REFERRED, ReferralStatus.INTERVIEWING -> ext.tutoringContainer to ext.onTutoringContainer
        ReferralStatus.HIRED -> ext.successContainer to ext.onSuccessContainer
        ReferralStatus.DECLINED, ReferralStatus.CANCELLED -> cs.surfaceContainerHigh to cs.onSurfaceVariant
    }

    Surface(
        color = cs.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (isOwner) "Incoming • ${request.requesterName}" else "Sent to ${request.ownerName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.primary,
                    fontWeight = FontWeight.Bold,
                )
                Surface(color = pillBg, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = request.status.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = pillFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${request.jobTitle} @ ${request.companyName}",
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = request.introNote,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            if (request.portfolioUrl.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = request.portfolioUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.tutoringAccent,
                )
            }
            if (request.rewardAwarded && isOwner) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Perk reward (+${request.perkCreditsReward} cr) credited to your Wallet",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.success,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (isOwner) {
                when (request.status) {
                    ReferralStatus.PENDING -> {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onTransition(ReferralStatus.DECLINED) },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text("Decline") }
                            Button(
                                onClick = { onTransition(ReferralStatus.REFERRED) },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.success),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text("Mark Referred") }
                        }
                    }
                    ReferralStatus.REFERRED -> {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onTransition(ReferralStatus.INTERVIEWING) },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text("Interviewing") }
                            Button(
                                onClick = { onTransition(ReferralStatus.HIRED) },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.success),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text("Mark Hired") }
                        }
                    }
                    ReferralStatus.INTERVIEWING -> {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onTransition(ReferralStatus.DECLINED) },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text("Close") }
                            Button(
                                onClick = { onTransition(ReferralStatus.HIRED) },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.success),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text("Mark Hired") }
                        }
                    }
                    else -> Unit
                }
            } else if (request.status == ReferralStatus.PENDING) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onTransition(ReferralStatus.CANCELLED) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { Text("Cancel Request") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateReferralSheet(
    user: UserProfile,
    formError: String?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        companyName: String,
        jobTitle: String,
        category: String,
        location: String,
        workMode: String,
        experienceLevel: String,
        perkBonusLabel: String,
        perkCreditsReward: Int,
        description: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var companyName by remember { mutableStateOf(user.companyName) }
    var jobTitle by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(GrowthCatalog.ReferralCategories.first()) }
    var location by remember { mutableStateOf(user.city.ifBlank { "Remote" }) }
    var workMode by remember { mutableStateOf(GrowthCatalog.WorkModes.first()) }
    var experienceLevel by remember { mutableStateOf(GrowthCatalog.ExperienceLevels[1]) }
    var perkCreditsText by remember { mutableStateOf("150") }
    var perkLabel by remember { mutableStateOf("+150 Credits & Referral Bonus") }
    var description by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Post Company Job Referral",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = companyName,
                onValueChange = { companyName = it },
                label = { Text("Company Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = jobTitle,
                onValueChange = { jobTitle = it },
                label = { Text("Open Role Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Category", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GrowthCatalog.ReferralCategories) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                    )
                }
            }
            Text("Work Mode", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GrowthCatalog.WorkModes) { wm ->
                    FilterChip(
                        selected = workMode == wm,
                        onClick = { workMode = wm },
                        label = { Text(wm) },
                    )
                }
            }
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("City / Region") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = experienceLevel,
                onValueChange = { experienceLevel = it },
                label = { Text("Experience Level") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = perkCreditsText,
                    onValueChange = { perkCreditsText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Perk Credits") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.42f),
                )
                OutlinedTextField(
                    value = perkLabel,
                    onValueChange = { perkLabel = it },
                    label = { Text("Bonus Label") },
                    singleLine = true,
                    modifier = Modifier.weight(0.58f),
                )
            }
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Role Summary & What You Look For") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )
            AnimatedVisibility(visible = formError != null) {
                Text(
                    text = formError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                enabled = !isBusy,
                onClick = {
                    val credits = (perkCreditsText.toIntOrNull() ?: 150).coerceIn(10, 500)
                    onSubmit(
                        companyName, jobTitle, category, location, workMode,
                        experienceLevel, perkLabel, credits, description,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_referral_button"),
            ) {
                Text("Publish Referral")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestReferralSheet(
    referral: JobReferralItem,
    defaultPortfolioUrl: String,
    formError: String?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (introNote: String, portfolioUrl: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var introNote by remember { mutableStateOf("") }
    var portfolioUrl by remember { mutableStateOf(defaultPortfolioUrl) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Request Referral",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${referral.jobTitle} at ${referral.companyName} • via ${referral.ownerName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = introNote,
                onValueChange = { introNote = it },
                label = { Text("Why you're a great fit (min 5 chars)") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = portfolioUrl,
                onValueChange = { portfolioUrl = it },
                label = { Text("LinkedIn / Portfolio URL (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            AnimatedVisibility(visible = formError != null) {
                Text(
                    text = formError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                enabled = !isBusy,
                onClick = { onSubmit(introNote, portfolioUrl) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_referral_request_button"),
            ) {
                Text("Send Referral Request")
            }
        }
    }
}
