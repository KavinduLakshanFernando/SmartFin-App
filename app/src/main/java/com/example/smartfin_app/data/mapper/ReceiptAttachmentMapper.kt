package com.example.smartfin_app.data.mapper

import com.example.smartfin_app.data.local.entity.ReceiptAttachmentEntity
import com.example.smartfin_app.domain.model.receipt.ReceiptAttachment

object ReceiptAttachmentMapper {
    fun toDomain(entity: ReceiptAttachmentEntity): ReceiptAttachment = ReceiptAttachment(
        id = entity.id,
        transactionId = entity.transactionId,
        userId = entity.userId,
        relativeFilePath = entity.relativeFilePath,
        mimeType = entity.mimeType,
        fileSize = entity.fileSize,
        imageHash = entity.imageHash,
        createdAt = entity.createdAt
    )

    fun toEntity(domain: ReceiptAttachment): ReceiptAttachmentEntity = ReceiptAttachmentEntity(
        id = domain.id,
        transactionId = domain.transactionId,
        userId = domain.userId,
        relativeFilePath = domain.relativeFilePath,
        mimeType = domain.mimeType,
        fileSize = domain.fileSize,
        imageHash = domain.imageHash,
        createdAt = domain.createdAt
    )
}
