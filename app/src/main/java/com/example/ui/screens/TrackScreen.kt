package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Complaint
import com.example.ui.TrackUiState
import com.example.ui.components.ComplaintCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FooterDisclaimer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackScreen(
    trackState: TrackUiState,
    recentIds: List<String>,
    onQueryChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    onQuickPickId: (String) -> Unit,
    onCopyId: (String) -> Unit,
    onShareComplaint: (Complaint) -> Unit,
    onGoToSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("track_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.track_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.track_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = trackState.query,
                        onValueChange = onQueryChange,
                        label = { Text(stringResource(R.string.label_track_id)) },
                        placeholder = { Text(stringResource(R.string.hint_track_id)) },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null
                            )
                        },
                        trailingIcon = if (trackState.query.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { onQueryChange("") },
                                    modifier = Modifier.testTag("track_clear_button")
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
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboardController?.hide()
                                onSearchClick()
                            }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("track_id_input")
                    )

                    Button(
                        onClick = {
                            keyboardController?.hide()
                            onSearchClick()
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("track_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_search),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (recentIds.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.recent_ids_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                recentIds.take(5).forEach { id ->
                                    AssistChip(
                                        onClick = {
                                            keyboardController?.hide()
                                            onQuickPickId(id)
                                        },
                                        label = { Text(id) },
                                        modifier = Modifier.testTag("recent_id_chip_$id")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            when {
                !trackState.hasSearched -> {
                    EmptyStateCard(
                        icon = Icons.Outlined.Search,
                        title = stringResource(R.string.track_prompt_title),
                        body = stringResource(R.string.track_prompt_body),
                        action = if (recentIds.isEmpty()) {
                            {
                                FilledTonalButton(
                                    onClick = onGoToSubmit,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("track_empty_submit_button")
                                ) {
                                    Text(stringResource(R.string.cta_submit_issue))
                                }
                            }
                        } else {
                            null
                        }
                    )
                }

                trackState.foundComplaint != null -> {
                    val found = trackState.foundComplaint
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ComplaintCard(
                            complaint = found,
                            showTimeline = true,
                            onCopyId = { onCopyId(found.id) }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onShareComplaint(found) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("track_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.btn_share_summary))
                            }
                        }
                    }
                }

                else -> {
                    EmptyStateCard(
                        icon = Icons.Outlined.SearchOff,
                        title = stringResource(R.string.track_empty_title),
                        body = stringResource(R.string.track_empty_body)
                    )
                }
            }
        }

        item {
            FooterDisclaimer()
        }
    }
}
