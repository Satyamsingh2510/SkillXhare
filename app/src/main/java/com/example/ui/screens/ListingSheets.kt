package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Division
import com.example.data.ListingItem
import com.example.data.RolePermissionPolicy
import com.example.data.SessionMode
import com.example.data.UserProfile
import com.example.ui.components.DivisionBadge
import com.example.ui.components.PermissionRowItem
import com.example.ui.theme.SkillShareThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailSheet(
    activeUser: UserProfile,
    listing: ListingItem,
    onDismiss: () -> Unit,
    onRequestSession: () -> Unit,
    onEditListing: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            ListingDetailContent(
                activeUser = activeUser,
                listing = listing,
                onRequestSession = onRequestSession,
                onEditListing = onEditListing,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestSessionSheet(
    listing: ListingItem,
    formError: String?,
    onDismiss: () -> Unit,
    onSubmit: (preferredSlot: String, message: String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended
    val accent = if (listing.division == Division.HOME_TUTORING) ext.tutoringAccent else ext.skillShareAccent
    var preferredSlot by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val quickSlots = listOf("Fri, 5:00 PM", "Sat, 11:00 AM", "Sun, 4:00 PM")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cs.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            DivisionBadge(division = listing.division)
            Text(
                text = "Request Session",
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onSurface,
            )
            Text(
                text = "${listing.title} with ${listing.ownerName}",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )

            Text(
                text = "Quick suggestions",
                style = MaterialTheme.typography.labelLarge,
                color = cs.onSurface,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickSlots) { slot ->
                    FilterChip(
                        selected = preferredSlot == slot,
                        onClick = { preferredSlot = slot },
                        label = { Text(slot) },
                    )
                }
            }

            OutlinedTextField(
                value = preferredSlot,
                onValueChange = { preferredSlot = it },
                label = { Text("Preferred Day & Time") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("request_slot_input"),
            )

            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Learning goal or note for host") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("request_message_input"),
            )

            AnimatedVisibility(visible = formError != null) {
                Text(
                    text = formError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.error,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = { onSubmit(preferredSlot, message) },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("request_submit_button"),
                ) {
                    Text("Send Request")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditListingSheet(
    division: Division,
    existing: ListingItem?,
    formError: String?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: String,
        description: String,
        level: String,
        format: String,
        durationLabel: String,
        feeLabel: String,
        amount: Int,
        location: String,
        mode: SessionMode,
        isActive: Boolean,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended
    val accent = if (division == Division.HOME_TUTORING) ext.tutoringAccent else ext.skillShareAccent

    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: division.categories.first()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var level by remember { mutableStateOf(existing?.level ?: "All Levels") }
    var format by remember {
        mutableStateOf(
            existing?.format ?: if (division == Division.HOME_TUTORING) "Home Visit" else "Local Studio"
        )
    }
    var duration by remember { mutableStateOf(existing?.durationLabel ?: "60 min") }
    var amountText by remember {
        mutableStateOf(
            when {
                existing != null -> existing.amount.toString()
                division == Division.HOME_TUTORING -> "450"
                else -> "300"
            }
        )
    }
    var fee by remember {
        mutableStateOf(
            existing?.feeLabel ?: if (division == Division.HOME_TUTORING) "₹450 / hr" else "₹300 / session"
        )
    }
    var location by remember { mutableStateOf(existing?.location ?: "Bengaluru") }
    var mode by remember { mutableStateOf(existing?.mode ?: SessionMode.HYBRID) }
    var isActive by remember { mutableStateOf(existing?.isActive ?: true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cs.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                DivisionBadge(division = division)
                if (existing != null && onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(stringResource(R.string.action_delete), color = cs.error)
                    }
                }
            }
            Text(
                text = if (existing == null) {
                    "New ${division.displayName} Listing"
                } else {
                    "Edit Listing"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onSurface,
            )
            Text(
                text = "Locked to your role's permitted division (${division.displayName}).",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Listing Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("listing_title_input"),
            )

            Text("Category", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(division.categories) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("What learners will cover") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("listing_description_input"),
            )

            Text("Session Mode", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SessionMode.entries) { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { mode = m },
                        label = { Text(m.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier.testTag("listing_mode_${m.name.lowercase()}"),
                    )
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Location / City (or Remote)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("listing_location_input"),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { digits ->
                        val clean = digits.filter(Char::isDigit).take(6)
                        amountText = clean
                        val parsed = clean.toIntOrNull() ?: 0
                        fee = if (parsed > 0) {
                            if (division == Division.HOME_TUTORING) "₹$parsed / hr" else "₹$parsed / session"
                        } else {
                            "₹0 • Skill Swap"
                        }
                    },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.42f)
                        .testTag("listing_amount_input"),
                )
                OutlinedTextField(
                    value = fee,
                    onValueChange = { fee = it },
                    label = { Text("Fee Label") },
                    singleLine = true,
                    modifier = Modifier.weight(0.58f),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { Text("Duration") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = level,
                    onValueChange = { level = it },
                    label = { Text("Level") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = format,
                onValueChange = { format = it },
                label = { Text("Session Format (e.g., Home Visit, Live Video)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (existing != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Visible to learners", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Pause to hide temporarily without deleting.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }

            AnimatedVisibility(visible = formError != null) {
                Text(
                    text = formError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.error,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        val amount = (amountText.toIntOrNull() ?: 0).coerceIn(0, 100000)
                        onSave(
                            title, category, description, level, format, duration, fee,
                            amount, location.ifBlank { "Flexible" }, mode, isActive
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("listing_save_button"),
                ) {
                    Text(if (existing == null) stringResource(R.string.action_create) else stringResource(R.string.action_update))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsBreakdownSheet(
    user: UserProfile,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cs.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "${user.role.displayName} Permissions",
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onSurface,
            )
            Text(
                text = "Enforced for ${user.fullName} both in the dashboard UI and inside Cloud Firestore security rules.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            RolePermissionPolicy.describeCapabilities(user.role).forEach { cap ->
                PermissionRowItem(
                    title = cap.title,
                    description = cap.description,
                    granted = cap.granted,
                    scopeNote = cap.scopeNote,
                )
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(stringResource(R.string.action_close))
            }
        }
    }
}
