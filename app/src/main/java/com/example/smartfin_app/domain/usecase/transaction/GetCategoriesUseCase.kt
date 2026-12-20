package com.example.smartfin_app.domain.usecase.transaction

import com.example.smartfin_app.domain.model.Category
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.repository.CategoryRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class GetCategoriesUseCase @Inject constructor(
    private val categoryRepository: CategoryRepository
) {
    operator fun invoke(type: TransactionType? = null): Flow<List<Category>> {
        return categoryRepository.observeCategories(type)
    }

    suspend fun ensureSeeded() {
        categoryRepository.seedDefaultCategories()
    }
}
