package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BanglaUtils
import com.example.data.model.CivicConstants
import com.example.data.model.Complaint
import com.example.data.model.ComplaintStatus
import com.example.ui.ComplaintStats
import com.example.ui.ManageUiState
import com.example.ui.components.ComplaintCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FooterDisclaimer
import com.example.ui.components.NoticeBanner
import com.example.ui.theme.LocalUnionColors

@Composable
fun AdminScreen(
    manageState: ManageUiState,
    stats: ComplaintStats,
    isAdmin: Boolean,
    isLoading: Boolean,
    loadError: String?,
    onFilterChange: (ComplaintStatus?) -> Unit,
    onSearchChange: (String) -> Unit,
    onUpdateStatus: (String, ComplaintStatus) -> Unit,
    onRequestEdit: (Complaint) -> Unit,
    onEditTextChange: (String) -> Unit,
    onDismissEdit: () -> Unit,
    onConfirmEdit: () -> Unit,
    onRequestDelete: (Complaint) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onCopyId: (String) -> Unit,
    onGoToSubmit: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unionColors = LocalUnionColors.current

    if (manageState.pendingDeleteComplaint != null) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text(stringResource(R.string.dialog_delete_title)) },
            text = {
                Text(
                    "${stringResource(R.string.dialog_delete_body)}\n(${manageState.pendingDeleteComplaint.id})"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = unionColors.dangerInk),
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text(stringResource(R.string.btn_confirm_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissDelete,
                    modifier = Modifier.testTag("cancel_delete_button")
                ) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    if (manageState.editingComplaint != null) {
        AlertDialog(
            onDismissRequest = onDismissEdit,
            title = { Text(stringResource(R.string.dialog_edit_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = manageState.editingComplaint.id,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = manageState.editingDetailsText,
                        onValueChange = onEditTextChange,
                        minLines = 3,
                        maxLines = 6,
                        supportingText = {
                            Text(
                                "${BanglaUtils.toBanglaDigits(manageState.editingDetailsText.length)}/${BanglaUtils.toBanglaDigits(CivicConstants.MAX_DETAILS_LENGTH)}"
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_details_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmEdit,
                    enabled = !manageState.isSavingEdit && manageState.editingDetailsText.trim().isNotEmpty(),
                    modifier = Modifier.testTag("confirm_edit_button")
                ) {
                    Text(stringResource(R.string.btn_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissEdit,
                    modifier = Modifier.testTag("cancel_edit_button")
                ) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("manage_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isAdmin) stringResource(R.string.admin_title)
                        else stringResource(R.string.my_complaints_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        color = if (isAdmin) unionColors.statusDoneBg
                        else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isAdmin) Icons.Outlined.VerifiedUser else Icons.Outlined.CloudDone,
                                contentDescription = null,
                                tint = if (isAdmin) unionColors.statusDoneInk
                                else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isAdmin) stringResource(R.string.admin_badge)
                                else stringResource(R.string.cloud_synced_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAdmin) unionColors.statusDoneInk
                                else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onRetry,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("manage_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            NoticeBanner(
                text = if (isAdmin) stringResource(R.string.admin_access_notice)
                else stringResource(R.string.citizen_privacy_notice),
                icon = if (isAdmin) Icons.Outlined.VerifiedUser else Icons.Outlined.Lock
            )
        }

        if (loadError != null) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ErrorOutline,
                    title = stringResource(R.string.error_load_title),
                    body = loadError,
                    action = {
                        FilledTonalButton(
                            onClick = onRetry,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("manage_retry_button")
                        ) {
                            Text(stringResource(R.string.btn_retry))
                        }
                    }
                )
            }
        } else if (isLoading && stats.total == 0) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(R.string.loading_cloud_data),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            if (stats.total > 0) {
                item {
                    OutlinedTextField(
                        value = manageState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(stringResource(R.string.search_complaints_hint)) },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null
                            )
                        },
                        trailingIcon = if (manageState.searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.testTag("manage_clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search)
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manage_search_input")
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = manageState.selectedFilter == null,
                                onClick = { onFilterChange(null) },
                                label = {
                                    Text("${stringResource(R.string.filter_all)} (${BanglaUtils.toBanglaDigits(stats.total)})")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("manage_filter_all")
                            )
                        }
                        item {
                            FilterChip(
                                selected = manageState.selectedFilter == ComplaintStatus.REVIEW,
                                onClick = { onFilterChange(ComplaintStatus.REVIEW) },
                                label = {
                                    Text("${stringResource(R.string.status_review)} (${BanglaUtils.toBanglaDigits(stats.reviewCount)})")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = unionColors.statusReviewBg,
                                    selectedLabelColor = unionColors.statusReviewInk
                                ),
                                modifier = Modifier.testTag("manage_filter_review")
                            )
                        }
                        item {
                            FilterChip(
                                selected = manageState.selectedFilter == ComplaintStatus.ACTION,
                                onClick = { onFilterChange(ComplaintStatus.ACTION) },
                                label = {
                                    Text("${stringResource(R.string.status_action)} (${BanglaUtils.toBanglaDigits(stats.actionCount)})")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = unionColors.statusActionBg,
                                    selectedLabelColor = unionColors.statusActionInk
                                ),
                                modifier = Modifier.testTag("manage_filter_action")
                            )
                        }
                        item {
                            FilterChip(
                                selected = manageState.selectedFilter == ComplaintStatus.DONE,
                                onClick = { onFilterChange(ComplaintStatus.DONE) },
                                label = {
                                    Text("${stringResource(R.string.status_done)} (${BanglaUtils.toBanglaDigits(stats.doneCount)})")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = unionColors.statusDoneBg,
                                    selectedLabelColor = unionColors.statusDoneInk
                                ),
                                modifier = Modifier.testTag("manage_filter_done")
                            )
                        }
                    }
                }
            }

            if (stats.total == 0) {
                item {
                    EmptyStateCard(
                        icon = if (isAdmin) Icons.Outlined.AdminPanelSettings else Icons.Outlined.Inbox,
                        title = stringResource(R.string.admin_empty_title),
                        body = stringResource(R.string.admin_empty_body),
                        action = {
                            FilledTonalButton(
                                onClick = onGoToSubmit,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("manage_empty_submit_button")
                            ) {
                                Text(stringResource(R.string.cta_submit_issue))
                            }
                        }
                    )
                }
            } else if (manageState.filteredComplaints.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Inbox,
                        title = stringResource(R.string.admin_filter_empty),
                        body = stringResource(R.string.search_complaints_hint)
                    )
                }
            } else {
                items(manageState.filteredComplaints, key = { it.id }) { complaint ->
                    ComplaintCard(
                        complaint = complaint,
                        showAdminControls = isAdmin,
                        showOwnerControls = !isAdmin,
                        onCopyId = { onCopyId(complaint.id) },
                        onStatusSelected = if (isAdmin) {
                            { newStatus -> onUpdateStatus(complaint.id, newStatus) }
                        } else {
                            null
                        },
                        onEditClicked = if (!isAdmin) {
                            { onRequestEdit(complaint) }
                        } else {
                            null
                        },
                        onDeleteClicked = { onRequestDelete(complaint) }
                    )
                }
            }
        }

        item {
            FooterDisclaimer()
        }
    }
}
