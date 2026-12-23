package com.example.core.localization

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.core.links.LinkExtractor

/**
 * Helpers for mixed Persian/English (BiDi) display, strict LTR phone formatting,
 * zero-permission dialing, and stripping reasoning (<think>...</think>) tags from small LLMs.
 */
object BiDiUtils {
    private const val LRI = "\u2066"
    private const val PDI = "\u2069"

    private val phoneLikeRegex = Regex("""^\+?[\d۰-۹٠-٩][\d۰-۹٠-٩\s\-().]{2,}$""")
    private val completedThinkRegex = Regex("""<think\b[^>]*>[\s\S]*?</think>""", RegexOption.IGNORE_CASE)
    private val openThinkRegex = Regex("""<think\b[^>]*>([\s\S]*)$""", RegexOption.IGNORE_CASE)

    /**
     * Wraps a phone number in Unicode Left-to-Right Isolate (LRI..PDI) so it never reverses
     * inside RTL Persian sentences or labels (e.g. "+98 912 345 6789" stays left-to-right).
     */
    fun isolateLtr(value: String): String {
        val clean = value.trim()
        if (clean.isEmpty()) return clean
        if (clean.startsWith(LRI) && clean.endsWith(PDI)) return clean
        return "$LRI$clean$PDI"
    }

    /**
     * Formats sender title or secondary string so phone numbers/shortcodes always render LTR,
     * while normal Persian/English names remain natural.
     */
    fun formatAddressOrName(value: String): String {
        val clean = value.trim()
        if (clean.isEmpty()) return clean
        return if (looksLikePhoneNumber(clean)) isolateLtr(clean) else clean
    }

    fun looksLikePhoneNumber(value: String): Boolean {
        val clean = value.trim()
        if (clean.length < 3 || clean.length > 24) return false
        if (clean.any { it.isLetter() }) return false
        return phoneLikeRegex.matches(clean)
    }

    /**
     * Normalizes phone number for tel: URI (keeps leading '+' and ASCII digits only).
     */
    fun sanitizeForDialer(raw: String): String {
        val ascii = LinkExtractor.toAsciiDigits(raw.trim())
        val hasPlus = ascii.startsWith("+")
        val digits = ascii.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return if (hasPlus) "+$digits" else digits
    }

    /**
     * Launches the system dialer without requiring CALL_PHONE permission.
     */
    fun openDialerSafely(context: Context, rawPhone: String): Boolean {
        val sanitized = sanitizeForDialer(rawPhone)
        if (sanitized.length < 3) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /**
     * Strips <think>...</think> reasoning blocks emitted by models like Qwen3.
     * If a <think> block was opened but cut off before </think>, returns the reasoning text
     * alongside wasTruncatedInsideThink = true so callers can display/handle it transparently
     * instead of presenting a blank or broken response.
     */
    fun stripThinkingBlocks(raw: String): Pair<String, Boolean> {
        if (raw.isBlank()) return "" to false
        val withoutCompleted = raw.replace(completedThinkRegex, "").trim()
        val openMatch = openThinkRegex.find(withoutCompleted)
        return if (openMatch != null) {
            val beforeThink = withoutCompleted.substring(0, openMatch.range.first).trim()
            val insideThink = openMatch.groupValues.getOrNull(1).orEmpty().trim()
            val visible = beforeThink.ifBlank { insideThink }
            visible to true
        } else {
            withoutCompleted to false
        }
    }
}
