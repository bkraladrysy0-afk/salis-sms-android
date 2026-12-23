package com.example.data

import android.content.Context
import com.example.telephony.NotificationHelper
import com.example.telephony.ScheduledSmsScheduler
import com.example.telephony.TelephonyHelper
import com.example.util.CryptoHelper
import com.example.util.ForwardingEngine
import com.example.util.OtpExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class SalisRepository(
    private val context: Context,
    private val dao: SalisDao,
    val prefs: PreferencesManager
) {
    val mainConversations: Flow<List<ConversationEntity>> = dao.observeMainConversations()
    val vaultConversations: Flow<List<ConversationEntity>> = dao.observeVaultConversations()
    val archivedConversations: Flow<List<ConversationEntity>> = dao.observeArchivedConversations()
    val templates: Flow<List<TemplateEntity>> = dao.observeTemplates()
    val scheduledMessages: Flow<List<ScheduledSmsEntity>> = dao.observeScheduledMessages()
    val spamRules: Flow<List<SpamRuleEntity>> = dao.observeSpamRules()
    val forwardingRules: Flow<List<ForwardingRuleEntity>> = dao.observeForwardingRules()

    fun observeConversation(id: Long): Flow<ConversationEntity?> = dao.observeConversationById(id)
    fun observeMessages(threadId: Long): Flow<List<MessageEntity>> = dao.observeMessagesForThread(threadId)

    suspend fun getOrCreateThread(address: String, displayName: String? = null): ConversationEntity {
        val existing = dao.getConversationByAddress(address)
        if (existing != null) return existing
        val created = ConversationEntity(
            address = address,
            displayName = displayName?.takeIf { it.isNotBlank() } ?: address,
            lastMessageBody = "",
            lastMessageTimestamp = System.currentTimeMillis(),
            unreadCount = 0,
            category = MessageCategory.PERSONAL.name
        )
        val newId = dao.insertConversation(created)
        return created.copy(id = newId)
    }

    suspend fun recordIncomingSms(
        address: String,
        body: String,
        timestamp: Long,
        simSlot: Int,
        simLabel: String,
        displayName: String? = null,
        showNotification: Boolean = true,
        isDemo: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        val spamRulesList = dao.getEnabledSpamRulesOnce()
        val (category, otpCode) = OtpExtractor.classifyMessage(body, address, spamRulesList)
        val existing = dao.getConversationByAddress(address)
        val resolvedName = displayName?.takeIf { it.isNotBlank() }
            ?: existing?.displayName?.takeIf { it.isNotBlank() }
            ?: address

        val threadId: Long
        if (existing == null) {
            threadId = dao.insertConversation(
                ConversationEntity(
                    address = address,
                    displayName = resolvedName,
                    lastMessageBody = body,
                    lastMessageTimestamp = timestamp,
                    unreadCount = 1,
                    category = category.name,
                    lastOtpCode = otpCode,
                    lastSimSlot = simSlot,
                    lastSimLabel = simLabel,
                    isDemo = isDemo
                )
            )
        } else {
            threadId = existing.id
            dao.updateConversation(
                existing.copy(
                    displayName = resolvedName,
                    lastMessageBody = body,
                    lastMessageTimestamp = maxOf(existing.lastMessageTimestamp, timestamp),
                    unreadCount = existing.unreadCount + 1,
                    category = if (category == MessageCategory.SPAM) MessageCategory.SPAM.name
                    else if (otpCode != null) MessageCategory.OTP.name
                    else if (category == MessageCategory.BANKING) MessageCategory.BANKING.name
                    else existing.category,
                    lastOtpCode = otpCode ?: existing.lastOtpCode,
                    lastSimSlot = simSlot,
                    lastSimLabel = simLabel
                )
            )
        }

        dao.insertMessage(
            MessageEntity(
                threadId = threadId,
                address = address,
                body = body,
                timestamp = timestamp,
                isIncoming = true,
                isRead = false,
                otpCode = otpCode,
                simSlot = simSlot,
                simLabel = simLabel,
                status = "RECEIVED",
                isDemo = isDemo
            )
        )

        val userPrefs = prefs.getOnce()
        val isMutedSpam = category == MessageCategory.SPAM && userPrefs.muteSpamNotifications
        val isHiddenVault = existing?.isVaultHidden == true
        if (showNotification && !isMutedSpam && !isHiddenVault) {
            NotificationHelper.showIncomingSmsNotification(
                context = context,
                threadId = threadId,
                senderName = resolvedName,
                address = address,
                body = body,
                otpCode = otpCode,
                simSlot = simSlot,
                simLabel = simLabel
            )
        }

        // Run matching forwarding/automation rules (skip for demo preview messages)
        if (!isDemo) {
            runForwardingRules(resolvedName, address, body, simLabel, timestamp)
        }

        threadId
    }

    suspend fun runForwardingRules(
        senderName: String,
        address: String,
        body: String,
        simLabel: String,
        timestamp: Long
    ): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        val rules = dao.getEnabledForwardingRulesOnce()
        val results = mutableListOf<Pair<String, String>>()
        for (rule in rules) {
            if (ForwardingEngine.ruleMatches(rule, address, body) ||
                ForwardingEngine.ruleMatches(rule, senderName, body)
            ) {
                val status = ForwardingEngine.executeRule(context, rule, address, body, simLabel, timestamp)
                dao.updateForwardingRuleStatus(rule.id, status, System.currentTimeMillis())
                results.add(rule.name to status)
            }
        }
        results
    }

    suspend fun sendMessage(
        address: String,
        displayName: String,
        body: String,
        simCard: SimCardInfo
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanBody = body.trim()
        if (cleanBody.isEmpty() || address.isBlank()) return@withContext false

        val realSent = TelephonyHelper.sendSms(
            context = context,
            destination = address,
            body = cleanBody,
            subscriptionId = simCard.subscriptionId.takeIf { it > 0 }
        )

        val thread = getOrCreateThread(address, displayName)
        val now = System.currentTimeMillis()
        dao.insertMessage(
            MessageEntity(
                threadId = thread.id,
                address = address,
                body = cleanBody,
                timestamp = now,
                isIncoming = false,
                isRead = true,
                simSlot = simCard.slotIndex,
                simLabel = simCard.label,
                status = if (realSent) "SENT" else "QUEUED_LOCAL"
            )
        )
        dao.updateConversation(
            thread.copy(
                displayName = displayName.ifBlank { thread.displayName },
                lastMessageBody = cleanBody,
                lastMessageTimestamp = now,
                lastSimSlot = simCard.slotIndex,
                lastSimLabel = simCard.label
            )
        )
        realSent
    }

    suspend fun syncFromDeviceTelephony(): Int = withContext(Dispatchers.IO) {
        if (!TelephonyHelper.hasSmsPermission(context)) return@withContext 0
        val userPrefs = prefs.getOnce()
        val sims = TelephonyHelper.getActiveSimCards(context, userPrefs.sim1CustomLabel, userPrefs.sim2CustomLabel)
        val contactsByPhone = TelephonyHelper.readContacts(context)
            .associateBy { TelephonyHelper.normalizePhone(it.phoneNumber) }
        val rawMessages = TelephonyHelper.readDeviceSmsMessages(context, limit = 250)
        if (rawMessages.isEmpty()) return@withContext 0

        val existingConversations = dao.getAllConversationsOnce()
            .associateBy { TelephonyHelper.normalizePhone(it.address) }
        val existingMessageKeys = dao.getAllMessagesOnce()
            .map { "${it.address}|${it.timestamp}|${it.body.take(24)}" }
            .toHashSet()
        val spamRulesList = dao.getEnabledSpamRulesOnce()

        var imported = 0
        for (raw in rawMessages.sortedBy { it.timestamp }) {
            val key = "${raw.address}|${raw.timestamp}|${raw.body.take(24)}"
            if (!existingMessageKeys.add(key)) continue

            val norm = TelephonyHelper.normalizePhone(raw.address)
            val contactName = contactsByPhone[norm]?.name ?: raw.address
            val sim = sims.firstOrNull { it.subscriptionId == raw.subscriptionId } ?: sims.first()
            val (cat, otp) = OtpExtractor.classifyMessage(raw.body, raw.address, spamRulesList)

            val existing = existingConversations[norm] ?: dao.getConversationByAddress(raw.address)
            val threadId = if (existing == null) {
                dao.insertConversation(
                    ConversationEntity(
                        address = raw.address,
                        displayName = contactName,
                        lastMessageBody = raw.body,
                        lastMessageTimestamp = raw.timestamp,
                        unreadCount = if (raw.isIncoming && !raw.isRead) 1 else 0,
                        category = cat.name,
                        lastOtpCode = otp,
                        lastSimSlot = sim.slotIndex,
                        lastSimLabel = sim.label
                    )
                )
            } else {
                val newer = raw.timestamp >= existing.lastMessageTimestamp
                dao.updateConversation(
                    existing.copy(
                        displayName = if (existing.displayName == existing.address) contactName else existing.displayName,
                        lastMessageBody = if (newer) raw.body else existing.lastMessageBody,
                        lastMessageTimestamp = maxOf(existing.lastMessageTimestamp, raw.timestamp),
                        unreadCount = if (raw.isIncoming && !raw.isRead) existing.unreadCount + 1 else existing.unreadCount,
                        category = if (newer && cat != MessageCategory.PERSONAL) cat.name else existing.category,
                        lastOtpCode = if (newer) (otp ?: existing.lastOtpCode) else existing.lastOtpCode,
                        lastSimSlot = if (newer) sim.slotIndex else existing.lastSimSlot,
                        lastSimLabel = if (newer) sim.label else existing.lastSimLabel
                    )
                )
                existing.id
            }
            dao.insertMessage(
                MessageEntity(
                    threadId = threadId,
                    address = raw.address,
                    body = raw.body,
                    timestamp = raw.timestamp,
                    isIncoming = raw.isIncoming,
                    isRead = raw.isRead,
                    otpCode = otp,
                    simSlot = sim.slotIndex,
                    simLabel = sim.label,
                    status = if (raw.isIncoming) "RECEIVED" else "SENT"
                )
            )
            imported++
        }
        imported
    }

    suspend fun markThreadRead(threadId: Long) = withContext(Dispatchers.IO) {
        dao.markConversationRead(threadId)
        dao.markMessagesReadForThread(threadId)
    }

    suspend fun setPinned(threadId: Long, pinned: Boolean) = dao.setConversationPinned(threadId, pinned)
    suspend fun setArchived(threadId: Long, archived: Boolean) = dao.setConversationArchived(threadId, archived)
    suspend fun setVaultHidden(threadId: Long, hidden: Boolean) = dao.setConversationVaultHidden(threadId, hidden)
    suspend fun setCategory(threadId: Long, category: MessageCategory) =
        dao.setConversationCategory(threadId, category.name)

    suspend fun deleteThread(threadId: Long) = withContext(Dispatchers.IO) {
        dao.deleteMessagesByThread(threadId)
        dao.deleteConversationById(threadId)
    }

    suspend fun deleteMessage(message: MessageEntity) = withContext(Dispatchers.IO) {
        dao.deleteMessageById(message.id)
        val latest = dao.getLatestMessageForThread(message.threadId)
        val latestOtp = dao.getLatestOtpMessageForThread(message.threadId)
        val conv = dao.getConversationById(message.threadId) ?: return@withContext
        dao.updateConversation(
            conv.copy(
                lastMessageBody = latest?.body.orEmpty(),
                lastMessageTimestamp = latest?.timestamp ?: conv.lastMessageTimestamp,
                lastOtpCode = latestOtp?.otpCode
            )
        )
    }

    suspend fun cleanExpiredOtps(overridePolicy: OtpAutoDeletePolicy? = null): Int = withContext(Dispatchers.IO) {
        val policy = overridePolicy ?: prefs.getOnce().otpAutoDeletePolicy
        val maxAge = policy.maxAgeMillis ?: return@withContext 0
        val cutoff = System.currentTimeMillis() - maxAge
        val deletedCount = dao.deleteOldOtpMessages(cutoff)
        if (deletedCount > 0) {
            for (conv in dao.getAllConversationsOnce()) {
                val latest = dao.getLatestMessageForThread(conv.id)
                val latestOtp = dao.getLatestOtpMessageForThread(conv.id)
                if (latest == null) {
                    if (conv.category == MessageCategory.OTP.name) {
                        dao.deleteConversationById(conv.id)
                    }
                } else {
                    dao.updateConversation(
                        conv.copy(
                            lastMessageBody = latest.body,
                            lastMessageTimestamp = latest.timestamp,
                            lastOtpCode = latestOtp?.otpCode
                        )
                    )
                }
            }
        }
        deletedCount
    }

    // Templates
    suspend fun saveTemplate(id: Long = 0, title: String, body: String) {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isEmpty() || cleanBody.isEmpty()) return
        if (id == 0L) {
            dao.insertTemplate(TemplateEntity(title = cleanTitle, body = cleanBody))
        } else {
            dao.updateTemplate(TemplateEntity(id = id, title = cleanTitle, body = cleanBody))
        }
    }

    suspend fun deleteTemplate(entity: TemplateEntity) = dao.deleteTemplate(entity)

    // Scheduled Messages
    suspend fun scheduleSms(
        address: String,
        displayName: String,
        body: String,
        simCard: SimCardInfo,
        scheduledAt: Long
    ): Long {
        val entity = ScheduledSmsEntity(
            address = address.trim(),
            displayName = displayName.ifBlank { address.trim() },
            body = body.trim(),
            simSlot = simCard.slotIndex,
            simLabel = simCard.label,
            scheduledAt = scheduledAt
        )
        val id = dao.insertScheduled(entity)
        ScheduledSmsScheduler.schedule(context, entity.copy(id = id))
        return id
    }

    suspend fun cancelScheduledSms(entity: ScheduledSmsEntity) {
        ScheduledSmsScheduler.cancel(context, entity.id)
        dao.updateScheduledStatus(entity.id, "CANCELLED")
    }

    suspend fun deleteScheduledSms(entity: ScheduledSmsEntity) {
        ScheduledSmsScheduler.cancel(context, entity.id)
        dao.deleteScheduled(entity)
    }

    suspend fun executeScheduledSmsNow(id: Long) = withContext(Dispatchers.IO) {
        val item = dao.getScheduledById(id) ?: return@withContext
        if (item.status != "PENDING") return@withContext
        val userPrefs = prefs.getOnce()
        val sims = TelephonyHelper.getActiveSimCards(context, userPrefs.sim1CustomLabel, userPrefs.sim2CustomLabel)
        val sim = sims.firstOrNull { it.slotIndex == item.simSlot } ?: sims.first()
        val sent = sendMessage(item.address, item.displayName, item.body, sim)
        dao.updateScheduledStatus(item.id, if (sent) "SENT" else "QUEUED_LOCAL")
    }

    suspend fun rescheduleAllPending() = withContext(Dispatchers.IO) {
        val pending = dao.getPendingScheduledOnce()
        pending.forEach { ScheduledSmsScheduler.schedule(context, it) }
    }

    // Spam rules
    suspend fun addSpamRule(pattern: String, isUrlPattern: Boolean) {
        val clean = pattern.trim()
        if (clean.isEmpty()) return
        dao.insertSpamRule(SpamRuleEntity(pattern = clean, isUrlPattern = isUrlPattern, isEnabled = true))
    }

    suspend fun toggleSpamRule(rule: SpamRuleEntity) =
        dao.updateSpamRule(rule.copy(isEnabled = !rule.isEnabled))

    suspend fun deleteSpamRule(rule: SpamRuleEntity) = dao.deleteSpamRule(rule)

    // Forwarding rules (encrypts destination & token with Android Keystore)
    suspend fun saveForwardingRule(
        id: Long = 0,
        name: String,
        senderFilter: String,
        keywordFilter: String,
        targetType: ForwardingTargetType,
        destinationPlain: String,
        secretPlain: String,
        isEnabled: Boolean = true
    ) {
        val encDest = CryptoHelper.encryptSecret(destinationPlain.trim())
        val encSecret = CryptoHelper.encryptSecret(secretPlain.trim())
        val entity = ForwardingRuleEntity(
            id = id,
            name = name.trim().ifBlank { targetType.labelAr },
            senderFilter = senderFilter.trim(),
            keywordFilter = keywordFilter.trim(),
            targetType = targetType.name,
            encryptedDestination = encDest,
            encryptedSecret = encSecret,
            isEnabled = isEnabled
        )
        if (id == 0L) dao.insertForwardingRule(entity) else dao.updateForwardingRule(entity)
    }

    suspend fun toggleForwardingRule(rule: ForwardingRuleEntity) =
        dao.updateForwardingRule(rule.copy(isEnabled = !rule.isEnabled))

    suspend fun deleteForwardingRule(rule: ForwardingRuleEntity) = dao.deleteForwardingRule(rule)

    // Encrypted Local Backup (ZIP + AES-256-GCM)
    suspend fun exportEncryptedBackup(passphrase: String): ByteArray = withContext(Dispatchers.IO) {
        val conversations = dao.getAllConversationsOnce()
        val messages = dao.getAllMessagesOnce()
        val templatesList = dao.getTemplatesOnce()
        val spamList = dao.getAllSpamRulesOnce()

        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val convArr = JSONArray()
        conversations.forEach { c ->
            convArr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("address", c.address)
                    .put("displayName", c.displayName)
                    .put("lastMessageBody", c.lastMessageBody)
                    .put("lastMessageTimestamp", c.lastMessageTimestamp)
                    .put("unreadCount", c.unreadCount)
                    .put("category", c.category)
                    .put("isPinned", c.isPinned)
                    .put("isArchived", c.isArchived)
                    .put("isVaultHidden", c.isVaultHidden)
                    .put("lastOtpCode", c.lastOtpCode ?: JSONObject.NULL)
                    .put("lastSimSlot", c.lastSimSlot)
                    .put("lastSimLabel", c.lastSimLabel)
            )
        }
        root.put("conversations", convArr)

        val msgArr = JSONArray()
        messages.forEach { m ->
            msgArr.put(
                JSONObject()
                    .put("threadId", m.threadId)
                    .put("address", m.address)
                    .put("body", m.body)
                    .put("timestamp", m.timestamp)
                    .put("isIncoming", m.isIncoming)
                    .put("isRead", m.isRead)
                    .put("otpCode", m.otpCode ?: JSONObject.NULL)
                    .put("simSlot", m.simSlot)
                    .put("simLabel", m.simLabel)
                    .put("status", m.status)
            )
        }
        root.put("messages", msgArr)

        val tplArr = JSONArray()
        templatesList.forEach { t ->
            tplArr.put(JSONObject().put("title", t.title).put("body", t.body).put("sortOrder", t.sortOrder))
        }
        root.put("templates", tplArr)

        val spamArr = JSONArray()
        spamList.forEach { s ->
            spamArr.put(JSONObject().put("pattern", s.pattern).put("isUrlPattern", s.isUrlPattern).put("isEnabled", s.isEnabled))
        }
        root.put("spamRules", spamArr)

        CryptoHelper.encryptBackupJsonToZip(root.toString(), passphrase)
    }

    suspend fun importEncryptedBackup(bytes: ByteArray, passphrase: String): Int = withContext(Dispatchers.IO) {
        val jsonText = CryptoHelper.decryptBackupZipToJson(bytes, passphrase)
        val root = JSONObject(jsonText)
        val convArr = root.optJSONArray("conversations") ?: JSONArray()
        val msgArr = root.optJSONArray("messages") ?: JSONArray()
        val tplArr = root.optJSONArray("templates") ?: JSONArray()
        val spamArr = root.optJSONArray("spamRules") ?: JSONArray()

        val idMap = mutableMapOf<Long, Long>()
        for (i in 0 until convArr.length()) {
            val obj = convArr.getJSONObject(i)
            val oldId = obj.optLong("id", -1L)
            val address = obj.getString("address")
            val existing = dao.getConversationByAddress(address)
            val newId = if (existing != null) {
                existing.id
            } else {
                dao.insertConversation(
                    ConversationEntity(
                        address = address,
                        displayName = obj.optString("displayName", address),
                        lastMessageBody = obj.optString("lastMessageBody", ""),
                        lastMessageTimestamp = obj.optLong("lastMessageTimestamp", System.currentTimeMillis()),
                        unreadCount = obj.optInt("unreadCount", 0),
                        category = obj.optString("category", MessageCategory.PERSONAL.name),
                        isPinned = obj.optBoolean("isPinned", false),
                        isArchived = obj.optBoolean("isArchived", false),
                        isVaultHidden = obj.optBoolean("isVaultHidden", false),
                        lastOtpCode = obj.optString("lastOtpCode").takeIf { it.isNotBlank() && it != "null" },
                        lastSimSlot = obj.optInt("lastSimSlot", 0),
                        lastSimLabel = obj.optString("lastSimLabel", "SIM 1")
                    )
                )
            }
            if (oldId >= 0) idMap[oldId] = newId
        }

        var restoredMsgs = 0
        for (i in 0 until msgArr.length()) {
            val obj = msgArr.getJSONObject(i)
            val oldThread = obj.optLong("threadId", -1L)
            val address = obj.getString("address")
            val mappedThread = idMap[oldThread] ?: getOrCreateThread(address).id
            dao.insertMessage(
                MessageEntity(
                    threadId = mappedThread,
                    address = address,
                    body = obj.getString("body"),
                    timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                    isIncoming = obj.optBoolean("isIncoming", true),
                    isRead = obj.optBoolean("isRead", true),
                    otpCode = obj.optString("otpCode").takeIf { it.isNotBlank() && it != "null" },
                    simSlot = obj.optInt("simSlot", 0),
                    simLabel = obj.optString("simLabel", "SIM 1"),
                    status = obj.optString("status", "RECEIVED")
                )
            )
            restoredMsgs++
        }

        for (i in 0 until tplArr.length()) {
            val obj = tplArr.getJSONObject(i)
            dao.insertTemplate(
                TemplateEntity(
                    title = obj.getString("title"),
                    body = obj.getString("body"),
                    sortOrder = obj.optInt("sortOrder", i)
                )
            )
        }

        for (i in 0 until spamArr.length()) {
            val obj = spamArr.getJSONObject(i)
            dao.insertSpamRule(
                SpamRuleEntity(
                    pattern = obj.getString("pattern"),
                    isUrlPattern = obj.optBoolean("isUrlPattern", false),
                    isEnabled = obj.optBoolean("isEnabled", true)
                )
            )
        }
        restoredMsgs
    }

    /**
     * Explicit user-initiated preview dataset loader so reviewers on an empty emulator
     * can test One UI cards, OTP copy, Dual SIM tags, banking alerts, spam filtering,
     * and swipe actions. Strictly tagged isDemo = true and removable in one tap.
     */
    suspend fun loadPreviewSampleMessages() = withContext(Dispatchers.IO) {
        if (dao.countDemoConversations() > 0) return@withContext
        val now = System.currentTimeMillis()

        // 1. OTP message (pinned? no, recent unread)
        val otpThread = dao.insertConversation(
            ConversationEntity(
                address = "Absher",
                displayName = "أبشر | Absher",
                lastMessageBody = "رمز التحقق للدخول إلى منصة أبشر هو: 482916\nلا تشارك هذا الرمز مع أي شخص.",
                lastMessageTimestamp = now - 3 * 60_000L,
                unreadCount = 1,
                category = MessageCategory.OTP.name,
                lastOtpCode = "482916",
                lastSimSlot = 0,
                lastSimLabel = "SIM 1 • STC",
                isDemo = true
            )
        )
        dao.insertMessage(
            MessageEntity(
                threadId = otpThread,
                address = "Absher",
                body = "رمز التحقق للدخول إلى منصة أبشر هو: 482916\nلا تشارك هذا الرمز مع أي شخص.",
                timestamp = now - 3 * 60_000L,
                isIncoming = true,
                isRead = false,
                otpCode = "482916",
                simSlot = 0,
                simLabel = "SIM 1 • STC",
                status = "RECEIVED",
                isDemo = true
            )
        )

        // 2. Personal pinned conversation
        val khalidThread = dao.insertConversation(
            ConversationEntity(
                address = "+966501234567",
                displayName = "خالد العتيبي",
                lastMessageBody = "هل ما زال الموعد الساعة 8 مساءً في المقهى؟",
                lastMessageTimestamp = now - 18 * 60_000L,
                unreadCount = 2,
                category = MessageCategory.PERSONAL.name,
                isPinned = true,
                lastSimSlot = 1,
                lastSimLabel = "SIM 2 • Mobily",
                isDemo = true
            )
        )
        dao.insertMessage(
            MessageEntity(
                threadId = khalidThread,
                address = "+966501234567",
                body = "السلام عليكم، كيف حالك اليوم؟",
                timestamp = now - 45 * 60_000L,
                isIncoming = true,
                isRead = true,
                simSlot = 1,
                simLabel = "SIM 2 • Mobily",
                status = "RECEIVED",
                isDemo = true
            )
        )
        dao.insertMessage(
            MessageEntity(
                threadId = khalidThread,
                address = "+966501234567",
                body = "وعليكم السلام، بخير الحمد لله. نتقابل المساء؟",
                timestamp = now - 30 * 60_000L,
                isIncoming = false,
                isRead = true,
                simSlot = 1,
                simLabel = "SIM 2 • Mobily",
                status = "SENT",
                isDemo = true
            )
        )
        dao.insertMessage(
            MessageEntity(
                threadId = khalidThread,
                address = "+966501234567",
                body = "هل ما زال الموعد الساعة 8 مساءً في المقهى؟",
                timestamp = now - 18 * 60_000L,
                isIncoming = true,
                isRead = false,
                simSlot = 1,
                simLabel = "SIM 2 • Mobily",
                status = "RECEIVED",
                isDemo = true
            )
        )

        // 3. Banking alert
        val bankThread = dao.insertConversation(
            ConversationEntity(
                address = "AlRajhiBank",
                displayName = "مصرف الراجحي",
                lastMessageBody = "عملية شراء عبر مدى بمبلغ 145.00 SAR من متجر أسواق التميمي. الرصيد المتاح: 4,820.50 SAR.",
                lastMessageTimestamp = now - 2 * 3600_000L,
                unreadCount = 0,
                category = MessageCategory.BANKING.name,
                lastSimSlot = 0,
                lastSimLabel = "SIM 1 • STC",
                isDemo = true
            )
        )
        dao.insertMessage(
            MessageEntity(
                threadId = bankThread,
                address = "AlRajhiBank",
                body = "عملية شراء عبر مدى بمبلغ 145.00 SAR من متجر أسواق التميمي. الرصيد المتاح: 4,820.50 SAR.",
                timestamp = now - 2 * 3600_000L,
                isIncoming = true,
                isRead = true,
                simSlot = 0,
                simLabel = "SIM 1 • STC",
                status = "RECEIVED",
                isDemo = true
            )
        )

        // 4. Second OTP (older)
        val snbOtp = dao.insertConversation(
            ConversationEntity(
                address = "SNB",
                displayName = "البنك الأهلي SNB",
                lastMessageBody = "Your OTP verification code is 7391 for online payment.",
                lastMessageTimestamp = now - 30 * 3600_000L,
                unreadCount = 0,
                category = MessageCategory.OTP.name,
                lastOtpCode = "7391",
                lastSimSlot = 0,
                lastSimLabel = "SIM 1 • STC",
                isDemo = true
            )
        )
        dao.insertMessage(
            MessageEntity(
                threadId = snbOtp,
                address = "SNB",
                body = "Your OTP verification code is 7391 for online payment.",
                timestamp = now - 30 * 3600_000L,
                isIncoming = true,
                isRead = true,
                otpCode = "7391",
                simSlot = 0,
                simLabel = "SIM 1 • STC",
                status = "RECEIVED",
                isDemo = true
            )
        )

        // 5. Spam filtered message
        val spamThread = dao.insertConversation(
            ConversationEntity(
                address = "+966559998877",
                displayName = "+966559998877",
                lastMessageBody = "مبروك ربحت جائزة نقدية فورية! اضغط على الرابط الآن bit.ly/prize-now",
                lastMessageTimestamp = now - 5 * 3600_000L,
                unreadCount = 0,
                category = MessageCategory.SPAM.name,
                lastSimSlot = 1,
                lastSimLabel = "SIM 2 • Mobily",
                isDemo = true
            )
        )
        dao.insertMessage(
            MessageEntity(
                threadId = spamThread,
                address = "+966559998877",
                body = "مبروك ربحت جائزة نقدية فورية! اضغط على الرابط الآن bit.ly/prize-now",
                timestamp = now - 5 * 3600_000L,
                isIncoming = true,
                isRead = true,
                simSlot = 1,
                simLabel = "SIM 2 • Mobily",
                status = "RECEIVED",
                isDemo = true
            )
        )
    }

    suspend fun clearPreviewSampleMessages() = withContext(Dispatchers.IO) {
        dao.deleteDemoMessages()
        dao.deleteDemoConversations()
    }
}
