package com.example.data.ai

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.json.JSONObject
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

@Serializable
data class AiSearchMatch(
    val refId: String,
    val source: String = "",
    val sender: String = "",
    val snippet: String = "",
    val relevanceReason: String = "",
    val dateText: String = ""
)

@Serializable
data class AiParsedSearchResponse(
    val answer: String,
    val summary: String = "",
    val matchedRefs: List<String> = emptyList(),
    val matches: List<AiSearchMatch> = emptyList(),
    val suggestedFollowUps: List<String> = emptyList(),
    val responseFormat: String = "xml"
)

/**
 * Parses structured XML responses from the AI search API into typed Kotlin objects,
 * with safe fallbacks for JSON or plain-text replies from OpenAI-compatible models.
 */
object AiXmlResponseParser {

    private val jsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val refRegex = Regex("""\b(?:sms|notif):\d+\b""")
    private val strayAmpRegex = Regex("""&(?!amp;|lt;|gt;|quot;|apos;|#\d+;|#x[0-9a-fA-F]+;)""")
    private val xmlStructureTagHint = Regex("""</?(?:ai_search_response|search_response|response|matches|match|snippet|reason|followups|question|answer|summary)\b""", RegexOption.IGNORE_CASE)
    private val leakedTagRegex = Regex("""</?(?:ai_search_response|search_response|response|matches|match|snippet|reason|excerpt|relevance|followups|follow_ups|question|answer|summary|message|id|matched_id|ref)\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val matchBlockRegex = Regex("""<match\b([^>]*)>([\s\S]*?)</match>""", RegexOption.IGNORE_CASE)
    private val orphanSnippetReasonRegex = Regex("""<snippet>([\s\S]*?)</snippet>\s*(?:<reason>([\s\S]*?)</reason>)?""", RegexOption.IGNORE_CASE)
    private val questionTagRegex = Regex("""<question>([\s\S]*?)</question>""", RegexOption.IGNORE_CASE)
    private val answerTagRegex = Regex("""<answer>([\s\S]*?)</answer>""", RegexOption.IGNORE_CASE)
    private val summaryTagRegex = Regex("""<summary>([\s\S]*?)</summary>""", RegexOption.IGNORE_CASE)
    private val attrRegex = Regex("""(\w+)\s*=\s*["']([^"']*)["']""")

    fun parse(rawResponse: String): AiParsedSearchResponse {
        val cleaned = stripMarkdownFences(rawResponse)
        if (cleaned.isEmpty()) {
            return AiParsedSearchResponse(answer = "", responseFormat = "text")
        }

        // 1. Primary path: Structured XML response (<ai_search_response> ... </ai_search_response>)
        extractXmlBlock(cleaned)?.let { xmlBlock ->
            parseXmlBlock(xmlBlock)?.let { parsed ->
                return parsed.copy(answer = stripLeakedXmlTags(parsed.answer))
            }
        }

        // 2. Resilient partial/malformed XML fallback (handles missing root tags, unclosed tags, or stray fragments like user reported)
        if (xmlStructureTagHint.containsMatchIn(cleaned)) {
            parseMalformedXmlFallback(cleaned)?.let { return it }
        }

        // 3. Secondary path: Structured JSON fallback
        parseJsonBlock(cleaned)?.let { parsed ->
            return parsed.copy(answer = stripLeakedXmlTags(parsed.answer))
        }

        // 4. Final fallback: Plain text with inline sms:/notif: ref extraction
        val refs = refRegex.findAll(cleaned).map { it.value }.distinct().toList()
        return AiParsedSearchResponse(
            answer = stripLeakedXmlTags(cleaned),
            matchedRefs = refs,
            responseFormat = "text"
        )
    }

    fun stripLeakedXmlTags(text: String): String {
        if (text.isBlank()) return ""
        return text
            .replace(leakedTagRegex, "")
            .replace(Regex("""[ \t]{2,}"""), " ")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    private fun parseMalformedXmlFallback(text: String): AiParsedSearchResponse? {
        val refSet = linkedSetOf<String>()
        val matches = mutableListOf<AiSearchMatch>()

        // Capture explicit <match ...>...</match> blocks
        for (m in matchBlockRegex.findAll(text)) {
            val attrsRaw = m.groupValues[1]
            val body = m.groupValues[2]
            val attrs = attrRegex.findAll(attrsRaw).associate { it.groupValues[1].lowercase() to it.groupValues[2].trim() }
            val refId = attrs["id"].orEmpty()
                .ifBlank { attrs["ref"].orEmpty() }
                .ifBlank { extractSingleTag(body, "id").orEmpty() }
                .trim()
            val snippet = extractSingleTag(body, "snippet")
                ?: extractSingleTag(body, "excerpt")
                ?: ""
            val reason = extractSingleTag(body, "reason")
                ?: extractSingleTag(body, "relevance")
                ?: ""
            if (isValidRefId(refId)) {
                refSet.add(refId)
                matches.add(
                    AiSearchMatch(
                        refId = refId,
                        source = attrs["source"].orEmpty().ifBlank { if (refId.startsWith("notif:")) "notification" else "sms" },
                        sender = attrs["sender"].orEmpty(),
                        snippet = stripLeakedXmlTags(snippet),
                        relevanceReason = stripLeakedXmlTags(reason),
                        dateText = attrs["date"].orEmpty()
                    )
                )
            }
        }

        // Capture follow-up questions inside <question>...</question>
        val followUps = questionTagRegex.findAll(text)
            .map { stripLeakedXmlTags(it.groupValues[1]) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)
            .toList()

        val summary = summaryTagRegex.find(text)?.groupValues?.getOrNull(1)?.let(::stripLeakedXmlTags).orEmpty()
        val explicitAnswer = answerTagRegex.find(text)?.groupValues?.getOrNull(1)?.let(::stripLeakedXmlTags).orEmpty()

        // Also extract any sms:/notif: refs found anywhere in the payload
        refRegex.findAll(text).forEach { refSet.add(it.value) }

        // Build clean prose answer outside <matches> and <followups>
        val proseBeforeXml = text
            .replace(matchBlockRegex, "\n")
            .replace(Regex("""<followups\b[^>]*>[\s\S]*?</followups>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""<followups\b[^>]*>[\s\S]*$""", RegexOption.IGNORE_CASE), "\n")
            .replace(questionTagRegex, "\n")
            .replace(summaryTagRegex, "\n")
            .let { cleanedProse ->
                if (matches.isNotEmpty()) {
                    cleanedProse
                        .replace(orphanSnippetReasonRegex, "\n")
                        .replace(Regex("""<matches\b[^>]*>""", RegexOption.IGNORE_CASE), "\n")
                        .replace(Regex("""</matches>""", RegexOption.IGNORE_CASE), "\n")
                } else {
                    cleanedProse
                }
            }
            .let(::stripLeakedXmlTags)

        val formattedFallbackAnswer = buildString {
            when {
                explicitAnswer.isNotBlank() -> append(explicitAnswer)
                proseBeforeXml.isNotBlank() -> append(proseBeforeXml)
                else -> {
                    val orphanSnippets = orphanSnippetReasonRegex.findAll(text).toList()
                    if (orphanSnippets.isNotEmpty()) {
                        orphanSnippets.forEachIndexed { idx, sm ->
                            val snip = stripLeakedXmlTags(sm.groupValues[1])
                            val reason = stripLeakedXmlTags(sm.groupValues.getOrNull(2).orEmpty())
                            if (snip.isNotBlank()) {
                                if (isNotEmpty()) append("\n\n")
                                append("- **$snip**")
                                if (reason.isNotBlank()) {
                                    append("\n  *$reason*")
                                }
                            }
                        }
                    } else if (matches.isNotEmpty()) {
                        matches.forEach { m ->
                            if (isNotEmpty()) append("\n\n")
                            if (m.sender.isNotBlank()) {
                                append("- **${m.sender}**")
                                if (m.dateText.isNotBlank()) append(" (${m.dateText})")
                                append(":\n  ")
                            } else {
                                append("- ")
                            }
                            append(m.snippet)
                            if (m.relevanceReason.isNotBlank()) {
                                append("\n  *${m.relevanceReason}*")
                            }
                        }
                    }
                }
            }
        }.trim()

        if (formattedFallbackAnswer.isBlank() && matches.isEmpty() && followUps.isEmpty()) return null

        return AiParsedSearchResponse(
            answer = formattedFallbackAnswer,
            summary = summary,
            matchedRefs = refSet.toList(),
            matches = matches,
            suggestedFollowUps = followUps,
            responseFormat = "xml"
        )
    }

    private fun extractSingleTag(input: String, tagName: String): String? {
        val regex = Regex("""<$tagName\b[^>]*>([\s\S]*?)</$tagName>""", RegexOption.IGNORE_CASE)
        return regex.find(input)?.groupValues?.getOrNull(1)?.trim()
    }

    fun encodeToJson(response: AiParsedSearchResponse): String =
        runCatching { jsonCodec.encodeToString(response) }.getOrDefault("")

    fun decodeFromJson(rawJson: String): AiParsedSearchResponse? {
        if (rawJson.isBlank()) return null
        return runCatching { jsonCodec.decodeFromString<AiParsedSearchResponse>(rawJson) }.getOrNull()
    }

    private fun stripMarkdownFences(raw: String): String {
        val trimmed = raw.trim()
        val fenceRegex = Regex("""^```(?:xml|json|XML|JSON)?\s*([\s\S]*?)\s*```$""")
        val match = fenceRegex.find(trimmed)
        return (match?.groupValues?.getOrNull(1) ?: trimmed).trim()
    }

    private fun extractXmlBlock(text: String): String? {
        val tags = listOf("ai_search_response", "search_response", "response")
        for (tag in tags) {
            val startTag = "<$tag"
            val endTag = "</$tag>"
            val startIdx = text.indexOf(startTag, ignoreCase = true)
            val endIdx = text.lastIndexOf(endTag, ignoreCase = true)
            if (startIdx >= 0 && endIdx > startIdx) {
                return text.substring(startIdx, endIdx + endTag.length)
            }
        }
        return null
    }

    private fun parseXmlBlock(xmlText: String): AiParsedSearchResponse? {
        return runCatching {
            val sanitizedXml = xmlText.replace(strayAmpRegex, "&amp;")
            val factory = DocumentBuilderFactory.newInstance().apply {
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
                isExpandEntityReferences = false
                isCoalescing = true
            }
            val builder = factory.newDocumentBuilder()
            val document = builder.parse(InputSource(StringReader(sanitizedXml)))
            val root = document.documentElement ?: return@runCatching null

            val answer = childText(root, "answer")
                .ifBlank { childText(root, "message") }
                .ifBlank { root.textContent?.trim().orEmpty() }
            val summary = childText(root, "summary")

            val matches = mutableListOf<AiSearchMatch>()
            val refSet = linkedSetOf<String>()

            val matchNodes = root.getElementsByTagName("match")
            for (i in 0 until matchNodes.length) {
                val el = matchNodes.item(i) as? Element ?: continue
                val refId = el.getAttribute("id")
                    .ifBlank { childText(el, "id") }
                    .trim()
                if (!isValidRefId(refId)) continue
                refSet.add(refId)

                val source = el.getAttribute("source")
                    .ifBlank { childText(el, "source") }
                    .ifBlank { if (refId.startsWith("notif:")) "notification" else "sms" }
                    .trim()
                val sender = el.getAttribute("sender")
                    .ifBlank { childText(el, "sender") }
                    .trim()
                val dateText = el.getAttribute("date")
                    .ifBlank { childText(el, "date") }
                    .trim()
                val snippet = childText(el, "snippet")
                    .ifBlank { childText(el, "excerpt") }
                    .trim()
                val reason = childText(el, "reason")
                    .ifBlank { childText(el, "relevance") }
                    .trim()

                matches.add(
                    AiSearchMatch(
                        refId = refId,
                        source = source,
                        sender = sender,
                        snippet = snippet,
                        relevanceReason = reason,
                        dateText = dateText
                    )
                )
            }

            // Also collect any standalone <id> or <matched_id> tags
            val idTagNames = listOf("id", "matched_id", "ref")
            for (tag in idTagNames) {
                val nodes = root.getElementsByTagName(tag)
                for (i in 0 until nodes.length) {
                    val candidate = nodes.item(i)?.textContent?.trim().orEmpty()
                    if (isValidRefId(candidate)) refSet.add(candidate)
                }
            }

            // Fallback: pick up any refs mentioned inside <answer>
            for (m in refRegex.findAll(answer)) {
                refSet.add(m.value)
            }

            val followUps = mutableListOf<String>()
            val qNodes = root.getElementsByTagName("question")
            for (i in 0 until qNodes.length) {
                val q = qNodes.item(i)?.textContent?.trim().orEmpty()
                if (q.isNotEmpty() && q !in followUps) followUps.add(q)
            }

            AiParsedSearchResponse(
                answer = answer,
                summary = summary,
                matchedRefs = refSet.toList(),
                matches = matches,
                suggestedFollowUps = followUps.take(3),
                responseFormat = "xml"
            )
        }.getOrNull()
    }

    private fun parseJsonBlock(text: String): AiParsedSearchResponse? {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start < 0 || end <= start) return null

        return runCatching {
            val obj = JSONObject(text.substring(start, end + 1))
            if (!obj.has("answer")) return@runCatching null

            val answer = obj.optString("answer", text).trim()
            val summary = obj.optString("summary", "").trim()
            val refSet = linkedSetOf<String>()
            val matches = mutableListOf<AiSearchMatch>()

            val matchedIdsArr = obj.optJSONArray("matchedIds")
            if (matchedIdsArr != null) {
                for (i in 0 until matchedIdsArr.length()) {
                    val id = matchedIdsArr.optString(i).trim()
                    if (isValidRefId(id)) refSet.add(id)
                }
            }

            val matchesArr = obj.optJSONArray("matches")
            if (matchesArr != null) {
                for (i in 0 until matchesArr.length()) {
                    val item = matchesArr.optJSONObject(i) ?: continue
                    val id = item.optString("id").ifBlank { item.optString("refId") }.trim()
                    if (!isValidRefId(id)) continue
                    refSet.add(id)
                    matches.add(
                        AiSearchMatch(
                            refId = id,
                            source = item.optString("source").trim(),
                            sender = item.optString("sender").trim(),
                            snippet = item.optString("snippet").trim(),
                            relevanceReason = item.optString("reason").trim(),
                            dateText = item.optString("date").trim()
                        )
                    )
                }
            }

            val followUps = mutableListOf<String>()
            val fArr = obj.optJSONArray("followUps") ?: obj.optJSONArray("follow_ups")
            if (fArr != null) {
                for (i in 0 until fArr.length()) {
                    val q = fArr.optString(i).trim()
                    if (q.isNotEmpty()) followUps.add(q)
                }
            }

            AiParsedSearchResponse(
                answer = answer,
                summary = summary,
                matchedRefs = refSet.toList(),
                matches = matches,
                suggestedFollowUps = followUps.take(3),
                responseFormat = "json"
            )
        }.getOrNull()
    }

    private fun childText(parent: Element, tagName: String): String {
        val children = parent.childNodes
        for (i in 0 until children.length) {
            val node = children.item(i) as? Element ?: continue
            if (node.tagName.equals(tagName, ignoreCase = true)) {
                return node.textContent?.trim().orEmpty()
            }
        }
        return ""
    }

    private fun isValidRefId(refId: String): Boolean {
        if (!refId.startsWith("sms:") && !refId.startsWith("notif:")) return false
        val idPart = refId.substringAfter(':')
        return idPart.toLongOrNull() != null
    }
}
