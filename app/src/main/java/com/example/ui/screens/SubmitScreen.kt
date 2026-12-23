package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BanglaUtils
import com.example.data.model.CivicConstants
import com.example.data.model.Complaint
import com.example.data.model.ComplaintCategory
import com.example.data.model.PrivacyMode
import com.example.ui.SubmitFormState
import com.example.ui.components.FooterDisclaimer
import com.example.ui.components.NoticeBanner
import com.example.ui.components.categoryIcon
import com.example.ui.theme.LocalUnionColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitScreen(
    form: SubmitFormState,
    onWardChange: (String) -> Unit,
    onVillageChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onDetailsChange: (String) -> Unit,
    onPrivacyModeChange: (PrivacyMode) -> Unit,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onConsentChange: (Boolean) -> Unit,
    onSubmitClick: () -> Unit,
    onCopyId: (String) -> Unit,
    onTrackId: (String) -> Unit,
    onStartNew: () -> Unit,
    modifier: Modifier = Modifier
) {
    var wardExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("submit_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val savedComplaint = form.submittedComplaint
        if (savedComplaint != null) {
            item {
                SubmitSuccessCard(
                    complaint = savedComplaint,
                    onCopyId = { onCopyId(savedComplaint.id) },
                    onTrackId = { onTrackId(savedComplaint.id) },
                    onStartNew = onStartNew
                )
            }
            item { FooterDisclaimer() }
            return@LazyColumn
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.submit_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.submit_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Ward and Village responsive layout
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val useTwoColumns = maxWidth >= 460.dp
                        val wardField: @Composable (Modifier) -> Unit = { fieldMod ->
                            ExposedDropdownMenuBox(
                                expanded = wardExpanded,
                                onExpandedChange = { wardExpanded = !wardExpanded },
                                modifier = fieldMod
                            ) {
                                OutlinedTextField(
                                    value = if (form.ward.isNotBlank()) {
                                        "${stringResource(R.string.label_ward_prefix)} ${form.ward}"
                                    } else {
                                        ""
                                    },
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(stringResource(R.string.label_ward)) },
                                    placeholder = { Text(stringResource(R.string.hint_ward)) },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = wardExpanded)
                                    },
                                    isError = form.wardError != null,
                                    supportingText = form.wardError?.let { err -> { Text(err) } },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                        .testTag("ward_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = wardExpanded,
                                    onDismissRequest = { wardExpanded = false }
                                ) {
                                    CivicConstants.WARDS_BN.forEach { ward ->
                                        DropdownMenuItem(
                                            text = {
                                                Text("${stringResource(R.string.label_ward_prefix)} $ward")
                                            },
                                            onClick = {
                                                onWardChange(ward)
                                                wardExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        val villageField: @Composable (Modifier) -> Unit = { fieldMod ->
                            OutlinedTextField(
                                value = form.village,
                                onValueChange = onVillageChange,
                                label = { Text(stringResource(R.string.label_village)) },
                                placeholder = { Text(stringResource(R.string.hint_village)) },
                                singleLine = true,
                                isError = form.villageError != null,
                                supportingText = form.villageError?.let { err -> { Text(err) } },
                                shape = RoundedCornerShape(12.dp),
                                modifier = fieldMod.testTag("village_input")
                            )
                        }

                        if (useTwoColumns) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                wardField(Modifier.weight(1f))
                                villageField(Modifier.weight(1.3f))
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                wardField(Modifier.fillMaxWidth())
                                villageField(Modifier.fillMaxWidth())
                            }
                        }
                    }

                    // Category selector
                    ExposedDropdownMenuBox(
                        expanded = categoryExpanded,
                        onExpandedChange = { categoryExpanded = !categoryExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = form.category,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.label_category)) },
                            placeholder = { Text(stringResource(R.string.hint_category)) },
                            leadingIcon = if (form.category.isNotBlank()) {
                                {
                                    Icon(
                                        imageVector = categoryIcon(ComplaintCategory.fromLabel(form.category)),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else {
                                null
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded)
                            },
                            isError = form.categoryError != null,
                            supportingText = form.categoryError?.let { err -> { Text(err) } },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("category_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false }
                        ) {
                            ComplaintCategory.entries.forEach { category ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = categoryIcon(category),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    text = {
                                        Column {
                                            Text(category.labelBn)
                                            Text(
                                                text = category.shortHintBn,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        onCategoryChange(category.labelBn)
                                        categoryExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Details multiline field
                    OutlinedTextField(
                        value = form.details,
                        onValueChange = onDetailsChange,
                        label = { Text(stringResource(R.string.label_details)) },
                        placeholder = { Text(stringResource(R.string.hint_details)) },
                        minLines = 4,
                        maxLines = 8,
                        isError = form.detailsError != null,
                        supportingText = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(form.detailsError ?: "")
                                Text(
                                    "${BanglaUtils.toBanglaDigits(form.details.length)}/${BanglaUtils.toBanglaDigits(CivicConstants.MAX_DETAILS_LENGTH)}"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("details_input")
                    )

                    // Identity choice (Named vs Anonymous)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.label_identity),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                PrivacyOptionRow(
                                    selected = form.privacyMode == PrivacyMode.NAMED,
                                    label = stringResource(R.string.identity_named),
                                    icon = Icons.Outlined.Person,
                                    onClick = { onPrivacyModeChange(PrivacyMode.NAMED) },
                                    testTag = "privacy_named_option"
                                )
                                PrivacyOptionRow(
                                    selected = form.privacyMode == PrivacyMode.ANONYMOUS,
                                    label = stringResource(R.string.identity_anonymous),
                                    icon = Icons.Outlined.Lock,
                                    onClick = { onPrivacyModeChange(PrivacyMode.ANONYMOUS) },
                                    testTag = "privacy_anonymous_option"
                                )
                            }
                        }
                    }

                    // Animated Name & Phone inputs when named mode is active
                    AnimatedVisibility(
                        visible = form.privacyMode == PrivacyMode.NAMED,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = form.reporterName,
                                onValueChange = onNameChange,
                                label = { Text(stringResource(R.string.label_name)) },
                                placeholder = { Text(stringResource(R.string.hint_name)) },
                                singleLine = true,
                                isError = form.nameError != null,
                                supportingText = form.nameError?.let { err -> { Text(err) } },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reporter_name_input")
                            )
                            OutlinedTextField(
                                value = form.reporterPhone,
                                onValueChange = onPhoneChange,
                                label = { Text(stringResource(R.string.label_phone)) },
                                placeholder = { Text(stringResource(R.string.hint_phone)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                isError = form.phoneError != null,
                                supportingText = form.phoneError?.let { err -> { Text(err) } },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reporter_phone_input")
                            )
                        }
                    }

                    // Privacy warning notice
                    NoticeBanner(
                        text = stringResource(R.string.submit_privacy_notice),
                        icon = Icons.Outlined.Shield
                    )

                    // Consent checkbox
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(
                                    role = Role.Checkbox,
                                    onClick = { onConsentChange(!form.consentAccepted) }
                                )
                                .padding(end = 8.dp)
                                .testTag("consent_checkbox_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = form.consentAccepted,
                                onCheckedChange = onConsentChange,
                                modifier = Modifier.testTag("consent_checkbox")
                            )
                            Text(
                                text = stringResource(R.string.submit_consent),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (form.consentError != null) {
                            Text(
                                text = form.consentError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }

                    // Submit button
                    Button(
                        onClick = onSubmitClick,
                        enabled = !form.isSubmitting,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_complaint_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (form.isSubmitting) stringResource(R.string.btn_submitting)
                            else stringResource(R.string.btn_submit_complaint),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        item {
            FooterDisclaimer()
        }
    }
}

@Composable
private fun PrivacyOptionRow(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        RadioButton(
            selected = selected,
            onClick = null
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SubmitSuccessCard(
    complaint: Complaint,
    onCopyId: () -> Unit,
    onTrackId: () -> Unit,
    onStartNew: () -> Unit
) {
    val unionColors = LocalUnionColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("submit_success_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(unionColors.statusDoneBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = unionColors.statusDoneInk,
                    modifier = Modifier.size(34.dp)
                )
            }

            Text(
                text = stringResource(R.string.submit_success_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.submit_success_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Text(
                    text = complaint.id,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onCopyId,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("success_copy_id_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_copy_id))
                }
                Button(
                    onClick = onTrackId,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("success_track_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_track_now))
                }
            }

            OutlinedButton(
                onClick = onStartNew,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_another_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.btn_submit_another))
            }
        }
    }
}
