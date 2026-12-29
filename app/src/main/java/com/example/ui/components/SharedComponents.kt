package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.Division
import com.example.data.SessionMode
import com.example.data.SessionStatus
import com.example.data.UserRole
import com.example.ui.theme.SkillShareThemeTokens

@Composable
fun EditorialImage(
    @DrawableRes resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier,
    )
}

@Composable
fun UserAvatar(
    initials: String,
    colorIndex: Int,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val palette = SkillShareThemeTokens.extended.avatarPalette
    val bg = palette[colorIndex.coerceAtLeast(0) % palette.size]
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
    ) {
        Text(
            text = initials,
            style = if (size >= 52.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun RoleBadge(role: UserRole, modifier: Modifier = Modifier) {
    val ext = SkillShareThemeTokens.extended
    val (container, ink, icon) = when (role) {
        UserRole.STUDENT -> Triple(ext.tutoringContainer, ext.onTutoringContainer, Icons.Rounded.School)
        UserRole.TEACHER -> Triple(ext.tutoringAccent, ext.onTutoringAccent, Icons.AutoMirrored.Rounded.MenuBook)
        UserRole.SKILL_SHARER -> Triple(ext.skillShareContainer, ext.onSkillShareContainer, Icons.Rounded.Palette)
    }
    Surface(
        color = container,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = role.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = ink,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun DivisionBadge(division: Division, modifier: Modifier = Modifier) {
    val ext = SkillShareThemeTokens.extended
    val (container, ink) = when (division) {
        Division.HOME_TUTORING -> ext.tutoringContainer to ext.onTutoringContainer
        Division.SKILL_SHARE -> ext.skillShareContainer to ext.onSkillShareContainer
    }
    Surface(
        color = container,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier,
    ) {
        Text(
            text = division.shortName,
            style = MaterialTheme.typography.labelSmall,
            color = ink,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun StatusPill(status: SessionStatus, modifier: Modifier = Modifier) {
    val ext = SkillShareThemeTokens.extended
    val cs = MaterialTheme.colorScheme
    val (bg, fg) = when (status) {
        SessionStatus.PENDING -> ext.warningContainer to ext.onWarningContainer
        SessionStatus.ACCEPTED -> ext.tutoringContainer to ext.onTutoringContainer
        SessionStatus.COMPLETED -> ext.successContainer to ext.onSuccessContainer
        SessionStatus.DECLINED, SessionStatus.CANCELLED -> cs.errorContainer to cs.onErrorContainer
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier,
    ) {
        Text(
            text = status.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun PermissionRowItem(
    title: String,
    description: String,
    granted: Boolean,
    scopeNote: String,
    modifier: Modifier = Modifier,
) {
    val ext = SkillShareThemeTokens.extended
    val cs = MaterialTheme.colorScheme
    Surface(
        color = if (granted) cs.surfaceContainerLowest else cs.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(
            width = 1.dp,
            color = if (granted) ext.success.copy(alpha = 0.25f) else cs.outlineVariant,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(12.dp),
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                contentDescription = if (granted) "Allowed" else "Restricted",
                tint = if (granted) ext.success else cs.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (granted) cs.onSurface else cs.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        color = if (granted) ext.successContainer else cs.surfaceContainerHigh,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = scopeNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (granted) ext.onSuccessContainer else cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(cs.primaryContainer),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = cs.onPrimaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (action != null) {
                Spacer(Modifier.height(16.dp))
                action()
            }
        }
    }
}

@Composable
fun divisionAccentColor(division: Division): Color {
    val ext = SkillShareThemeTokens.extended
    return when (division) {
        Division.HOME_TUTORING -> ext.tutoringAccent
        Division.SKILL_SHARE -> ext.skillShareAccent
    }
}

@Composable
fun SessionModeBadge(mode: SessionMode, modifier: Modifier = Modifier) {
    val ext = SkillShareThemeTokens.extended
    val (bg, fg, icon) = when (mode) {
        SessionMode.ONLINE -> Triple(ext.tutoringContainer, ext.onTutoringContainer, Icons.Rounded.Videocam)
        SessionMode.OFFLINE -> Triple(ext.successContainer, ext.onSuccessContainer, Icons.Rounded.LocationOn)
        SessionMode.HYBRID -> Triple(ext.indigoContainer, ext.onIndigoContainer, Icons.Rounded.SyncAlt)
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
                imageVector = icon,
                contentDescription = mode.displayName,
                tint = fg,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = mode.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun SampleBadge(modifier: Modifier = Modifier) {
    val ext = SkillShareThemeTokens.extended
    Surface(
        color = ext.indigoContainer,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier,
    ) {
        Text(
            text = "Sample",
            style = MaterialTheme.typography.labelSmall,
            color = ext.onIndigoContainer,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun divisionContainerColor(division: Division): Color {
    val ext = SkillShareThemeTokens.extended
    return when (division) {
        Division.HOME_TUTORING -> ext.tutoringContainer
        Division.SKILL_SHARE -> ext.skillShareContainer
    }
}
