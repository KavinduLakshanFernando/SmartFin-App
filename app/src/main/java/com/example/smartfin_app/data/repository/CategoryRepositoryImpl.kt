package com.example.smartfin_app.data.repository

import com.example.smartfin_app.data.local.dao.CategoryDao
import com.example.smartfin_app.data.mapper.CategoryMapper
import com.example.smartfin_app.domain.model.Category
import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.repository.CategoryRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

@Singleton
class CategoryRepositoryImpl @Inject constructor(
    private val categoryDao: CategoryDao
) : CategoryRepository {

    override suspend fun seedDefaultCategories() {
        categoryDao.insertAllIgnore(
            DefaultCategories.all.map(CategoryMapper::toEntity)
        )
    }

    override fun observeCategories(type: TransactionType?): Flow<List<Category>> {
        val source = if (type == null) {
            categoryDao.observeAll()
        } else {
            categoryDao.observeByType(type)
        }
        return source
            .onStart { seedDefaultCategories() }
            .map { entities -> entities.map(CategoryMapper::toDomain) }
    }

    override suspend fun getCategoryById(categoryId: String): Category? {
        seedDefaultCategories()
        return categoryDao.getById(categoryId)?.let(CategoryMapper::toDomain)
    }
}
