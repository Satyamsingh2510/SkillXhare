package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GrowthCatalog
import com.example.data.RolePermissionPolicy
import com.example.data.UserProfile
import com.example.ui.components.BadgeShelfRow
import com.example.ui.components.DivisionBadge
import com.example.ui.components.PermissionRowItem
import com.example.ui.components.RoleBadge
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerificationBadgePill
import com.example.ui.theme.SkillShareThemeTokens

@Composable
fun ProfileScreen(
    activeUser: UserProfile,
    userEmail: String?,
    verificationCount: Int,
    formError: String?,
    isBusy: Boolean,
    onUpdateProfile: (
        fullName: String,
        handle: String,
        specialty: String,
        bio: String,
        city: String,
        phone: String,
        headline: String,
        experienceYears: Int,
        portfolioUrl: String,
        onSuccess: () -> Unit,
    ) -> Unit,
    onUpdateWorkingProfessional: (Boolean, String, String, String) -> Unit,
    onOpenVerification: () -> Unit,
    onOpenWallet: () -> Unit,
    onClearFormError: () -> Unit,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues,
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var proEnabled by remember(activeUser.workingProfessional) { mutableStateOf(activeUser.workingProfessional) }
    var companyName by remember(activeUser.companyName) { mutableStateOf(activeUser.companyName) }
    var jobTitle by remember(activeUser.jobTitle) { mutableStateOf(activeUser.jobTitle) }
    var workDomain by remember(activeUser.workDomain) { mutableStateOf(activeUser.workDomain) }

    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            // Core Identity Card
            item {
                Surface(
                    color = cs.surfaceContainerLowest,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(
                                initials = activeUser.initials,
                                colorIndex = activeUser.avatarColorIndex,
                                size = 56.dp,
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeUser.fullName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = cs.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "@${activeUser.handle}" +
                                        if (!userEmail.isNullOrBlank()) " • $userEmail" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    RoleBadge(role = activeUser.role)
                                    DivisionBadge(division = activeUser.primaryDivision)
                                }
                            }
                            IconButton(
                                onClick = {
                                    onClearFormError()
                                    showEditDialog = true
                                },
                                modifier = Modifier.testTag("profile_edit_button"),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit account details")
                            }
                        }

                        if (activeUser.headline.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = activeUser.headline,
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (activeUser.specialty.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = activeUser.specialty,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                            )
                        }
                        if (activeUser.bio.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = activeUser.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }

                        val hasMeta = activeUser.city.isNotBlank() ||
                            activeUser.phone.isNotBlank() ||
                            activeUser.portfolioUrl.isNotBlank() ||
                            activeUser.experienceYears > 0
                        if (hasMeta) {
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (activeUser.city.isNotBlank() || activeUser.experienceYears > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = listOfNotNull(
                                                activeUser.city.takeIf { it.isNotBlank() },
                                                activeUser.experienceYears.takeIf { it > 0 }?.let { "$it yrs experience" },
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (activeUser.phone.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "${activeUser.phone} (private)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (activeUser.portfolioUrl.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Link, contentDescription = null, tint = cs.primary, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = activeUser.portfolioUrl,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Working Professional Toggle Card (Unlocks Company Job Referrals)
            item {
                Surface(
                    color = cs.surfaceContainerLowest,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (proEnabled) ext.tutoringAccent.copy(alpha = 0.45f) else cs.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Work,
                                contentDescription = null,
                                tint = ext.tutoringAccent,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Working Professional Mode",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Unlock company job referrals & earn work perk credits",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = proEnabled,
                                onCheckedChange = { checked ->
                                    proEnabled = checked
                                    if (!checked) {
                                        onUpdateWorkingProfessional(false, companyName, jobTitle, workDomain)
                                    }
                                },
                                modifier = Modifier.testTag("working_pro_switch"),
                            )
                        }

                        AnimatedVisibility(visible = proEnabled) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 12.dp),
                            ) {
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
                                    label = { Text("Job Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = workDomain,
                                    onValueChange = { workDomain = it },
                                    label = { Text("Work Domain / Email Suffix (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    enabled = !isBusy,
                                    onClick = {
                                        onUpdateWorkingProfessional(true, companyName, jobTitle, workDomain)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_working_pro_button"),
                                ) {
                                    Text("Save Working Pro Details")
                                }
                            }
                        }
                    }
                }
            }

            // Document Verification Card
            item {
                Surface(
                    color = cs.surfaceContainerLowest,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_doc_verification_card")
                        .clickable(onClick = onOpenVerification),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = ext.success,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Document Verification",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (verificationCount > 0) {
                                    "$verificationCount submitted • Tap to manage or add"
                                } else {
                                    "Attach ID or degree via Photo Picker & checklist"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            VerificationBadgePill(status = activeUser.verificationStatus)
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open verification",
                            tint = cs.onSurfaceVariant,
                        )
                    }
                }
            }

            // Perk Wallet Shortcut
            item {
                Surface(
                    color = ext.warningContainer,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_open_wallet_card")
                        .clickable(onClick = onOpenWallet),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = ext.onWarningContainer,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Perk Wallet • ${activeUser.perkBalance} Credits",
                                style = MaterialTheme.typography.titleSmall,
                                color = ext.onWarningContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Redeem boosts, shields, and referral passes",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.onWarningContainer.copy(alpha = 0.85f),
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open wallet",
                            tint = ext.onWarningContainer,
                        )
                    }
                }
            }

            // Milestone Badges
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

            // Immutable Role Lock Banner
            item {
                Surface(
                    color = cs.surfaceContainerLow,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Core role (${activeUser.role.displayName}) is immutable in Firestore rules. Use Working Professional mode above for job referrals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Permissions for ${activeUser.role.displayName}",
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Mirrored 1:1 between UI controls, Repository checks, and deployed Firestore security rules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }

            items(RolePermissionPolicy.describeCapabilities(activeUser.role)) { cap ->
                PermissionRowItem(
                    title = cap.title,
                    description = cap.description,
                    granted = cap.granted,
                    scopeNote = cap.scopeNote,
                )
            }

            item {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            user = activeUser,
            formError = formError,
            onDismiss = {
                onClearFormError()
                showEditDialog = false
            },
            onSave = { name, handle, specialty, bio, city, phone, headline, expYears, portfolio ->
                onUpdateProfile(name, handle, specialty, bio, city, phone, headline, expYears, portfolio) {
                    showEditDialog = false
                }
            },
        )
    }
}

@Composable
private fun EditProfileDialog(
    user: UserProfile,
    formError: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, Int, String) -> Unit,
) {
    var name by remember { mutableStateOf(user.fullName) }
    var handle by remember { mutableStateOf(user.handle) }
    var headline by remember { mutableStateOf(user.headline) }
    var specialty by remember { mutableStateOf(user.specialty) }
    var bio by remember { mutableStateOf(user.bio) }
    var city by remember { mutableStateOf(user.city) }
    var phone by remember { mutableStateOf(user.phone) }
    var expText by remember { mutableStateOf(if (user.experienceYears > 0) user.experienceYears.toString() else "") }
    var portfolio by remember { mutableStateOf(user.portfolioUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Account Details") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it.lowercase() },
                    label = { Text("Handle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = headline,
                    onValueChange = { headline = it },
                    label = { Text("Headline (e.g., Senior Android Engineer)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = specialty,
                    onValueChange = { specialty = it },
                    label = { Text("Subjects / Skills Specialty") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f),
                    )
                    OutlinedTextField(
                        value = expText,
                        onValueChange = { expText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Exp yrs") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f),
                    )
                }
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone (private)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = portfolio,
                    onValueChange = { portfolio = it },
                    label = { Text("LinkedIn / Portfolio URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                AnimatedVisibility(visible = formError != null) {
                    Text(
                        text = formError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val years = (expText.toIntOrNull() ?: 0).coerceIn(0, 60)
                    onSave(name, handle, specialty, bio, city, phone, headline, years, portfolio)
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
