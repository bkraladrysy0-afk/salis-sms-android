package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SalisDao {

    // Conversations
    @Query("SELECT * FROM conversations WHERE isVaultHidden = 0 AND isArchived = 0 ORDER BY isPinned DESC, lastMessageTimestamp DESC")
    fun observeMainConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE isVaultHidden = 1 ORDER BY isPinned DESC, lastMessageTimestamp DESC")
    fun observeVaultConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE isArchived = 1 AND isVaultHidden = 0 ORDER BY lastMessageTimestamp DESC")
    fun observeArchivedConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getConversationById(id: Long): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    fun observeConversationById(id: Long): Flow<ConversationEntity?>

    @Query("SELECT * FROM conversations WHERE address = :address LIMIT 1")
    suspend fun getConversationByAddress(address: String): ConversationEntity?

    @Query("SELECT * FROM conversations ORDER BY lastMessageTimestamp DESC")
    suspend fun getAllConversationsOnce(): List<ConversationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(entity: ConversationEntity): Long

    @Update
    suspend fun updateConversation(entity: ConversationEntity)

    @Query("UPDATE conversations SET unreadCount = 0 WHERE id = :threadId")
    suspend fun markConversationRead(threadId: Long)

    @Query("UPDATE conversations SET isPinned = :pinned WHERE id = :threadId")
    suspend fun setConversationPinned(threadId: Long, pinned: Boolean)

    @Query("UPDATE conversations SET isArchived = :archived WHERE id = :threadId")
    suspend fun setConversationArchived(threadId: Long, archived: Boolean)

    @Query("UPDATE conversations SET isVaultHidden = :hidden WHERE id = :threadId")
    suspend fun setConversationVaultHidden(threadId: Long, hidden: Boolean)

    @Query("UPDATE conversations SET category = :category WHERE id = :threadId")
    suspend fun setConversationCategory(threadId: Long, category: String)

    @Query("DELETE FROM conversations WHERE id = :threadId")
    suspend fun deleteConversationById(threadId: Long)

    @Query("DELETE FROM conversations WHERE isDemo = 1")
    suspend fun deleteDemoConversations()

    @Query("SELECT COUNT(*) FROM conversations WHERE isDemo = 1")
    suspend fun countDemoConversations(): Int

    // Messages
    @Query("SELECT * FROM messages WHERE threadId = :threadId ORDER BY timestamp ASC")
    fun observeMessagesForThread(threadId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages ORDER BY timestamp DESC")
    suspend fun getAllMessagesOnce(): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE threadId = :threadId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestMessageForThread(threadId: Long): MessageEntity?

    @Query("SELECT * FROM messages WHERE threadId = :threadId AND otpCode IS NOT NULL ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestOtpMessageForThread(threadId: Long): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(entity: MessageEntity): Long

    @Query("UPDATE messages SET isRead = 1 WHERE threadId = :threadId")
    suspend fun markMessagesReadForThread(threadId: Long)

    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: Long)

    @Query("DELETE FROM messages WHERE threadId = :threadId")
    suspend fun deleteMessagesByThread(threadId: Long)

    @Query("DELETE FROM messages WHERE otpCode IS NOT NULL AND timestamp < :cutoffMillis")
    suspend fun deleteOldOtpMessages(cutoffMillis: Long): Int

    @Query("DELETE FROM messages WHERE isDemo = 1")
    suspend fun deleteDemoMessages()

    // Templates
    @Query("SELECT * FROM templates ORDER BY sortOrder ASC, id ASC")
    fun observeTemplates(): Flow<List<TemplateEntity>>

    @Query("SELECT * FROM templates ORDER BY sortOrder ASC, id ASC")
    suspend fun getTemplatesOnce(): List<TemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(entity: TemplateEntity): Long

    @Update
    suspend fun updateTemplate(entity: TemplateEntity)

    @Delete
    suspend fun deleteTemplate(entity: TemplateEntity)

    @Query("SELECT COUNT(*) FROM templates")
    suspend fun countTemplates(): Int

    // Scheduled SMS
    @Query("SELECT * FROM scheduled_messages ORDER BY scheduledAt ASC")
    fun observeScheduledMessages(): Flow<List<ScheduledSmsEntity>>

    @Query("SELECT * FROM scheduled_messages WHERE status = 'PENDING' ORDER BY scheduledAt ASC")
    suspend fun getPendingScheduledOnce(): List<ScheduledSmsEntity>

    @Query("SELECT * FROM scheduled_messages WHERE id = :id LIMIT 1")
    suspend fun getScheduledById(id: Long): ScheduledSmsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduled(entity: ScheduledSmsEntity): Long

    @Query("UPDATE scheduled_messages SET status = :status WHERE id = :id")
    suspend fun updateScheduledStatus(id: Long, status: String)

    @Delete
    suspend fun deleteScheduled(entity: ScheduledSmsEntity)

    // Spam Rules
    @Query("SELECT * FROM spam_rules ORDER BY createdAt DESC")
    fun observeSpamRules(): Flow<List<SpamRuleEntity>>

    @Query("SELECT * FROM spam_rules WHERE isEnabled = 1")
    suspend fun getEnabledSpamRulesOnce(): List<SpamRuleEntity>

    @Query("SELECT * FROM spam_rules ORDER BY createdAt DESC")
    suspend fun getAllSpamRulesOnce(): List<SpamRuleEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSpamRule(entity: SpamRuleEntity): Long

    @Update
    suspend fun updateSpamRule(entity: SpamRuleEntity)

    @Delete
    suspend fun deleteSpamRule(entity: SpamRuleEntity)

    @Query("SELECT COUNT(*) FROM spam_rules")
    suspend fun countSpamRules(): Int

    // Forwarding Rules
    @Query("SELECT * FROM forwarding_rules ORDER BY id DESC")
    fun observeForwardingRules(): Flow<List<ForwardingRuleEntity>>

    @Query("SELECT * FROM forwarding_rules WHERE isEnabled = 1")
    suspend fun getEnabledForwardingRulesOnce(): List<ForwardingRuleEntity>

    @Query("SELECT * FROM forwarding_rules ORDER BY id DESC")
    suspend fun getAllForwardingRulesOnce(): List<ForwardingRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertForwardingRule(entity: ForwardingRuleEntity): Long

    @Update
    suspend fun updateForwardingRule(entity: ForwardingRuleEntity)

    @Query("UPDATE forwarding_rules SET lastStatus = :status, lastTriggeredAt = :timestamp WHERE id = :id")
    suspend fun updateForwardingRuleStatus(id: Long, status: String, timestamp: Long)

    @Delete
    suspend fun deleteForwardingRule(entity: ForwardingRuleEntity)
}
