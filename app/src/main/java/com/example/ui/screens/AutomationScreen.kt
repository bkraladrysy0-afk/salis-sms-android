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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ForwardToInbox
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ForwardingRuleEntity
import com.example.data.ForwardingTargetType
import com.example.ui.components.OneUiCardGroup
import com.example.ui.components.OneUiSectionHeader
import com.example.ui.theme.SpamAccent
import com.example.util.CryptoHelper

@Composable
fun AutomationScreen(
    rules: List<ForwardingRuleEntity>,
    onBack: () -> Unit,
    onSaveRule: (
        name: String,
        senderFilter: String,
        keywordFilter: String,
        targetType: ForwardingTargetType,
        destination: String,
        secret: String
    ) -> Unit,
    onToggleRule: (ForwardingRuleEntity) -> Unit,
    onDeleteRule: (ForwardingRuleEntity) -> Unit,
    onTestRule: (sender: String, body: String) -> Unit
) {
    BackHandler { onBack() }

    var showAddDialog by remember { mutableStateOf(false) }
    var testSender by remember { mutableStateOf("AlRajhiBank") }
    var testBody by remember { mutableStateOf("عملية شراء بمبلغ 50 SAR") }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_forwarding_rule")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "إضافة قاعدة تحويل")
            }
        },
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
                Text("الأتمتة والتحويل", style = MaterialTheme.typography.headlineMedium)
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
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                item {
                    OneUiSectionHeader(
                        title = "إعادة التوجيه التلقائي",
                        subtitle = "تُحفظ مفاتيح تيليجرام وروابط Webhook مشفرة داخل Android Keystore على جهازك فقط."
                    )
                }

                if (rules.isEmpty()) {
                    item {
                        OneUiCardGroup {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ForwardToInbox,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("لا توجد قواعد تحويل بعد", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "اضغط + لإنشاء قاعدة تحويل رسائل بنك أو مرسل معين إلى بوت تيليجرام أو Webhook أو رقم جوال آخر.",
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
                            rules.forEachIndexed { idx, rule ->
                                val typeLabel = runCatching {
                                    ForwardingTargetType.valueOf(rule.targetType).labelAr
                                }.getOrDefault(rule.targetType)
                                val maskedDest = remember(rule.encryptedDestination) {
                                    val dec = CryptoHelper.decryptSecret(rule.encryptedDestination)
                                    if (dec.length > 8) "${dec.take(4)}•••${dec.takeLast(4)}" else dec.ifBlank { "—" }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rule.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "المرسل: ${rule.senderFilter.ifBlank { "الكل" }} • إلى: $typeLabel ($maskedDest)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "الحالة: ${rule.lastStatus}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Switch(
                                        checked = rule.isEnabled,
                                        onCheckedChange = { onToggleRule(rule) }
                                    )
                                    IconButton(onClick = { onDeleteRule(rule) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "حذف القاعدة", tint = SpamAccent)
                                    }
                                }
                                if (idx < rules.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(18.dp))
                    OneUiSectionHeader("اختبار القواعد", subtitle = "تحقق من مطابقة القواعد المفعّلة وتنفيذها فوراً")
                    OneUiCardGroup {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = testSender,
                                onValueChange = { testSender = it },
                                label = { Text("اسم أو رقم المرسل للاختبار") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = testBody,
                                onValueChange = { testBody = it },
                                label = { Text("نص رسالة تجريبي") },
                                maxLines = 2,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = { onTestRule(testSender, testBody) },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null)
                                Text("تنفيذ الاختبار")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddForwardingRuleDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, sender, kw, type, dest, secret ->
                onSaveRule(name, sender, kw, type, dest, secret)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddForwardingRuleDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, ForwardingTargetType, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var senderFilter by remember { mutableStateOf("") }
    var keywordFilter by remember { mutableStateOf("") }
    var targetType by remember { mutableStateOf(ForwardingTargetType.TELEGRAM) }
    var destination by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("قاعدة تحويل جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ForwardingTargetType.entries.forEach { t ->
                        FilterChip(
                            selected = targetType == t,
                            onClick = { targetType = t },
                            label = {
                                Text(
                                    when (t) {
                                        ForwardingTargetType.TELEGRAM -> "تيليجرام"
                                        ForwardingTargetType.WEBHOOK -> "Webhook"
                                        ForwardingTargetType.SMS -> "SMS"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم القاعدة") },
                    placeholder = { Text("مثال: تحويل رسائل البنك") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = senderFilter,
                    onValueChange = { senderFilter = it },
                    label = { Text("تصفية المرسل (اختياري)") },
                    placeholder = { Text("مثال: AlRajhiBank") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = keywordFilter,
                    onValueChange = { keywordFilter = it },
                    label = { Text("كلمة مفتاحية (اختياري)") },
                    placeholder = { Text("مثال: شراء") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it },
                    label = {
                        Text(
                            when (targetType) {
                                ForwardingTargetType.TELEGRAM -> "Chat ID في تيليجرام"
                                ForwardingTargetType.WEBHOOK -> "رابط Webhook (HTTPS فقط)"
                                ForwardingTargetType.SMS -> "رقم الجوال المستلم"
                            }
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                if (targetType != ForwardingTargetType.SMS) {
                    OutlinedTextField(
                        value = secret,
                        onValueChange = { secret = it },
                        label = {
                            Text(
                                if (targetType == ForwardingTargetType.TELEGRAM) "رمز البوت (Bot Token)"
                                else "مفتاح Bearer (اختياري)"
                            )
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, senderFilter, keywordFilter, targetType, destination, secret) },
                enabled = destination.isNotBlank() &&
                    (targetType != ForwardingTargetType.TELEGRAM || secret.isNotBlank()),
                shape = CircleShape
            ) { Text("حفظ بأمان") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
