package com.example.util

import android.content.Context
import com.example.data.ForwardingRuleEntity
import com.example.data.ForwardingTargetType
import com.example.telephony.TelephonyHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URL
import java.util.concurrent.TimeUnit

object ForwardingEngine {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val telegramTokenRegex = Regex("""^\d+:[A-Za-z0-9_-]{20,}$""")
    private val telegramChatIdRegex = Regex("""^(-?\d+|@[A-Za-z0-9_]{5,})$""")

    fun validateHttpsWebhookUrl(rawUrl: String): Boolean {
        return runCatching {
            val url = URL(rawUrl.trim())
            if (url.protocol.lowercase() != "https") return false
            val host = url.host?.lowercase()?.trim() ?: return false
            if (host.isEmpty() || host == "localhost" || host.endsWith(".local")) return false

            val addresses = InetAddress.getAllByName(host)
            addresses.all { addr -> !isPrivateOrUnsafeAddress(addr) }
        }.getOrDefault(false)
    }

    private fun isPrivateOrUnsafeAddress(addr: InetAddress): Boolean {
        if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress ||
            addr.isSiteLocalAddress || addr.isMulticastAddress
        ) {
            return true
        }
        if (addr is Inet4Address) {
            val b = addr.address
            val first = b[0].toInt() and 0xFF
            val second = b[1].toInt() and 0xFF
            // Block 10.x, 100.64/10 (CGNAT), 127.x, 169.254.x, 172.16-31.x, 192.168.x
            if (first == 10 || first == 127 || first == 0) return true
            if (first == 169 && second == 254) return true
            if (first == 172 && second in 16..31) return true
            if (first == 192 && second == 168) return true
            if (first == 100 && second in 64..127) return true
        }
        return false
    }

    fun validateTelegramCredentials(botToken: String, chatId: String): Boolean {
        return telegramTokenRegex.matches(botToken.trim()) && telegramChatIdRegex.matches(chatId.trim())
    }

    suspend fun executeRule(
        context: Context,
        rule: ForwardingRuleEntity,
        sender: String,
        body: String,
        simLabel: String,
        timestamp: Long
    ): String = withContext(Dispatchers.IO) {
        val destination = CryptoHelper.decryptSecret(rule.encryptedDestination)
        val secret = CryptoHelper.decryptSecret(rule.encryptedSecret)
        val targetType = runCatching { ForwardingTargetType.valueOf(rule.targetType) }
            .getOrDefault(ForwardingTargetType.SMS)

        when (targetType) {
            ForwardingTargetType.SMS -> {
                if (destination.isBlank()) return@withContext "فشل: رقم غير صالح"
                val text = "[$sender • $simLabel]\n$body"
                val sent = TelephonyHelper.sendSms(context, destination, text, subscriptionId = null)
                if (sent) "تم التحويل عبر SMS" else "تعذر الإرسال عبر SMS (تحقق من الصلاحيات)"
            }

            ForwardingTargetType.TELEGRAM -> {
                if (!validateTelegramCredentials(secret, destination)) {
                    return@withContext "فشل: بيانات بوت تيليجرام غير مكتملة"
                }
                val messageText = "رسالة محوّلة من سلس SMS\nالمرسل: $sender\nالشريحة: $simLabel\n\n$body"
                val payload = JSONObject()
                    .put("chat_id", destination.trim())
                    .put("text", messageText)
                    .toString()
                val req = Request.Builder()
                    .url("https://api.telegram.org/bot${secret.trim()}/sendMessage")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()
                runCatching {
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) "تم التحويل إلى تيليجرام" else "رفض الخادم (${resp.code})"
                    }
                }.getOrElse { "تعذر الاتصال بتيليجرام" }
            }

            ForwardingTargetType.WEBHOOK -> {
                if (!validateHttpsWebhookUrl(destination)) {
                    return@withContext "فشل: يجب استخدام رابط HTTPS عام وآمن"
                }
                val payload = JSONObject()
                    .put("app", "SalisSMS")
                    .put("sender", sender)
                    .put("body", body)
                    .put("sim", simLabel)
                    .put("timestamp", timestamp)
                    .toString()
                val reqBuilder = Request.Builder()
                    .url(destination.trim())
                    .post(payload.toRequestBody(jsonMediaType))
                if (secret.isNotBlank()) {
                    reqBuilder.addHeader("Authorization", "Bearer ${secret.trim()}")
                }
                runCatching {
                    client.newCall(reqBuilder.build()).execute().use { resp ->
                        if (resp.isSuccessful) "تم الإرسال إلى Webhook" else "خطأ خادم (${resp.code})"
                    }
                }.getOrElse { "تعذر الوصول إلى الرابط" }
            }
        }
    }

    fun ruleMatches(rule: ForwardingRuleEntity, sender: String, body: String): Boolean {
        if (!rule.isEnabled) return false
        val sFilter = rule.senderFilter.trim().lowercase()
        val kFilter = rule.keywordFilter.trim().lowercase()
        val senderMatches = sFilter.isEmpty() || sender.lowercase().contains(sFilter)
        val keywordMatches = kFilter.isEmpty() || body.lowercase().contains(kFilter)
        return senderMatches && keywordMatches
    }
}
