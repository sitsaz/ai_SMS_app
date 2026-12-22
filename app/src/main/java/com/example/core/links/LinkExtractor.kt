package com.example.core.links

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Spanned
import android.text.style.URLSpan
import java.util.concurrent.ConcurrentHashMap

object LinkExtractor {

    data class UrlMatch(
        val range: IntRange,
        val normalizedUrl: String
    )

    private val urlRegex = Regex(
        """(?i)(?:https?://|intent://|tg://|whatsapp://|rubika://|eitaa://|bale://|snapp://|digikala://|divar://|torob://|instagram://|market://|mailto:|tel:|www\.)[^\s<>"'\]\)،؛؟«»]+|(?<![@\w/.-])(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+(?:com|ir|org|net|io|me|co|app|info|biz|ai|gov|edu|shop|store|online|site|xyz|ly|gg|dev|tech|tv|news|blog|club|link|click|cc|be|uk|de|fr|ru|tr|ae)(?::\d{2,5})?(?:/[^\s<>"'\]\)،؛؟«»]*)?(?![\w.-])"""
    )

    private val phoneRegex = Regex(
        """(?<!\d)(?:\+?\d[\d\s\-().]{6,16}\d|[۰-۹+][۰-۹\s\-().]{6,16}[۰-۹])(?!\d)"""
    )

    private val htmlHrefRegex = Regex(
        """(?i)<a\s+[^>]*href\s*=\s*["']([^"']+)["']""",
        setOf(RegexOption.IGNORE_CASE)
    )

    private val blockedSchemes = setOf("file", "content", "javascript", "data", "android.resource")

    fun extractPhoneNumbers(vararg texts: CharSequence?): List<String> {
        val found = linkedSetOf<String>()
        for (raw in texts) {
            if (raw.isNullOrBlank()) continue
            val normalizedInput = raw.toString()
            phoneRegex.findAll(normalizedInput).forEach { match ->
                val rawNum = match.value.trim()
                val asciiNum = toAsciiDigits(rawNum)
                val digitsOnly = asciiNum.filter { it.isDigit() }
                // Skip dates/timestamps/long IDs/money-like strings
                if (digitsOnly.length in 7..15 &&
                    !rawNum.contains('/') &&
                    !rawNum.contains(':') &&
                    !rawNum.contains('.') &&
                    (asciiNum.startsWith("+") || asciiNum.startsWith("0") || digitsOnly.length in 10..12 || rawNum.contains('-'))
                ) {
                    val cleaned = if (asciiNum.startsWith("+")) "+$digitsOnly" else digitsOnly
                    found.add(cleaned)
                }
            }
        }
        return found.toList()
    }

    fun toAsciiDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val mapped = when (ch) {
                in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }

    fun extractUrlsFromTexts(vararg texts: CharSequence?): List<String> {
        val found = linkedSetOf<String>()
        for (raw in texts) {
            if (raw.isNullOrBlank()) continue

            // Extract hidden URLSpans from Spanned / HTML-formatted notification texts
            if (raw is Spanned) {
                val spans = raw.getSpans(0, raw.length, URLSpan::class.java)
                for (span in spans) {
                    val cleaned = cleanUrl(span.url.orEmpty())
                    if (isAllowedUrl(cleaned)) {
                        found.add(cleaned)
                    }
                }
            }

            val rawStr = raw.toString()
            htmlHrefRegex.findAll(rawStr).forEach { match ->
                val cleaned = cleanUrl(match.groupValues.getOrNull(1).orEmpty())
                if (isAllowedUrl(cleaned)) {
                    found.add(cleaned)
                }
            }

            findUrlMatches(rawStr).forEach { match ->
                if (isAllowedUrl(match.normalizedUrl)) {
                    found.add(match.normalizedUrl)
                }
            }
        }
        return found.toList()
    }

    fun findUrlMatches(text: CharSequence): List<UrlMatch> {
        if (text.isBlank()) return emptyList()
        val rawStr = text.toString()
        val results = mutableListOf<UrlMatch>()
        urlRegex.findAll(rawStr).forEach { match ->
            var start = match.range.first
            var endExclusive = match.range.last + 1
            while (endExclusive > start && rawStr[endExclusive - 1] in charArrayOf('.', ',', ';', ':', '!', '?', ')', ']', '}', '،', '؛', '؟', '»', '«')) {
                endExclusive--
            }
            if (endExclusive <= start) return@forEach
            val snippet = rawStr.substring(start, endExclusive)
            // Skip email addresses matched as bare domains
            if (start > 0 && rawStr[start - 1] == '@') return@forEach
            val cleaned = cleanUrl(snippet)
            if (isAllowedUrl(cleaned)) {
                results.add(UrlMatch(range = start until endExclusive, normalizedUrl = cleaned))
            }
        }
        return results
    }

    fun extractUrlsFromNotification(
        notification: Notification,
        vararg fallbackTexts: CharSequence?
    ): List<String> {
        val collected = mutableListOf<CharSequence?>()
        collected.addAll(fallbackTexts)
        notification.tickerText?.let { collected.add(it) }

        collectBundleValues(notification.extras, collected, depth = 0)

        @Suppress("DEPRECATION")
        notification.actions?.forEach { action ->
            action.title?.let { collected.add(it) }
            collectBundleValues(action.extras, collected, depth = 0)
        }

        return extractUrlsFromTexts(*collected.toTypedArray())
    }

    @Suppress("DEPRECATION")
    private fun collectBundleValues(bundle: Bundle?, out: MutableList<CharSequence?>, depth: Int) {
        if (bundle == null || depth > 3) return
        val keys = runCatching { bundle.keySet() }.getOrNull() ?: return
        for (key in keys) {
            val value = runCatching { bundle.get(key) }.getOrNull() ?: continue
            when (value) {
                is CharSequence -> out.add(value)
                is Uri -> out.add(value.toString())
                is Bundle -> collectBundleValues(value, out, depth + 1)
                is Array<*> -> value.forEach { item ->
                    when (item) {
                        is CharSequence -> out.add(item)
                        is Bundle -> collectBundleValues(item, out, depth + 1)
                        is Uri -> out.add(item.toString())
                    }
                }
                is Iterable<*> -> value.forEach { item ->
                    when (item) {
                        is CharSequence -> out.add(item)
                        is Bundle -> collectBundleValues(item, out, depth + 1)
                        is Uri -> out.add(item.toString())
                    }
                }
            }
        }
    }

    fun serializeUrls(urls: List<String>): String =
        urls.distinct().joinToString("\n")

    fun parseSerializedUrls(serialized: String, vararg extraTexts: CharSequence?): List<String> {
        val saved = serialized
            .lineSequence()
            .map { cleanUrl(it) }
            .filter { isAllowedUrl(it) }
            .toList()
        val fromTexts = extractUrlsFromTexts(*extraTexts)
        return (saved + fromTexts).distinct()
    }

    fun cleanUrl(raw: String): String {
        var u = raw.trim().trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}', '،', '؛', '؟', '»', '«')
        if (u.startsWith("www.", ignoreCase = true)) {
            u = "https://$u"
        } else if (u.isNotBlank() && extractScheme(u).isBlank()) {
            u = "https://$u"
        }
        return u
    }

    private fun extractScheme(cleaned: String): String {
        val uriScheme = runCatching { Uri.parse(cleaned)?.scheme?.lowercase() }.getOrNull()
        if (!uriScheme.isNullOrBlank()) return uriScheme
        val colonIdx = cleaned.indexOf(':')
        if (colonIdx <= 0) return ""
        val candidate = cleaned.substring(0, colonIdx).lowercase()
        val slashIdx = cleaned.indexOf('/')
        if (slashIdx in 0 until colonIdx) return ""
        return if (candidate.all { it.isLetterOrDigit() || it == '+' || it == '-' || it == '.' }) candidate else ""
    }

    private fun isAllowedUrl(cleaned: String): Boolean {
        if (cleaned.isBlank()) return false
        val scheme = extractScheme(cleaned)
        if (scheme.isBlank()) return false
        return scheme !in blockedSchemes
    }

    fun openDialerSafely(context: Context, rawPhone: String): Boolean {
        val ascii = toAsciiDigits(rawPhone).trim()
        val cleaned = ascii.filter { it.isDigit() || it == '+' }
        if (cleaned.length < 3) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openUrlSafely(context: Context, rawUrl: String): Boolean {
        val normalized = cleanUrl(rawUrl)
        if (!isAllowedUrl(normalized)) return false
        val uri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme in blockedSchemes) return false

        if (scheme == "tel") {
            return openDialerSafely(context, normalized.removePrefix("tel:"))
        }

        if (scheme == "intent") {
            return runCatching {
                val parsedIntent = Intent.parseUri(normalized, Intent.URI_INTENT_SCHEME).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    component = null
                    selector = null
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val resolved = parsedIntent.resolveActivity(context.packageManager)
                if (resolved != null) {
                    context.startActivity(parsedIntent)
                    true
                } else {
                    val fallbackUrl = parsedIntent.getStringExtra("browser_fallback_url")
                    if (!fallbackUrl.isNullOrBlank()) {
                        openUrlSafely(context, fallbackUrl)
                    } else {
                        false
                    }
                }
            }.getOrDefault(false)
        }

        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openPackageApp(context: Context, packageName: String): Boolean {
        if (packageName.isBlank()) return false
        return runCatching {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } ?: return false
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun openNotificationTarget(
        context: Context,
        notificationKey: String,
        packageName: String,
        primaryUrl: String?
    ): Boolean {
        if (LiveNotificationIntentCache.launch(context, notificationKey)) return true
        if (!primaryUrl.isNullOrBlank() && openUrlSafely(context, primaryUrl)) return true
        return openPackageApp(context, packageName)
    }
}

object LiveNotificationIntentCache {
    private val cache = ConcurrentHashMap<String, PendingIntent>()

    fun put(notificationKey: String, pendingIntent: PendingIntent?) {
        if (notificationKey.isBlank() || pendingIntent == null) return
        if (cache.size > 300) {
            cache.clear()
        }
        cache[notificationKey] = pendingIntent
    }

    fun hasIntent(notificationKey: String): Boolean =
        cache.containsKey(notificationKey)

    fun launch(context: Context, notificationKey: String): Boolean {
        val pi = cache[notificationKey] ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val opts = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                pi.send(context, 0, null, null, null, null, opts.toBundle())
            } else {
                pi.send()
            }
            true
        }.getOrElse {
            runCatching {
                pi.send()
                true
            }.getOrDefault(false)
        }
    }

    fun launch(notificationKey: String): Boolean {
        val pi = cache[notificationKey] ?: return false
        return runCatching {
            pi.send()
            true
        }.getOrDefault(false)
    }
}
