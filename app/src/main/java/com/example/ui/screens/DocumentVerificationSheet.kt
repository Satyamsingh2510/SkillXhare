package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentVerificationItem
import com.example.data.VerificationDocType
import com.example.ui.components.VerificationBadgePill
import com.example.ui.theme.SkillShareThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentVerificationSheet(
    verifications: List<DocumentVerificationItem>,
    formError: String?,
    isBusy: Boolean,
    onSubmit: (
        documentType: VerificationDocType,
        issuer: String,
        maskedNumber: String,
        expiryDate: String,
        fileName: String,
        localPreviewUri: String,
        checklistReadable: Boolean,
        checklistNameMatches: Boolean,
        checklistValidDate: Boolean,
    ) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val ext = SkillShareThemeTokens.extended

    var docType by remember { mutableStateOf(VerificationDocType.GOVERNMENT_ID) }
    var issuer by remember { mutableStateOf("") }
    var maskedNumber by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var fileName by remember { mutableStateOf("") }
    var checkReadable by remember { mutableStateOf(false) }
    var checkNameMatches by remember { mutableStateOf(false) }
    var checkValidDate by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Google Play compliant — no storage permission needed)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            fileName = queryDisplayName(context, uri) ?: "document_photo.jpg"
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = ext.success,
                        modifier = Modifier.size(26.dp),
                    )
                    Column {
                        Text(
                            text = "Document Verification",
                            style = MaterialTheme.typography.headlineSmall,
                            color = cs.onSurface,
                        )
                        Text(
                            text = "Upload via Photo Picker, enter details & complete checklist",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }

            item {
                Surface(
                    color = cs.surfaceContainerLow,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Photos stay as a private local preview on your device. Only masked metadata and checklist status sync to Cloud Firestore.",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }

            item {
                Text("1. Choose Document Type", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VerificationDocType.entries) { type ->
                        FilterChip(
                            selected = docType == type,
                            onClick = { docType = type },
                            label = { Text(type.displayName) },
                        )
                    }
                }
                Text(
                    text = docType.helperHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
            }

            item {
                Text("2. Enter Document Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = issuer,
                        onValueChange = { issuer = it },
                        label = { Text("Issuing Authority / University / Company") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = maskedNumber,
                            onValueChange = { maskedNumber = it },
                            label = { Text("Last 4 / Ref ID") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = expiryDate,
                            onValueChange = { expiryDate = it },
                            label = { Text("Expiry (optional)") },
                            placeholder = { Text("MM/YYYY") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                Text("3. Attach Photo (Zero-Permission Picker)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                val uri = selectedUri
                if (uri != null) {
                    Surface(
                        color = cs.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Selected document preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(MaterialTheme.shapes.small),
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = fileName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        selectedUri = null
                                        fileName = ""
                                    },
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove image")
                                }
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("pick_verification_photo_button"),
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Select Document Photo")
                    }
                }
            }

            item {
                Text("4. Self-Check Verification Checklist", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                ChecklistRow("All corners and text are clearly readable", checkReadable) { checkReadable = it }
                ChecklistRow("Name on document matches my profile", checkNameMatches) { checkNameMatches = it }
                ChecklistRow("Document is current and not expired", checkValidDate) { checkValidDate = it }
            }

            item {
                AnimatedVisibility(visible = formError != null) {
                    Text(
                        text = formError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.error,
                    )
                }
                Button(
                    enabled = !isBusy,
                    onClick = {
                        onSubmit(
                            docType,
                            issuer,
                            maskedNumber,
                            expiryDate,
                            fileName,
                            selectedUri?.toString().orEmpty(),
                            checkReadable,
                            checkNameMatches,
                            checkValidDate,
                        )
                        if (issuer.trim().length >= 2 && maskedNumber.trim().length >= 2) {
                            issuer = ""
                            maskedNumber = ""
                            expiryDate = ""
                            selectedUri = null
                            fileName = ""
                            checkReadable = false
                            checkNameMatches = false
                            checkValidDate = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_verification_button"),
                ) {
                    Text(
                        if (checkReadable && checkNameMatches && checkValidDate) {
                            "Submit & Complete Checklist"
                        } else {
                            "Submit for Review"
                        },
                    )
                }
            }

            if (verifications.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    HorizontalDivider(color = cs.outlineVariant)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Submitted Documents (${verifications.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                items(verifications, key = { it.id }) { item ->
                    Surface(
                        color = cs.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.documentType.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${item.issuer} • •••• ${item.maskedNumber}" +
                                        if (item.expiryDate.isNotBlank()) " • Exp ${item.expiryDate}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                                if (item.fileName.isNotBlank()) {
                                    Text(
                                        text = "Attachment: ${item.fileName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.primary,
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                VerificationBadgePill(status = item.status)
                            }
                            IconButton(onClick = { onDelete(item.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove document",
                                    tint = cs.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistRow(
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onToggle(!checked) },
    ) {
        Checkbox(checked = checked, onCheckedChange = onToggle)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? =
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()
