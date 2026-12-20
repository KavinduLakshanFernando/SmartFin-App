package com.example.smartfin_app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartfin_app.core.utils.CurrencyUtils
import com.example.smartfin_app.domain.model.ConflictResolution
import com.example.smartfin_app.domain.model.SyncOverallStatus
import com.example.smartfin_app.domain.model.SyncOverviewState
import com.example.smartfin_app.domain.model.SyncStatus
import com.example.smartfin_app.domain.model.TransactionConflict
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val syncTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy · h:mm a", Locale.ENGLISH)
private val conflictDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

@Composable
fun OfflineSyncBanner(
    onRetryClick: () -> Unit,
    isRetryEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SmartFinShapeTokens.Input,
        color = extendedColors.warningContainer,
        border = BorderStroke(1.dp, extendedColors.warning.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = "Offline",
                tint = extendedColors.warningText,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "You are offline. Changes will sync when you reconnect.",
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.secondaryText,
                modifier = Modifier.weight(1f)
            )
            if (isRetryEnabled) {
                Text(
                    text = "Retry",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = extendedColors.warningText,
                    modifier = Modifier
                        .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
                        .clip(SmartFinShapeTokens.Pill)
                        .clickable(role = Role.Button, onClick = onRetryClick)
                        .padding(horizontal = 8.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
fun DashboardSyncStatusBar(
    syncState: SyncOverviewState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors

    val label: String
    val badgeColor: androidx.compose.ui.graphics.Color
    val contentColor: androidx.compose.ui.graphics.Color

    when (syncState.status) {
        SyncOverallStatus.IDLE_UNCONFIGURED -> {
            label = if (syncState.pendingCount > 0) {
                "Local only · ${syncState.pendingCount} pending cloud setup"
            } else {
                "Local only · Cloud sync unconfigured"
            }
            badgeColor = extendedColors.surfaceAlt
            contentColor = extendedColors.secondaryText
        }

        SyncOverallStatus.SYNCING -> {
            label = "Syncing..."
            badgeColor = extendedColors.primarySoft
            contentColor = extendedColors.accent
        }

        SyncOverallStatus.CONFLICT -> {
            label = "${syncState.conflictCount} sync conflict(s) need review"
            badgeColor = extendedColors.expenseContainer
            contentColor = extendedColors.expenseText
        }

        SyncOverallStatus.OFFLINE -> {
            label = if (syncState.pendingCount > 0) {
                "Offline · ${syncState.pendingCount} pending"
            } else {
                "Offline"
            }
            badgeColor = extendedColors.warningContainer
            contentColor = extendedColors.warningText
        }

        SyncOverallStatus.FAILED -> {
            label = "Sync failed · ${syncState.failedCount} item(s)"
            badgeColor = extendedColors.expenseContainer
            contentColor = extendedColors.expenseText
        }

        SyncOverallStatus.PENDING -> {
            label = "Pending changes (${syncState.pendingCount})"
            badgeColor = extendedColors.primarySoft
            contentColor = extendedColors.accent
        }

        SyncOverallStatus.SYNCED -> {
            label = "All changes synced"
            badgeColor = extendedColors.incomeContainer
            contentColor = extendedColors.incomeText
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
            .clip(SmartFinShapeTokens.Input)
            .clickable(
                role = Role.Button,
                onClickLabel = "Open synchronization details",
                onClick = onClick
            ),
        shape = SmartFinShapeTokens.Input,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extendedColors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(SmartFinShapeTokens.SmallBadge)
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                if (syncState.status == SyncOverallStatus.SYNCING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = contentColor
                    )
                } else {
                    val icon = when (syncState.status) {
                        SyncOverallStatus.SYNCED -> Icons.Outlined.CloudDone
                        SyncOverallStatus.OFFLINE,
                        SyncOverallStatus.IDLE_UNCONFIGURED -> Icons.Outlined.CloudOff
                        SyncOverallStatus.FAILED -> Icons.Outlined.SyncProblem
                        SyncOverallStatus.CONFLICT -> Icons.Outlined.WarningAmber
                        SyncOverallStatus.PENDING,
                        SyncOverallStatus.SYNCING -> Icons.Outlined.CloudQueue
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                syncState.lastSyncedAt?.let { syncedAt ->
                    Text(
                        text = "Last synced ${formatSyncTimestamp(syncedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extendedColors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "View sync details",
                tint = extendedColors.secondaryText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncDetailsBottomSheet(
    syncState: SyncOverviewState,
    onDismiss: () -> Unit,
    onSyncNow: () -> Unit,
    onResolveConflict: (transactionId: String, resolution: ConflictResolution) -> Unit
) {
    val extendedColors = SmartFinTheme.extendedColors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = SmartFinDimens.spacingMd,
                    end = SmartFinDimens.spacingMd,
                    bottom = SmartFinDimens.spacingLg
                ),
            verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingMd)
        ) {
            Text(
                text = "Cloud Synchronization",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (!syncState.isFirebaseConfigured) {
                Surface(
                    shape = SmartFinShapeTokens.Input,
                    color = extendedColors.warningContainer,
                    border = BorderStroke(1.dp, extendedColors.warning.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = "Firebase configuration (app/google-services.json) is missing on this build. Transactions are stored safely in Room and queued for sync once configured.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.warningText,
                        modifier = Modifier.padding(SmartFinDimens.spacingSm)
                    )
                }
            }

            SmartFinCard(contentPadding = SmartFinDimens.spacingMd) {
                SyncMetricRow(
                    label = "Status",
                    value = when (syncState.status) {
                        SyncOverallStatus.IDLE_UNCONFIGURED -> "Local only (unconfigured)"
                        SyncOverallStatus.OFFLINE -> "Offline"
                        SyncOverallStatus.SYNCING -> "Syncing..."
                        SyncOverallStatus.PENDING -> "Pending changes"
                        SyncOverallStatus.SYNCED -> "All changes synced"
                        SyncOverallStatus.FAILED -> "Sync failed"
                        SyncOverallStatus.CONFLICT -> "Conflict requires review"
                    }
                )
                HorizontalDivider(
                    color = extendedColors.border,
                    modifier = Modifier.padding(vertical = SmartFinDimens.spacingXs)
                )
                SyncMetricRow(
                    label = "Last successful sync",
                    value = syncState.lastSyncedAt?.let(::formatSyncTimestamp) ?: "Not synced yet"
                )
                HorizontalDivider(
                    color = extendedColors.border,
                    modifier = Modifier.padding(vertical = SmartFinDimens.spacingXs)
                )
                SyncMetricRow(label = "Pending changes", value = syncState.pendingCount.toString())
                HorizontalDivider(
                    color = extendedColors.border,
                    modifier = Modifier.padding(vertical = SmartFinDimens.spacingXs)
                )
                SyncMetricRow(label = "Failed changes", value = syncState.failedCount.toString())
                HorizontalDivider(
                    color = extendedColors.border,
                    modifier = Modifier.padding(vertical = SmartFinDimens.spacingXs)
                )
                SyncMetricRow(label = "Conflicts", value = syncState.conflictCount.toString())
            }

            if (syncState.lastErrorMessage != null && syncState.isFirebaseConfigured) {
                Surface(
                    shape = SmartFinShapeTokens.Input,
                    color = extendedColors.expenseContainer,
                    border = BorderStroke(1.dp, extendedColors.expense.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = syncState.lastErrorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.expenseText,
                        modifier = Modifier.padding(SmartFinDimens.spacingSm)
                    )
                }
            }

            val buttonLabel = when {
                syncState.isManualSyncInProgress -> "Syncing..."
                syncState.failedCount > 0 -> "Retry Sync"
                else -> "Sync Now"
            }

            SmartFinButton(
                text = buttonLabel,
                onClick = onSyncNow,
                enabled = syncState.isFirebaseConfigured && syncState.isOnline && !syncState.isManualSyncInProgress,
                isLoading = syncState.isManualSyncInProgress,
                leadingIcon = Icons.Outlined.Sync
            )

            if (syncState.conflicts.isNotEmpty()) {
                Text(
                    text = "Conflicts (${syncState.conflicts.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                syncState.conflicts.forEach { conflict ->
                    ConflictResolutionCard(
                        conflict = conflict,
                        onUseCloud = {
                            onResolveConflict(conflict.transactionId, ConflictResolution.USE_CLOUD)
                        },
                        onKeepLocal = {
                            onResolveConflict(conflict.transactionId, ConflictResolution.KEEP_LOCAL)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ConflictResolutionCard(
    conflict: TransactionConflict,
    onUseCloud: () -> Unit,
    onKeepLocal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors
    val local = conflict.localTransaction
    val remote = conflict.remoteTransaction

    SmartFinCard(
        modifier = modifier,
        contentPadding = SmartFinDimens.spacingMd
    ) {
        Text(
            text = "Version conflict · ${local.title}",
            style = MaterialTheme.typography.titleSmall,
            color = extendedColors.expenseText
        )
        Spacer(modifier = Modifier.height(6.dp))

        val localSummary = if (local.isDeleted) {
            "Local: Marked deleted (v${local.localVersion})"
        } else {
            val formatted = CurrencyUtils.formatSignedMinorLkr(
                local.amountMinor,
                isIncome = local.type == TransactionType.INCOME
            )
            "Local: ${local.title} · $formatted · ${local.transactionDate.format(conflictDateFormatter)}"
        }
        val remoteSummary = if (remote.isDeleted) {
            "Cloud: Deleted on another device (rev ${remote.revision})"
        } else {
            val formatted = CurrencyUtils.formatSignedMinorLkr(
                remote.amountMinor,
                isIncome = remote.type == TransactionType.INCOME
            )
            "Cloud: ${remote.title} · $formatted · ${remote.transactionDate.format(conflictDateFormatter)} (rev ${remote.revision})"
        }

        Text(
            text = localSummary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = remoteSummary,
            style = MaterialTheme.typography.bodySmall,
            color = extendedColors.secondaryText
        )
        Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
        ) {
            SmartFinOutlinedButton(
                text = "Use cloud",
                onClick = onUseCloud,
                fillMaxWidth = false,
                modifier = Modifier.weight(1f)
            )
            SmartFinButton(
                text = "Keep local",
                onClick = onKeepLocal,
                fillMaxWidth = false,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun TransactionSyncStatusBadge(
    status: SyncStatus,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors
    val (label, bg, fg) = when (status) {
        SyncStatus.PENDING -> Triple("Pending sync", extendedColors.primarySoft, extendedColors.accent)
        SyncStatus.SYNCING -> Triple("Syncing", extendedColors.primarySoft, extendedColors.accent)
        SyncStatus.SYNCED -> Triple("Synced", extendedColors.incomeContainer, extendedColors.incomeText)
        SyncStatus.FAILED -> Triple("Sync failed", extendedColors.expenseContainer, extendedColors.expenseText)
        SyncStatus.CONFLICT -> Triple("Conflict", extendedColors.expenseContainer, extendedColors.expenseText)
    }

    Surface(
        modifier = modifier,
        shape = SmartFinShapeTokens.Pill,
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SyncMetricRow(label: String, value: String) {
    val extendedColors = SmartFinTheme.extendedColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = extendedColors.secondaryText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatSyncTimestamp(epochMillis: Long): String {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(syncTimeFormatter)
}
