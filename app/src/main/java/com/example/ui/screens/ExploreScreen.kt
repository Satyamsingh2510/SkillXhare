package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Division
import com.example.data.GrowthCatalog
import com.example.data.ListingItem
import com.example.data.RolePermissionPolicy
import com.example.data.SessionMode
import com.example.data.UserProfile
import com.example.ui.components.DivisionBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FeaturedSpotlightCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.SampleBadge
import com.example.ui.components.SessionModeBadge
import com.example.ui.components.UserAvatar
import com.example.ui.theme.SkillShareThemeTokens

@Composable
fun ExploreScreen(
    activeUser: UserProfile,
    selectedDivision: Division,
    searchQuery: String,
    selectedCategory: String?,
    selectedMode: SessionMode?,
    listings: List<ListingItem>,
    onSelectDivision: (Division) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSelectMode: (SessionMode?) -> Unit,
    onOpenListingSheet: (ListingItem) -> Unit,
    onRequestSession: (ListingItem) -> Unit,
    onEditListing: (ListingItem) -> Unit,
    contentPadding: PaddingValues,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended
    val activeAccent by animateColorAsState(
        targetValue = if (selectedDivision == Division.HOME_TUTORING) ext.tutoringAccent else ext.skillShareAccent,
        animationSpec = spring(),
        label = "divisionAccent",
    )
    val activeContainer by animateColorAsState(
        targetValue = if (selectedDivision == Division.HOME_TUTORING) ext.tutoringContainer else ext.skillShareContainer,
        animationSpec = spring(),
        label = "divisionContainer",
    )
    val activeOnContainer by animateColorAsState(
        targetValue = if (selectedDivision == Division.HOME_TUTORING) ext.onTutoringContainer else ext.onSkillShareContainer,
        animationSpec = spring(),
        label = "divisionOnContainer",
    )

    var tabletSelectedListing by remember(selectedDivision) { mutableStateOf<ListingItem?>(null) }
    var dismissSpotlight by remember(selectedDivision) { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        Row(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = if (isWide) 12.dp else 20.dp,
                    top = contentPadding.calculateTopPadding() + 14.dp,
                    bottom = contentPadding.calculateBottomPadding() + 92.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                item {
                    Text(
                        text = "Explore Divisions",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onBackground,
                    )
                    Spacer(Modifier.height(10.dp))
                    // Segmented Two-Division Switcher
                    Surface(
                        color = cs.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            Division.entries.forEach { div ->
                                val selected = div == selectedDivision
                                val bg = if (selected) {
                                    if (div == Division.HOME_TUTORING) ext.tutoringAccent else ext.skillShareAccent
                                } else {
                                    Color.Transparent
                                }
                                val fg = if (selected) Color.White else cs.onSurfaceVariant
                                val icon = if (div == Division.HOME_TUTORING) Icons.AutoMirrored.Rounded.MenuBook else Icons.Rounded.Palette
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .background(bg)
                                        .testTag("division_tab_${div.name.lowercase()}")
                                        .clickable { onSelectDivision(div) },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = div.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = fg,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Role permission hint for the active division
                item {
                    val canCreateHere = RolePermissionPolicy.canCreateListing(activeUser.role, selectedDivision)
                    val canBookHere = listings.any { RolePermissionPolicy.canRequestSession(activeUser, it) }
                    val accessNote = when {
                        canCreateHere && canBookHere -> "You can host workshops & join peer sessions here."
                        canCreateHere -> "Host mode: publish and manage your own ${selectedDivision.displayName} listings."
                        canBookHere -> "Learner mode: browse mentors and request ${selectedDivision.shortName} sessions."
                        else -> "View-only access for ${activeUser.role.displayName} accounts in ${selectedDivision.displayName}."
                    }
                    Surface(
                        color = activeContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            if (!canCreateHere && !canBookHere) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "View only",
                                    tint = activeOnContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = accessNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = activeOnContainer,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search ${selectedDivision.displayName.lowercase()}...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explore_search_input"),
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { onSelectCategory(null) },
                                label = { Text("All") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = activeAccent,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                        items(selectedDivision.categories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { onSelectCategory(cat) },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = activeAccent,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }
                }

                // Online / Offline / Hybrid Mode filter strip
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedMode == null,
                                onClick = { onSelectMode(null) },
                                label = { Text("All Modes") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.indigoAccent,
                                    selectedLabelColor = Color.White,
                                ),
                                modifier = Modifier.testTag("mode_chip_all"),
                            )
                        }
                        items(SessionMode.entries) { mode ->
                            FilterChip(
                                selected = selectedMode == mode,
                                onClick = { onSelectMode(mode) },
                                label = { Text(mode.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.indigoAccent,
                                    selectedLabelColor = Color.White,
                                ),
                                modifier = Modifier.testTag("mode_chip_${mode.name.lowercase()}"),
                            )
                        }
                    }
                }

                if (!dismissSpotlight) {
                    val offer = GrowthCatalog.FeaturedSpotlights.firstOrNull {
                        it.targetDivision == selectedDivision
                    }
                    if (offer != null) {
                        item {
                            FeaturedSpotlightCard(
                                offer = offer,
                                visible = !dismissSpotlight,
                                onAction = { onSelectCategory(null) },
                                onDismiss = { dismissSpotlight = true },
                            )
                        }
                    }
                }

                if (listings.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No matching listings",
                            subtitle = "Try clearing your search or choosing another category.",
                        )
                    }
                } else {
                    items(listings, key = { it.id }) { listing ->
                        ListingCard(
                            activeUser = activeUser,
                            listing = listing,
                            accent = activeAccent,
                            isSelected = isWide && tabletSelectedListing?.id == listing.id,
                            onClick = {
                                if (isWide) {
                                    tabletSelectedListing = listing
                                } else {
                                    onOpenListingSheet(listing)
                                }
                            },
                        )
                    }
                }
            }

            if (isWide) {
                val detail = tabletSelectedListing ?: listings.firstOrNull()
                Surface(
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .padding(
                            top = contentPadding.calculateTopPadding() + 14.dp,
                            bottom = contentPadding.calculateBottomPadding() + 16.dp,
                            end = 20.dp,
                        )
                        .clip(MaterialTheme.shapes.large),
                ) {
                    if (detail != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                        ) {
                            ListingDetailContent(
                                activeUser = activeUser,
                                listing = detail,
                                onRequestSession = { onRequestSession(detail) },
                                onEditListing = { onEditListing(detail) },
                            )
                        }
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = "Select a listing to inspect permissions and details.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ListingCard(
    activeUser: UserProfile,
    listing: ListingItem,
    accent: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isOwner = listing.ownerId == activeUser.id
    val canBook = RolePermissionPolicy.canRequestSession(activeUser, listing)

    Surface(
        color = if (isSelected) cs.surfaceContainerLow else cs.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) accent else cs.outlineVariant,
        ),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("listing_card_${listing.id}")
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = listing.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                SessionModeBadge(mode = listing.mode)
                if (listing.isShowcase) {
                    SampleBadge()
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (listing.amount > 0) "₹${listing.amount}" else listing.feeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = listing.title,
                style = MaterialTheme.typography.titleLarge,
                color = cs.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = listing.description,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = "Location",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "${listing.location} • ${listing.level}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = cs.outlineVariant)
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                UserAvatar(
                    initials = listing.ownerName.split(" ").take(2).joinToString("") { it.take(1) },
                    colorIndex = listing.ownerAvatarColorIndex,
                    size = 32.dp,
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isOwner) "${listing.ownerName} (You)" else listing.ownerName,
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${listing.durationLabel} • ${listing.format}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                Surface(
                    color = when {
                        isOwner -> cs.primaryContainer
                        canBook -> accent
                        else -> cs.surfaceContainerHigh
                    },
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = when {
                            isOwner -> if (listing.isActive) "Manage" else "Paused"
                            canBook && listing.isShowcase -> "Preview"
                            canBook -> "Request"
                            else -> "View Only"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isOwner -> cs.onPrimaryContainer
                            canBook -> Color.White
                            else -> cs.onSurfaceVariant
                        },
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ListingDetailContent(
    activeUser: UserProfile,
    listing: ListingItem,
    onRequestSession: () -> Unit,
    onEditListing: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended
    val accent = if (listing.division == Division.HOME_TUTORING) ext.tutoringAccent else ext.skillShareAccent
    val canEdit = RolePermissionPolicy.canEditListing(activeUser, listing)
    val canBook = RolePermissionPolicy.canRequestSession(activeUser, listing)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DivisionBadge(division = listing.division)
            SessionModeBadge(mode = listing.mode)
            if (listing.isShowcase) {
                SampleBadge()
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = if (listing.amount > 0) "₹${listing.amount}" else listing.feeLabel,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
        }

        Text(
            text = listing.title,
            style = MaterialTheme.typography.headlineMedium,
            color = cs.onSurface,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            UserAvatar(
                initials = listing.ownerName.split(" ").take(2).joinToString("") { it.take(1) },
                colorIndex = listing.ownerAvatarColorIndex,
                size = 40.dp,
            )
            Column {
                Text(
                    text = listing.ownerName,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                )
                RoleBadge(role = listing.ownerRole)
            }
        }

        Surface(
            color = cs.surfaceContainerLow,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DetailFact(label = "Duration", value = listing.durationLabel)
                    DetailFact(label = "Level", value = listing.level)
                    DetailFact(label = "Fee", value = listing.feeLabel)
                }
                HorizontalDivider(color = cs.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = "Location",
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${listing.location} • ${listing.format}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        Text(
            text = "About this session",
            style = MaterialTheme.typography.titleSmall,
            color = cs.onSurface,
        )
        Text(
            text = listing.description,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
        )

        Spacer(Modifier.height(4.dp))

        when {
            canEdit -> {
                Button(
                    onClick = onEditListing,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("detail_edit_listing_button"),
                ) {
                    Text("Edit or Pause Your Listing")
                }
            }
            canBook -> {
                Button(
                    onClick = onRequestSession,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("detail_request_session_button"),
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (listing.isShowcase) "Preview Sample Booking"
                        else stringResource(R.string.action_request_session)
                    )
                }
            }
            else -> {
                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = RolePermissionPolicy.requestDenialReason(activeUser, listing),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text("Booking Restricted for ${activeUser.role.displayName}")
                }
            }
        }
    }
}

@Composable
private fun DetailFact(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
