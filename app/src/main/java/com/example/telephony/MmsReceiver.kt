package com.example.telephony

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Required receiver stub to qualify as a Default SMS App for WAP_PUSH_DELIVER (MMS). */
class MmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // MMS delivery handled safely; future MMS PDU parsing hook.
    }
}
