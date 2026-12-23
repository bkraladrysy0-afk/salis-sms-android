package com.example.telephony

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {

    const val CHANNEL_SMS = "salis_sms_channel"
    const val CHANNEL_OTP = "salis_otp_channel"
    const val KEY_QUICK_REPLY = "key_quick_reply"
    const val ACTION_REPLY = "com.aistudio.salissms.ACTION_REPLY"
    const val ACTION_MARK_READ = "com.aistudio.salissms.ACTION_MARK_READ"
    const val ACTION_COPY_OTP = "com.aistudio.salissms.ACTION_COPY_OTP"
    const val EXTRA_THREAD_ID = "extra_thread_id"
    const val EXTRA_ADDRESS = "extra_address"
    const val EXTRA_OTP = "extra_otp"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_SIM_SLOT = "extra_sim_slot"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val smsChannel = NotificationChannel(
                CHANNEL_SMS,
                context.getString(R.string.notification_channel_sms),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات الرسائل النصية الجديدة مع الرد السريع"
            }
            val otpChannel = NotificationChannel(
                CHANNEL_OTP,
                context.getString(R.string.notification_channel_otp),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات رموز التحقق مع زر نسخ مباشر"
            }
            manager.createNotificationChannel(smsChannel)
            manager.createNotificationChannel(otpChannel)
        }
    }

    fun showIncomingSmsNotification(
        context: Context,
        threadId: Long,
        senderName: String,
        address: String,
        body: String,
        otpCode: String?,
        simSlot: Int,
        simLabel: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ensureChannels(context)
        val notifId = (threadId.toInt() and 0x7FFF) + 1000
        val channelId = if (otpCode != null) CHANNEL_OTP else CHANNEL_SMS

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_THREAD_ID, threadId)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markReadIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_MARK_READ
            putExtra(EXTRA_THREAD_ID, threadId)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val markReadPending = PendingIntent.getBroadcast(
            context,
            notifId + 1,
            markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val replyIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_REPLY
            putExtra(EXTRA_THREAD_ID, threadId)
            putExtra(EXTRA_ADDRESS, address)
            putExtra(EXTRA_SIM_SLOT, simSlot)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val remoteInput = RemoteInput.Builder(KEY_QUICK_REPLY)
            .setLabel("اكتب ردك هنا...")
            .build()
        val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPending = PendingIntent.getBroadcast(
            context,
            notifId + 2,
            replyIntent,
            replyFlags
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$senderName • $simLabel")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(
                NotificationCompat.Action.Builder(
                    0,
                    context.getString(R.string.action_mark_read),
                    markReadPending
                ).build()
            )
            .addAction(
                NotificationCompat.Action.Builder(
                    0,
                    context.getString(R.string.action_reply),
                    replyPending
                ).addRemoteInput(remoteInput).build()
            )

        if (!otpCode.isNullOrBlank()) {
            val copyIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_COPY_OTP
                putExtra(EXTRA_OTP, otpCode)
                putExtra(EXTRA_NOTIFICATION_ID, notifId)
            }
            val copyPending = PendingIntent.getBroadcast(
                context,
                notifId + 3,
                copyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                NotificationCompat.Action.Builder(
                    0,
                    "${context.getString(R.string.action_copy_otp)}: $otpCode",
                    copyPending
                ).build()
            )
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        }
    }
}
