package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "conversations",
    indices = [Index(value = ["address"], unique = true)]
)
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val address: String,
    val displayName: String,
    val lastMessageBody: String,
    val lastMessageTimestamp: Long,
    val unreadCount: Int = 0,
    val category: String = MessageCategory.PERSONAL.name,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isVaultHidden: Boolean = false,
    val lastOtpCode: String? = null,
    val lastSimSlot: Int = 0,
    val lastSimLabel: String = "SIM 1",
    val isDemo: Boolean = false
)

@Entity(
    tableName = "messages",
    indices = [Index(value = ["threadId"]), Index(value = ["address"])]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val threadId: Long,
    val address: String,
    val body: String,
    val timestamp: Long,
    val isIncoming: Boolean,
    val isRead: Boolean = true,
    val otpCode: String? = null,
    val simSlot: Int = 0,
    val simLabel: String = "SIM 1",
    val status: String = "SENT", // SENT, RECEIVED, DELIVERED, FAILED, PENDING
    val isDemo: Boolean = false
)

@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "scheduled_messages")
data class ScheduledSmsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val address: String,
    val displayName: String,
    val body: String,
    val simSlot: Int = 0,
    val simLabel: String = "SIM 1",
    val scheduledAt: Long,
    val status: String = "PENDING", // PENDING, SENT, CANCELLED, FAILED
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "spam_rules",
    indices = [Index(value = ["pattern"], unique = true)]
)
data class SpamRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pattern: String,
    val isUrlPattern: Boolean = false,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "forwarding_rules")
data class ForwardingRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val senderFilter: String,
    val keywordFilter: String = "",
    val targetType: String = ForwardingTargetType.TELEGRAM.name,
    val encryptedDestination: String, // Chat ID / Webhook URL / Phone Number (Keystore encrypted)
    val encryptedSecret: String = "", // Telegram Bot Token or Webhook Bearer header (Keystore encrypted)
    val isEnabled: Boolean = true,
    val lastStatus: String = "جاهز",
    val lastTriggeredAt: Long? = null
)
