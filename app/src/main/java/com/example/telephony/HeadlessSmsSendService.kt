package com.example.telephony

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.telephony.TelephonyManager
import com.example.SalisApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Required service to respond quickly via SMS during incoming calls (Default SMS App requirement). */
class HeadlessSmsSendService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == TelephonyManager.ACTION_RESPOND_VIA_MESSAGE) {
            val number = intent.data?.schemeSpecificPart?.substringBefore("?").orEmpty()
            val message = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            if (number.isNotBlank() && message.isNotBlank()) {
                CoroutineScope(Dispatchers.IO).launch {
                    val app = applicationContext as SalisApplication
                    val prefs = app.repository.prefs.getOnce()
                    val sims = TelephonyHelper.getActiveSimCards(
                        applicationContext, prefs.sim1CustomLabel, prefs.sim2CustomLabel
                    )
                    val sim = sims.firstOrNull { it.slotIndex == prefs.defaultSimSlot } ?: sims.first()
                    app.repository.sendMessage(number, number, message, sim)
                    stopSelf(startId)
                }
                return START_NOT_STICKY
            }
        }
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
