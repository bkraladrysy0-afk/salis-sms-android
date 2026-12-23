package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.telephony.NotificationHelper
import com.example.telephony.TelephonyHelper
import com.example.ui.SalisRoute
import com.example.ui.SalisViewModel
import com.example.ui.screens.ArchivedScreen
import com.example.ui.screens.AutomationScreen
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ScheduledScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpamRulesScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.SalisSmsTheme

class MainActivity : FragmentActivity() {

    private val viewModel: SalisViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val route by viewModel.currentRoute.collectAsStateWithLifecycle()
            val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
            val conversations by viewModel.mainConversations.collectAsStateWithLifecycle()
            val vaultConversations by viewModel.vaultConversations.collectAsStateWithLifecycle()
            val archivedConversations by viewModel.archivedConversations.collectAsStateWithLifecycle()
            val contacts by viewModel.contacts.collectAsStateWithLifecycle()
            val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
            val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
            val isSearchOpen by viewModel.isSearchOpen.collectAsStateWithLifecycle()
            val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
            val simCards by viewModel.simCards.collectAsStateWithLifecycle()
            val templates by viewModel.templates.collectAsStateWithLifecycle()
            val scheduled by viewModel.scheduledMessages.collectAsStateWithLifecycle()
            val spamRules by viewModel.spamRules.collectAsStateWithLifecycle()
            val forwardingRules by viewModel.forwardingRules.collectAsStateWithLifecycle()
            val isDefaultSms by viewModel.isDefaultSmsApp.collectAsStateWithLifecycle()
            val hasSmsPerm by viewModel.hasSmsPermission.collectAsStateWithLifecycle()
            val hasContactsPerm by viewModel.hasContactsPermission.collectAsStateWithLifecycle()

            var pendingBackupPassphrase by remember { mutableStateOf("") }

            val defaultSmsLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) {
                viewModel.refreshDeviceStatusAndSync()
            }

            val permissionsLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) {
                viewModel.refreshDeviceStatusAndSync()
            }

            val exportBackupLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/octet-stream")
            ) { uri ->
                if (uri != null && pendingBackupPassphrase.length >= 6) {
                    viewModel.exportBackupToUri(uri, pendingBackupPassphrase)
                }
            }

            val importBackupLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null && pendingBackupPassphrase.length >= 6) {
                    viewModel.importBackupFromUri(uri, pendingBackupPassphrase)
                }
            }

            val requestSmsPermissions: () -> Unit = {
                val perms = buildList {
                    add(Manifest.permission.READ_SMS)
                    add(Manifest.permission.RECEIVE_SMS)
                    add(Manifest.permission.SEND_SMS)
                    add(Manifest.permission.READ_CONTACTS)
                    add(Manifest.permission.READ_PHONE_STATE)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }.toTypedArray()
                permissionsLauncher.launch(perms)
            }

            val requestDefaultSms: () -> Unit = {
                val roleIntent = TelephonyHelper.buildDefaultSmsRoleIntent(this)
                if (roleIntent != null) {
                    runCatching { defaultSmsLauncher.launch(roleIntent) }
                        .onFailure { requestSmsPermissions() }
                } else {
                    requestSmsPermissions()
                }
            }

            LaunchedEffect(Unit) {
                viewModel.toastEvent.collect { msg ->
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }

            SalisSmsTheme(themeMode = prefs.themeMode) {
                // Enforce full Arabic RTL layout across the entire application
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    when (val active = route) {
                        SalisRoute.Home -> HomeScreen(
                            selectedTab = selectedTab,
                            onTabSelected = viewModel::setTab,
                            conversations = conversations,
                            contacts = contacts,
                            selectedCategory = selectedCategory,
                            onCategorySelected = viewModel::setCategory,
                            searchQuery = searchQuery,
                            isSearchOpen = isSearchOpen,
                            onSearchQueryChange = viewModel::setSearchQuery,
                            onSearchToggle = viewModel::setSearchOpen,
                            isDefaultSmsApp = isDefaultSms,
                            hasSmsPermission = hasSmsPerm,
                            hasContactsPermission = hasContactsPerm,
                            onRequestDefaultSms = requestDefaultSms,
                            onRequestSmsPermissions = requestSmsPermissions,
                            onRequestContactsPermission = {
                                permissionsLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS))
                            },
                            onOpenConversation = viewModel::openConversation,
                            onStartNewChat = viewModel::startChatWith,
                            onCopyOtp = viewModel::copyOtpToClipboard,
                            onCallSender = viewModel::dialSender,
                            onTogglePin = viewModel::togglePin,
                            onArchive = viewModel::archiveConversation,
                            onHideInVault = viewModel::hideInVault,
                            onDelete = viewModel::deleteConversation,
                            onMarkRead = viewModel::markConversationRead,
                            onOpenSettings = { viewModel.navigateTo(SalisRoute.Settings) },
                            onOpenScheduled = { viewModel.navigateTo(SalisRoute.Scheduled) },
                            onOpenArchived = { viewModel.navigateTo(SalisRoute.Archived) },
                            onOpenVault = { viewModel.navigateTo(SalisRoute.Vault) },
                            onLoadPreviewSamples = viewModel::loadPreviewSamples,
                            scheduledCount = scheduled.count { it.status == "PENDING" }
                        )

                        is SalisRoute.Chat -> {
                            val conv by viewModel.observeConversation(active.threadId)
                                .collectAsStateWithLifecycle(initialValue = null)
                            val msgs by viewModel.observeMessages(active.threadId)
                                .collectAsStateWithLifecycle(initialValue = emptyList())
                            ChatScreen(
                                conversation = conv,
                                fallbackAddress = active.initialAddress,
                                fallbackName = active.initialName,
                                messages = msgs,
                                simCards = simCards,
                                defaultSimSlot = prefs.defaultSimSlot,
                                templates = templates,
                                onBack = { viewModel.navigateBack() },
                                onSend = viewModel::sendSms,
                                onSchedule = viewModel::scheduleSms,
                                onCopyOtp = viewModel::copyOtpToClipboard,
                                onCopyText = viewModel::copyTextToClipboard,
                                onDeleteMessage = viewModel::deleteMessage,
                                onCall = viewModel::dialSender,
                                onTogglePin = viewModel::togglePin,
                                onArchive = viewModel::archiveConversation,
                                onHideInVault = viewModel::hideInVault,
                                onDeleteThread = viewModel::deleteConversation,
                                onManageTemplates = { viewModel.navigateTo(SalisRoute.Templates) }
                            )
                        }

                        SalisRoute.Settings -> SettingsScreen(
                            prefs = prefs,
                            isDefaultSmsApp = isDefaultSms,
                            hasSmsPermission = hasSmsPerm,
                            hasDemoMessages = conversations.any { it.isDemo } ||
                                archivedConversations.any { it.isDemo } ||
                                vaultConversations.any { it.isDemo },
                            forwardingCount = forwardingRules.size,
                            spamRuleCount = spamRules.count { it.isEnabled },
                            templateCount = templates.size,
                            scheduledCount = scheduled.count { it.status == "PENDING" },
                            archivedCount = archivedConversations.size,
                            vaultCount = vaultConversations.size,
                            onBack = { viewModel.navigateBack() },
                            onRequestDefaultSms = requestDefaultSms,
                            onSyncSms = {
                                if (hasSmsPerm) viewModel.refreshDeviceStatusAndSync()
                                else requestSmsPermissions()
                            },
                            onThemeChange = viewModel::setThemeMode,
                            onOtpPolicyChange = viewModel::setOtpAutoDeletePolicy,
                            onCleanOtpNow = viewModel::cleanExpiredOtpsNow,
                            onDefaultSimChange = viewModel::setDefaultSimSlot,
                            onSaveSimLabels = viewModel::setSimLabels,
                            onMuteSpamChange = viewModel::setMuteSpamNotifications,
                            onOpenVault = { viewModel.navigateTo(SalisRoute.Vault) },
                            onOpenSpamRules = { viewModel.navigateTo(SalisRoute.SpamRules) },
                            onOpenTemplates = { viewModel.navigateTo(SalisRoute.Templates) },
                            onOpenScheduled = { viewModel.navigateTo(SalisRoute.Scheduled) },
                            onOpenArchived = { viewModel.navigateTo(SalisRoute.Archived) },
                            onOpenBackup = { viewModel.navigateTo(SalisRoute.Backup) },
                            onOpenAutomation = { viewModel.navigateTo(SalisRoute.Automation) },
                            onClearDemoSamples = viewModel::clearPreviewSamples
                        )

                        SalisRoute.Vault -> VaultScreen(
                            isUnlocked = isVaultUnlocked,
                            hasPinSet = prefs.vaultPinHash.isNotEmpty(),
                            vaultConversations = vaultConversations,
                            onBack = { viewModel.navigateBack() },
                            onRequestBiometricUnlock = { promptBiometricUnlock() },
                            onVerifyPin = viewModel::verifyVaultPin,
                            onSetPin = viewModel::setVaultPin,
                            onOpenConversation = viewModel::openConversation,
                            onRestoreFromVault = viewModel::restoreFromVault,
                            onDeleteConversation = viewModel::deleteConversation
                        )

                        SalisRoute.Automation -> AutomationScreen(
                            rules = forwardingRules,
                            onBack = { viewModel.navigateBack() },
                            onSaveRule = { name, sender, kw, type, dest, secret ->
                                viewModel.saveForwardingRule(
                                    name = name,
                                    senderFilter = sender,
                                    keywordFilter = kw,
                                    targetType = type,
                                    destination = dest,
                                    secret = secret
                                )
                            },
                            onToggleRule = viewModel::toggleForwardingRule,
                            onDeleteRule = viewModel::deleteForwardingRule,
                            onTestRule = viewModel::testIncomingForwardingRule
                        )

                        SalisRoute.SpamRules -> SpamRulesScreen(
                            rules = spamRules,
                            onBack = { viewModel.navigateBack() },
                            onAddRule = viewModel::addSpamRule,
                            onToggleRule = viewModel::toggleSpamRule,
                            onDeleteRule = viewModel::deleteSpamRule
                        )

                        SalisRoute.Templates -> TemplatesScreen(
                            templates = templates,
                            onBack = { viewModel.navigateBack() },
                            onSave = viewModel::saveTemplate,
                            onDelete = viewModel::deleteTemplate
                        )

                        SalisRoute.Scheduled -> ScheduledScreen(
                            items = scheduled,
                            onBack = { viewModel.navigateBack() },
                            onSendNow = viewModel::sendScheduledNow,
                            onCancel = viewModel::cancelScheduledSms,
                            onDelete = viewModel::deleteScheduledSms
                        )

                        SalisRoute.Archived -> ArchivedScreen(
                            conversations = archivedConversations,
                            onBack = { viewModel.navigateBack() },
                            onOpen = viewModel::openConversation,
                            onUnarchive = viewModel::unarchiveConversation,
                            onDelete = viewModel::deleteConversation
                        )

                        SalisRoute.Backup -> BackupScreen(
                            onBack = { viewModel.navigateBack() },
                            onExportClick = { pass ->
                                pendingBackupPassphrase = pass
                                exportBackupLauncher.launch("salis_sms_backup.salisbak")
                            },
                            onImportClick = { pass ->
                                pendingBackupPassphrase = pass
                                importBackupLauncher.launch(arrayOf("*/*"))
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDeviceStatusAndSync()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        intent ?: return
        val threadId = intent.getLongExtra(NotificationHelper.EXTRA_THREAD_ID, -1L)
        if (threadId >= 0L) {
            viewModel.navigateTo(SalisRoute.Chat(threadId))
            return
        }
        val data = intent.data
        if (data != null && data.scheme in listOf("sms", "smsto", "mms", "mmsto")) {
            val number = data.schemeSpecificPart?.substringBefore("?").orEmpty().trim()
            if (number.isNotBlank()) {
                viewModel.startChatWith(number, number)
            }
        }
    }

    private fun promptBiometricUnlock() {
        val biometricManager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val canAuth = biometricManager.canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(
                this,
                "لم يتم تسجيل بصمة أو قفل شاشة على هذا الجهاز — استخدم رمز PIN الاحتياطي",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    viewModel.unlockVault()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        Toast.makeText(this@MainActivity, errString, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("فتح الصندوق الآمن")
            .setSubtitle("تحقق من هويتك لعرض المحادثات المخفية")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }
}
