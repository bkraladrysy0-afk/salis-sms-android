package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ConversationEntity
import com.example.data.MessageCategory
import com.example.ui.theme.AvatarColors
import com.example.ui.theme.BankingAccent
import com.example.ui.theme.CallGreen
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.OtpAccent
import com.example.ui.theme.OtpContainerDark
import com.example.ui.theme.OtpContainerLight
import com.example.ui.theme.PinAmber
import com.example.ui.theme.Sim1Blue
import com.example.ui.theme.Sim2Teal
import com.example.ui.theme.SpamAccent
import com.example.ui.theme.VaultIndigo
import com.example.util.ArabicDateFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun AvatarCircle(
    name: String,
    category: String = MessageCategory.PERSONAL.name,
    sizeDp: Int = 48,
    modifier: Modifier = Modifier
) {
    val color = remember(name, category) {
        when (category) {
            MessageCategory.OTP.name -> OtpAccent
            MessageCategory.BANKING.name -> BankingAccent
            MessageCategory.SPAM.name -> SpamAccent
            else -> AvatarColors[abs(name.hashCode()) % AvatarColors.size]
        }
    }
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        when (category) {
            MessageCategory.OTP.name -> Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size((sizeDp * 0.48f).dp)
            )
            else -> Text(
                text = ArabicDateFormatter.formatAvatarInitial(name),
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = (sizeDp * 0.4f).sp
            )
        }
    }
}

@Composable
fun SimBadge(
    simSlot: Int,
    simLabel: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = if (simSlot == 0) Sim1Blue else Sim2Teal
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.12f))
            .padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.SimCard,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(if (compact) 10.dp else 12.dp)
        )
        Text(
            text = if (compact) "SIM ${simSlot + 1}" else simLabel,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            maxLines = 1
        )
    }
}

@Composable
fun OtpCopyPill(
    otpCode: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    var justCopied by remember(otpCode) { mutableStateOf(false) }
    LaunchedEffect(justCopied) {
        if (justCopied) {
            delay(1800)
            justCopied = false
        }
    }
    val isDark = MaterialTheme.colorScheme.background == Color.Black
    val bgColor by animateColorAsState(
        targetValue = if (justCopied) OtpAccent else if (isDark) OtpContainerDark else OtpContainerLight,
        label = "otp_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (justCopied) Color.White else OtpAccent,
        label = "otp_fg"
    )
    Surface(
        onClick = {
            onCopy()
            justCopied = true
        },
        shape = CircleShape,
        color = bgColor,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("copy_otp_pill")
            .semantics { contentDescription = "نسخ رمز التحقق $otpCode" }
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, OtpAccent.copy(alpha = 0.35f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (justCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = if (justCopied) "تم النسخ" else "نسخ الرمز",
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                fontWeight = FontWeight.SemiBold
            )
            if (!justCopied) {
                Text(
                    text = otpCode,
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }
        }
    }
}

/**
 * Physical-screen directional Swipe Conversation Row:
 * - Drag RIGHT (positive dx) -> Green CALL trigger
 * - Drag LEFT (negative dx) -> Pin / Archive / Delete action panel
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeableConversationRow(
    conversation: ConversationEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCopyOtp: (String) -> Unit,
    onCall: () -> Unit,
    onTogglePin: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onHideInVault: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val maxLeftRevealPx = with(density) { (if (onHideInVault != null) 204.dp else 156.dp).toPx() }
    val callTriggerPx = with(density) { 86.dp.toPx() }
    val offsetX = remember(conversation.id) { Animatable(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
    ) {
        // Background layer: RIGHT drag reveals green Call, LEFT drag reveals Pin/Archive/Delete
        Row(
            modifier = Modifier
                .matchParentSize()
                .background(
                    when {
                        offsetX.value > 10f -> CallGreen
                        offsetX.value < -10f -> MaterialTheme.colorScheme.surfaceVariant
                        else -> Color.Transparent
                    }
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Physical left side (revealed when dragging RIGHT -> call)
            if (offsetX.value > 10f) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "اتصال بالمرسل",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "اتصال",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            // Physical right side (revealed when dragging LEFT -> action buttons)
            if (offsetX.value < -10f) {
                Row(
                    modifier = Modifier.fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            scope.launch { offsetX.animateTo(0f, spring()) }
                            onTogglePin()
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(52.dp)
                            .background(PinAmber)
                            .testTag("swipe_pin_${conversation.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (conversation.isPinned) "إلغاء التثبيت" else "تثبيت",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (onHideInVault != null) {
                        IconButton(
                            onClick = {
                                scope.launch { offsetX.animateTo(0f, spring()) }
                                onHideInVault()
                            },
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(52.dp)
                                .background(VaultIndigo)
                                .testTag("swipe_vault_${conversation.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "إخفاء في الصندوق الآمن",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            scope.launch { offsetX.animateTo(0f, spring()) }
                            onArchive()
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(52.dp)
                            .background(MaterialTheme.colorScheme.primary)
                            .testTag("swipe_archive_${conversation.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Archive,
                            contentDescription = "أرشفة",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            scope.launch { offsetX.animateTo(0f, spring()) }
                            onDelete()
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(52.dp)
                            .background(SpamAccent)
                            .testTag("swipe_delete_${conversation.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Foreground conversation row content
        val rowBg = MaterialTheme.colorScheme.surface
        Column(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .fillMaxWidth()
                .background(rowBg)
                .pointerInput(conversation.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offsetX.value >= callTriggerPx -> {
                                        offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                        onCall()
                                    }
                                    offsetX.value <= -maxLeftRevealPx * 0.45f -> {
                                        offsetX.animateTo(-maxLeftRevealPx, spring(stiffness = Spring.StiffnessMediumLow))
                                    }
                                    else -> {
                                        offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch { offsetX.animateTo(0f, spring()) }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = (offsetX.value + dragAmount).coerceIn(-maxLeftRevealPx, callTriggerPx * 1.35f)
                                offsetX.snapTo(next)
                            }
                        }
                    )
                }
                .combinedClickable(
                    onClick = {
                        if (abs(offsetX.value) > 10f) {
                            scope.launch { offsetX.animateTo(0f, spring()) }
                        } else {
                            onClick()
                        }
                    },
                    onLongClick = onLongClick
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarCircle(
                    name = conversation.displayName,
                    category = conversation.category,
                    sizeDp = 50
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (conversation.isPinned) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "مثبتة",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = conversation.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (conversation.unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = ArabicDateFormatter.formatConversationTime(conversation.lastMessageTimestamp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (conversation.unreadCount > 0) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = conversation.lastMessageBody.replace("\n", " "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (conversation.unreadCount > 0) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (conversation.unreadCount > 0) FontWeight.Medium else FontWeight.Normal,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (conversation.unreadCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = conversation.unreadCount.toString(),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SimBadge(
                            simSlot = conversation.lastSimSlot,
                            simLabel = conversation.lastSimLabel,
                            compact = true
                        )
                        if (!conversation.lastOtpCode.isNullOrBlank()) {
                            OtpCopyPill(
                                otpCode = conversation.lastOtpCode,
                                onCopy = { onCopyOtp(conversation.lastOtpCode) }
                            )
                        }
                        if (conversation.category == MessageCategory.SPAM.name) {
                            Text(
                                text = "محظور • مزعج",
                                style = MaterialTheme.typography.labelSmall,
                                color = SpamAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OneUiSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun OneUiCardGroup(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
fun SettingsRowItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailing: @Composable (() -> Unit)? = null,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailing?.invoke()
    }
}
