package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BadgeDefinition
import com.example.data.DailyGoalDefinition
import com.example.data.DailyProgressItem
import com.example.data.SpotlightOffer
import com.example.data.UserProfile
import com.example.data.VerificationStatus
import com.example.ui.theme.SkillShareThemeTokens

@Composable
fun PerkBalanceChip(
    balance: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = SkillShareThemeTokens.extended
    Surface(
        color = ext.warningContainer,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.35f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .testTag("perk_wallet_chip")
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AccountBalanceWallet,
                contentDescription = "Perk Wallet",
                tint = ext.onWarningContainer,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "$balance cr",
                style = MaterialTheme.typography.labelLarge,
                color = ext.onWarningContainer,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun VerificationBadgePill(
    status: VerificationStatus,
    modifier: Modifier = Modifier,
) {
    val ext = SkillShareThemeTokens.extended
    val cs = MaterialTheme.colorScheme
    val (bg, fg, label) = when (status) {
        VerificationStatus.CHECKLIST_COMPLETE -> Triple(ext.successContainer, ext.onSuccessContainer, "Docs Checked")
        VerificationStatus.PENDING_REVIEW -> Triple(ext.warningContainer, ext.onWarningContainer, "Review Pending")
        VerificationStatus.NONE -> Triple(cs.surfaceContainerHigh, cs.onSurfaceVariant, "Unverified")
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun DailyMomentumCard(
    user: UserProfile,
    todayProgress: DailyProgressItem,
    totalGoalsToday: Int,
    onOpenWallet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended
    val animatedXp by animateFloatAsState(
        targetValue = user.levelProgressFraction,
        animationSpec = spring(),
        label = "xpProgress",
    )

    Surface(
        color = cs.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, cs.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Streak Flame pill
                Surface(
                    color = ext.skillShareContainer,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Daily streak",
                            tint = ext.skillShareAccent,
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text(
                                text = "${user.streakCount}d streak",
                                style = MaterialTheme.typography.titleSmall,
                                color = ext.onSkillShareContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Best ${user.longestStreak}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.onSkillShareContainer.copy(alpha = 0.8f),
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                PerkBalanceChip(
                    balance = user.perkBalance,
                    onClick = onOpenWallet,
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ext.warning,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Level ${user.level} • ${user.xpPoints} XP",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = "${todayProgress.completedGoalIds.size}/$totalGoalsToday done today",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { animatedXp },
                color = ext.warning,
                trackColor = cs.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )

            Spacer(Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${200 - user.xpIntoCurrentLevel} XP to Level ${user.level + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
                Text(
                    text = "Every 3-day streak adds +20 cr bonus",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.skillShareAccent,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
fun DailyGoalsChecklistCard(
    goals: List<DailyGoalDefinition>,
    completedIds: List<String>,
    onCompleteGoal: (DailyGoalDefinition) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended

    Surface(
        color = cs.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Today's Goals",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    color = ext.successContainer,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = "${completedIds.size}/${goals.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.onSuccessContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            goals.forEach { goal ->
                val done = goal.id in completedIds
                val rowBg by animateColorAsState(
                    targetValue = if (done) ext.successContainer.copy(alpha = 0.55f) else cs.surfaceContainerLow,
                    animationSpec = spring(),
                    label = "goalRowBg",
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(rowBg)
                        .testTag("daily_goal_${goal.id}")
                        .clickable(enabled = !done) { onCompleteGoal(goal) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (done) "Completed" else "Tap to complete",
                        tint = if (done) ext.success else cs.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = goal.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (done) cs.onSurfaceVariant else cs.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                        )
                        Text(
                            text = goal.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = if (done) cs.surfaceContainerHigh else ext.warningContainer,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = if (done) "Done" else "+${goal.creditReward} cr",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (done) cs.onSurfaceVariant else ext.onWarningContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BadgeShelfRow(
    badges: List<BadgeDefinition>,
    unlockedIds: List<String>,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        items(badges, key = { it.id }) { badge ->
            val unlocked = badge.id in unlockedIds
            Surface(
                color = if (unlocked) ext.warningContainer else cs.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (unlocked) ext.warning.copy(alpha = 0.45f) else cs.outlineVariant,
                ),
                modifier = Modifier.width(132.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (unlocked) ext.warning else cs.surfaceContainerHigh),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = badge.title,
                            tint = if (unlocked) Color.White else cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = badge.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (unlocked) ext.onWarningContainer else cs.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = badge.requirement,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unlocked) ext.onWarningContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun FeaturedSpotlightCard(
    offer: SpotlightOffer,
    visible: Boolean = true,
    onAction: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended

    AnimatedVisibility(visible = visible, modifier = modifier) {
        Surface(
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, ext.tutoringAccent.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .clickable(onClick = onAction),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(ext.tutoringContainer, ext.skillShareContainer),
                        )
                    )
                    .padding(16.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (offer.opensReferrals) Icons.Rounded.Work else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = ext.onTutoringContainer,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = offer.eyebrow,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.onTutoringContainer,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (onDismiss != null) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("dismiss_spotlight_${offer.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss spotlight",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = offer.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = ext.onTutoringContainer,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = offer.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.onTutoringContainer.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = offer.ctaLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.tutoringAccent,
                            fontWeight = FontWeight.Bold,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = ext.tutoringAccent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
