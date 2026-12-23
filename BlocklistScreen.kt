package com.madblocker.ui.blocklist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madblocker.R
import com.madblocker.data.model.BlocklistFilter
import com.madblocker.data.model.RuleType
import com.madblocker.data.model.SponsorBlockCategory
import com.madblocker.database.BlockRuleEntity
import com.madblocker.ui.theme.MbError
import com.madblocker.ui.theme.MbTealAccent
import kotlinx.coroutines.launch

@Composable
fun BlocklistScreen(viewModel: BlocklistViewModel) {
    val rules by viewModel.rules.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val enabledCategories by viewModel.enabledSponsorCategories.collectAsState()
    val sponsorSegments by viewModel.sponsorSegments.collectAsState()
    val sponsorStatus by viewModel.sponsorStatus.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var videoIdInput by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val invalidDomainMsg = stringResource(R.string.error_invalid_domain)
    val removedMsg = stringResource(R.string.blocklist_rule_removed)
    val restoredMsg = stringResource(R.string.blocklist_defaults_restored)
    val addedTemplate = stringResource(R.string.blocklist_rule_added, "%s")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.blocklist_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row {
                        IconButton(onClick = {
                            viewModel.restoreDefaults {
                                scope.launch { snackbarHostState.showSnackbar(restoredMsg) }
                            }
                        }) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.blocklist_restore),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { showAddDialog = true }) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.blocklist_add),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.blocklist_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::updateSearch,
                    placeholder = { Text(stringResource(R.string.blocklist_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filter == BlocklistFilter.ALL,
                        onClick = { viewModel.updateFilter(BlocklistFilter.ALL) },
                        label = { Text(stringResource(R.string.blocklist_filter_all)) }
                    )
                    FilterChip(
                        selected = filter == BlocklistFilter.BLOCKED,
                        onClick = { viewModel.updateFilter(BlocklistFilter.BLOCKED) },
                        label = { Text(stringResource(R.string.blocklist_filter_blocked)) }
                    )
                    FilterChip(
                        selected = filter == BlocklistFilter.ALLOWED,
                        onClick = { viewModel.updateFilter(BlocklistFilter.ALLOWED) },
                        label = { Text(stringResource(R.string.blocklist_filter_allowed)) }
                    )
                }
            }

            items(rules, key = { it.domain }) { rule ->
                BlockRuleRow(
                    rule = rule,
                    onToggle = { viewModel.toggleRule(rule) },
                    onDelete = {
                        viewModel.removeRule(rule.domain) {
                            scope.launch { snackbarHostState.showSnackbar(removedMsg) }
                        }
                    }
                )
            }

            // Dedicated YouTube & SponsorBlock section
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.youtube_section_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.youtube_dns_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.sponsorblock_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.sponsorblock_note),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    SponsorBlockCategory.entries.forEach { category ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = category.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Switch(
                                checked = category in enabledCategories,
                                onCheckedChange = { checked ->
                                    viewModel.toggleSponsorCategory(category, checked)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = videoIdInput,
                            onValueChange = { videoIdInput = it },
                            placeholder = { Text("Video ID") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { viewModel.lookupSponsorSegments(videoIdInput) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Check")
                        }
                    }
                    if (!sponsorStatus.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = sponsorStatus ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    sponsorSegments.forEach { seg ->
                        Text(
                            text = "• ${seg.category}: ${seg.startSeconds.toInt()}s → ${seg.endSeconds.toInt()}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddRuleDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { domain, type ->
                viewModel.addRule(domain, type) { ok ->
                    scope.launch {
                        if (ok) {
                            snackbarHostState.showSnackbar(addedTemplate.replace("%s", domain.trim()))
                            showAddDialog = false
                        } else {
                            snackbarHostState.showSnackbar(invalidDomainMsg)
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun BlockRuleRow(
    rule: BlockRuleEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val badgeColor = if (rule.type == RuleType.ALLOW) MbTealAccent else MbError
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = rule.domain,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (rule.type == RuleType.ALLOW) stringResource(R.string.blocklist_type_allow)
                else stringResource(R.string.blocklist_type_block),
                style = MaterialTheme.typography.labelMedium,
                color = badgeColor
            )
        }
        Switch(checked = rule.isEnabled, onCheckedChange = { onToggle() })
        Spacer(modifier = Modifier.width(4.dp))
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = "Remove",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddRuleDialog(
    onDismiss: () -> Unit,
    onAdd: (String, RuleType) -> Unit
) {
    var domain by remember { mutableStateOf("") }
    var ruleType by remember { mutableStateOf(RuleType.BLOCK) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.blocklist_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = domain,
                    onValueChange = { domain = it },
                    placeholder = { Text("ads.example.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = ruleType == RuleType.BLOCK,
                        onClick = { ruleType = RuleType.BLOCK },
                        label = { Text(stringResource(R.string.blocklist_type_block)) }
                    )
                    FilterChip(
                        selected = ruleType == RuleType.ALLOW,
                        onClick = { ruleType = RuleType.ALLOW },
                        label = { Text(stringResource(R.string.blocklist_type_allow)) }
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onAdd(domain, ruleType) }) {
                Text(stringResource(R.string.blocklist_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
