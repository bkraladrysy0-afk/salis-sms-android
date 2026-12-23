package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SalisApplication
import com.example.data.ContactItem
import com.example.data.ConversationEntity
import com.example.data.ForwardingRuleEntity
import com.example.data.ForwardingTargetType
import com.example.data.MessageCategory
import com.example.data.MessageEntity
import com.example.data.OtpAutoDeletePolicy
import com.example.data.ScheduledSmsEntity
import com.example.data.SimCardInfo
import com.example.data.SpamRuleEntity
import com.example.data.TemplateEntity
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.telephony.TelephonyHelper
import com.example.util.CryptoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface SalisRoute {
    data object Home : SalisRoute
    data class Chat(val threadId: Long, val initialAddress: String = "", val initialName: String = "") : SalisRoute
    data object Settings : SalisRoute
    data object Vault : SalisRoute
    data object Automation : SalisRoute
    data object SpamRules : SalisRoute
    data object Templates : SalisRoute
    data object Scheduled : SalisRoute
    data object Backup : SalisRoute
    data object Archived : SalisRoute
}

enum class HomeTab {
    CONVERSATIONS,
    CONTACTS
}

class SalisViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as SalisApplication).repository
    private val appContext: Context get() = getApplication<Application>()

    // Navigation backstack
    private val _backStack = MutableStateFlow<List<SalisRoute>>(listOf(SalisRoute.Home))
    val currentRoute: StateFlow<SalisRoute> = _backStack.stateIn(
        viewModelScope, SharingStarted.Eagerly, listOf(SalisRoute.Home)
    ).let { flow ->
        val mapped = MutableStateFlow<SalisRoute>(SalisRoute.Home)
        viewModelScope.launch { flow.collect { mapped.value = it.lastOrNull() ?: SalisRoute.Home } }
        mapped.asStateFlow()
    }

    private val _selectedTab = MutableStateFlow(HomeTab.CONVERSATIONS)
    val selectedTab: StateFlow<HomeTab> = _selectedTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow(MessageCategory.ALL)
    val selectedCategory: StateFlow<MessageCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchOpen = MutableStateFlow(false)
    val isSearchOpen: StateFlow<Boolean> = _isSearchOpen.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _simCards = MutableStateFlow(TelephonyHelper.getActiveSimCards(appContext))
    val simCards: StateFlow<List<SimCardInfo>> = _simCards.asStateFlow()

    private val _contacts = MutableStateFlow<List<ContactItem>>(emptyList())
    val contacts: StateFlow<List<ContactItem>> = _contacts.asStateFlow()

    private val _isDefaultSmsApp = MutableStateFlow(TelephonyHelper.isDefaultSmsApp(appContext))
    val isDefaultSmsApp: StateFlow<Boolean> = _isDefaultSmsApp.asStateFlow()

    private val _hasSmsPermission = MutableStateFlow(TelephonyHelper.hasSmsPermission(appContext))
    val hasSmsPermission: StateFlow<Boolean> = _hasSmsPermission.asStateFlow()

    private val _hasContactsPermission = MutableStateFlow(TelephonyHelper.hasContactsPermission(appContext))
    val hasContactsPermission: StateFlow<Boolean> = _hasContactsPermission.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    val preferences: StateFlow<UserPreferences> = repo.prefs.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val mainConversations: StateFlow<List<ConversationEntity>> = repo.mainConversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vaultConversations: StateFlow<List<ConversationEntity>> = repo.vaultConversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedConversations: StateFlow<List<ConversationEntity>> = repo.archivedConversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templates: StateFlow<List<TemplateEntity>> = repo.templates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scheduledMessages: StateFlow<List<ScheduledSmsEntity>> = repo.scheduledMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val spamRules: StateFlow<List<SpamRuleEntity>> = repo.spamRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val forwardingRules: StateFlow<List<ForwardingRuleEntity>> = repo.forwardingRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            preferences.collect { p ->
                _simCards.value = TelephonyHelper.getActiveSimCards(
                    appContext, p.sim1CustomLabel, p.sim2CustomLabel
                )
            }
        }
        viewModelScope.launch {
            refreshDeviceStatusAndSync()
            repo.cleanExpiredOtps()
        }
    }

    fun observeConversation(threadId: Long) = repo.observeConversation(threadId)
    fun observeMessages(threadId: Long) = repo.observeMessages(threadId)

    fun refreshDeviceStatusAndSync() {
        _isDefaultSmsApp.value = TelephonyHelper.isDefaultSmsApp(appContext)
        _hasSmsPermission.value = TelephonyHelper.hasSmsPermission(appContext)
        _hasContactsPermission.value = TelephonyHelper.hasContactsPermission(appContext)
        viewModelScope.launch {
            val p = repo.prefs.getOnce()
            _simCards.value = TelephonyHelper.getActiveSimCards(appContext, p.sim1CustomLabel, p.sim2CustomLabel)
            if (_hasContactsPermission.value) {
                _contacts.value = withContext(Dispatchers.IO) { TelephonyHelper.readContacts(appContext) }
            }
            if (_hasSmsPermission.value) {
                val synced = repo.syncFromDeviceTelephony()
                if (synced > 0) emitMessage("تمت مزامنة $synced رسالة من الجهاز")
            }
        }
    }

    // Navigation
    fun navigateTo(route: SalisRoute) {
        val stack = _backStack.value
        if (stack.lastOrNull() == route) return
        _backStack.value = stack + route
    }

    fun navigateBack(): Boolean {
        val stack = _backStack.value
        return if (stack.size > 1) {
            val popped = stack.last()
            if (popped is SalisRoute.Vault) {
                _isVaultUnlocked.value = false
            }
            _backStack.value = stack.dropLast(1)
            true
        } else {
            false
        }
    }

    fun setTab(tab: HomeTab) { _selectedTab.value = tab }
    fun setCategory(category: MessageCategory) { _selectedCategory.value = category }
    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun setSearchOpen(open: Boolean) {
        _isSearchOpen.value = open
        if (!open) _searchQuery.value = ""
    }

    fun openConversation(conv: ConversationEntity) {
        viewModelScope.launch { repo.markThreadRead(conv.id) }
        navigateTo(SalisRoute.Chat(conv.id, conv.address, conv.displayName))
    }

    fun startChatWith(address: String, displayName: String) {
        val clean = address.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val thread = repo.getOrCreateThread(clean, displayName.ifBlank { clean })
            repo.markThreadRead(thread.id)
            navigateTo(SalisRoute.Chat(thread.id, thread.address, thread.displayName))
        }
    }

    fun sendSms(address: String, displayName: String, body: String, simCard: SimCardInfo) {
        viewModelScope.launch {
            val sent = repo.sendMessage(address, displayName, body, simCard)
            if (!sent && !TelephonyHelper.hasSendSmsPermission(appContext)) {
                emitMessage("حُفظت الرسالة محلياً — امنح صلاحية الإرسال لإرسال SMS فعلي")
            }
        }
    }

    fun scheduleSms(address: String, displayName: String, body: String, simCard: SimCardInfo, scheduledAt: Long) {
        viewModelScope.launch {
            repo.scheduleSms(address, displayName, body, simCard, scheduledAt)
            emitMessage("تمت جدولة الرسالة بنجاح")
        }
    }

    fun cancelScheduledSms(item: ScheduledSmsEntity) {
        viewModelScope.launch {
            repo.cancelScheduledSms(item)
            emitMessage("تم إلغاء الرسالة المجدولة")
        }
    }

    fun deleteScheduledSms(item: ScheduledSmsEntity) {
        viewModelScope.launch { repo.deleteScheduledSms(item) }
    }

    fun sendScheduledNow(item: ScheduledSmsEntity) {
        viewModelScope.launch {
            repo.executeScheduledSmsNow(item.id)
            emitMessage("تم إرسال الرسالة المجدولة الآن")
        }
    }

    fun copyOtpToClipboard(code: String) {
        val cb = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("OTP", code))
        emitMessage("تم نسخ الرمز: $code")
    }

    fun copyTextToClipboard(text: String) {
        val cb = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("SMS", text))
        emitMessage("تم نسخ نص الرسالة")
    }

    fun dialSender(phone: String) {
        val cleaned = phone.trim()
        if (cleaned.isEmpty() || cleaned.any { it.isLetter() }) {
            emitMessage("هذا المرسل اسم خدمة ولا يدعم الاتصال المباشر")
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }.onFailure {
            emitMessage("تعذر فتح تطبيق الهاتف")
        }
    }

    fun togglePin(conv: ConversationEntity) {
        viewModelScope.launch {
            repo.setPinned(conv.id, !conv.isPinned)
            emitMessage(if (!conv.isPinned) "تم التثبيت في الأعلى" else "تم إلغاء التثبيت")
        }
    }

    fun archiveConversation(conv: ConversationEntity) {
        viewModelScope.launch {
            repo.setArchived(conv.id, true)
            emitMessage("تمت أرشفة المحادثة")
        }
    }

    fun unarchiveConversation(conv: ConversationEntity) {
        viewModelScope.launch {
            repo.setArchived(conv.id, false)
            emitMessage("تمت استعادة المحادثة")
        }
    }

    fun hideInVault(conv: ConversationEntity) {
        viewModelScope.launch {
            repo.setVaultHidden(conv.id, true)
            emitMessage("تم نقل المحادثة إلى الصندوق الآمن")
        }
    }

    fun restoreFromVault(conv: ConversationEntity) {
        viewModelScope.launch {
            repo.setVaultHidden(conv.id, false)
            emitMessage("تمت إعادة المحادثة للقائمة الرئيسية")
        }
    }

    fun deleteConversation(conv: ConversationEntity) {
        viewModelScope.launch {
            repo.deleteThread(conv.id)
            emitMessage("تم حذف المحادثة")
        }
    }

    fun deleteMessage(msg: MessageEntity) {
        viewModelScope.launch {
            repo.deleteMessage(msg)
            emitMessage("تم حذف الرسالة")
        }
    }

    fun markConversationRead(conv: ConversationEntity) {
        viewModelScope.launch { repo.markThreadRead(conv.id) }
    }

    fun markCategory(conv: ConversationEntity, category: MessageCategory) {
        viewModelScope.launch { repo.setCategory(conv.id, category) }
    }

    // Settings
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.prefs.setThemeMode(mode) }
    }

    fun setOtpAutoDeletePolicy(policy: OtpAutoDeletePolicy) {
        viewModelScope.launch {
            repo.prefs.setOtpAutoDeletePolicy(policy)
            if (policy != OtpAutoDeletePolicy.OFF) {
                val cleaned = repo.cleanExpiredOtps(policy)
                emitMessage(if (cleaned > 0) "تم تنظيف $cleaned رمز OTP قديم" else "تم تفعيل الحذف التلقائي")
            } else {
                emitMessage("تم إيقاف الحذف التلقائي لرموز OTP")
            }
        }
    }

    fun cleanExpiredOtpsNow() {
        viewModelScope.launch {
            val policy = repo.prefs.getOnce().otpAutoDeletePolicy
            val targetPolicy = if (policy == OtpAutoDeletePolicy.OFF) OtpAutoDeletePolicy.HOURS_24 else policy
            val deleted = repo.cleanExpiredOtps(targetPolicy)
            emitMessage(if (deleted > 0) "تم حذف $deleted رسالة OTP قديمة" else "لا توجد رموز OTP قديمة للحذف")
        }
    }

    fun setDefaultSimSlot(slot: Int) {
        viewModelScope.launch { repo.prefs.setDefaultSimSlot(slot) }
    }

    fun setSimLabels(sim1: String, sim2: String) {
        viewModelScope.launch {
            repo.prefs.setSimLabels(sim1, sim2)
            emitMessage("تم تحديث أسماء الشرائح")
        }
    }

    fun setMuteSpamNotifications(mute: Boolean) {
        viewModelScope.launch { repo.prefs.setMuteSpamNotifications(mute) }
    }

    // Vault Lock
    fun unlockVault() { _isVaultUnlocked.value = true }
    fun lockVault() { _isVaultUnlocked.value = false }

    fun setVaultPin(pin: String) {
        val clean = pin.trim()
        if (clean.length < 4) {
            emitMessage("يجب أن يكون رمز PIN مكوناً من 4 أرقام على الأقل")
            return
        }
        viewModelScope.launch {
            val (hash, salt) = CryptoHelper.hashPin(clean)
            repo.prefs.setVaultPin(hash, salt)
            emitMessage("تم حفظ رمز الصندوق الآمن")
        }
    }

    fun verifyVaultPin(pin: String): Boolean {
        val p = preferences.value
        val ok = CryptoHelper.verifyPin(pin.trim(), p.vaultPinHash, p.vaultPinSalt)
        if (ok) _isVaultUnlocked.value = true
        return ok
    }

    // Templates
    fun saveTemplate(id: Long = 0, title: String, body: String) {
        viewModelScope.launch {
            repo.saveTemplate(id, title, body)
            emitMessage("تم حفظ القالب")
        }
    }

    fun deleteTemplate(entity: TemplateEntity) {
        viewModelScope.launch {
            repo.deleteTemplate(entity)
            emitMessage("تم حذف القالب")
        }
    }

    // Spam rules
    fun addSpamRule(pattern: String, isUrl: Boolean) {
        viewModelScope.launch {
            repo.addSpamRule(pattern, isUrl)
            emitMessage("تمت إضافة قاعدة الحظر")
        }
    }

    fun toggleSpamRule(rule: SpamRuleEntity) {
        viewModelScope.launch { repo.toggleSpamRule(rule) }
    }

    fun deleteSpamRule(rule: SpamRuleEntity) {
        viewModelScope.launch { repo.deleteSpamRule(rule) }
    }

    // Forwarding rules
    fun saveForwardingRule(
        id: Long = 0,
        name: String,
        senderFilter: String,
        keywordFilter: String,
        targetType: ForwardingTargetType,
        destination: String,
        secret: String
    ) {
        viewModelScope.launch {
            repo.saveForwardingRule(id, name, senderFilter, keywordFilter, targetType, destination, secret)
            emitMessage("تم حفظ قاعدة التحويل بأمان")
        }
    }

    fun toggleForwardingRule(rule: ForwardingRuleEntity) {
        viewModelScope.launch { repo.toggleForwardingRule(rule) }
    }

    fun deleteForwardingRule(rule: ForwardingRuleEntity) {
        viewModelScope.launch { repo.deleteForwardingRule(rule) }
    }

    fun testIncomingForwardingRule(sender: String, body: String) {
        viewModelScope.launch {
            val results = repo.runForwardingRules(sender, sender, body, "SIM 1", System.currentTimeMillis())
            if (results.isEmpty()) {
                emitMessage("لا توجد قاعدة مفعّلة مطابقة لهذا المرسل أو النص")
            } else {
                emitMessage(results.joinToString(" • ") { "${it.first}: ${it.second}" })
            }
        }
    }

    // Backup Export / Import
    fun exportBackupToUri(uri: Uri, passphrase: String) {
        viewModelScope.launch {
            runCatching {
                val bytes = repo.exportEncryptedBackup(passphrase)
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                    } ?: error("تعذر فتح ملف الحفظ")
                }
            }.onSuccess {
                emitMessage("تم تصدير النسخة الاحتياطية المشفرة بنجاح")
            }.onFailure { err ->
                emitMessage(err.message ?: "فشل تصدير النسخة الاحتياطية")
            }
        }
    }

    fun importBackupFromUri(uri: Uri, passphrase: String) {
        viewModelScope.launch {
            runCatching {
                val bytes = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("تعذر قراءة الملف")
                }
                repo.importEncryptedBackup(bytes, passphrase)
            }.onSuccess { count ->
                emitMessage("تمت استعادة $count رسالة بنجاح")
            }.onFailure {
                emitMessage("تعذر فك التشفير — تحقق من كلمة المرور وسلامة الملف")
            }
        }
    }

    // Explicit user-initiated preview dataset
    fun loadPreviewSamples() {
        viewModelScope.launch {
            repo.loadPreviewSampleMessages()
            emitMessage("تمت إضافة نماذج معاينة محلية (يمكن حذفها من الإعدادات)")
        }
    }

    fun clearPreviewSamples() {
        viewModelScope.launch {
            repo.clearPreviewSampleMessages()
            emitMessage("تم حذف رسائل المعاينة التجريبية")
        }
    }

    fun emitMessage(msg: String) {
        _toastEvent.tryEmit(msg)
    }
}
