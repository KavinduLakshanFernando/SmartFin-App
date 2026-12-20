package com.example.smartfin_app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.smartfin_app.domain.model.TransactionType

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["type"])
    ]
)
data class CategoryEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorHex: Long
)
