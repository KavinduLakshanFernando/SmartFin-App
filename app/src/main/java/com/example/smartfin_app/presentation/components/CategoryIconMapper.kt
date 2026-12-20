package com.example.smartfin_app.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.smartfin_app.domain.model.Category
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.presentation.theme.SmartFinTheme

data class CategoryVisualStyle(
    val icon: ImageVector,
    val tint: Color,
    val containerColor: Color
)

object CategoryIconMapper {

    fun iconFor(iconKey: String): ImageVector = when (iconKey) {
        DefaultCategories.ICON_SALARY -> Icons.Outlined.WorkOutline
        DefaultCategories.ICON_FREELANCE -> Icons.Outlined.LaptopMac
        DefaultCategories.ICON_BUSINESS -> Icons.Outlined.Storefront
        DefaultCategories.ICON_INVESTMENT -> Icons.AutoMirrored.Rounded.TrendingUp
        DefaultCategories.ICON_GIFTS -> Icons.Outlined.CardGiftcard
        DefaultCategories.ICON_OTHER_INCOME -> Icons.Outlined.Payments
        DefaultCategories.ICON_FOOD -> Icons.Outlined.Restaurant
        DefaultCategories.ICON_GROCERIES -> Icons.Outlined.ShoppingCart
        DefaultCategories.ICON_TRANSPORT -> Icons.Outlined.DirectionsBus
        DefaultCategories.ICON_SHOPPING -> Icons.Outlined.ShoppingBag
        DefaultCategories.ICON_BILLS -> Icons.AutoMirrored.Outlined.ReceiptLong
        DefaultCategories.ICON_HEALTHCARE -> Icons.Outlined.LocalHospital
        DefaultCategories.ICON_EDUCATION -> Icons.Outlined.School
        DefaultCategories.ICON_ENTERTAINMENT -> Icons.Outlined.Movie
        DefaultCategories.ICON_RENT -> Icons.Outlined.Home
        DefaultCategories.ICON_OTHER_EXPENSE -> Icons.Outlined.MoreHoriz
        else -> Icons.Outlined.AccountBalance
    }

    @Composable
    fun styleFor(category: Category): CategoryVisualStyle {
        val extendedColors = SmartFinTheme.extendedColors
        val icon = iconFor(category.iconKey)
        return when {
            category.type == TransactionType.INCOME -> CategoryVisualStyle(
                icon = icon,
                tint = extendedColors.incomeText,
                containerColor = extendedColors.incomeContainer
            )
            category.iconKey == DefaultCategories.ICON_TRANSPORT ||
                category.iconKey == DefaultCategories.ICON_EDUCATION ||
                category.iconKey == DefaultCategories.ICON_RENT -> CategoryVisualStyle(
                icon = icon,
                tint = extendedColors.accent,
                containerColor = extendedColors.primarySoft
            )
            category.iconKey == DefaultCategories.ICON_FOOD ||
                category.iconKey == DefaultCategories.ICON_BILLS -> CategoryVisualStyle(
                icon = icon,
                tint = extendedColors.warningText,
                containerColor = extendedColors.warningContainer
            )
            else -> CategoryVisualStyle(
                icon = icon,
                tint = extendedColors.expenseText,
                containerColor = extendedColors.expenseContainer
            )
        }
    }
}
