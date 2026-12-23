package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Quickreply
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ConversationEntity
import com.example.data.MessageEntity
import com.example.data.SimCardInfo
import com.example.data.TemplateEntity
import com.example.ui.components.AvatarCircle
import com.example.ui.components.OtpCopyPill
import com.example.ui.components.SimBadge
import com.example.ui.theme.CallGreen
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.PinAmber
import com.example.ui.theme.Sim1Blue
import com.example.ui.theme.Sim2Teal
import com.example.ui.theme.SpamAccent
import com.example.ui.theme.VaultIndigo
import com.example.util.ArabicDateFormatter
import com.example.util.SmsCharacterCounter
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    conversation: ConversationEntity?,
    fallbackAddress: String,
    fallbackName: String,
    messages: List<MessageEntity>,
    simCards: List<SimCardInfo>,
    defaultSimSlot: Int,
    templates: List<TemplateEntity>,
    onBack: () -> Unit,
    onSend: (address: String, displayName: String, body: String, sim: SimCardInfo) -> Unit,
    onSchedule: (address: String, displayName: String, body: String, sim: SimCardInfo, scheduledAt: Long) -> Unit,
    onCopyOtp: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onDeleteMessage: (MessageEntity) -> Unit,
    onCall: (String) -> Unit,
    onTogglePin: (ConversationEntity) -> Unit,
    onArchive: (ConversationEntity) -> Unit,
    onHideInVault: (ConversationEntity) -> Unit,
    onDeleteThread: (ConversationEntity) -> Unit,
    onManageTemplates: () -> Unit
) {
    BackHandler { onBack() }

    val address = conversation?.address ?: fallbackAddress
    val displayName = conversation?.displayName ?: fallbackName.ifBlank { address }
    var draft by remember { mutableStateOf("") }
    var selectedSimSlot by remember(defaultSimSlot, conversation?.lastSimSlot) {
        mutableIntStateOf(conversation?.lastSimSlot ?: defaultSimSlot)
    }
    val activeSim = simCards.firstOrNull { it.slotIndex == selectedSimSlot } ?: simCards.first()
    val segmentInfo = remember(draft) { SmsCharacterCounter.analyze(draft) }

    var showMenu by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var showScheduleSheet by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var customScheduleMillis by remember { mutableStateOf<Long?>(null) }
    var selectedMsgForMenu by remember { mutableStateOf<MessageEntity?>(null) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    AvatarCircle(
                        name = displayName,
                        category = conversation?.category.orEmpty(),
                        sizeDp = 40
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (displayName != address) {
                            Text(
                                text = address,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    IconButton(onClick = { onCall(address) }, modifier = Modifier.testTag("chat_call_button")) {
                        Icon(Icons.Rounded.Call, contentDescription = "اتصال", tint = CallGreen)
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "خيارات المحادثة")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            if (conversation != null) {
                                DropdownMenuItem(
                                    text = { Text(if (conversation.isPinned) "إلغاء التثبيت" else "تثبيت المحادثة") },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, null, tint = PinAmber) },
                                    onClick = { showMenu = false; onTogglePin(conversation) }
                                )
                                DropdownMenuItem(
                                    text = { Text("نقل إلى الصندوق الآمن") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = VaultIndigo) },
                                    onClick = { showMenu = false; onHideInVault(conversation); onBack() }
                                )
                                DropdownMenuItem(
                                    text = { Text("أرشفة المحادثة") },
                                    leadingIcon = { Icon(Icons.Rounded.Archive, null) },
                                    onClick = { showMenu = false; onArchive(conversation); onBack() }
                                )
                                DropdownMenuItem(
                                    text = { Text("حذف المحادثة", color = SpamAccent) },
                                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = SpamAccent) },
                                    onClick = { showMenu = false; onDeleteThread(conversation); onBack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Messages Thread
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Text(
                                text = "ابدأ المحادثة بإرسال رسالة نصية، أو اضغط مطولاً على زر الإرسال لجدولتها.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp, horizontal = 24.dp)
                            )
                        }
                    }
                    items(messages, key = { it.id }) { msg ->
                        MessageBubbleRow(
                            message = msg,
                            onCopyOtp = onCopyOtp,
                            onLongPress = { selectedMsgForMenu = msg }
                        )
                    }
                }

                // Composer Area (with Smart Counter above Send + Dual SIM switcher + Templates)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        // Smart Character Counter + Multipart Warning directly above send
                        AnimatedVisibility(visible = draft.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (segmentInfo.isMultipart) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(PinAmber.copy(alpha = 0.16f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = PinAmber,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "رسالة متعددة الأجزاء (${segmentInfo.segmentCount})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PinAmber,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                } else {
                                    Text(
                                        text = segmentInfo.encodingLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${segmentInfo.remainingInSegment}/${segmentInfo.charsPerSegment} (${segmentInfo.segmentCount})",
                                    fontFamily = JetBrainsMonoFont,
                                    fontSize = 11.sp,
                                    color = if (segmentInfo.isMultipart) PinAmber
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.testTag("smart_char_counter")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Templates quick-insert button
                            IconButton(
                                onClick = { showTemplatesSheet = true },
                                modifier = Modifier.testTag("btn_quick_templates")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Quickreply,
                                    contentDescription = "الردود السريعة والقوالب",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Dual SIM Selector Pill next to input box
                            val simColor = if (activeSim.slotIndex == 0) Sim1Blue else Sim2Teal
                            Surface(
                                onClick = {
                                    selectedSimSlot = if (selectedSimSlot == 0) 1 else 0
                                },
                                shape = CircleShape,
                                color = simColor.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .border(1.dp, simColor.copy(alpha = 0.4f), CircleShape)
                                    .testTag("btn_sim_switcher")
                                    .semantics { contentDescription = "تبديل الشريحة، الحالية SIM ${activeSim.slotIndex + 1}" }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SimCard,
                                        contentDescription = null,
                                        tint = simColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${activeSim.slotIndex + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = simColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Message Input Field
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                placeholder = { Text("اكتب رسالة... (${activeSim.displayName})") },
                                maxLines = 4,
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_message_input")
                            )

                            // Send Button (Tap = Send, Long-press = Schedule Send!)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (draft.isNotBlank()) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            if (draft.isNotBlank()) {
                                                onSend(address, displayName, draft, activeSim)
                                                draft = ""
                                            }
                                        },
                                        onLongClick = {
                                            if (draft.isNotBlank()) {
                                                showScheduleSheet = true
                                            }
                                        }
                                    )
                                    .testTag("btn_send_sms")
                                    .semantics { contentDescription = "إرسال الرسالة أو الضغط المطول لجدولتها" },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    tint = if (draft.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        // Subtle hint for long-press schedule
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, end = 6.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "اضغط مطولاً على زر الإرسال للجدولة • ${activeSim.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Message Long-Press Sheet
    selectedMsgForMenu?.let { msg ->
        ModalBottomSheet(onDismissRequest = { selectedMsgForMenu = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!msg.otpCode.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onCopyOtp(msg.otpCode); selectedMsgForMenu = null }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, tint = MaterialTheme.colorScheme.secondary)
                        Text("نسخ رمز التحقق (${msg.otpCode})", style = MaterialTheme.typography.titleMedium)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onCopyText(msg.body); selectedMsgForMenu = null }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.ContentCopy, null)
                    Text("نسخ نص الرسالة", style = MaterialTheme.typography.titleMedium)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onDeleteMessage(msg); selectedMsgForMenu = null }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = SpamAccent)
                    Text("حذف الرسالة", style = MaterialTheme.typography.titleMedium, color = SpamAccent)
                }
            }
        }
    }

    // Quick Templates Bottom Sheet
    if (showTemplatesSheet) {
        ModalBottomSheet(onDismissRequest = { showTemplatesSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الردود السريعة والقوالب", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { showTemplatesSheet = false; onManageTemplates() }) {
                        Text("تعديل")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                templates.forEachIndexed { idx, tpl ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                draft = if (draft.isBlank()) tpl.body else "$draft ${tpl.body}"
                                showTemplatesSheet = false
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Text(tpl.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(tpl.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    if (idx < templates.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }

    // Schedule Send Sheet
    if (showScheduleSheet) {
        val now = System.currentTimeMillis()
        val in1Hour = now + 3600_000L
        val evening = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
            if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val tomorrowMorning = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }.timeInMillis

        ModalBottomSheet(onDismissRequest = { showScheduleSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Schedule, null, tint = MaterialTheme.colorScheme.primary)
                    Text("جدولة الإرسال", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = "اختر وقت إرسال الرسالة تلقائياً عبر ${activeSim.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SchedulePresetButton("بعد ساعة", ArabicDateFormatter.formatFullDateTime(in1Hour)) {
                    onSchedule(address, displayName, draft, activeSim, in1Hour)
                    draft = ""
                    showScheduleSheet = false
                }
                SchedulePresetButton("مساء اليوم (8:00 م)", ArabicDateFormatter.formatFullDateTime(evening)) {
                    onSchedule(address, displayName, draft, activeSim, evening)
                    draft = ""
                    showScheduleSheet = false
                }
                SchedulePresetButton("غداً صباحاً (9:00 ص)", ArabicDateFormatter.formatFullDateTime(tomorrowMorning)) {
                    onSchedule(address, displayName, draft, activeSim, tomorrowMorning)
                    draft = ""
                    showScheduleSheet = false
                }
                OutlinedButton(
                    onClick = { showScheduleSheet = false; showDatePicker = true },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("تحديد تاريخ ووقت مخصص")
                }
            }
        }
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis() + 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    customScheduleMillis = dateState.selectedDateMillis ?: System.currentTimeMillis()
                    showDatePicker = false
                    showTimePicker = true
                }) { Text("التالي") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(initialHour = 9, initialMinute = 0)
        ModalBottomSheet(onDismissRequest = { showTimePicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("اختر الوقت", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(14.dp))
                TimePicker(state = timeState)
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = customScheduleMillis ?: System.currentTimeMillis()
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                            set(Calendar.SECOND, 0)
                        }
                        onSchedule(address, displayName, draft, activeSim, cal.timeInMillis)
                        draft = ""
                        showTimePicker = false
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("تأكيد الجدولة")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SchedulePresetButton(label: String, detail: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubbleRow(
    message: MessageEntity,
    onCopyOtp: (String) -> Unit,
    onLongPress: () -> Unit
) {
    val isSent = !message.isIncoming
    val bubbleColor = if (isSent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val textColor = if (isSent) Color.White else MaterialTheme.colorScheme.onSurface
    val bubbleShape = if (isSent) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isSent) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = bubbleColor,
            shape = bubbleShape,
            tonalElevation = if (isSent) 0.dp else 1.dp,
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(bubbleShape)
                .combinedClickable(onClick = {}, onLongClick = onLongPress)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = message.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SimBadge(
                simSlot = message.simSlot,
                simLabel = message.simLabel,
                compact = !message.isIncoming
            )
            Text(
                text = ArabicDateFormatter.formatMessageTime(message.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isSent && message.status == "QUEUED_LOCAL") {
                Text(
                    text = "• محفوظة محلياً",
                    style = MaterialTheme.typography.labelSmall,
                    color = PinAmber
                )
            }
        }

        if (!message.otpCode.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            OtpCopyPill(
                otpCode = message.otpCode,
                onCopy = { onCopyOtp(message.otpCode) }
            )
        }
    }
}
