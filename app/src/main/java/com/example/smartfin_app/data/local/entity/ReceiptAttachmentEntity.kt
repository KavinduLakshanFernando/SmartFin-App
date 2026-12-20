package com.example.smartfin_app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "receipt_attachments",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["userId", "transactionId"]),
        Index(value = ["userId", "imageHash"])
    ]
)
data class ReceiptAttachmentEntity(
    @PrimaryKey
    val id: String,
    val transactionId: String,
    val userId: String,
    val relativeFilePath: String,
    val mimeType: String,
    val fileSize: Long,
    val imageHash: String,
    val createdAt: Long
)
