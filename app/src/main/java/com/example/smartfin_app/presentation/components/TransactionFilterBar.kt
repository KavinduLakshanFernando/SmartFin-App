package com.example.smartfin_app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartfin_app.domain.model.Category
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.presentation.theme.OnPrimaryWhite
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class DateRangePreset(val label: String) {
    ALL("All dates"),
    THIS_MONTH("This month"),
    LAST_30_DAYS("Last 30 days"),
    CUSTOM("Custom range")
}

private val rangeChipFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedType: TransactionType?,
    onTypeSelected: (TransactionType?) -> Unit,
    selectedCategoryId: String?,
    onCategorySelected: (String?) -> Unit,
    categories: List<Category>,
    dateRangePreset: DateRangePreset,
    customStartDate: LocalDate?,
    customEndDate: LocalDate?,
    onDatePresetSelected: (DateRangePreset) -> Unit,
    onCustomDateRangeSelected: (LocalDate, LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors
    var showDateRangeDialog by rememberSaveable { mutableStateOf(false) }

    if (showDateRangeDialog) {
        val state = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStartDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            initialSelectedEndDateMillis = customEndDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangeDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val startMillis = state.selectedStartDateMillis
                        val endMillis = state.selectedEndDateMillis ?: startMillis
                        if (startMillis != null && endMillis != null) {
                            val start = Instant.ofEpochMilli(startMillis).atZone(ZoneOffset.UTC).toLocalDate()
                            val end = Instant.ofEpochMilli(endMillis).atZone(ZoneOffset.UTC).toLocalDate()
                            onCustomDateRangeSelected(start, end)
                        }
                        showDateRangeDialog = false
                    },
                    enabled = state.selectedStartDateMillis != null
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangeDialog = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DateRangePicker(
                state = state,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
    ) {
        // Search pill (52dp, $surface-alt)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            shape = SmartFinShapeTokens.Pill,
            color = extendedColors.surfaceAlt
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SmartFinDimens.spacingMd),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Search transactions",
                    tint = extendedColors.secondaryText,
                    modifier = Modifier.size(SmartFinDimens.iconSizeSm)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search transactions",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                            color = extendedColors.secondaryText
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(extendedColors.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.defaultMinSize(
                            minWidth = SmartFinDimens.minTouchTarget,
                            minHeight = SmartFinDimens.minTouchTarget
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear search",
                            tint = extendedColors.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Date range & Type filter row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val dateChipLabel = if (
                dateRangePreset == DateRangePreset.CUSTOM &&
                customStartDate != null &&
                customEndDate != null
            ) {
                "${customStartDate.format(rangeChipFormatter)}–${customEndDate.format(rangeChipFormatter)}"
            } else {
                dateRangePreset.label
            }

            FilterChipPill(
                label = dateChipLabel,
                selected = dateRangePreset != DateRangePreset.ALL,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = if (dateRangePreset != DateRangePreset.ALL) OnPrimaryWhite else extendedColors.secondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (dateRangePreset != DateRangePreset.ALL) OnPrimaryWhite else extendedColors.secondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                },
                onClick = {
                    when (dateRangePreset) {
                        DateRangePreset.ALL -> onDatePresetSelected(DateRangePreset.THIS_MONTH)
                        DateRangePreset.THIS_MONTH -> onDatePresetSelected(DateRangePreset.LAST_30_DAYS)
                        DateRangePreset.LAST_30_DAYS -> showDateRangeDialog = true
                        DateRangePreset.CUSTOM -> onDatePresetSelected(DateRangePreset.ALL)
                    }
                }
            )

            FilterChipPill(
                label = "Custom",
                selected = dateRangePreset == DateRangePreset.CUSTOM,
                onClick = { showDateRangeDialog = true }
            )

            FilterChipPill(
                label = "All",
                selected = selectedType == null,
                onClick = { onTypeSelected(null) }
            )

            FilterChipPill(
                label = "Income",
                selected = selectedType == TransactionType.INCOME,
                onClick = { onTypeSelected(TransactionType.INCOME) }
            )

            FilterChipPill(
                label = "Expense",
                selected = selectedType == TransactionType.EXPENSE,
                onClick = { onTypeSelected(TransactionType.EXPENSE) }
            )
        }

        // Category filter row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChipPill(
                label = "All categories",
                selected = selectedCategoryId == null,
                onClick = { onCategorySelected(null) }
            )
            categories.forEach { category ->
                FilterChipPill(
                    label = category.name,
                    selected = selectedCategoryId == category.id,
                    onClick = {
                        onCategorySelected(if (selectedCategoryId == category.id) null else category.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    val extendedColors = SmartFinTheme.extendedColors

    Surface(
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(SmartFinShapeTokens.Pill)
            .clickable(role = Role.Button, onClick = onClick),
        shape = SmartFinShapeTokens.Pill,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (selected) null else BorderStroke(1.dp, extendedColors.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leadingIcon?.invoke()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = if (selected) OnPrimaryWhite else extendedColors.secondaryText
            )
            trailingIcon?.invoke()
        }
    }
}
