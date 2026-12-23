package com.example.telephony

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.example.SalisApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val threadId = intent.getLongExtra(NotificationHelper.EXTRA_THREAD_ID, -1L)
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, -1)

        when (action) {
            NotificationHelper.ACTION_COPY_OTP -> {
                val otp = intent.getStringExtra(NotificationHelper.EXTRA_OTP).orEmpty()
                if (otp.isNotBlank()) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("OTP", otp))
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(context, "تم نسخ رمز التحقق: $otp", Toast.LENGTH_SHORT).show()
                    }
                }
                if (notifId > 0) NotificationManagerCompat.from(context).cancel(notifId)
            }

            NotificationHelper.ACTION_MARK_READ -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        if (threadId >= 0) {
                            (context.applicationContext as SalisApplication).repository.markThreadRead(threadId)
                        }
                        if (notifId > 0) NotificationManagerCompat.from(context).cancel(notifId)
                    } finally {
                        pending.finish()
                    }
                }
            }

            NotificationHelper.ACTION_REPLY -> {
                val replyText = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(NotificationHelper.KEY_QUICK_REPLY)?.toString().orEmpty()
                val address = intent.getStringExtra(NotificationHelper.EXTRA_ADDRESS).orEmpty()
                val simSlot = intent.getIntExtra(NotificationHelper.EXTRA_SIM_SLOT, 0)
                if (replyText.isNotBlank() && address.isNotBlank()) {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val app = context.applicationContext as SalisApplication
                            val prefs = app.repository.prefs.getOnce()
                            val sims = TelephonyHelper.getActiveSimCards(
                                context, prefs.sim1CustomLabel, prefs.sim2CustomLabel
                            )
                            val sim = sims.firstOrNull { it.slotIndex == simSlot } ?: sims.first()
                            app.repository.sendMessage(address, address, replyText, sim)
                            if (threadId >= 0) app.repository.markThreadRead(threadId)
                            if (notifId > 0) NotificationManagerCompat.from(context).cancel(notifId)
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }
        }
    }
}
