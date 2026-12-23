package com.example.telephony

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.ContactsContract
import android.provider.Telephony
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import com.example.data.ContactItem
import com.example.data.SimCardInfo

data class RawSmsMessage(
    val address: String,
    val body: String,
    val timestamp: Long,
    val isIncoming: Boolean,
    val isRead: Boolean,
    val subscriptionId: Int
)

object TelephonyHelper {

    fun isDefaultSmsApp(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_SMS) == true
        } else {
            Telephony.Sms.getDefaultSmsPackage(context) == context.packageName
        }
    }

    fun buildDefaultSmsRoleIntent(context: Context): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_SMS) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_SMS)
            ) {
                roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
            } else null
        } else {
            Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT).apply {
                putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
            }
        }
    }

    fun hasSmsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun hasSendSmsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun hasContactsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun hasPhoneStatePermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun getActiveSimCards(
        context: Context,
        sim1CustomLabel: String = "",
        sim2CustomLabel: String = ""
    ): List<SimCardInfo> {
        val defaults = listOf(
            SimCardInfo(
                slotIndex = 0,
                subscriptionId = -1,
                displayName = sim1CustomLabel.ifBlank { "SIM 1" },
                carrierName = sim1CustomLabel,
                colorArgb = 0xFF007AFF
            ),
            SimCardInfo(
                slotIndex = 1,
                subscriptionId = -2,
                displayName = sim2CustomLabel.ifBlank { "SIM 2" },
                carrierName = sim2CustomLabel,
                colorArgb = 0xFF00A88F
            )
        )
        if (!hasPhoneStatePermission(context)) return defaults

        return runCatching {
            val sm = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
            val list = sm?.activeSubscriptionInfoList.orEmpty()
            if (list.isEmpty()) {
                defaults
            } else {
                list.sortedBy { it.simSlotIndex }.map { info ->
                    val slot = info.simSlotIndex.coerceIn(0, 1)
                    val custom = if (slot == 0) sim1CustomLabel else sim2CustomLabel
                    val carrier = custom.ifBlank {
                        info.carrierName?.toString()?.takeIf { it.isNotBlank() }
                            ?: info.displayName?.toString().orEmpty()
                    }
                    SimCardInfo(
                        slotIndex = slot,
                        subscriptionId = info.subscriptionId,
                        displayName = "SIM ${slot + 1}",
                        carrierName = carrier,
                        colorArgb = if (slot == 0) 0xFF007AFF else 0xFF00A88F
                    )
                }.let { detected ->
                    if (detected.size == 1) {
                        val existingSlot = detected.first().slotIndex
                        val otherSlot = if (existingSlot == 0) 1 else 0
                        (detected + defaults[otherSlot]).sortedBy { it.slotIndex }
                    } else detected
                }
            }
        }.getOrElse { defaults }
    }

    fun sendSms(context: Context, destination: String, body: String, subscriptionId: Int?): Boolean {
        if (!hasSendSmsPermission(context) || destination.isBlank() || body.isBlank()) return false
        return runCatching {
            val smsManager: SmsManager = when {
                subscriptionId != null && subscriptionId > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    context.getSystemService(SmsManager::class.java).createForSubscriptionId(subscriptionId)
                }
                subscriptionId != null && subscriptionId > 0 -> {
                    @Suppress("DEPRECATION")
                    SmsManager.getSmsManagerForSubscriptionId(subscriptionId)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    context.getSystemService(SmsManager::class.java)
                }
                else -> {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
            }
            val parts = smsManager.divideMessage(body)
            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(destination, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(destination, null, body, null, null)
            }
            true
        }.getOrDefault(false)
    }

    fun readDeviceSmsMessages(context: Context, limit: Int = 250): List<RawSmsMessage> {
        if (!hasSmsPermission(context)) return emptyList()
        val result = mutableListOf<RawSmsMessage>()
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE,
            Telephony.Sms.READ,
            Telephony.Sms.SUBSCRIPTION_ID
        )
        runCatching {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
                val typeIdx = cursor.getColumnIndex(Telephony.Sms.TYPE)
                val readIdx = cursor.getColumnIndex(Telephony.Sms.READ)
                val subIdx = cursor.getColumnIndex(Telephony.Sms.SUBSCRIPTION_ID)

                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    val address = if (addrIdx >= 0) cursor.getString(addrIdx).orEmpty() else ""
                    val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                    if (address.isBlank() || body.isBlank()) continue
                    val timestamp = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()
                    val type = if (typeIdx >= 0) cursor.getInt(typeIdx) else Telephony.Sms.MESSAGE_TYPE_INBOX
                    val read = if (readIdx >= 0) cursor.getInt(readIdx) == 1 else true
                    val subId = if (subIdx >= 0) cursor.getInt(subIdx) else -1
                    result.add(
                        RawSmsMessage(
                            address = address,
                            body = body,
                            timestamp = timestamp,
                            isIncoming = type == Telephony.Sms.MESSAGE_TYPE_INBOX,
                            isRead = read,
                            subscriptionId = subId
                        )
                    )
                    count++
                }
            }
        }
        return result
    }

    fun readContacts(context: Context): List<ContactItem> {
        if (!hasContactsPermission(context)) return emptyList()
        val seenNumbers = mutableSetOf<String>()
        val contacts = mutableListOf<ContactItem>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else continue
                    val number = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else continue
                    val key = normalizePhone(number)
                    if (key.isEmpty() || !seenNumbers.add(key)) continue
                    contacts.add(ContactItem(id = id, name = name, phoneNumber = number))
                }
            }
        }
        return contacts
    }

    fun normalizePhone(phone: String): String =
        phone.replace(Regex("[^+0-9A-Za-z]"), "").takeLast(12)
}
