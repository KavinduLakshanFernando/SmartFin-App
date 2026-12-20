package com.example.smartfin_app.data.mapper

import com.example.smartfin_app.data.local.entity.CategoryEntity
import com.example.smartfin_app.domain.model.Category

object CategoryMapper {
    fun toDomain(entity: CategoryEntity): Category = Category(
        id = entity.id,
        name = entity.name,
        type = entity.type,
        iconKey = entity.iconKey,
        colorHex = entity.colorHex
    )

    fun toEntity(domain: Category): CategoryEntity = CategoryEntity(
        id = domain.id,
        name = domain.name,
        type = domain.type,
        iconKey = domain.iconKey,
        colorHex = domain.colorHex
    )
}
