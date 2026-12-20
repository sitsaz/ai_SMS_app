package com.example.sms

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast

/**
 * Detects OTP / verification codes in Persian and English SMS messages
 * and copies the numeric code to the device clipboard.
 */
object OtpExtractor {

    private val otpKeywords = listOf(
        // Persian keywords
        "کد تایید",
        "کد تأیید",
        "کد ورود",
        "کد فعال",
        "کد فعالسازی",
        "کد فعال‌سازی",
        "کد یکبار",
        "کد یک‌بار",
        "رمز یکبار",
        "رمز یک‌بار",
        "رمز پویا",
        "رمز دوم",
        "رمز ورود",
        "کد امنیتی",
        "کد احراز",
        "کد اعتبارسنجی",
        "کد ثبت",
        "کد:",
        "رمز:",
        // English keywords
        "verification code",
        "verify code",
        "one-time password",
        "one time password",
        "security code",
        "login code",
        "auth code",
        "passcode",
        "otp",
        "2fa",
        "code:",
        "pin:",
        "رمز عبور موقت"
    )

    // Contextual regex capturing digits immediately after keyword/colon
    private val contextualCodeRegex = Regex(
        """(?i)(?:کد\s*(?:تایید|تأیید|ورود|فعالسازی|فعال‌سازی|امنیتی|یکبار\s*مصرف|احراز)?|رمز\s*(?:پویا|دوم|یکبار\s*مصرف|ورود)?|otp|code|passcode|pin)\s*[:\-–= استی]*\s*(\d{4,8})"""
    )

    // Fallback numeric token regex (4 to 8 digits, not part of a longer number like a card/phone)
    private val standaloneCodeRegex = Regex("""(?<!\d)(\d{4,8})(?!\d)""")

    fun isVerificationMessage(body: String): Boolean {
        val normalized = normalizeText(body)
        return otpKeywords.any { normalized.contains(it) }
    }

    fun extractCode(body: String): String? {
        if (body.isBlank()) return null
        val normalized = normalizeText(body)
        if (!isVerificationMessage(normalized)) return null

        contextualCodeRegex.find(normalized)?.groupValues?.getOrNull(1)?.let { code ->
            if (code.length in 4..8) return code
        }

        // Ignore obvious 4-digit Jalali/Gregorian years if other candidates exist
        val allCandidates = standaloneCodeRegex.findAll(normalized)
            .map { it.groupValues[1] }
            .toList()
        if (allCandidates.isEmpty()) return null

        val nonYear = allCandidates.filterNot { candidate ->
            candidate.length == 4 && (candidate.startsWith("13") || candidate.startsWith("14") || candidate.startsWith("20"))
        }
        return (nonYear.firstOrNull() ?: allCandidates.firstOrNull())
    }

    fun copyOtpIfDetected(
        context: Context,
        body: String,
        isPersian: Boolean = true,
        showToast: Boolean = true
    ): String? {
        val code = extractCode(body) ?: return null
        val copyAction = Runnable {
            runCatching {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("OTP Code", code))
                if (showToast) {
                    val msg = if (isPersian) "کد تایید کپی شد: $code" else "Verification code copied: $code"
                    Toast.makeText(context.applicationContext, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            copyAction.run()
        } else {
            Handler(Looper.getMainLooper()).post(copyAction)
        }
        return code
    }

    private fun normalizeText(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val mapped = when (ch) {
                in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                'ي', 'ى' -> 'ی'
                'ك' -> 'ک'
                else -> ch.lowercaseChar()
            }
            sb.append(mapped)
        }
        return sb.toString()
    }
}
