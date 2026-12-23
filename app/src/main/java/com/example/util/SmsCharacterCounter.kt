package com.example.util

import com.example.data.SmsSegmentInfo

object SmsCharacterCounter {

    private const val GSM_BASIC =
        "@£\$¥èéùìòÇ\nØø\rÅåΔ_ΦΓΛΩΠΨΣΘΞÆæßÉ !\"#¤%&'()*+,-./0123456789:;<=>?¡ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÑÜ§¿abcdefghijklmnopqrstuvwxyzäöñüà"
    private const val GSM_EXTENDED = "^{}\\[~]|€"

    fun analyze(text: String): SmsSegmentInfo {
        if (text.isEmpty()) {
            return SmsSegmentInfo(
                encodingLabel = "GSM-7",
                isUnicode = false,
                charCount = 0,
                charsPerSegment = 160,
                remainingInSegment = 160,
                segmentCount = 1,
                isMultipart = false
            )
        }

        var gsmUnits = 0
        var isUnicode = false
        for (ch in text) {
            when {
                GSM_BASIC.indexOf(ch) >= 0 -> gsmUnits += 1
                GSM_EXTENDED.indexOf(ch) >= 0 -> gsmUnits += 2
                else -> {
                    isUnicode = true
                    break
                }
            }
        }

        val count = if (isUnicode) text.length else gsmUnits
        val singleLimit = if (isUnicode) 70 else 160
        val multiLimit = if (isUnicode) 67 else 153
        val isMultipart = count > singleLimit
        val segments = if (!isMultipart) {
            1
        } else {
            ((count + multiLimit - 1) / multiLimit)
        }
        val charsPerSegment = if (isMultipart) multiLimit else singleLimit
        val remaining = if (!isMultipart) {
            singleLimit - count
        } else {
            (segments * multiLimit) - count
        }

        return SmsSegmentInfo(
            encodingLabel = if (isUnicode) "عربي / UCS-2" else "GSM-7",
            isUnicode = isUnicode,
            charCount = count,
            charsPerSegment = charsPerSegment,
            remainingInSegment = remaining,
            segmentCount = segments,
            isMultipart = isMultipart
        )
    }
}
