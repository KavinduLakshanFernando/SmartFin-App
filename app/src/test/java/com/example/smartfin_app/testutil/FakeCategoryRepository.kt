package com.example.smartfin_app.testutil

import com.example.smartfin_app.domain.model.Category
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeCategoryRepository(
    seedInitially: Boolean = true
) : CategoryRepository {

    private val categoriesFlow = MutableStateFlow(
        if (seedInitially) DefaultCategories.all else emptyList()
    )

    var seedCallCount = 0
        private set

    override suspend fun seedDefaultCategories() {
        seedCallCount++
        if (categoriesFlow.value.isEmpty()) {
            categoriesFlow.value = DefaultCategories.all
        }
    }

    override fun observeCategories(type: TransactionType?): Flow<List<Category>> {
        return categoriesFlow.map { list ->
            if (type == null) list else list.filter { it.type == type }
        }
    }

    override suspend fun getCategoryById(categoryId: String): Category? {
        return categoriesFlow.value.find { it.id == categoryId }
    }
}
