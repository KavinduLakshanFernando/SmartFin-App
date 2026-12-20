package com.example.smartfin_app.domain.model

/**
 * Transaction category domain model.
 */
data class Category(
    val id: String,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorHex: Long
)

/**
 * Stable predefined SmartFin categories seeded idempotently into Room.
 */
object DefaultCategories {
    const val ICON_SALARY = "salary"
    const val ICON_FREELANCE = "freelance"
    const val ICON_BUSINESS = "business"
    const val ICON_INVESTMENT = "investment"
    const val ICON_GIFTS = "gifts"
    const val ICON_OTHER_INCOME = "other_income"

    const val ICON_FOOD = "food"
    const val ICON_GROCERIES = "groceries"
    const val ICON_TRANSPORT = "transport"
    const val ICON_SHOPPING = "shopping"
    const val ICON_BILLS = "bills"
    const val ICON_HEALTHCARE = "healthcare"
    const val ICON_EDUCATION = "education"
    const val ICON_ENTERTAINMENT = "entertainment"
    const val ICON_RENT = "rent"
    const val ICON_OTHER_EXPENSE = "other_expense"

    val incomeCategories: List<Category> = listOf(
        Category("inc_salary", "Salary", TransactionType.INCOME, ICON_SALARY, 0xFF10B981L),
        Category("inc_freelance", "Freelance", TransactionType.INCOME, ICON_FREELANCE, 0xFF059669L),
        Category("inc_business", "Business", TransactionType.INCOME, ICON_BUSINESS, 0xFF2563EBL),
        Category("inc_investment", "Investment Income", TransactionType.INCOME, ICON_INVESTMENT, 0xFF0D9488L),
        Category("inc_gifts", "Gifts", TransactionType.INCOME, ICON_GIFTS, 0xFF3B82F6L),
        Category("inc_other", "Other Income", TransactionType.INCOME, ICON_OTHER_INCOME, 0xFF64748BL)
    )

    val expenseCategories: List<Category> = listOf(
        Category("exp_food", "Food & Dining", TransactionType.EXPENSE, ICON_FOOD, 0xFFF59E0BL),
        Category("exp_groceries", "Groceries", TransactionType.EXPENSE, ICON_GROCERIES, 0xFFEF4444L),
        Category("exp_transport", "Transport", TransactionType.EXPENSE, ICON_TRANSPORT, 0xFF2563EBL),
        Category("exp_shopping", "Shopping", TransactionType.EXPENSE, ICON_SHOPPING, 0xFF8B5CF6L),
        Category("exp_bills", "Bills & Utilities", TransactionType.EXPENSE, ICON_BILLS, 0xFFF59E0BL),
        Category("exp_healthcare", "Healthcare", TransactionType.EXPENSE, ICON_HEALTHCARE, 0xFFEF4444L),
        Category("exp_education", "Education", TransactionType.EXPENSE, ICON_EDUCATION, 0xFF3B82F6L),
        Category("exp_entertainment", "Entertainment", TransactionType.EXPENSE, ICON_ENTERTAINMENT, 0xFFEC4899L),
        Category("exp_rent", "Rent", TransactionType.EXPENSE, ICON_RENT, 0xFF0EA5E9L),
        Category("exp_other", "Other Expenses", TransactionType.EXPENSE, ICON_OTHER_EXPENSE, 0xFF64748BL)
    )

    val all: List<Category> = incomeCategories + expenseCategories

    fun fallbackFor(type: TransactionType): Category = when (type) {
        TransactionType.INCOME -> incomeCategories.last()
        TransactionType.EXPENSE -> expenseCategories.last()
    }

    fun findById(id: String): Category? = all.find { it.id == id }

    fun byType(type: TransactionType): List<Category> = when (type) {
        TransactionType.INCOME -> incomeCategories
        TransactionType.EXPENSE -> expenseCategories
    }
}
