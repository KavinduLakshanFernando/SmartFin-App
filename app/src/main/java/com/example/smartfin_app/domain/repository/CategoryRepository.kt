package com.example.smartfin_app.domain.repository

import com.example.smartfin_app.domain.model.Category
import com.example.smartfin_app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    suspend fun seedDefaultCategories()
    fun observeCategories(type: TransactionType? = null): Flow<List<Category>>
    suspend fun getCategoryById(categoryId: String): Category?
}
