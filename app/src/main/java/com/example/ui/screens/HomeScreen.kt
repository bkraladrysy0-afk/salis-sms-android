package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ContactItem
import com.example.data.ConversationEntity
import com.example.data.MessageCategory
import com.example.ui.HomeTab
import com.example.ui.components.AvatarCircle
import com.example.ui.components.OneUiCardGroup
import com.example.ui.components.SwipeableConversationRow
import com.example.ui.theme.BankingAccent
import com.example.ui.theme.OtpAccent
import com.example.ui.theme.PinAmber
import com.example.ui.theme.SpamAccent
import com.example.ui.theme.VaultIndigo
import com.example.util.ArabicDateFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    selectedTab: HomeTab,
    onTabSelected: (HomeTab) -> Unit,
    conversations: List<ConversationEntity>,
    contacts: List<ContactItem>,
    selectedCategory: MessageCategory,
    onCategorySelected: (MessageCategory) -> Unit,
    searchQuery: String,
    isSearchOpen: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSearchToggle: (Boolean) -> Unit,
    isDefaultSmsApp: Boolean,
    hasSmsPermission: Boolean,
    hasContactsPermission: Boolean,
    onRequestDefaultSms: () -> Unit,
    onRequestSmsPermissions: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onOpenConversation: (ConversationEntity) -> Unit,
    onStartNewChat: (address: String, name: String) -> Unit,
    onCopyOtp: (String) -> Unit,
    onCallSender: (String) -> Unit,
    onTogglePin: (ConversationEntity) -> Unit,
    onArchive: (ConversationEntity) -> Unit,
    onHideInVault: (ConversationEntity) -> Unit,
    onDelete: (ConversationEntity) -> Unit,
    onMarkRead: (ConversationEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenScheduled: () -> Unit,
    onOpenArchived: () -> Unit,
    onOpenVault: () -> Unit,
    onLoadPreviewSamples: () -> Unit,
    scheduledCount: Int
) {
    var showNewChatDialog by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<ConversationEntity?>(null) }
    var showMoreMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 70 }
    }

    val totalUnread = remember(conversations) {
        conversations.filter { it.category != MessageCategory.SPAM.name }.sumOf { it.unreadCount }
    }

    val filteredConversations = remember(conversations, selectedCategory, searchQuery) {
        conversations.filter { conv ->
            val matchesCat = when (selectedCategory) {
                MessageCategory.ALL -> conv.category != MessageCategory.SPAM.name
                else -> conv.category == selectedCategory.name
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                conv.displayName.contains(q, ignoreCase = true) ||
                conv.address.contains(q, ignoreCase = true) ||
                conv.lastMessageBody.contains(q, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    val categoryCounts = remember(conversations) {
        mapOf(
            MessageCategory.ALL to conversations.count { it.category != MessageCategory.SPAM.name },
            MessageCategory.PERSONAL to conversations.count { it.category == MessageCategory.PERSONAL.name },
            MessageCategory.OTP to conversations.count { it.category == MessageCategory.OTP.name },
            MessageCategory.BANKING to conversations.count { it.category == MessageCategory.BANKING.name },
            MessageCategory.SPAM to conversations.count { it.category == MessageCategory.SPAM.name }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewChatDialog = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier
                    .size(58.dp)
                    .testTag("fab_new_message")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddComment,
                    contentDescription = "رسالة جديدة",
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == HomeTab.CONVERSATIONS,
                    onClick = { onTabSelected(HomeTab.CONVERSATIONS) },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == HomeTab.CONVERSATIONS) Icons.Rounded.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "المحادثات"
                        )
                    },
                    label = { Text("المحادثات", style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("nav_conversations")
                )
                NavigationBarItem(
                    selected = selectedTab == HomeTab.CONTACTS,
                    onClick = { onTabSelected(HomeTab.CONTACTS) },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == HomeTab.CONTACTS) Icons.Rounded.Contacts else Icons.Outlined.Contacts,
                            contentDescription = "جهات الاتصال"
                        )
                    },
                    label = { Text("جهات الاتصال", style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("nav_contacts")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                if (selectedTab == HomeTab.CONVERSATIONS) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        // One UI Viewing Area (Top ~30% expanded, collapses cleanly on scroll)
                        item(key = "viewing_area") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .padding(top = if (isScrolled) 10.dp else 44.dp, bottom = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "الرسائل",
                                    style = if (isScrolled) MaterialTheme.typography.headlineMedium
                                    else MaterialTheme.typography.displayLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = ArabicDateFormatter.formatUnreadSubtitle(totalUnread),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (totalUnread > 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (totalUnread > 0) FontWeight.Medium else FontWeight.Normal
                                )
                            }
                        }

                        // Action Toolbar (One UI edge right below viewing area)
                        item(key = "action_bar") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (scheduledCount > 0) {
                                        Surface(
                                            onClick = onOpenScheduled,
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.padding(start = 4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "$scheduledCount مجدولة",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onSearchToggle(!isSearchOpen) },
                                        modifier = Modifier.testTag("btn_search")
                                    ) {
                                        Icon(
                                            imageVector = if (isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                                            contentDescription = "بحث في الرسائل",
                                            tint = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                    IconButton(
                                        onClick = onOpenSettings,
                                        modifier = Modifier.testTag("btn_settings")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = "الإعدادات",
                                            tint = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { showMoreMenu = true },
                                            modifier = Modifier.testTag("btn_more_menu")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = "المزيد",
                                                tint = MaterialTheme.colorScheme.onBackground
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showMoreMenu,
                                            onDismissRequest = { showMoreMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("الصندوق الآمن") },
                                                leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = VaultIndigo) },
                                                onClick = {
                                                    showMoreMenu = false
                                                    onOpenVault()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("المحادثات المؤرشفة") },
                                                leadingIcon = { Icon(Icons.Rounded.Archive, null) },
                                                onClick = {
                                                    showMoreMenu = false
                                                    onOpenArchived()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("الرسائل المجدولة") },
                                                leadingIcon = { Icon(Icons.Rounded.Schedule, null) },
                                                onClick = {
                                                    showMoreMenu = false
                                                    onOpenScheduled()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("الإعدادات") },
                                                leadingIcon = { Icon(Icons.Rounded.Settings, null) },
                                                onClick = {
                                                    showMoreMenu = false
                                                    onOpenSettings()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Collapsible Search Bar
                        item(key = "search_bar") {
                            AnimatedVisibility(
                                visible = isSearchOpen,
                                enter = expandVertically(),
                                exit = shrinkVertically()
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    placeholder = { Text("ابحث بالاسم أو الرقم أو نص الرسالة...") },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { onSearchQueryChange("") }) {
                                                Icon(Icons.Rounded.Close, "مسح البحث")
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(24.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                        .testTag("search_input")
                                )
                            }
                        }

                        // Category Chips (الكل | شخصي | رموز OTP | إشعارات وبنوك | مزعج)
                        item(key = "category_chips") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(MessageCategory.entries) { category ->
                                    val selected = category == selectedCategory
                                    val count = categoryCounts[category] ?: 0
                                    val accent = when (category) {
                                        MessageCategory.OTP -> OtpAccent
                                        MessageCategory.BANKING -> BankingAccent
                                        MessageCategory.SPAM -> SpamAccent
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                    Surface(
                                        onClick = { onCategorySelected(category) },
                                        shape = CircleShape,
                                        color = if (selected) accent else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .border(
                                                width = 1.dp,
                                                color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                                shape = CircleShape
                                            )
                                            .testTag("chip_${category.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = category.labelAr,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (count > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (selected) Color.White.copy(alpha = 0.24f)
                                                            else accent.copy(alpha = 0.14f)
                                                        )
                                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = count.toString(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (selected) Color.White else accent,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Compact Default SMS / Permission prompt card when not yet configured
                        if (!isDefaultSmsApp || !hasSmsPermission) {
                            item(key = "setup_banner") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Sms,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (!isDefaultSmsApp) "تفعيل سلس كتطبيق رسائل افتراضي"
                                                else "منح صلاحية قراءة الرسائل",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "لاستقبال وإرسال الرسائل وفلترة OTP تلقائياً",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                if (!isDefaultSmsApp) onRequestDefaultSms()
                                                else onRequestSmsPermissions()
                                            },
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("btn_setup_default_sms")
                                        ) {
                                            Text("تفعيل", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }

                        // Conversation List inside One UI Rounded Card Container
                        if (filteredConversations.isEmpty()) {
                            item(key = "empty_state") {
                                EmptyConversationsCard(
                                    category = selectedCategory,
                                    isSearching = searchQuery.isNotBlank(),
                                    hasAnyConversations = conversations.isNotEmpty(),
                                    onNewMessage = { showNewChatDialog = true },
                                    onLoadPreviewSamples = onLoadPreviewSamples
                                )
                            }
                        } else {
                            item(key = "hint_bar") {
                                Text(
                                    text = "اسحب يميناً للاتصال • اسحب يساراً للتثبيت أو الأرشفة أو الحذف",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 8.dp)
                                )
                            }
                            item(key = "conversations_card") {
                                OneUiCardGroup {
                                    filteredConversations.forEachIndexed { index, conv ->
                                        SwipeableConversationRow(
                                            conversation = conv,
                                            onClick = { onOpenConversation(conv) },
                                            onLongClick = { actionTarget = conv },
                                            onCopyOtp = onCopyOtp,
                                            onCall = { onCallSender(conv.address) },
                                            onTogglePin = { onTogglePin(conv) },
                                            onArchive = { onArchive(conv) },
                                            onDelete = { onDelete(conv) },
                                            onHideInVault = { onHideInVault(conv) }
                                        )
                                        if (index < filteredConversations.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                                                thickness = 0.7.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    ContactsTabContent(
                        contacts = contacts,
                        hasContactsPermission = hasContactsPermission,
                        onRequestPermission = onRequestContactsPermission,
                        onStartChat = onStartNewChat,
                        onCall = onCallSender
                    )
                }
            }
        }
    }

    // Long-press Conversation Action Sheet
    actionTarget?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { actionTarget = null },
            sheetState = rememberModalBottomSheetState()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = target.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                SheetActionRow(
                    icon = Icons.Rounded.PushPin,
                    tint = PinAmber,
                    label = if (target.isPinned) "إلغاء التثبيت في الأعلى" else "تثبيت في الأعلى"
                ) {
                    onTogglePin(target); actionTarget = null
                }
                if (target.unreadCount > 0) {
                    SheetActionRow(
                        icon = Icons.Rounded.MarkChatRead,
                        tint = MaterialTheme.colorScheme.primary,
                        label = "تعليم كمقروء"
                    ) {
                        onMarkRead(target); actionTarget = null
                    }
                }
                SheetActionRow(
                    icon = Icons.Rounded.Call,
                    tint = Color(0xFF1DB954),
                    label = "اتصال بالمرسل"
                ) {
                    onCallSender(target.address); actionTarget = null
                }
                SheetActionRow(
                    icon = Icons.Rounded.Lock,
                    tint = VaultIndigo,
                    label = "نقل إلى الصندوق الآمن (مخفي)"
                ) {
                    onHideInVault(target); actionTarget = null
                }
                SheetActionRow(
                    icon = Icons.Rounded.Archive,
                    tint = MaterialTheme.colorScheme.primary,
                    label = "أرشفة المحادثة"
                ) {
                    onArchive(target); actionTarget = null
                }
                SheetActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    tint = SpamAccent,
                    label = "حذف المحادثة نهائياً"
                ) {
                    onDelete(target); actionTarget = null
                }
            }
        }
    }

    if (showNewChatDialog) {
        NewMessageSheet(
            contacts = contacts,
            onDismiss = { showNewChatDialog = false },
            onStart = { address, name ->
                showNewChatDialog = false
                onStartNewChat(address, name)
            }
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(text = label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun EmptyConversationsCard(
    category: MessageCategory,
    isSearching: Boolean,
    hasAnyConversations: Boolean,
    onNewMessage: () -> Unit,
    onLoadPreviewSamples: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sms,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = when {
                    isSearching -> "لا توجد نتائج مطابقة لبحثك"
                    category == MessageCategory.SPAM -> "صندوق الرسائل المزعجة نظيف"
                    category == MessageCategory.OTP -> "لا توجد رموز تحقق حالياً"
                    category == MessageCategory.BANKING -> "لا توجد إشعارات بنكية"
                    else -> "لا توجد محادثات بعد"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (!hasAnyConversations && !isSearching) {
                    "ابدأ محادثة جديدة، أو فعّل الصلاحيات لمزامنة رسائل جهازك، أو اعرض نماذج معاينة لاختبار الميزات فوراً."
                } else {
                    "ستظهر الرسائل الجديدة المصنفة تلقائياً في هذا التبويب."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onNewMessage,
                    shape = CircleShape,
                    modifier = Modifier.testTag("empty_new_message")
                ) {
                    Text("محادثة جديدة")
                }
                if (!hasAnyConversations && !isSearching) {
                    OutlinedButton(
                        onClick = onLoadPreviewSamples,
                        shape = CircleShape,
                        modifier = Modifier.testTag("btn_load_preview_samples")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("نماذج معاينة")
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsTabContent(
    contacts: List<ContactItem>,
    hasContactsPermission: Boolean,
    onRequestPermission: () -> Unit,
    onStartChat: (String, String) -> Unit,
    onCall: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(contacts, query) {
        val q = query.trim()
        if (q.isEmpty()) contacts else contacts.filter {
            it.name.contains(q, ignoreCase = true) || it.phoneNumber.contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 40.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "جهات الاتصال",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "اختر جهة اتصال أو أدخل رقماً لبدء محادثة جديدة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ابحث أو اكتب رقم جوال...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.trim().length >= 3) {
                        TextButton(onClick = { onStartChat(query.trim(), query.trim()) }) {
                            Text("مراسلة")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = {
                    if (query.isNotBlank()) onStartChat(query.trim(), query.trim())
                }),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("contacts_search_input")
            )
        }
        if (!hasContactsPermission) {
            item {
                OneUiCardGroup(modifier = Modifier.padding(top = 8.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "الوصول إلى جهات الاتصال",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "لعرض أسماء المرسلين وبدء المحادثات السريعة من دفترك.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onRequestPermission,
                            shape = CircleShape,
                            modifier = Modifier.testTag("btn_grant_contacts")
                        ) {
                            Text("منح الصلاحية")
                        }
                    }
                }
            }
        } else if (filtered.isEmpty()) {
            item {
                Text(
                    text = "لا توجد جهات اتصال مطابقة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp)
                )
            }
        } else {
            item {
                OneUiCardGroup(modifier = Modifier.padding(top = 6.dp)) {
                    filtered.forEachIndexed { index, contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onStartChat(contact.phoneNumber, contact.name) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AvatarCircle(name = contact.name, sizeDp = 44)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = contact.phoneNumber,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onCall(contact.phoneNumber) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = "اتصال",
                                    tint = Color(0xFF1DB954)
                                )
                            }
                        }
                        if (index < filtered.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 72.dp, end = 16.dp),
                                thickness = 0.7.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewMessageSheet(
    contacts: List<ContactItem>,
    onDismiss: () -> Unit,
    onStart: (String, String) -> Unit
) {
    var recipient by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "محادثة جديدة",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            OutlinedTextField(
                value = recipient,
                onValueChange = { recipient = it },
                label = { Text("رقم الجوال أو اسم المرسل") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = {
                    if (recipient.isNotBlank()) onStart(recipient.trim(), recipient.trim())
                }),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_chat_recipient_input")
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = { if (recipient.isNotBlank()) onStart(recipient.trim(), recipient.trim()) },
                enabled = recipient.isNotBlank(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_start_new_chat")
            ) {
                Text("بدء المحادثة", style = MaterialTheme.typography.titleSmall)
            }
            if (contacts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "اختيار سريع",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                contacts.take(5).forEach { c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onStart(c.phoneNumber, c.name) }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AvatarCircle(name = c.name, sizeDp = 38)
                        Column {
                            Text(c.name, style = MaterialTheme.typography.titleSmall)
                            Text(c.phoneNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
