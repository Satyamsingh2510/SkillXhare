package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.data.RolePermissionPolicy
import com.example.data.UserRole
import com.example.ui.components.PermissionRowItem
import com.example.ui.theme.SkillShareThemeTokens

@Composable
fun RoleOnboardingScreen(
    suggestedName: String,
    suggestedHandle: String,
    isBusy: Boolean,
    formError: String?,
    onSubmit: (fullName: String, handle: String, role: UserRole, specialty: String, bio: String) -> Unit,
    onSignOut: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended

    var fullName by remember(suggestedName) { mutableStateOf(suggestedName) }
    var handle by remember(suggestedHandle) { mutableStateOf(suggestedHandle) }
    var selectedRole by remember { mutableStateOf(UserRole.STUDENT) }
    var specialty by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Choose Your Role",
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onBackground,
                )
                TextButton(onClick = onSignOut) {
                    Text("Sign Out")
                }
            }
            Text(
                text = "Your role is stored securely in Cloud Firestore and locked to prevent privilege escalation. Preview permissions below before confirming.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_name_input"),
            )

            OutlinedTextField(
                value = handle,
                onValueChange = { handle = it.lowercase() },
                label = { Text("Handle (lowercase, e.g. priya.nair)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_handle_input"),
            )

            Text(
                text = "Select SkillShare Role (Permanent)",
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                UserRole.entries.forEach { role ->
                    val selected = role == selectedRole
                    val accent = if (role == UserRole.SKILL_SHARER) ext.skillShareAccent else ext.tutoringAccent
                    val container = if (role == UserRole.SKILL_SHARER) ext.skillShareContainer else ext.tutoringContainer
                    val ink = if (role == UserRole.SKILL_SHARER) ext.onSkillShareContainer else ext.onTutoringContainer
                    val icon = when (role) {
                        UserRole.STUDENT -> Icons.Rounded.School
                        UserRole.TEACHER -> Icons.Rounded.MenuBook
                        UserRole.SKILL_SHARER -> Icons.Rounded.Palette
                    }
                    Surface(
                        color = if (selected) container else cs.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) accent else cs.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_role_${role.name.lowercase()}")
                            .clickable { selectedRole = role },
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) ink else cs.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = role.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) ink else cs.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Surface(
                color = cs.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Text(
                        text = "${selectedRole.displayName} Permissions enforced by Firestore",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                    )
                    RolePermissionPolicy.describeCapabilities(selectedRole).forEach { cap ->
                        PermissionRowItem(
                            title = cap.title,
                            description = cap.description,
                            granted = cap.granted,
                            scopeNote = cap.scopeNote,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = specialty,
                onValueChange = { specialty = it },
                label = {
                    Text(
                        when (selectedRole) {
                            UserRole.STUDENT -> "Grade / Interests"
                            UserRole.TEACHER -> "Subjects Taught"
                            UserRole.SKILL_SHARER -> "Skills You Share"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Short Bio (optional)") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            AnimatedVisibility(visible = formError != null) {
                Text(
                    text = formError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.error,
                )
            }

            Button(
                onClick = { onSubmit(fullName, handle, selectedRole, specialty, bio) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedRole == UserRole.SKILL_SHARER) {
                        ext.skillShareAccent
                    } else {
                        ext.tutoringAccent
                    },
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_submit_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = cs.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Text("Enter ${selectedRole.displayName} Dashboard")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
