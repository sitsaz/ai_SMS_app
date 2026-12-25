package com.example.sms

import com.example.core.links.LinkExtractor
import com.example.data.local.BulkAttemptLogCodec
import com.example.data.local.BulkCampaignEntity
import com.example.data.local.BulkCampaignItemEntity
import com.example.data.local.BulkCampaignStatus
import com.example.data.local.BulkCampaignSummary
import com.example.data.local.BulkItemStatus
import com.example.data.local.BulkReportDao
import com.example.data.sms.SmsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream
import javax.xml.parsers.SAXParserFactory

data class BulkSmsTable(
    val headers: List<String>,
    val rows: List<List<String>>,
    val sourceLabel: String = "",
    val suggestedPhoneColumnIndex: Int = 0
)

data class BulkSmsRecipient(
    val rowIndex: Int,
    val phoneNumber: String,
    val messageBody: String,
    val rowValues: Map<String, String> = emptyMap()
)

data class BulkSmsDeliveryResult(
    val rowIndex: Int,
    val phoneNumber: String,
    val messageBody: String,
    val success: Boolean,
    val error: String? = null
)

data class BulkCampaignOptions(
    val title: String = "",
    val sourceType: String = "TEXT",
    val sourceLabel: String = "",
    val templateText: String = "",
    val delayMs: Long = 800L,
    val retryEnabled: Boolean = false,
    val retryIntervalSeconds: Int = 60,
    val maxRetries: Int = 2
)

data class BulkSmsSendState(
    val isRunning: Boolean = false,
    val activeCampaignId: Long? = null,
    val totalCount: Int = 0,
    val sentCount: Int = 0,
    val failedCount: Int = 0,
    val currentPhone: String = "",
    val results: List<BulkSmsDeliveryResult> = emptyList(),
    val lastMessage: String? = null
) {
    val processedCount: Int get() = sentCount + failedCount
    val progress: Float
        get() = if (totalCount <= 0) 0f else (processedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
}

/**
 * Pure Kotlin, zero-extra-dependency parser for:
 *  - Plain text phone number lists (newline, comma, semicolon, Arabic comma, tab, space)
 *  - Hardened Excel (.xlsx OpenXML) using ZipInputStream + SAXParser (XXE & zip-bomb protected)
 *  - Delimited spreadsheets (.csv, .tsv, .txt) with UTF-8 BOM stripping and RFC-4180 quotes
 *  - Dynamic N-column template rendering with {columnName} placeholders
 */
object BulkSmsParser {
    private const val MAX_ZIP_ENTRIES = 200
    private const val MAX_UNCOMPRESSED_BYTES = 20L * 1024L * 1024L // 20 MB cap
    private const val MAX_ROWS = 5_000

    private val phoneHeaderHints = listOf(
        "phone", "mobile", "tel", "cell", "number", "msisdn",
        "شماره", "تلفن", "موبایل", "همراه", "تماس"
    )

    private val placeholderRegex = Regex("""\{([^{}]+)\}""")

    fun sanitizePhoneNumber(raw: String): String {
        val ascii = LinkExtractor.toAsciiDigits(raw.trim())
        val hasPlus = ascii.startsWith("+")
        val digits = ascii.filter { it.isDigit() }
        if (digits.length !in 3..16) return ""
        return if (hasPlus) "+$digits" else digits
    }

    /**
     * Parses custom delay input expressed in seconds (accepts Persian/Arabic digits and decimals).
     * Clamped safely to 0..300 seconds (0..300_000 ms).
     */
    fun parseCustomDelayMs(rawSeconds: String): Long? {
        val normalized = LinkExtractor.toAsciiDigits(rawSeconds.trim())
            .replace('٫', '.')
            .replace(',', '.')
            .replace('،', '.')
        if (normalized.isEmpty()) return null
        val seconds = normalized.toDoubleOrNull() ?: return null
        if (seconds < 0.0 || seconds.isNaN() || seconds.isInfinite()) return null
        return (seconds.coerceIn(0.0, 300.0) * 1000.0).toLong()
    }

    fun parsePhoneList(rawText: String, deduplicate: Boolean = true): List<String> {
        if (rawText.isBlank()) return emptyList()
        val results = if (deduplicate) linkedSetOf<String>() else mutableListOf<String>()
        val majorTokens = rawText.split(Regex("""[\r\n,;،؛\t]+"""))
        for (token in majorTokens) {
            val trimmed = token.trim()
            if (trimmed.isEmpty()) continue
            // If a single line contains multiple standalone phone numbers separated by spaces (e.g. "09121112233 09351112233"),
            // split by whitespace; otherwise keep spaces inside a formatted number like "+98 912 345 6789".
            val spaceParts = trimmed.split(Regex("""\s+""")).filter { it.isNotBlank() }
            val hasMultiplePhones = spaceParts.size > 1 && spaceParts.all { part ->
                val digits = LinkExtractor.toAsciiDigits(part).count { it.isDigit() }
                digits >= 7
            }
            if (hasMultiplePhones) {
                spaceParts.forEach { part ->
                    val cleaned = sanitizePhoneNumber(part)
                    if (cleaned.isNotEmpty()) results.add(cleaned)
                }
            } else {
                val cleaned = sanitizePhoneNumber(trimmed)
                if (cleaned.isNotEmpty()) results.add(cleaned)
            }
        }
        return results.toList()
    }

    fun parseSpreadsheetBytes(bytes: ByteArray, fileName: String): BulkSmsTable {
        if (bytes.isEmpty()) throw IllegalArgumentException("Selected file is empty.")
        val lower = fileName.lowercase()
        val isZip = bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()
        val isOle2 = bytes.size >= 4 &&
            bytes[0] == 0xD0.toByte() &&
            bytes[1] == 0xCF.toByte() &&
            bytes[2] == 0x11.toByte() &&
            bytes[3] == 0xE0.toByte()

        return when {
            isOle2 || lower.endsWith(".xls") && !lower.endsWith(".xlsx") -> {
                throw IllegalArgumentException(
                    "Legacy binary .xls format is not supported. Please save the spreadsheet as .xlsx or .csv."
                )
            }
            isZip || lower.endsWith(".xlsx") -> parseXlsxBytes(bytes, fileName)
            else -> {
                val text = bytes.toString(StandardCharsets.UTF_8)
                parseDelimitedText(text, fileName)
            }
        }
    }

    fun parseDelimitedText(rawText: String, sourceLabel: String = ""): BulkSmsTable {
        val clean = rawText.removePrefix("\uFEFF")
        val firstNonBlank = clean.lineSequence().firstOrNull { it.isNotBlank() }
            ?: throw IllegalArgumentException("Spreadsheet contains no data rows.")
        val delimiter = detectDelimiter(firstNonBlank)
        val parsedRows = parseCsvRows(clean, delimiter)
            .filter { row -> row.any { it.isNotBlank() } }
            .take(MAX_ROWS + 1)
        if (parsedRows.isEmpty()) throw IllegalArgumentException("Spreadsheet contains no data rows.")
        return buildTableFromMatrix(parsedRows, sourceLabel)
    }

    fun parseXlsxBytes(bytes: ByteArray, sourceLabel: String = ""): BulkSmsTable {
        var sharedStringsXml: ByteArray? = null
        val worksheetEntries = sortedMapOf<String, ByteArray>()
        var entryCount = 0
        var totalUncompressed = 0L

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entryCount++
                if (entryCount > MAX_ZIP_ENTRIES) {
                    throw IllegalArgumentException("Excel file has too many archive entries.")
                }
                val name = entry.name.replace('\\', '/')
                if (name.contains("..")) {
                    throw IllegalArgumentException("Invalid archive entry path.")
                }
                if (!entry.isDirectory) {
                    val isShared = name.equals("xl/sharedStrings.xml", ignoreCase = true)
                    val isSheet = Regex("""^xl/worksheets/sheet\d+\.xml$""", RegexOption.IGNORE_CASE).matches(name)
                    if (isShared || isSheet) {
                        val content = readBoundedBytes(zis, MAX_UNCOMPRESSED_BYTES - totalUncompressed)
                        totalUncompressed += content.size.toLong()
                        if (isShared) {
                            sharedStringsXml = content
                        } else {
                            worksheetEntries[name] = content
                        }
                    } else {
                        // Drain skipped entry safely against zip bombs
                        val skipBuf = ByteArray(4096)
                        while (true) {
                            val r = zis.read(skipBuf)
                            if (r <= 0) break
                            totalUncompressed += r
                            if (totalUncompressed > MAX_UNCOMPRESSED_BYTES) {
                                throw IllegalArgumentException("Excel file exceeds maximum safe uncompressed size.")
                            }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val firstSheetBytes = worksheetEntries.values.firstOrNull()
            ?: throw IllegalArgumentException("No worksheet found inside Excel (.xlsx) file.")

        val sharedStrings = sharedStringsXml?.let { parseSharedStringsXml(it) }.orEmpty()
        val matrix = parseWorksheetXml(firstSheetBytes, sharedStrings)
            .filter { row -> row.any { it.isNotBlank() } }
            .take(MAX_ROWS + 1)

        if (matrix.isEmpty()) throw IllegalArgumentException("Excel worksheet is empty.")
        return buildTableFromMatrix(matrix, sourceLabel)
    }

    private fun readBoundedBytes(zis: ZipInputStream, maxRemaining: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var total = 0L
        while (true) {
            val read = zis.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxRemaining) {
                throw IllegalArgumentException("Excel file exceeds maximum safe uncompressed size.")
            }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun newSafeSaxParserFactory(): SAXParserFactory = SAXParserFactory.newInstance().apply {
        isNamespaceAware = false
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
    }

    private fun parseSharedStringsXml(xmlBytes: ByteArray): List<String> {
        val strings = mutableListOf<String>()
        val parser = newSafeSaxParserFactory().newSAXParser()
        val handler = object : DefaultHandler() {
            private var inSi = false
            private var inT = false
            private var inRPh = false
            private val currentSi = StringBuilder()

            override fun startElement(uri: String?, localName: String?, qName: String, attrs: Attributes?) {
                val tag = qName.substringAfter(':')
                when (tag) {
                    "si" -> {
                        inSi = true
                        currentSi.setLength(0)
                    }
                    "rPh" -> inRPh = true
                    "t" -> if (inSi && !inRPh) inT = true
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inT) currentSi.append(ch, start, length)
            }

            override fun endElement(uri: String?, localName: String?, qName: String) {
                val tag = qName.substringAfter(':')
                when (tag) {
                    "t" -> inT = false
                    "rPh" -> inRPh = false
                    "si" -> {
                        inSi = false
                        strings.add(currentSi.toString())
                    }
                }
            }
        }
        parser.parse(ByteArrayInputStream(xmlBytes), handler)
        return strings
    }

    private fun parseWorksheetXml(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val allRows = mutableListOf<List<String>>()
        val parser = newSafeSaxParserFactory().newSAXParser()
        val handler = object : DefaultHandler() {
            private var currentRowCells = sortedMapOf<Int, String>()
            private var nextColIndex = 0
            private var curColIndex = 0
            private var curType = ""
            private var inV = false
            private var inT = false
            private val valueBuf = StringBuilder()

            override fun startElement(uri: String?, localName: String?, qName: String, attrs: Attributes?) {
                val tag = qName.substringAfter(':')
                when (tag) {
                    "row" -> {
                        currentRowCells = sortedMapOf()
                        nextColIndex = 0
                    }
                    "c" -> {
                        val ref = attrs?.getValue("r").orEmpty()
                        curColIndex = if (ref.isNotEmpty()) parseExcelColIndex(ref) else nextColIndex
                        nextColIndex = curColIndex + 1
                        curType = attrs?.getValue("t").orEmpty()
                        valueBuf.setLength(0)
                    }
                    "v" -> inV = true
                    "t" -> if (curType == "inlineStr") inT = true
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inV || inT) valueBuf.append(ch, start, length)
            }

            override fun endElement(uri: String?, localName: String?, qName: String) {
                val tag = qName.substringAfter(':')
                when (tag) {
                    "v" -> inV = false
                    "t" -> inT = false
                    "c" -> {
                        val rawVal = valueBuf.toString()
                        val resolved = when (curType) {
                            "s" -> {
                                val idx = rawVal.trim().toIntOrNull()
                                if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                            }
                            "b" -> if (rawVal.trim() == "1") "true" else "false"
                            "inlineStr", "str" -> rawVal
                            else -> normalizeExcelNumeric(rawVal)
                        }.trim()
                        if (resolved.isNotEmpty() || curColIndex == 0) {
                            currentRowCells[curColIndex] = resolved
                        }
                        curType = ""
                    }
                    "row" -> {
                        if (currentRowCells.isNotEmpty() && allRows.size <= MAX_ROWS) {
                            val maxCol = currentRowCells.lastKey().coerceAtMost(64)
                            val rowList = (0..maxCol).map { idx -> currentRowCells[idx].orEmpty() }
                            allRows.add(rowList)
                        }
                    }
                }
            }
        }
        parser.parse(ByteArrayInputStream(xmlBytes), handler)
        return allRows
    }

    internal fun parseExcelColIndex(cellRef: String): Int {
        var col = 0
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }

    private fun normalizeExcelNumeric(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val asDouble = trimmed.toDoubleOrNull() ?: return trimmed
        // Convert plain integers like "9123456789.0" or "1.0" or scientific phone numbers cleanly
        if (asDouble % 1.0 == 0.0 && kotlin.math.abs(asDouble) < 1e16) {
            return asDouble.toLong().toString()
        }
        return trimmed
    }

    private fun detectDelimiter(headerLine: String): Char {
        val tabs = headerLine.count { it == '\t' }
        val semis = headerLine.count { it == ';' }
        val commas = headerLine.count { it == ',' }
        return when {
            tabs >= semis && tabs >= commas && tabs > 0 -> '\t'
            semis > commas && semis > 0 -> ';'
            else -> ','
        }
    }

    private fun parseCsvRows(text: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    currentRow.add(field.toString().trim())
                    field.setLength(0)
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    currentRow.add(field.toString().trim())
                    field.setLength(0)
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> field.append(ch)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString().trim())
            rows.add(currentRow.toList())
        }
        return rows
    }

    private fun buildTableFromMatrix(matrix: List<List<String>>, sourceLabel: String): BulkSmsTable {
        val colCount = matrix.maxOf { it.size }.coerceAtLeast(1)
        val rawHeaders = matrix.first()
        val used = mutableMapOf<String, Int>()
        val headers = (0 until colCount).map { idx ->
            val base = rawHeaders.getOrNull(idx)?.trim().orEmpty().ifBlank { "Column ${idx + 1}" }
            val seen = used.getOrDefault(base, 0)
            used[base] = seen + 1
            if (seen == 0) base else "${base}_${seen + 1}"
        }
        val dataRows = matrix.drop(1).map { row ->
            (0 until colCount).map { idx -> row.getOrNull(idx)?.trim().orEmpty() }
        }
        val phoneIdx = suggestPhoneColumnIndex(headers, dataRows)
        return BulkSmsTable(
            headers = headers,
            rows = dataRows,
            sourceLabel = sourceLabel,
            suggestedPhoneColumnIndex = phoneIdx
        )
    }

    fun suggestPhoneColumnIndex(headers: List<String>, rows: List<List<String>>): Int {
        headers.forEachIndexed { idx, header ->
            val lower = header.lowercase()
            if (phoneHeaderHints.any { lower.contains(it) }) return idx
        }
        if (rows.isEmpty()) return 0
        val sampleRows = rows.take(15)
        var bestIdx = 0
        var bestScore = -1
        for (col in headers.indices) {
            val score = sampleRows.count { row ->
                val v = row.getOrNull(col).orEmpty()
                sanitizePhoneNumber(v).length >= 7
            }
            if (score > bestScore) {
                bestScore = score
                bestIdx = col
            }
        }
        return bestIdx
    }

    fun renderTemplate(template: String, headers: List<String>, row: List<String>): String {
        if (template.isEmpty()) return ""
        val byLowerName = LinkedHashMap<String, String>(headers.size)
        headers.forEachIndexed { idx, h ->
            byLowerName[h.trim().lowercase()] = row.getOrNull(idx).orEmpty()
        }
        return placeholderRegex.replace(template) { match ->
            val key = match.groupValues[1].trim()
            val lower = key.lowercase()
            byLowerName[lower] ?: run {
                // Support 1-based column shorthand like {1} or {col2}
                val num = key.removePrefix("col").removePrefix("COL").trim().toIntOrNull()
                if (num != null && num in 1..headers.size) {
                    row.getOrNull(num - 1).orEmpty()
                } else {
                    match.value
                }
            }
        }
    }

    fun buildRecipientsFromTable(
        table: BulkSmsTable,
        phoneColumnIndex: Int,
        template: String,
        deduplicatePhones: Boolean = false
    ): List<BulkSmsRecipient> {
        val safeCol = phoneColumnIndex.coerceIn(0, (table.headers.size - 1).coerceAtLeast(0))
        val seen = mutableSetOf<String>()
        val recipients = mutableListOf<BulkSmsRecipient>()
        table.rows.forEachIndexed { idx, row ->
            val phone = sanitizePhoneNumber(row.getOrNull(safeCol).orEmpty())
            if (phone.isEmpty()) return@forEachIndexed
            if (deduplicatePhones && !seen.add(phone)) return@forEachIndexed
            val rendered = renderTemplate(template, table.headers, row).trim()
            if (rendered.isEmpty()) return@forEachIndexed
            val map = LinkedHashMap<String, String>(table.headers.size)
            table.headers.forEachIndexed { cIdx, h ->
                map[h] = row.getOrNull(cIdx).orEmpty()
            }
            recipients.add(
                BulkSmsRecipient(
                    rowIndex = idx + 1,
                    phoneNumber = phone,
                    messageBody = rendered,
                    rowValues = map
                )
            )
        }
        return recipients
    }

    fun buildRecipientsFromPhoneList(
        phones: List<String>,
        messageBody: String
    ): List<BulkSmsRecipient> {
        val body = messageBody.trim()
        if (body.isEmpty()) return emptyList()
        return phones.mapIndexedNotNull { idx, rawPhone ->
            val clean = sanitizePhoneNumber(rawPhone)
            if (clean.isEmpty()) null
            else BulkSmsRecipient(
                rowIndex = idx + 1,
                phoneNumber = clean,
                messageBody = body
            )
        }
    }
}

class BulkSmsManager(
    private val smsRepository: SmsRepository,
    private val bulkReportDao: BulkReportDao? = null,
    private val smsRetryManagerProvider: (() -> SmsRetryManager)? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var sendJob: Job? = null

    private val _sendState = MutableStateFlow(BulkSmsSendState())
    val sendState: StateFlow<BulkSmsSendState> = _sendState.asStateFlow()

    private val _loadedTable = MutableStateFlow<BulkSmsTable?>(null)
    val loadedTable: StateFlow<BulkSmsTable?> = _loadedTable.asStateFlow()

    fun observeCampaignSummaries(): Flow<List<BulkCampaignSummary>> =
        bulkReportDao?.observeCampaignSummaries() ?: emptyFlow()

    fun observeCampaignItems(campaignId: Long): Flow<List<BulkCampaignItemEntity>> =
        bulkReportDao?.observeCampaignItems(campaignId) ?: emptyFlow()

    suspend fun getCampaignSummariesOnce(): List<BulkCampaignSummary> =
        bulkReportDao?.getCampaignSummariesOnce().orEmpty()

    suspend fun getCampaignById(campaignId: Long): BulkCampaignEntity? =
        bulkReportDao?.getCampaignById(campaignId)

    suspend fun getCampaignItemsOnce(campaignId: Long): List<BulkCampaignItemEntity> =
        bulkReportDao?.getCampaignItemsOnce(campaignId).orEmpty()

    fun setLoadedTable(table: BulkSmsTable?) {
        _loadedTable.value = table
    }

    fun clearResults() {
        if (!_sendState.value.isRunning) {
            _sendState.value = BulkSmsSendState()
        }
    }

    fun startSending(
        recipients: List<BulkSmsRecipient>,
        delayMs: Long = 800L,
        isPersian: Boolean = false,
        options: BulkCampaignOptions = BulkCampaignOptions(delayMs = delayMs)
    ) {
        if (_sendState.value.isRunning) return
        if (recipients.isEmpty()) {
            _sendState.value = BulkSmsSendState(
                isRunning = false,
                lastMessage = if (isPersian) "مخاطب معتبری برای ارسال وجود ندارد." else "No valid recipients to send."
            )
            return
        }
        val safeDelay = options.delayMs.coerceIn(0L, 300_000L)
        val safeRetryInterval = options.retryIntervalSeconds.coerceIn(5, 86_400)
        val safeMaxRetries = if (options.retryEnabled) options.maxRetries.coerceIn(0, 10) else 0
        val effectiveTitle = options.title.trim().ifBlank {
            if (options.sourceType == "FILE" && options.sourceLabel.isNotBlank()) {
                options.sourceLabel
            } else if (isPersian) {
                "ارسال گروهی متنی (${recipients.size})"
            } else {
                "Text Bulk SMS (${recipients.size})"
            }
        }

        sendJob = scope.launch {
            val startedAt = System.currentTimeMillis()
            var campaignId: Long? = null
            var itemIds: List<Long> = emptyList()
            val dao = bulkReportDao
            if (dao != null) {
                campaignId = dao.insertCampaign(
                    BulkCampaignEntity(
                        title = effectiveTitle,
                        sourceType = options.sourceType,
                        sourceLabel = options.sourceLabel,
                        templateText = options.templateText,
                        delayMs = safeDelay,
                        retryEnabled = options.retryEnabled && safeMaxRetries > 0,
                        retryIntervalSeconds = safeRetryInterval,
                        maxRetries = safeMaxRetries,
                        totalCount = recipients.size,
                        status = BulkCampaignStatus.RUNNING.name,
                        startedAtMs = startedAt
                    )
                )
                val initialEntities = recipients.map { rec ->
                    BulkCampaignItemEntity(
                        campaignId = campaignId,
                        rowIndex = rec.rowIndex,
                        phoneNumber = rec.phoneNumber,
                        messageBody = rec.messageBody,
                        status = BulkItemStatus.PENDING.name,
                        attemptCount = 0,
                        maxRetries = safeMaxRetries,
                        retryIntervalSeconds = safeRetryInterval,
                        createdAtMs = startedAt,
                        updatedAtMs = startedAt
                    )
                }
                itemIds = dao.insertCampaignItems(initialEntities)
            }

            _sendState.value = BulkSmsSendState(
                isRunning = true,
                activeCampaignId = campaignId,
                totalCount = recipients.size,
                sentCount = 0,
                failedCount = 0,
                currentPhone = recipients.first().phoneNumber,
                results = emptyList(),
                lastMessage = null
            )
            var sent = 0
            var failed = 0
            var scheduledRetries = 0
            val results = mutableListOf<BulkSmsDeliveryResult>()
            try {
                recipients.forEachIndexed { index, item ->
                    val itemId = itemIds.getOrNull(index)
                    val itemEntity = if (dao != null && itemId != null) dao.getCampaignItemById(itemId) else null
                    val attemptTime = System.currentTimeMillis()
                    if (dao != null && itemEntity != null) {
                        dao.updateCampaignItem(
                            itemEntity.copy(
                                status = BulkItemStatus.SENDING.name,
                                attemptCount = 1,
                                updatedAtMs = attemptTime
                            )
                        )
                    }
                    _sendState.update { it.copy(currentPhone = item.phoneNumber) }
                    val res = smsRepository.sendSmsMessageWithId(
                        address = item.phoneNumber,
                        body = item.messageBody,
                        existingThreadId = null,
                        skipAutoRetryOnFailure = true
                    )
                    val doneTime = System.currentTimeMillis()
                    res.fold(
                        onSuccess = { dispatched ->
                            sent++
                            if (dao != null && itemEntity != null) {
                                val logJson = BulkAttemptLogCodec.append(
                                    rawJson = itemEntity.attemptsLogJson,
                                    attempt = 1,
                                    status = BulkItemStatus.SENT.name,
                                    atMs = doneTime
                                )
                                dao.updateCampaignItem(
                                    itemEntity.copy(
                                        lastSmsLocalId = dispatched.localMessageId,
                                        status = BulkItemStatus.SENT.name,
                                        attemptCount = 1,
                                        lastError = "",
                                        attemptsLogJson = logJson,
                                        updatedAtMs = doneTime
                                    )
                                )
                            }
                            results.add(
                                BulkSmsDeliveryResult(
                                    rowIndex = item.rowIndex,
                                    phoneNumber = item.phoneNumber,
                                    messageBody = item.messageBody,
                                    success = true
                                )
                            )
                        },
                        onFailure = { err ->
                            val errMsg = err.localizedMessage ?: "Send failed"
                            failed++
                            val willRetry = options.retryEnabled && safeMaxRetries > 0
                            if (dao != null && itemEntity != null) {
                                val nextAt = if (willRetry) doneTime + safeRetryInterval * 1000L else 0L
                                val nextStatus = if (willRetry) BulkItemStatus.RETRYING.name else BulkItemStatus.FAILED.name
                                val logJson = BulkAttemptLogCodec.append(
                                    rawJson = itemEntity.attemptsLogJson,
                                    attempt = 1,
                                    status = nextStatus,
                                    error = errMsg,
                                    atMs = doneTime
                                )
                                dao.updateCampaignItem(
                                    itemEntity.copy(
                                        status = nextStatus,
                                        attemptCount = 1,
                                        nextRetryAtMs = nextAt,
                                        lastError = errMsg,
                                        attemptsLogJson = logJson,
                                        updatedAtMs = doneTime
                                    )
                                )
                                if (willRetry && campaignId != null) {
                                    scheduledRetries++
                                    dao.upsertRetryEntry(
                                        com.example.data.local.SmsRetryQueueEntity(
                                            smsLocalId = -(itemEntity.id),
                                            threadId = 0L,
                                            address = item.phoneNumber,
                                            body = item.messageBody,
                                            attemptCount = 1,
                                            maxRetries = safeMaxRetries,
                                            retryIntervalSeconds = safeRetryInterval,
                                            nextRetryAtMs = nextAt,
                                            status = com.example.data.local.SmsRetryStatus.PENDING.name,
                                            lastError = errMsg,
                                            bulkCampaignId = campaignId,
                                            bulkItemId = itemEntity.id,
                                            createdAtMs = doneTime,
                                            updatedAtMs = doneTime
                                        )
                                    )
                                }
                            }
                            results.add(
                                BulkSmsDeliveryResult(
                                    rowIndex = item.rowIndex,
                                    phoneNumber = item.phoneNumber,
                                    messageBody = item.messageBody,
                                    success = false,
                                    error = errMsg
                                )
                            )
                        }
                    )
                    _sendState.update {
                        it.copy(
                            sentCount = sent,
                            failedCount = failed,
                            results = results.toList()
                        )
                    }
                    if (safeDelay > 0L && index < recipients.lastIndex) {
                        delay(safeDelay)
                    }
                }
                if (campaignId != null && dao != null) {
                    val hasRetrying = scheduledRetries > 0 || dao.countRetryingItems(campaignId) > 0
                    val finalStatus = if (hasRetrying) {
                        BulkCampaignStatus.RETRYING.name
                    } else {
                        BulkCampaignStatus.COMPLETED.name
                    }
                    dao.updateCampaignStatus(campaignId, finalStatus, System.currentTimeMillis())
                    if (hasRetrying) {
                        runCatching { smsRetryManagerProvider?.invoke()?.scheduleNextAlarm() }
                    }
                }
                _sendState.update {
                    it.copy(
                        isRunning = false,
                        currentPhone = "",
                        lastMessage = if (isPersian) {
                            "ارسال گروهی پایان یافت: $sent موفق، $failed ناموفق" +
                                if (scheduledRetries > 0) " ($scheduledRetries در صف تکرار)" else "."
                        } else {
                            "Bulk send complete: $sent sent, $failed failed" +
                                if (scheduledRetries > 0) " ($scheduledRetries queued for retry)" else "."
                        }
                    )
                }
            } catch (_: CancellationException) {
                if (campaignId != null && dao != null) {
                    dao.updateCampaignStatus(campaignId, BulkCampaignStatus.STOPPED.name, System.currentTimeMillis())
                }
                _sendState.update {
                    it.copy(
                        isRunning = false,
                        currentPhone = "",
                        lastMessage = if (isPersian) {
                            "ارسال گروهی متوقف شد ($sent ارسال‌شده، $failed ناموفق)."
                        } else {
                            "Bulk send stopped ($sent sent, $failed failed)."
                        }
                    )
                }
            } finally {
                sendJob = null
            }
        }
    }

    fun cancelSending() {
        sendJob?.cancel()
        sendJob = null
    }

    suspend fun retryFailedInCampaign(campaignId: Long, isPersian: Boolean): Int {
        val dao = bulkReportDao ?: return 0
        if (_sendState.value.isRunning) return 0
        val campaign = dao.getCampaignById(campaignId) ?: return 0
        val toRetry = dao.getCampaignItemsOnce(campaignId).filter {
            it.status == BulkItemStatus.FAILED.name || it.status == BulkItemStatus.RETRYING.name
        }
        if (toRetry.isEmpty()) return 0

        dao.cancelPendingRetriesForCampaign(campaignId, System.currentTimeMillis())
        dao.updateCampaignStatus(campaignId, BulkCampaignStatus.RETRYING.name, 0L)

        var successCount = 0
        val safeDelay = campaign.delayMs.coerceIn(0L, 10_000L)
        toRetry.forEachIndexed { idx, item ->
            val nextAttempt = item.attemptCount + 1
            val res = smsRepository.sendSmsMessageWithId(
                address = item.phoneNumber,
                body = item.messageBody,
                existingThreadId = null,
                isRetryAttempt = true,
                skipAutoRetryOnFailure = true
            )
            val now = System.currentTimeMillis()
            res.fold(
                onSuccess = { dispatched ->
                    successCount++
                    val logJson = BulkAttemptLogCodec.append(
                        rawJson = item.attemptsLogJson,
                        attempt = nextAttempt,
                        status = BulkItemStatus.SENT.name,
                        error = if (isPersian) "تلاش مجدد دستی" else "Manual retry",
                        atMs = now
                    )
                    dao.updateCampaignItem(
                        item.copy(
                            lastSmsLocalId = dispatched.localMessageId,
                            status = BulkItemStatus.SENT.name,
                            attemptCount = nextAttempt,
                            nextRetryAtMs = 0L,
                            lastError = "",
                            attemptsLogJson = logJson,
                            updatedAtMs = now
                        )
                    )
                },
                onFailure = { err ->
                    val errMsg = err.localizedMessage ?: "Retry failed"
                    val logJson = BulkAttemptLogCodec.append(
                        rawJson = item.attemptsLogJson,
                        attempt = nextAttempt,
                        status = BulkItemStatus.FAILED.name,
                        error = errMsg,
                        atMs = now
                    )
                    dao.updateCampaignItem(
                        item.copy(
                            status = BulkItemStatus.FAILED.name,
                            attemptCount = nextAttempt,
                            nextRetryAtMs = 0L,
                            lastError = errMsg,
                            attemptsLogJson = logJson,
                            updatedAtMs = now
                        )
                    )
                }
            )
            if (safeDelay > 0L && idx < toRetry.lastIndex) delay(safeDelay)
        }
        dao.updateCampaignStatus(campaignId, BulkCampaignStatus.COMPLETED.name, System.currentTimeMillis())
        return successCount
    }

    suspend fun deleteCampaign(campaignId: Long) {
        val dao = bulkReportDao ?: return
        dao.cancelPendingRetriesForCampaign(campaignId, System.currentTimeMillis())
        dao.deleteCampaignById(campaignId)
    }

    suspend fun exportCampaignReport(campaignId: Long, asCsv: Boolean, isPersian: Boolean): String {
        val dao = bulkReportDao ?: return ""
        val campaign = dao.getCampaignById(campaignId) ?: return ""
        val items = dao.getCampaignItemsOnce(campaignId)
        val dateFmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
        return if (asCsv) {
            buildString {
                // UTF-8 BOM for clean Persian rendering in Microsoft Excel
                append('\uFEFF')
                append("Row,Phone,Status,Attempts,LastError,UpdatedAt,Message,RetryLog\n")
                for (item in items) {
                    val logSummary = BulkAttemptLogCodec.decode(item.attemptsLogJson)
                        .joinToString(" | ") { e ->
                            "#${e.attempt}:${e.status}${if (e.error.isNotBlank()) "(${e.error})" else ""}"
                        }
                    append(csvEscape(item.rowIndex.toString())).append(',')
                    append(csvEscape(item.phoneNumber)).append(',')
                    append(csvEscape(item.status)).append(',')
                    append(csvEscape(item.attemptCount.toString())).append(',')
                    append(csvEscape(item.lastError)).append(',')
                    append(csvEscape(dateFmt.format(java.util.Date(item.updatedAtMs)))).append(',')
                    append(csvEscape(item.messageBody)).append(',')
                    append(csvEscape(logSummary)).append('\n')
                }
            }
        } else {
            buildString {
                append(if (isPersian) "گزارش کمپین: " else "Campaign Report: ").append(campaign.title).append('\n')
                append(if (isPersian) "تعداد کل: " else "Total: ").append(campaign.totalCount).append('\n')
                append(if (isPersian) "وضعیت: " else "Status: ").append(campaign.status).append('\n')
                append(if (isPersian) "فاصله ارسال: " else "Delay: ").append(campaign.delayMs / 1000.0).append("s\n")
                append(if (isPersian) "تکرار خودکار: " else "Auto-retry: ")
                    .append(if (campaign.retryEnabled) "${campaign.maxRetries}x / ${campaign.retryIntervalSeconds}s" else "OFF")
                    .append("\n\n")
                for (item in items) {
                    append("#${item.rowIndex}  ${item.phoneNumber}  [${item.status}]  attempts=${item.attemptCount}\n")
                    if (item.lastError.isNotBlank()) append("  Error: ${item.lastError}\n")
                    val logs = BulkAttemptLogCodec.decode(item.attemptsLogJson)
                    for (entry in logs) {
                        val ts = dateFmt.format(java.util.Date(entry.atMs))
                        append("  - #${entry.attempt} ${entry.status} ($ts)${if (entry.error.isNotBlank()) " : ${entry.error}" else ""}\n")
                    }
                    append("  Text: ${item.messageBody.replace('\n', ' ')}\n\n")
                }
            }
        }
    }

    private fun csvEscape(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
