package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ConversationEntity
import com.example.data.ScheduledSmsEntity
import com.example.data.SpamRuleEntity
import com.example.data.TemplateEntity
import com.example.ui.components.AvatarCircle
import com.example.ui.components.OneUiCardGroup
import com.example.ui.components.OneUiSectionHeader
import com.example.ui.theme.CallGreen
import com.example.ui.theme.PinAmber
import com.example.ui.theme.SpamAccent
import com.example.ui.theme.VaultIndigo
import com.example.util.ArabicDateFormatter

@Composable
private fun SimpleSubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    fab: @Composable (() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    BackHandler { onBack() }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = { fab?.invoke() },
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
                Text(title, style = MaterialTheme.typography.headlineMedium)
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
            content(PaddingValues(bottom = 88.dp))
        }
    }
}

@Composable
fun VaultScreen(
    isUnlocked: Boolean,
    hasPinSet: Boolean,
    vaultConversations: List<ConversationEntity>,
    onBack: () -> Unit,
    onRequestBiometricUnlock: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    onSetPin: (String) -> Unit,
    onOpenConversation: (ConversationEntity) -> Unit,
    onRestoreFromVault: (ConversationEntity) -> Unit,
    onDeleteConversation: (ConversationEntity) -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }

    SimpleSubScreenScaffold(title = "الصندوق الآمن", onBack = onBack) { pad ->
        if (!isUnlocked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(horizontal = 24.dp, vertical = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(VaultIndigo.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = VaultIndigo, modifier = Modifier.size(40.dp))
                }
                Text("المحادثات المخفية محمية", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "استخدم البصمة أو قفل الجهاز أو رمز PIN الخاص بالصندوق الآمن لعرض المحادثات المخفية.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRequestBiometricUnlock,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Fingerprint, null)
                    Text("فتح بالبصمة / قفل الجهاز")
                }
                if (hasPinSet) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it; pinError = false },
                        label = { Text("أو أدخل رمز PIN") },
                        isError = pinError,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinError) {
                        Text("رمز PIN غير صحيح", color = SpamAccent, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            if (!onVerifyPin(pinInput)) pinError = true
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("فتح بالرمز")
                    }
                } else {
                    TextButton(onClick = { showSetPinDialog = true }) {
                        Text("إنشاء رمز PIN احتياطي للصندوق")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = pad
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${vaultConversations.size} محادثة مخفية",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { showSetPinDialog = true }) {
                            Text(if (hasPinSet) "تغيير رمز PIN" else "إضافة رمز PIN")
                        }
                    }
                }
                if (vaultConversations.isEmpty()) {
                    item {
                        OneUiCardGroup {
                            Text(
                                text = "الصندوق الآمن فارغ.\nلإخفاء محادثة، اسحبها يساراً أو اضغط عليها مطولاً واختر \"نقل إلى الصندوق الآمن\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp)
                            )
                        }
                    }
                } else {
                    item {
                        OneUiCardGroup {
                            vaultConversations.forEachIndexed { idx, conv ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenConversation(conv) }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AvatarCircle(name = conv.displayName, sizeDp = 44)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(conv.displayName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            conv.lastMessageBody.replace("\n", " "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    IconButton(onClick = { onRestoreFromVault(conv) }) {
                                        Icon(Icons.Rounded.Unarchive, "إعادة للقائمة الرئيسية")
                                    }
                                    IconButton(onClick = { onDeleteConversation(conv) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "حذف", tint = SpamAccent)
                                    }
                                }
                                if (idx < vaultConversations.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSetPinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSetPinDialog = false },
            title = { Text("تعيين رمز PIN للصندوق") },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter(Char::isDigit).take(8) },
                    label = { Text("4 إلى 8 أرقام") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = { onSetPin(newPin); showSetPinDialog = false },
                    enabled = newPin.length >= 4,
                    shape = CircleShape
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showSetPinDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun SpamRulesScreen(
    rules: List<SpamRuleEntity>,
    onBack: () -> Unit,
    onAddRule: (String, Boolean) -> Unit,
    onToggleRule: (SpamRuleEntity) -> Unit,
    onDeleteRule: (SpamRuleEntity) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }

    SimpleSubScreenScaffold(
        title = "حظر الكلمات والروابط",
        onBack = onBack,
        fab = {
            FloatingActionButton(
                onClick = { showAdd = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.Rounded.Add, "إضافة قاعدة حظر")
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = pad
        ) {
            item {
                OneUiSectionHeader(
                    title = "الفلاتر التلقائية",
                    subtitle = "أي رسالة تحتوي على كلمة أو رابط مطابق تُحوّل تلقائياً إلى تبويب \"مزعج\"."
                )
            }
            item {
                OneUiCardGroup {
                    rules.forEachIndexed { idx, rule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Block, null, tint = SpamAccent, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.pattern, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (rule.isUrlPattern) "نمط رابط مشبوه" else "كلمة دعائية محظورة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = rule.isEnabled, onCheckedChange = { onToggleRule(rule) })
                            IconButton(onClick = { onDeleteRule(rule) }) {
                                Icon(Icons.Rounded.DeleteOutline, "حذف", tint = SpamAccent)
                            }
                        }
                        if (idx < rules.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    if (showAdd) {
        var pattern by remember { mutableStateOf("") }
        var isUrl by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("إضافة كلمة أو رابط للحظر") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isUrl, onClick = { isUrl = false }, label = { Text("كلمة مفتاحية") })
                        FilterChip(selected = isUrl, onClick = { isUrl = true }, label = { Text("رابط URL") })
                    }
                    OutlinedTextField(
                        value = pattern,
                        onValueChange = { pattern = it },
                        label = { Text(if (isUrl) "مثال: scam-link.xyz" else "مثال: اربح جائزة") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onAddRule(pattern, isUrl); showAdd = false },
                    enabled = pattern.isNotBlank(),
                    shape = CircleShape
                ) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun TemplatesScreen(
    templates: List<TemplateEntity>,
    onBack: () -> Unit,
    onSave: (Long, String, String) -> Unit,
    onDelete: (TemplateEntity) -> Unit
) {
    var editing by remember { mutableStateOf<TemplateEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    SimpleSubScreenScaffold(
        title = "الردود السريعة والقوالب",
        onBack = onBack,
        fab = {
            FloatingActionButton(
                onClick = { editing = null; showDialog = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.Rounded.Add, "إضافة قالب")
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = pad
        ) {
            item {
                OneUiSectionHeader("قوالبك المحفوظة", "اضغط أيقونة الردود السريعة داخل المحادثة لإدراج أي قالب بنقرة واحدة.")
            }
            item {
                OneUiCardGroup {
                    templates.forEachIndexed { idx, tpl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                Text(tpl.body, style = MaterialTheme.typography.bodyMedium)
                            }
                            IconButton(onClick = { editing = tpl; showDialog = true }) {
                                Icon(Icons.Rounded.Edit, "تعديل")
                            }
                            IconButton(onClick = { onDelete(tpl) }) {
                                Icon(Icons.Rounded.DeleteOutline, "حذف", tint = SpamAccent)
                            }
                        }
                        if (idx < templates.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    if (showDialog) {
        var title by remember(editing) { mutableStateOf(editing?.title.orEmpty()) }
        var body by remember(editing) { mutableStateOf(editing?.body.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "قالب جديد" else "تعديل القالب") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("العنوان القصير") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("نص الرد") },
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSave(editing?.id ?: 0L, title, body); showDialog = false },
                    enabled = title.isNotBlank() && body.isNotBlank(),
                    shape = CircleShape
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun ScheduledScreen(
    items: List<ScheduledSmsEntity>,
    onBack: () -> Unit,
    onSendNow: (ScheduledSmsEntity) -> Unit,
    onCancel: (ScheduledSmsEntity) -> Unit,
    onDelete: (ScheduledSmsEntity) -> Unit
) {
    SimpleSubScreenScaffold(title = "الرسائل المجدولة", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = pad
        ) {
            if (items.isEmpty()) {
                item {
                    OneUiCardGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.Schedule, null, tint = PinAmber, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("لا توجد رسائل مجدولة", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "اضغط مطولاً على زر الإرسال داخل أي محادثة لجدولة رسالة في وقت لاحق.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                item {
                    OneUiCardGroup {
                        items.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(item.body, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                                    Text(
                                        text = "${ArabicDateFormatter.formatFullDateTime(item.scheduledAt)} • ${item.simLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.status == "PENDING") PinAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (item.status == "PENDING") {
                                    IconButton(onClick = { onSendNow(item) }) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, "إرسال الآن", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onCancel(item) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "إلغاء", tint = SpamAccent)
                                    }
                                } else {
                                    IconButton(onClick = { onDelete(item) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "حذف")
                                    }
                                }
                            }
                            if (idx < items.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArchivedScreen(
    conversations: List<ConversationEntity>,
    onBack: () -> Unit,
    onOpen: (ConversationEntity) -> Unit,
    onUnarchive: (ConversationEntity) -> Unit,
    onDelete: (ConversationEntity) -> Unit
) {
    SimpleSubScreenScaffold(title = "المحادثات المؤرشفة", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = pad
        ) {
            if (conversations.isEmpty()) {
                item {
                    OneUiCardGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.Archive, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("الأرشيف فارغ", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            } else {
                item {
                    OneUiCardGroup {
                        conversations.forEachIndexed { idx, conv ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpen(conv) }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AvatarCircle(name = conv.displayName, sizeDp = 44)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(conv.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        conv.lastMessageBody.replace("\n", " "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                IconButton(onClick = { onUnarchive(conv) }) {
                                    Icon(Icons.Rounded.Unarchive, "إلغاء الأرشفة")
                                }
                                IconButton(onClick = { onDelete(conv) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "حذف", tint = SpamAccent)
                                }
                            }
                            if (idx < conversations.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BackupScreen(
    onBack: () -> Unit,
    onExportClick: (passphrase: String) -> Unit,
    onImportClick: (passphrase: String) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var isValidPass by remember { mutableStateOf(true) }

    SimpleSubScreenScaffold(title = "النسخ الاحتياطي المحلي", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = pad
        ) {
            item {
                OneUiSectionHeader(
                    title = "تصدير واستيراد مشفّر (AES-256-GCM)",
                    subtitle = "تُحفظ جميع المحادثات والرسائل والقوالب وقواعد الحظر داخل ملف ZIP/JSON مشفّر على ذاكرة الهاتف دون الحاجة لصلاحيات التخزين."
                )
                OneUiCardGroup {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = passphrase,
                            onValueChange = { passphrase = it; isValidPass = true },
                            label = { Text("كلمة مرور التشفير (6 أحرف على الأقل)") },
                            visualTransformation = PasswordVisualTransformation(),
                            isError = !isValidPass,
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!isValidPass) {
                            Text(
                                text = "يرجى إدخال كلمة مرور من 6 أحرف على الأقل.",
                                style = MaterialTheme.typography.labelSmall,
                                color = SpamAccent
                            )
                        }
                        Button(
                            onClick = {
                                if (passphrase.length >= 6) onExportClick(passphrase)
                                else isValidPass = false
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(Icons.Rounded.CloudUpload, null)
                            Text("تصدير نسخة مشفّرة")
                        }
                        OutlinedButton(
                            onClick = {
                                if (passphrase.length >= 6) onImportClick(passphrase)
                                else isValidPass = false
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(Icons.Rounded.CloudDownload, null, tint = CallGreen)
                            Text("استيراد نسخة مشفّرة")
                        }
                    }
                }
            }
        }
    }
}
