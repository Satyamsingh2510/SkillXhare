package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyGoalDefinition
import com.example.data.DailyProgressItem
import com.example.data.DashboardMetrics
import com.example.data.Division
import com.example.data.GrowthCatalog
import com.example.data.ListingItem
import com.example.data.RolePermissionPolicy
import com.example.data.SessionRequestItem
import com.example.data.SessionStatus
import com.example.data.ShowcaseCatalog
import com.example.data.ShowcaseMember
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.BadgeShelfRow
import com.example.ui.components.DailyGoalsChecklistCard
import com.example.ui.components.DailyMomentumCard
import com.example.ui.components.DivisionBadge
import com.example.ui.components.EditorialImage
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FeaturedSpotlightCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.SessionModeBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerificationBadgePill
import com.example.ui.theme.SkillShareThemeTokens

@Composable
fun DashboardScreen(
    activeUser: UserProfile,
    todayProgress: DailyProgressItem,
    metrics: DashboardMetrics,
    myListings: List<ListingItem>,
    scopedSessions: List<SessionRequestItem>,
    onCompleteGoal: (DailyGoalDefinition) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenReferrals: () -> Unit,
    onOpenPermissions: () -> Unit,
    onSwitchUser: () -> Unit,
    onOpenDivision: (Division) -> Unit,
    onOpenSessions: () -> Unit,
    onEditListing: (ListingItem) -> Unit,
    onAcceptRequest: (SessionRequestItem) -> Unit,
    onDeclineRequest: (SessionRequestItem) -> Unit,
    contentPadding: PaddingValues,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended
    val dailyGoals = remember(activeUser.role, activeUser.workingProfessional) {
        GrowthCatalog.dailyGoalsFor(activeUser)
    }
    var showSpotlight by remember { mutableStateOf(true) }
    val prioritySessions = when (activeUser.role) {
        UserRole.STUDENT -> scopedSessions.filter {
            it.status == SessionStatus.ACCEPTED || it.status == SessionStatus.PENDING
        }
        UserRole.TEACHER, UserRole.SKILL_SHARER -> scopedSessions.filter {
            it.hostId == activeUser.id && it.status == SessionStatus.PENDING
        }.ifEmpty {
            scopedSessions.filter { it.status == SessionStatus.ACCEPTED }
        }
    }.take(3)

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = contentPadding.calculateTopPadding() + 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 92.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            // Personalized header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    UserAvatar(
                        initials = activeUser.initials,
                        colorIndex = activeUser.avatarColorIndex,
                        size = 48.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hello, ${activeUser.fullName.substringBefore(" ")}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = cs.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            RoleBadge(role = activeUser.role)
                            VerificationBadgePill(status = activeUser.verificationStatus)
                        }
                    }
                    IconButton(
                        onClick = onSwitchUser,
                        modifier = Modifier.testTag("dashboard_switch_user_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = stringResource(R.string.action_switch_account),
                            tint = cs.onSurface,
                        )
                    }
                }
            }

            // Daily Momentum: Streak, XP level bar & Perk Wallet chip
            item {
                DailyMomentumCard(
                    user = activeUser,
                    todayProgress = todayProgress,
                    totalGoalsToday = dailyGoals.size,
                    onOpenWallet = onOpenWallet,
                )
            }

            // Interactive Daily Goals checklist
            item {
                DailyGoalsChecklistCard(
                    goals = dailyGoals,
                    completedIds = todayProgress.completedGoalIds,
                    onCompleteGoal = onCompleteGoal,
                )
            }

            // Featured Editorial Spotlight (Work Perks & Job Referrals)
            if (showSpotlight) {
                item {
                    val offer = GrowthCatalog.FeaturedSpotlights.first()
                    FeaturedSpotlightCard(
                        offer = offer,
                        visible = showSpotlight,
                        onAction = {
                            if (offer.opensReferrals) onOpenReferrals()
                            else offer.targetDivision?.let(onOpenDivision)
                        },
                        onDismiss = { showSpotlight = false },
                    )
                }
            }

            // Milestone Badges shelf
            item {
                Text(
                    text = "Milestones & Badges",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onBackground,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                BadgeShelfRow(
                    badges = GrowthCatalog.Badges,
                    unlockedIds = activeUser.unlockedBadges,
                )
            }

            // Transparent Role Scope & Permissions strip
            item {
                val accent = if (activeUser.role == UserRole.SKILL_SHARER) {
                    ext.skillShareAccent
                } else {
                    ext.tutoringAccent
                }
                val container = if (activeUser.role == UserRole.SKILL_SHARER) {
                    ext.skillShareContainer
                } else {
                    ext.tutoringContainer
                }
                val onContainer = if (activeUser.role == UserRole.SKILL_SHARER) {
                    ext.onSkillShareContainer
                } else {
                    ext.onTutoringContainer
                }
                Surface(
                    color = container,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_permissions_banner")
                        .clickable(onClick = onOpenPermissions),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = stringResource(R.string.cd_permissions_info),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activeUser.role.displayName} Dashboard Scope",
                                style = MaterialTheme.typography.titleSmall,
                                color = onContainer,
                            )
                            Text(
                                text = when (activeUser.role) {
                                    UserRole.STUDENT -> "Book both divisions • Private sessions only"
                                    UserRole.TEACHER -> "Manage Tutoring lessons • Skill Share read-only"
                                    UserRole.SKILL_SHARER -> "Host workshops • Join peer skills • Tutoring read-only"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = onContainer.copy(alpha = 0.85f),
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Inspect permissions",
                            tint = onContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Role-tailored KPI metrics
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    MetricTile(
                        label = metrics.firstLabel,
                        value = metrics.firstValue,
                        accent = if (activeUser.role == UserRole.SKILL_SHARER) ext.skillShareAccent else ext.tutoringAccent,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = metrics.secondLabel,
                        value = metrics.secondValue,
                        accent = ext.warning,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = metrics.thirdLabel,
                        value = metrics.thirdValue,
                        accent = ext.success,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Two Learning Divisions Showcase
            item {
                Text(
                    text = "Two Learning Divisions",
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onBackground,
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DivisionSpotlightCard(
                        division = Division.HOME_TUTORING,
                        bannerRes = R.drawable.img_3d_tutoring,
                        bannerCd = stringResource(R.string.cd_tutoring_banner),
                        roleTag = when (activeUser.role) {
                            UserRole.STUDENT -> "Can Request"
                            UserRole.TEACHER -> "Your Division • Host"
                            UserRole.SKILL_SHARER -> "View Only"
                        },
                        onClick = { onOpenDivision(Division.HOME_TUTORING) },
                        testTag = "division_card_tutoring",
                    )
                    DivisionSpotlightCard(
                        division = Division.SKILL_SHARE,
                        bannerRes = R.drawable.img_3d_skillshare,
                        bannerCd = stringResource(R.string.cd_skillshare_banner),
                        roleTag = when (activeUser.role) {
                            UserRole.STUDENT -> "Can Join"
                            UserRole.TEACHER -> "View Only"
                            UserRole.SKILL_SHARER -> "Your Division • Host & Peer"
                        },
                        onClick = { onOpenDivision(Division.SKILL_SHARE) },
                        testTag = "division_card_skillshare",
                    )
                }
            }

            // Community Mentors & Pros Showcase Strip
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Community Mentors & Pros",
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onBackground,
                    )
                    Text(
                        text = "Explore",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.primary,
                        modifier = Modifier
                            .clickable { onOpenDivision(Division.SKILL_SHARE) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(ShowcaseCatalog.Members, key = { it.id }) { member ->
                        ShowcaseMemberCard(
                            member = member,
                            onClick = {
                                if (member.roleLabel.contains("Working Pro")) {
                                    onOpenReferrals()
                                } else if (member.roleLabel.contains("Teacher")) {
                                    onOpenDivision(Division.HOME_TUTORING)
                                } else {
                                    onOpenDivision(Division.SKILL_SHARE)
                                }
                            },
                        )
                    }
                }
            }

            // Actionable Queue / Upcoming Sessions (strictly scoped)
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = when (activeUser.role) {
                            UserRole.STUDENT -> "Your Active Sessions"
                            UserRole.TEACHER, UserRole.SKILL_SHARER -> "Action Queue"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onBackground,
                    )
                    Text(
                        text = "See all",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.primary,
                        modifier = Modifier
                            .clickable(onClick = onOpenSessions)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }

            if (prioritySessions.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = "All caught up",
                        subtitle = when (activeUser.role) {
                            UserRole.STUDENT -> "Browse Home Tutoring or Skill Share to request your next session."
                            UserRole.TEACHER -> "No pending student requests right now."
                            UserRole.SKILL_SHARER -> "No pending workshop requests right now."
                        },
                    )
                }
            } else {
                items(prioritySessions, key = { "dash_req_${it.id}" }) { session ->
                    DashboardSessionCard(
                        activeUser = activeUser,
                        session = session,
                        onAccept = { onAcceptRequest(session) },
                        onDecline = { onDeclineRequest(session) },
                        onOpenAll = onOpenSessions,
                    )
                }
            }

            // Host-only section: My Published Listings
            if (activeUser.role != UserRole.STUDENT) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (activeUser.role == UserRole.TEACHER) {
                            "My Tutoring Lessons (${myListings.size})"
                        } else {
                            "My Skill Workshops (${myListings.size})"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onBackground,
                    )
                }
                if (myListings.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No published listings yet",
                            subtitle = "Tap the + button below to publish in your permitted division.",
                        )
                    }
                } else {
                    items(myListings, key = { "owned_${it.id}" }) { listing ->
                        OwnedListingRow(
                            listing = listing,
                            onEdit = { onEditListing(listing) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: Int,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, cs.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineLarge,
                color = cs.onSurface,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DivisionSpotlightCard(
    division: Division,
    bannerRes: Int,
    bannerCd: String,
    roleTag: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val ext = SkillShareThemeTokens.extended
    val accent = if (division == Division.HOME_TUTORING) ext.tutoringAccent else ext.skillShareAccent
    val icon = if (division == Division.HOME_TUTORING) Icons.AutoMirrored.Rounded.MenuBook else Icons.Rounded.Palette
    val overlayInk = if (division == Division.HOME_TUTORING) Color(0xFF0A2A52) else Color(0xFF5A1D0D)
    val washStart = if (division == Division.HOME_TUTORING) Color(0xE8E6F2FF) else Color(0xE8FFF0EC)
    val washMid = if (division == Division.HOME_TUTORING) Color(0xB8E6F2FF) else Color(0xB8FFF0EC)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 7.2f)
            .clip(MaterialTheme.shapes.large)
            .testTag(testTag)
            .clickable(onClick = onClick),
    ) {
        EditorialImage(
            resId = bannerRes,
            contentDescription = bannerCd,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to washStart,
                        0.52f to washMid,
                        0.85f to Color.Transparent,
                    )
                ),
        )
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
        ) {
            Surface(
                color = accent,
                shape = RoundedCornerShape(999.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = roleTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Column(modifier = Modifier.fillMaxWidth(0.66f)) {
                Text(
                    text = division.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = overlayInk,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = division.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = overlayInk.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DashboardSessionCard(
    activeUser: UserProfile,
    session: SessionRequestItem,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onOpenAll: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended
    val canRespond = RolePermissionPolicy.canAcceptOrDecline(activeUser, session)
    val counterpartName = if (session.hostId == activeUser.id) session.requesterName else session.hostName
    val counterpartRoleLabel = if (session.hostId == activeUser.id) "From" else "With"

    Surface(
        color = cs.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenAll),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DivisionBadge(division = session.division)
                Spacer(Modifier.weight(1f))
                StatusPill(status = session.status)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = session.listingTitle,
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "${session.preferredSlot} • $counterpartRoleLabel $counterpartName",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
            if (canRespond) {
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = onDecline,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dash_decline_${session.id}"),
                    ) {
                        Text(stringResource(R.string.action_decline))
                    }
                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.success),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dash_accept_${session.id}"),
                    ) {
                        Text(stringResource(R.string.action_accept))
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnedListingRow(
    listing: ListingItem,
    onEdit: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = listing.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!listing.isActive) {
                        Icon(
                            imageVector = Icons.Rounded.PauseCircle,
                            contentDescription = "Paused",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Paused",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${listing.durationLabel} • ${listing.mode.displayName} • ${listing.feeLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                if (listing.location.isNotBlank()) {
                    Text(
                        text = listing.location,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_owned_listing_${listing.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.action_edit),
                    tint = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ShowcaseMemberCard(
    member: ShowcaseMember,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended
    val initials = remember(member.fullName) {
        member.fullName
            .split(" ")
            .filter { it.isNotBlank() && !it.endsWith(".") }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "S" }
    }
    Surface(
        color = cs.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, cs.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .width(196.dp)
            .testTag("showcase_member_${member.id}")
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                UserAvatar(
                    initials = initials,
                    colorIndex = member.avatarColorIndex,
                    size = 42.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = member.fullName,
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (member.verified) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Sample verified member",
                                tint = ext.tutoringAccent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Text(
                        text = member.roleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = member.specialty,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                SessionModeBadge(mode = member.mode)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = member.city,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
