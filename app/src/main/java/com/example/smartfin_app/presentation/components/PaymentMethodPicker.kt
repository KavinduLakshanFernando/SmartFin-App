package com.example.smartfin_app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartfin_app.domain.model.PaymentMethods
import com.example.smartfin_app.presentation.theme.OnPrimaryWhite
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

@Composable
fun PaymentMethodPicker(
    selectedMethod: String,
    onMethodSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    methods: List<String> = PaymentMethods.defaults,
    enabled: Boolean = true
) {
    val extendedColors = SmartFinTheme.extendedColors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
    ) {
        Text(
            text = "PAYMENT METHOD",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
            color = extendedColors.secondaryText
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
        ) {
            methods.forEach { method ->
                val isSelected = selectedMethod.equals(method, ignoreCase = true)
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
                        .clip(SmartFinShapeTokens.Pill)
                        .clickable(
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onMethodSelected(method) }
                        ),
                    shape = SmartFinShapeTokens.Pill,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (isSelected) null else BorderStroke(1.dp, extendedColors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = method,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = if (isSelected) OnPrimaryWhite else extendedColors.secondaryText
                        )
                    }
                }
            }
        }
    }
}
