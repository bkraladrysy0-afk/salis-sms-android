package com.example.telephony

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.SalisApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ScheduledSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val scheduledId = intent.getLongExtra(ScheduledSmsScheduler.EXTRA_SCHEDULED_ID, -1L)
        if (scheduledId <= 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                (context.applicationContext as SalisApplication).repository.executeScheduledSmsNow(scheduledId)
            } finally {
                pending.finish()
            }
        }
    }
}
