package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ForwardToInbox
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Quickreply
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.OtpAutoDeletePolicy
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.ui.components.OneUiCardGroup
import com.example.ui.components.OneUiSectionHeader
import com.example.ui.components.SettingsRowItem
import com.example.ui.theme.CallGreen
import com.example.ui.theme.OtpAccent
import com.example.ui.theme.PinAmber
import com.example.ui.theme.Sim1Blue
import com.example.ui.theme.Sim2Teal
import com.example.ui.theme.SpamAccent
import com.example.ui.theme.VaultIndigo

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    isDefaultSmsApp: Boolean,
    hasSmsPermission: Boolean,
    hasDemoMessages: Boolean,
    forwardingCount: Int,
    spamRuleCount: Int,
    templateCount: Int,
    scheduledCount: Int,
    archivedCount: Int,
    vaultCount: Int,
    onBack: () -> Unit,
    onRequestDefaultSms: () -> Unit,
    onSyncSms: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onOtpPolicyChange: (OtpAutoDeletePolicy) -> Unit,
    onCleanOtpNow: () -> Unit,
    onDefaultSimChange: (Int) -> Unit,
    onSaveSimLabels: (String, String) -> Unit,
    onMuteSpamChange: (Boolean) -> Unit,
    onOpenVault: () -> Unit,
    onOpenSpamRules: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenScheduled: () -> Unit,
    onOpenArchived: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAutomation: () -> Unit,
    onClearDemoSamples: () -> Unit
) {
    BackHandler { onBack() }

    var showThemeDialog by remember { mutableStateOf(false) }
    var showOtpDialog by remember { mutableStateOf(false) }
    var showSimDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                }
                Text("الإعدادات", style = MaterialTheme.typography.headlineMedium)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(bottom = 48.dp)
            ) {
                // Default SMS & Sync
                item { OneUiSectionHeader("النظام والمزامنة") }
                item {
                    OneUiCardGroup {
                        SettingsRowItem(
                            icon = Icons.Rounded.Sms,
                            iconTint = if (isDefaultSmsApp) CallGreen else Sim1Blue,
                            title = "تطبيق الرسائل الافتراضي",
                            subtitle = if (isDefaultSmsApp) "سلس SMS هو تطبيقك الافتراضي حالياً"
                            else "اضغط لتعيين سلس SMS كتطبيق افتراضي",
                            onClick = onRequestDefaultSms,
                            testTag = "settings_default_sms"
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.Rounded.Sync,
                            iconTint = Sim1Blue,
                            title = "مزامنة رسائل الجهاز",
                            subtitle = if (hasSmsPermission) "استيراد أحدث الرسائل النصية من الصندوق"
                            else "يتطلب منح صلاحية قراءة الرسائل",
                            onClick = onSyncSms
                        )
                    }
                }

                // Appearance & AMOLED Black
                item { Spacer(modifier = Modifier.height(14.dp)); OneUiSectionHeader("المظهر") }
                item {
                    OneUiCardGroup {
                        SettingsRowItem(
                            icon = Icons.Rounded.DarkMode,
                            iconTint = VaultIndigo,
                            title = "نمط الشاشة",
                            subtitle = prefs.themeMode.labelAr,
                            onClick = { showThemeDialog = true },
                            testTag = "settings_theme"
                        )
                    }
                }

                // OTP Smart Management
                item { Spacer(modifier = Modifier.height(14.dp)); OneUiSectionHeader("إدارة رموز التحقق (OTP)") }
                item {
                    OneUiCardGroup {
                        SettingsRowItem(
                            icon = Icons.Rounded.AutoDelete,
                            iconTint = OtpAccent,
                            title = "الحذف التلقائي للرموز القديمة",
                            subtitle = prefs.otpAutoDeletePolicy.labelAr,
                            onClick = { showOtpDialog = true },
                            testTag = "settings_otp_policy"
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.Rounded.DeleteSweep,
                            iconTint = OtpAccent,
                            title = "تنظيف رموز OTP الآن",
                            subtitle = "حذف رسائل التحقق المنتهية فوراً لإبقاء الصندوق نظيفاً",
                            onClick = onCleanOtpNow
                        )
                    }
                }

                // Dual SIM
                item { Spacer(modifier = Modifier.height(14.dp)); OneUiSectionHeader("الشريحتان (Dual SIM)") }
                item {
                    OneUiCardGroup {
                        SettingsRowItem(
                            icon = Icons.Rounded.SimCard,
                            iconTint = if (prefs.defaultSimSlot == 0) Sim1Blue else Sim2Teal,
                            title = "الشريحة الافتراضية وتسمية الشبكات",
                            subtitle = "الافتراضية: SIM ${prefs.defaultSimSlot + 1}",
                            onClick = { showSimDialog = true },
                            testTag = "settings_dual_sim"
                        )
                    }
                }

                // Tools: Templates, Scheduled, Archived
                item { Spacer(modifier = Modifier.height(14.dp)); OneUiSectionHeader("الأدوات والجدولة") }
                item {
                    OneUiCardGroup {
                        SettingsRowItem(
                            icon = Icons.Rounded.Quickreply,
                            iconTint = Sim1Blue,
                            title = "الردود السريعة والقوالب",
                            subtitle = "$templateCount قالب محفوظ",
                            onClick = onOpenTemplates,
                            testTag = "settings_templates"
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.Rounded.Schedule,
                            iconTint = PinAmber,
                            title = "الرسائل المجدولة",
                            subtitle = if (scheduledCount > 0) "$scheduledCount رسالة بانتظار الإرسال" else "لا توجد رسائل مجدولة",
                            onClick = onOpenScheduled,
                            testTag = "settings_scheduled"
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.Rounded.Archive,
                            iconTint = Color(0xFF64748B),
                            title = "المحادثات المؤرشفة",
                            subtitle = "$archivedCount محادثة مؤرشفة",
                            onClick = onOpenArchived
                        )
                    }
                }

                // Privacy & Blocking
                item { Spacer(modifier = Modifier.height(14.dp)); OneUiSectionHeader("الخصوصية والحظر") }
                item {
                    OneUiCardGroup {
                        SettingsRowItem(
                            icon = Icons.Rounded.Lock,
                            iconTint = VaultIndigo,
                            title = "الصندوق الآمن",
                            subtitle = "مقفل بالبصمة أو الرمز • $vaultCount محادثة مخفية",
                            onClick = onOpenVault,
                            testTag = "settings_vault"
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.Rounded.Block,
                            iconTint = SpamAccent,
                            title = "حظر بالكلمات والروابط",
                            subtitle = "$spamRuleCount قاعدة حظر نشطة",
                            onClick = onOpenSpamRules,
                            testTag = "settings_spam_rules"
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.Rounded.NotificationsOff,
                            iconTint = SpamAccent,
                            title = "كتم إشعارات المزعج",
                            subtitle = "عدم إرسال تنبيه عند وصول رسالة محظورة",
                            trailing = {
                                Switch(
                                    checked = prefs.muteSpamNotifications,
                                    onCheckedChange = onMuteSpamChange
                                )
                            },
                            onClick = { onMuteSpamChange(!prefs.muteSpamNotifications) }
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.Rounded.Backup,
                            iconTint = CallGreen,
                            title = "نسخ احتياطي محلي مشفّر",
                            subtitle = "تصدير واستيراد الرسائل بصيغة ZIP/JSON مشفرة (AES-256)",
                            onClick = onOpenBackup,
                            testTag = "settings_backup"
                        )
                    }
                }

                // Hidden / Quiet Automation Section
                item {
                    Spacer(modifier = Modifier.height(22.dp))
                    OneUiSectionHeader(
                        title = "متقدم",
                        subtitle = "خيارات هادئة لربط الرسائل التلقائي"
                    )
                }
                item {
                    OneUiCardGroup {
                        SettingsRowItem(
                            icon = Icons.Rounded.ForwardToInbox,
                            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            title = "الأتمتة والتحويل",
                            subtitle = if (forwardingCount > 0) "$forwardingCount قاعدة تحويل • تيليجرام / Webhook / SMS"
                            else "تحويل رسائل مرسل محدد إلى تيليجرام أو Webhook أو رقم آخر",
                            onClick = onOpenAutomation,
                            testTag = "settings_automation"
                        )
                    }
                }

                if (hasDemoMessages) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        OneUiCardGroup {
                            SettingsRowItem(
                                icon = Icons.Rounded.DeleteSweep,
                                iconTint = PinAmber,
                                title = "حذف نماذج المعاينة التجريبية",
                                subtitle = "إزالة الرسائل التجريبية وإبقاء رسائلك الحقيقية فقط",
                                onClick = onClearDemoSamples
                            )
                        }
                    }
                }
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("اختر نمط الشاشة") },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = prefs.themeMode == mode,
                                onClick = { onThemeChange(mode); showThemeDialog = false }
                            )
                            Text(
                                text = mode.labelAr,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("إغلاق") }
            }
        )
    }

    if (showOtpDialog) {
        AlertDialog(
            onDismissRequest = { showOtpDialog = false },
            title = { Text("الحذف التلقائي لرموز OTP") },
            text = {
                Column {
                    OtpAutoDeletePolicy.entries.forEach { policy ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = prefs.otpAutoDeletePolicy == policy,
                                onClick = { onOtpPolicyChange(policy); showOtpDialog = false }
                            )
                            Text(
                                text = policy.labelAr,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOtpDialog = false }) { Text("إغلاق") }
            }
        )
    }

    if (showSimDialog) {
        var sim1Label by remember(prefs.sim1CustomLabel) { mutableStateOf(prefs.sim1CustomLabel) }
        var sim2Label by remember(prefs.sim2CustomLabel) { mutableStateOf(prefs.sim2CustomLabel) }
        var selectedSlot by remember(prefs.defaultSimSlot) { mutableStateOf(prefs.defaultSimSlot) }

        AlertDialog(
            onDismissRequest = { showSimDialog = false },
            title = { Text("إعدادات الشريحتين") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(0, 1).forEach { slot ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = selectedSlot == slot, onClick = { selectedSlot = slot })
                                Text("SIM ${slot + 1}")
                            }
                        }
                    }
                    OutlinedTextField(
                        value = sim1Label,
                        onValueChange = { sim1Label = it },
                        label = { Text("اسم الشبكة لـ SIM 1 (اختياري)") },
                        placeholder = { Text("مثال: STC") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = sim2Label,
                        onValueChange = { sim2Label = it },
                        label = { Text("اسم الشبكة لـ SIM 2 (اختياري)") },
                        placeholder = { Text("مثال: Mobily") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDefaultSimChange(selectedSlot)
                        onSaveSimLabels(sim1Label, sim2Label)
                        showSimDialog = false
                    },
                    shape = CircleShape
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showSimDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 70.dp, end = 16.dp),
        thickness = 0.7.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}
