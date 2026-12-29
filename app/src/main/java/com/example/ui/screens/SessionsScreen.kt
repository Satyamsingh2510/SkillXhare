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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NoteType
import com.example.data.RolePermissionPolicy
import com.example.data.SessionNoteItem
import com.example.data.SessionRequestItem
import com.example.data.SessionStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.SessionFilter
import com.example.ui.components.DivisionBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.SkillShareThemeTokens

@Composable
fun SessionsScreen(
    activeUser: UserProfile,
    selectedFilter: SessionFilter,
    allScopedSessions: List<SessionRequestItem>,
    filteredSessions: List<SessionRequestItem>,
    onSelectFilter: (SessionFilter) -> Unit,
    onAccept: (SessionRequestItem) -> Unit,
    onDecline: (SessionRequestItem) -> Unit,
    onComplete: (SessionRequestItem) -> Unit,
    onCancel: (SessionRequestItem) -> Unit,
    onOpenNotes: (SessionRequestItem) -> Unit,
    contentPadding: PaddingValues,
) {
    val cs = MaterialTheme.colorScheme
    val counts = mapOf(
        SessionFilter.PENDING to allScopedSessions.count { it.status == SessionStatus.PENDING },
        SessionFilter.UPCOMING to allScopedSessions.count { it.status == SessionStatus.ACCEPTED },
        SessionFilter.COMPLETED to allScopedSessions.count {
            it.status == SessionStatus.COMPLETED || it.status == SessionStatus.DECLINED || it.status == SessionStatus.CANCELLED
        },
    )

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            item {
                Text(
                    text = "My Sessions",
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onBackground,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Firestore-scoped to ${activeUser.fullName}'s bookings & hosted classes",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            item {
                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        SessionFilter.entries.forEach { tab ->
                            val selected = tab == selectedFilter
                            val count = counts[tab] ?: 0
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(if (selected) cs.primary else Color.Transparent)
                                    .testTag("session_tab_${tab.name.lowercase()}")
                                    .clickable { onSelectFilter(tab) },
                            ) {
                                Text(
                                    text = "${tab.label} ($count)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            if (filteredSessions.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = "No ${selectedFilter.label.lowercase()} sessions",
                        subtitle = "Bookings tied to your ${activeUser.role.displayName} account will sync here automatically.",
                    )
                }
            } else {
                items(filteredSessions, key = { it.id }) { session ->
                    SessionDetailCard(
                        activeUser = activeUser,
                        session = session,
                        onAccept = { onAccept(session) },
                        onDecline = { onDecline(session) },
                        onComplete = { onComplete(session) },
                        onCancel = { onCancel(session) },
                        onOpenNotes = { onOpenNotes(session) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionDetailCard(
    activeUser: UserProfile,
    session: SessionRequestItem,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onComplete: () -> Unit,
    onCancel: () -> Unit,
    onOpenNotes: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended
    val isHost = session.hostId == activeUser.id
    val canRespond = RolePermissionPolicy.canAcceptOrDecline(activeUser, session)
    val canComplete = RolePermissionPolicy.canMarkComplete(activeUser, session)
    val canCancel = RolePermissionPolicy.canCancelRequest(activeUser, session)
    val allowedNotes = RolePermissionPolicy.allowedNoteTypes(activeUser, session)

    Surface(
        color = cs.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, cs.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("session_card_${session.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DivisionBadge(division = session.division)
                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = if (isHost) "Hosting" else "Attending",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                StatusPill(status = session.status)
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = session.listingTitle,
                style = MaterialTheme.typography.titleLarge,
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
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "${session.preferredSlot} • ${if (isHost) "Student: ${session.requesterName}" else "Host: ${session.hostName}"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
            if (session.message.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "\"${session.message}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurface.copy(alpha = 0.85f),
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = cs.outlineVariant)
            Spacer(Modifier.height(10.dp))

            if (canRespond) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = onDecline,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("session_decline_${session.id}"),
                    ) {
                        Text(stringResource(R.string.action_decline))
                    }
                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.success),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("session_accept_${session.id}"),
                    ) {
                        Text(stringResource(R.string.action_accept))
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (canCancel) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("session_cancel_${session.id}"),
                    ) {
                        Text("Cancel Request", color = cs.error)
                    }
                }
                if (canComplete) {
                    Button(
                        onClick = onComplete,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.success),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("session_complete_${session.id}"),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_complete))
                    }
                }
                TextButton(
                    onClick = onOpenNotes,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("session_notes_${session.id}"),
                ) {
                    Icon(Icons.Rounded.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (allowedNotes.isNotEmpty()) "Notes" else "View Notes")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionNotesSheet(
    activeUser: UserProfile,
    session: SessionRequestItem,
    notesState: UiState<List<SessionNoteItem>>,
    formError: String?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (NoteType, String) -> Unit,
) {
    val allowedTypes = remember(activeUser, session) {
        RolePermissionPolicy.allowedNoteTypes(activeUser, session)
    }
    var selectedType by remember(allowedTypes) {
        mutableStateOf(allowedTypes.firstOrNull() ?: NoteType.STUDENT_REFLECTION)
    }
    var content by remember { mutableStateOf("") }
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended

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
            Text(
                text = "Session Notes",
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onSurface,
            )
            Text(
                text = session.listingTitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )

            when (notesState) {
                is UiState.Loading -> Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
                is UiState.Error -> Text(
                    text = notesState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.error,
                )
                is UiState.Success -> {
                    if (notesState.data.isEmpty()) {
                        Text(
                            text = "No notes recorded yet for this session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    } else {
                        notesState.data.forEach { note ->
                            val (bg, fg) = when (note.noteType) {
                                NoteType.HOMEWORK -> ext.warningContainer to ext.onWarningContainer
                                NoteType.MENTOR_FEEDBACK -> ext.tutoringContainer to ext.onTutoringContainer
                                NoteType.STUDENT_REFLECTION -> ext.skillShareContainer to ext.onSkillShareContainer
                            }
                            Surface(
                                color = bg.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = note.noteType.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = fg,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "• ${note.authorName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (allowedTypes.isNotEmpty()) {
                HorizontalDivider(color = cs.outlineVariant)
                Text(
                    text = "Add note (${activeUser.role.displayName})",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    allowedTypes.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.displayName) },
                        )
                    }
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = {
                        Text(
                            when (selectedType) {
                                NoteType.HOMEWORK -> "Homework assignment"
                                NoteType.MENTOR_FEEDBACK -> "Feedback or practice tips"
                                NoteType.STUDENT_REFLECTION -> "What you learned or questions"
                            }
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_content_input"),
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
                        Text(stringResource(R.string.action_close))
                    }
                    Button(
                        onClick = {
                            onSave(selectedType, content)
                            content = ""
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("note_save_button"),
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            } else {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }
        }
    }
}
