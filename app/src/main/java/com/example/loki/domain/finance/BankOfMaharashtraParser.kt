package com.example.loki.domain.finance

import android.content.Context
import android.net.Uri
import com.example.loki.domain.model.ParsedTransaction
import com.example.loki.domain.model.StatementExtractionResult
import com.example.loki.domain.model.Transaction
import com.example.loki.domain.model.TransactionType
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.regex.Pattern
import kotlin.math.abs
import kotlin.math.round

class BankOfMaharashtraParser(private val normalizer: MerchantNormalizer) {

    fun parseStatement(file: java.io.File, context: Context): StatementExtractionResult {
        PDFBoxResourceLoader.init(context)

        file.inputStream().use { inputStream ->
            val document = PDDocument.load(inputStream)
            val stripper = PDFTextStripper()
            stripper.sortByPosition = true
            val fullText = stripper.getText(document)
            document.close()
            return parseText(fullText)
        }
    }

    fun parseStatement(uri: Uri, context: Context): StatementExtractionResult {
        PDFBoxResourceLoader.init(context)

        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Cannot open file from URI")

        val document = PDDocument.load(inputStream)
        val stripper = PDFTextStripper()
        stripper.sortByPosition = true
        val fullText = stripper.getText(document)
        document.close()

        return parseText(fullText)
    }

    fun parseText(text: String): StatementExtractionResult {
        val warnings = mutableListOf<String>()

        // 1. Extract Summary Figures if available (e.g. Bank of Maharashtra summary section)
        val summaryInfo = extractSummaryInfo(text)

        // 2. Extract Transaction Blocks
        // Stage A: Group lines into transaction blocks starting with `SrNo Date` or `Date`
        val rawBlocks = extractTransactionBlocks(text)

        // 3. Stage B: Parse each block (multi-line description + numbers line)
        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
        val fallbackDateFormats = listOf(
            dateFormat,
            SimpleDateFormat("dd-MM-yyyy", Locale.US).apply { isLenient = false },
            SimpleDateFormat("dd/MM/yy", Locale.US).apply { isLenient = false },
            SimpleDateFormat("dd-MM-yy", Locale.US).apply { isLenient = false },
            SimpleDateFormat("dd MMM yyyy", Locale.US).apply { isLenient = false },
            SimpleDateFormat("dd-MMM-yyyy", Locale.US).apply { isLenient = false }
        )

        var runningBalance = summaryInfo.openingBalance
        val parsedList = mutableListOf<ParsedTransaction>()

        for (block in rawBlocks) {
            val parsedTx = parseBlock(block, fallbackDateFormats, runningBalance)
            if (parsedTx != null) {
                parsedList.add(parsedTx)
                if (parsedTx.balance != null) {
                    runningBalance = parsedTx.balance
                }
            }
        }

        // 4. Validate results against statement summary
        val totalDebitPaise = parsedList.filter { it.isExpense }.sumOf { it.amountPaise }
        val totalCreditPaise = parsedList.filter { !it.isExpense }.sumOf { it.amountPaise }
        val totalDebitsDouble = totalDebitPaise / 100.0
        val totalCreditsDouble = totalCreditPaise / 100.0

        var isReconciled = true
        val validationMsgBuilder = StringBuilder()

        if (summaryInfo.totalDebits != null) {
            val diff = abs(totalDebitsDouble - summaryInfo.totalDebits)
            if (diff > 1.0) {
                warnings.add("Parsed debits (₹$totalDebitsDouble) differ from summary (₹${summaryInfo.totalDebits})")
                isReconciled = false
            }
        }
        if (summaryInfo.totalCredits != null) {
            val diff = abs(totalCreditsDouble - summaryInfo.totalCredits)
            if (diff > 1.0) {
                warnings.add("Parsed credits (₹$totalCreditsDouble) differ from summary (₹${summaryInfo.totalCredits})")
                isReconciled = false
            }
        }
        if (summaryInfo.expectedTransactionCount != null) {
            if (parsedList.size != summaryInfo.expectedTransactionCount) {
                warnings.add("Parsed ${parsedList.size} transactions, expected ${summaryInfo.expectedTransactionCount}")
                isReconciled = false
            }
        }

        if (summaryInfo.openingBalance != null && summaryInfo.closingBalance != null) {
            val calculatedClosing = summaryInfo.openingBalance + totalCreditsDouble - totalDebitsDouble
            val diff = abs(calculatedClosing - summaryInfo.closingBalance)
            if (diff <= 1.0) {
                validationMsgBuilder.append("Balance reconciled: ₹${summaryInfo.openingBalance} + ₹$totalCreditsDouble - ₹$totalDebitsDouble = ₹${summaryInfo.closingBalance}")
            } else {
                isReconciled = false
                warnings.add("Balance arithmetic mismatch: opening ₹${summaryInfo.openingBalance} + credits ₹$totalCreditsDouble - debits ₹$totalDebitsDouble = ₹$calculatedClosing != closing ₹${summaryInfo.closingBalance}")
            }
        }

        val statementPeriodStart = if (parsedList.isNotEmpty()) parsedList.minOf { it.dateMillis } else 0L
        val statementPeriodEnd = if (parsedList.isNotEmpty()) parsedList.maxOf { it.dateMillis } else 0L
        val bankName = detectBankName(text)

        // Convert to Domain Transactions
        val domainTransactions = parsedList.map { parsed ->
            val isExpense = parsed.isExpense
            val normalized = normalizer.normalizeForType(parsed.particulars, isExpense)
            val cleanedDescription = MerchantNormalizer.cleanUpiText(parsed.particulars)

            Transaction(
                dateMillis = parsed.dateMillis,
                description = cleanedDescription,
                amountPaise = parsed.amountPaise,
                type = if (isExpense) TransactionType.EXPENSE else TransactionType.INCOME,
                categoryId = normalized.suggestedCategory.id,
                merchant = normalized.normalizedMerchant ?: cleanedDescription,
                referenceNumber = parsed.chequeReferenceNo,
                balanceAfterPaise = parsed.balance?.let { round(it * 100.0).toLong() },
                accountLabel = bankName,
                source = "statement_import",
                importReference = "stmt_${parsed.srNo ?: System.currentTimeMillis()}",
                statementId = "",
                isUserEdited = false,
                confidenceScore = if (warnings.isEmpty()) 1.0f else 0.85f
            )
        }

        return StatementExtractionResult(
            transactions = domainTransactions,
            statementPeriodStart = statementPeriodStart,
            statementPeriodEnd = statementPeriodEnd,
            bankName = bankName,
            rawExtractedText = text,
            warnings = warnings,
            openingBalance = summaryInfo.openingBalance,
            closingBalance = summaryInfo.closingBalance,
            totalDebits = summaryInfo.totalDebits ?: totalDebitsDouble,
            totalCredits = summaryInfo.totalCredits ?: totalCreditsDouble,
            expectedTransactionCount = summaryInfo.expectedTransactionCount ?: parsedList.size,
            isReconciled = isReconciled,
            validationSummary = validationMsgBuilder.toString().ifEmpty { null }
        )
    }

    private data class SummaryInfo(
        val openingBalance: Double? = null,
        val closingBalance: Double? = null,
        val totalDebits: Double? = null,
        val totalCredits: Double? = null,
        val expectedTransactionCount: Int? = null,
        val debitCount: Int? = null,
        val creditCount: Int? = null
    )

    private fun extractSummaryInfo(text: String): SummaryInfo {
        var openingBal: Double? = null
        var closingBal: Double? = null
        var totalDebits: Double? = null
        var totalCredits: Double? = null
        var totalCount: Int? = null
        var debitCount: Int? = null
        var creditCount: Int? = null

        // Patterns for Bank of Maharashtra and standard Indian bank summaries
        val opRegex = "(?:Opening\\s+Balance|Op\\.?\\s*Bal\\.?)[^0-9]*([0-9,]+\\.[0-9]{2})".toRegex(RegexOption.IGNORE_CASE)
        val clRegex = "(?:Closing\\s+Balance|Cl\\.?\\s*Bal\\.?)[^0-9]*([0-9,]+\\.[0-9]{2})".toRegex(RegexOption.IGNORE_CASE)
        val debRegex = "(?:Total\\s+Debit(?:s)?|Debit\\s+Total)[^0-9]*([0-9,]+\\.[0-9]{2})".toRegex(RegexOption.IGNORE_CASE)
        val credRegex = "(?:Total\\s+Credit(?:s)?|Credit\\s+Total)[^0-9]*([0-9,]+\\.[0-9]{2})".toRegex(RegexOption.IGNORE_CASE)
        val totalCountRegex = "(?:Total\\s+Transactions?|Transactions?)[^0-9]*(\\d{1,5})".toRegex(RegexOption.IGNORE_CASE)
        val debCountRegex = "(?:Debit\\s+transactions?|Total\\s+Debit\\s+Count)[^0-9]*(\\d{1,5})".toRegex(RegexOption.IGNORE_CASE)

        opRegex.find(text)?.let {
            openingBal = parseAmount(it.groupValues[1])
        }
        clRegex.find(text)?.let {
            closingBal = parseAmount(it.groupValues[1])
        }
        debRegex.find(text)?.let {
            totalDebits = parseAmount(it.groupValues[1])
        }
        credRegex.find(text)?.let {
            totalCredits = parseAmount(it.groupValues[1])
        }
        totalCountRegex.find(text)?.let {
            totalCount = it.groupValues[1].toIntOrNull()
        }
        debCountRegex.find(text)?.let {
            debitCount = it.groupValues[1].toIntOrNull()
        }

        return SummaryInfo(
            openingBalance = openingBal,
            closingBalance = closingBal,
            totalDebits = totalDebits,
            totalCredits = totalCredits,
            expectedTransactionCount = totalCount,
            debitCount = debitCount,
            creditCount = creditCount
        )
    }

    private data class RawBlock(
        val srNo: Int,
        val dateStr: String,
        val lines: MutableList<String> = mutableListOf()
    )

    private fun extractTransactionBlocks(text: String): List<RawBlock> {
        val lines = text.split("\n").map { it.trim() }
        val blocks = mutableListOf<RawBlock>()
        var currentBlock: RawBlock? = null

        // Row start pattern in Bank of Maharashtra:
        // Starts with SrNo (1-332) followed by Date in dd/MM/yyyy format:
        // Example: "1   01/07/2026   UPI 309534979947/AIRP/GUJARAT METRO RAIL"
        val startPattern = "^(\\d{1,5})[.)]?\\s+(\\d{2}/\\d{2}/\\d{4}|\\d{2}-\\d{2}-\\d{4})\\s*(.*)$".toRegex()

        for (line in lines) {
            if (line.isEmpty()) continue

            // Filter out repeated page headers, table headers and footers
            val lower = line.lowercase()
            if (isHeaderOrFooter(lower)) {
                continue
            }

            // Check if this is the start of a summary section at the bottom
            if (lower.startsWith("statement summary") || lower.startsWith("account summary")) {
                if (currentBlock != null) {
                    blocks.add(currentBlock)
                    currentBlock = null
                }
                break
            }

            val match = startPattern.find(line)
            if (match != null) {
                // Finalize previous block
                if (currentBlock != null) {
                    blocks.add(currentBlock)
                }

                val srNo = match.groupValues[1].toIntOrNull() ?: (blocks.size + 1)
                val dateStr = match.groupValues[2]
                val remainder = match.groupValues[3].trim()

                currentBlock = RawBlock(srNo = srNo, dateStr = dateStr)
                if (remainder.isNotEmpty()) {
                    currentBlock.lines.add(remainder)
                }
            } else {
                // Continuation line for current block
                currentBlock?.lines?.add(line)
            }
        }

        if (currentBlock != null) {
            blocks.add(currentBlock)
        }

        return blocks
    }

    private fun isHeaderOrFooter(lower: String): Boolean {
        return (lower.contains("page ") && (lower.contains("of ") || lower.contains("/"))) ||
               (lower.contains("sr no") && lower.contains("particulars")) ||
               (lower.contains("cheque") && lower.contains("balance")) ||
               lower.startsWith("bank of maharashtra") ||
               lower.contains("statement for account no") ||
               lower.startsWith("customer id") ||
               lower.startsWith("ifsc code") ||
               lower.startsWith("branch :") ||
               lower.startsWith("nomination :") ||
               lower.startsWith("micr :") ||
               lower.startsWith("email :")
    }

    private fun parseBlock(
        block: RawBlock,
        dateFormats: List<SimpleDateFormat>,
        previousBalance: Double?
    ): ParsedTransaction? {
        val dateMillis = parseDate(block.dateStr, dateFormats) ?: return null

        // Separate the numbers line from description lines
        // A line is the "numbers line" if it contains currency decimal amounts
        val decimalRegex = "\\b(\\d{1,3}(?:,\\d{2,3})*\\.\\d{2})\\b".toRegex()

        var numbersLine: String? = null
        val descriptionLines = mutableListOf<String>()

        for (line in block.lines) {
            val hasDecimal = decimalRegex.containsMatchIn(line)
            if (hasDecimal && numbersLine == null) {
                numbersLine = line
            } else {
                descriptionLines.add(line)
            }
        }

        // If no line had decimals, but lines exist, try to find numbers line anywhere
        if (numbersLine == null && block.lines.isNotEmpty()) {
            numbersLine = block.lines.first()
            descriptionLines.clear()
            descriptionLines.addAll(block.lines.drop(1))
        }

        if (numbersLine == null) return null

        // Parse numbersLine for:
        // - Decimal amounts: [Amount, Balance] or [Debit, Credit, Balance]
        // - Cheque / Reference number: e.g. "309534979947"
        // - Channel: e.g. "UPI", "MOB", "BRN", "NEFT"
        // - Leftover description text
        val decimalMatches = decimalRegex.findAll(numbersLine).map { it.value }.toList()
        val tokens = numbersLine.split("\\s+".toRegex()).filter { it.isNotEmpty() }

        var chequeRef: String? = null
        var channel: String? = null
        val extraParticulars = mutableListOf<String>()

        // Find reference number (typically 10-16 digits, or starting with letters like N/R/UPI)
        val refRegex = "\\b(\\d{8,18}|[A-Z0-9]{10,20})\\b".toRegex()
        val channelRegex = "^(UPI|MOB|BRN|CHQ|NEFT|RTGS|IMPS|ATM|POS|INT|TRF|TRANSFER)$".toRegex(RegexOption.IGNORE_CASE)

        for (tok in tokens) {
            val clean = tok.replace(",", "")
            if (decimalMatches.contains(tok)) {
                continue
            }
            if (channelRegex.matches(tok)) {
                channel = tok
                continue
            }
            if (chequeRef == null && refRegex.matches(clean) && !clean.contains(".")) {
                chequeRef = tok
                continue
            }
            if (tok != "-" && tok != "--") {
                extraParticulars.add(tok)
            }
        }

        // Construct full reconstructed description:
        // Combine description lines + any extra particulars from numbers line
        val allDescriptionParts = mutableListOf<String>()
        allDescriptionParts.addAll(descriptionLines)
        if (extraParticulars.isNotEmpty()) {
            allDescriptionParts.add(extraParticulars.joinToString(" "))
        }

        val fullDescription = allDescriptionParts
            .joinToString(" ")
            .replace("\\s+".toRegex(), " ")
            .trim()
            .ifEmpty { "Transaction ${block.srNo}" }

        // Determine amounts and Debit vs Credit
        var debit = 0.0
        var credit = 0.0
        var balance: Double? = null

        when (decimalMatches.size) {
            // Case 1: [Debit, Credit, Balance]
            3 -> {
                debit = parseAmount(decimalMatches[0])
                credit = parseAmount(decimalMatches[1])
                balance = parseAmount(decimalMatches[2])
            }
            // Case 2: [Amount, Balance]
            2 -> {
                val amt = parseAmount(decimalMatches[0])
                val bal = parseAmount(decimalMatches[1])
                balance = bal

                // Determine direction using Running Balance arithmetic:
                // If previousBalance is known:
                // Balance_curr = Balance_prev - Debit   (Debit => Balance decreases)
                // Balance_curr = Balance_prev + Credit  (Credit => Balance increases)
                if (previousBalance != null) {
                    val delta = bal - previousBalance
                    if (delta < -0.01) {
                        // Balance decreased => Debit
                        debit = amt
                    } else if (delta > 0.01) {
                        // Balance increased => Credit
                        credit = amt
                    } else {
                        // No change: check description
                        if (isExpenseDesc(fullDescription)) debit = amt else credit = amt
                    }
                } else {
                    // First transaction without prior balance:
                    // Check description keywords
                    if (isExpenseDesc(fullDescription)) debit = amt else credit = amt
                }
            }
            // Case 3: Only 1 amount found
            1 -> {
                val amt = parseAmount(decimalMatches[0])
                if (isExpenseDesc(fullDescription)) debit = amt else credit = amt
            }
            else -> {
                if (decimalMatches.isNotEmpty()) {
                    val amt = parseAmount(decimalMatches.first())
                    balance = parseAmount(decimalMatches.last())
                    if (isExpenseDesc(fullDescription)) debit = amt else credit = amt
                }
            }
        }

        if (debit <= 0.0 && credit <= 0.0) return null

        return ParsedTransaction(
            srNo = block.srNo,
            dateMillis = dateMillis,
            particulars = fullDescription,
            chequeReferenceNo = chequeRef,
            debit = debit,
            credit = credit,
            balance = balance,
            channel = channel,
            lineEndIndex = 0
        )
    }

    private fun parseDate(dateStr: String, formats: List<SimpleDateFormat>): Long? {
        val clean = dateStr.trim().replace(",", "")
        for (f in formats) {
            try {
                val d = f.parse(clean)
                if (d != null) return d.time
            } catch (_: Exception) {}
        }
        return null
    }

    private fun parseAmount(token: String): Double {
        return token.replace(",", "").toDoubleOrNull() ?: 0.0
    }

    private fun isExpenseDesc(desc: String): Boolean {
        val lower = desc.lowercase()
        if (lower.contains("upi/cr") || lower.contains("by transfer") || lower.contains("deposit") ||
            lower.contains("salary") || lower.contains("interest") || lower.contains("refund") ||
            lower.contains("cashback") || lower.contains("credit")
        ) {
            return false
        }
        return true
    }

    private fun detectBankName(text: String): String {
        val lower = text.lowercase()
        return when {
            lower.contains("bank of maharashtra") || lower.contains("mahbank") -> "Bank of Maharashtra"
            lower.contains("hdfc") -> "HDFC Bank"
            lower.contains("state bank of india") || lower.contains("sbi") -> "State Bank of India"
            lower.contains("icici") -> "ICICI Bank"
            lower.contains("axis bank") -> "Axis Bank"
            lower.contains("kotak") -> "Kotak Mahindra Bank"
            else -> "Bank Statement"
        }
    }
}
