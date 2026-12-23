package com.example.data

enum class MessageCategory(val labelAr: String) {
    ALL("الكل"),
    PERSONAL("شخصي"),
    OTP("رموز OTP"),
    BANKING("إشعارات وبنوك"),
    SPAM("مزعج")
}

enum class OtpAutoDeletePolicy(val labelAr: String, val maxAgeMillis: Long?) {
    OFF("معطّل", null),
    HOURS_24("بعد 24 ساعة", 24L * 60L * 60L * 1000L),
    DAYS_7("بعد أسبوع", 7L * 24L * 60L * 60L * 1000L)
}

enum class ForwardingTargetType(val labelAr: String) {
    TELEGRAM("بوت تيليجرام"),
    WEBHOOK("رابط Webhook"),
    SMS("رقم جوال آخر")
}

enum class ThemeMode(val labelAr: String) {
    SYSTEM("تلقائي حسب النظام"),
    LIGHT("نهاري ناصع"),
    AMOLED("ليلي AMOLED أسود")
}

data class SimCardInfo(
    val slotIndex: Int, // 0 or 1
    val subscriptionId: Int,
    val displayName: String,
    val carrierName: String,
    val colorArgb: Long
) {
    val label: String
        get() = if (carrierName.isNotBlank()) "SIM ${slotIndex + 1} • $carrierName" else "SIM ${slotIndex + 1}"
}

data class ContactItem(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val isFrequent: Boolean = false
)

data class SmsSegmentInfo(
    val encodingLabel: String,
    val isUnicode: Boolean,
    val charCount: Int,
    val charsPerSegment: Int,
    val remainingInSegment: Int,
    val segmentCount: Int,
    val isMultipart: Boolean
)
