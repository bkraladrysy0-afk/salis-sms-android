package com.example.telephony

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.SalisApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Telephony.Sms.Intents.SMS_DELIVER_ACTION &&
            action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION
        ) return

        // Avoid duplicate insertion when we are the default SMS app (both DELIVER and RECEIVED fire)
        val isDefault = TelephonyHelper.isDefaultSmsApp(context)
        if (isDefault && action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!isDefault && action == Telephony.Sms.Intents.SMS_DELIVER_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val grouped = messages.groupBy { it.displayOriginatingAddress ?: "Unknown" }
        val subId = intent.getIntExtra("subscription", intent.getIntExtra("android.telephony.extra.SUBSCRIPTION_INDEX", -1))
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as SalisApplication
                val prefs = app.repository.prefs.getOnce()
                val sims = TelephonyHelper.getActiveSimCards(context, prefs.sim1CustomLabel, prefs.sim2CustomLabel)
                val sim = sims.firstOrNull { it.subscriptionId == subId } ?: sims.first()
                val contacts = TelephonyHelper.readContacts(context)
                    .associateBy { TelephonyHelper.normalizePhone(it.phoneNumber) }

                for ((address, parts) in grouped) {
                    val fullBody = parts.joinToString(separator = "") { it.displayMessageBody.orEmpty() }
                    val timestamp = parts.firstOrNull()?.timestampMillis ?: System.currentTimeMillis()
                    val displayName = contacts[TelephonyHelper.normalizePhone(address)]?.name ?: address
                    app.repository.recordIncomingSms(
                        address = address,
                        body = fullBody,
                        timestamp = timestamp,
                        simSlot = sim.slotIndex,
                        simLabel = sim.label,
                        displayName = displayName,
                        showNotification = true
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
