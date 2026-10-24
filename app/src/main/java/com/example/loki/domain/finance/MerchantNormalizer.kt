package com.example.loki.domain.finance

import com.example.loki.domain.model.Category
import com.example.loki.domain.model.CategoryType
import com.example.loki.domain.model.NormalizationResult

class MerchantNormalizer {

    // Maps normalized merchant names to category IDs (matching default categories)
    private val merchantToCategory = mapOf(
        // Food & Dining (1)
        "swiggy" to 1L, "zomato" to 1L, "dominos" to 1L, "pizza hut" to 1L, "kfc" to 1L,
        "mcdonalds" to 1L, "subway" to 1L, "burger king" to 1L, "starbucks" to 1L,
        "cafe coffee day" to 1L, "ccd" to 1L, "barista" to 1L, "restaurant" to 1L,
        "hotel" to 1L, "canteen" to 1L, "mess" to 1L, "tiffin" to 1L,

        // Shopping (2)
        "amazon" to 2L, "flipkart" to 2L, "myntra" to 2L, "ajio" to 2L, "nykaa" to 2L,
        "meesho" to 2L, "snapdeal" to 2L, "shopclues" to 2L, "paytm mall" to 2L,
        "reliance smart" to 2L, "jiomart" to 2L, "spencer" to 2L, "more" to 2L, "easyday" to 2L,

        // Groceries (7)
        "bigbasket" to 7L, "blinkit" to 7L, "zepto" to 7L, "instamart" to 7L, "dmart" to 7L,
        "grocery" to 7L, "supermarket" to 7L, "vegetable" to 7L, "fruit" to 7L, "dairy" to 7L,

        // Transport (3)
        "uber" to 3L, "ola" to 3L, "rapido" to 3L, "blu" to 3L, "meru" to 3L,
        "metro" to 3L, "bus" to 3L, "train" to 3L, "irctc" to 3L, "railway" to 3L,
        "fuel" to 3L, "petrol" to 3L, "diesel" to 3L, "hp petrol" to 3L, "bharat petroleum" to 3L,
        "indian oil" to 3L, "shell" to 3L, "parking" to 3L, "toll" to 3L, "fastag" to 3L,

        // Bills & Utilities (4)
        "jio" to 4L, "airtel" to 4L, "vi " to 4L, "vodafone" to 4L, "bsnl" to 4L,
        "tata power" to 4L, "bescom" to 4L, "mahavitaran" to 4L, "mseb" to 4L,
        "adani electricity" to 4L, "bces" to 4L, "water bill" to 4L, "gas bill" to 4L,
        "piped gas" to 4L, "maharashtra gas" to 4L, "gujarat gas" to 4L, "indane" to 4L,
        "hp gas" to 4L, "bharat gas" to 4L, "broadband" to 4L, "wifi" to 4L,
        "internet" to 4L, "landline" to 4L, "postpaid" to 4L, "prepaid recharge" to 4L,

        // Entertainment (8)
        "netflix" to 8L, "spotify" to 8L, "hotstar" to 8L, "prime video" to 8L,
        "cinema" to 8L, "pvr" to 8L, "inox" to 8L, "bookmyshow" to 8L,
        "movie" to 8L, "game" to 8L, "gaming" to 8L, "steam" to 8L, "playstation" to 8L, "youtube" to 8L,

        // Health (5)
        "apollo" to 5L, "pharmeasy" to 5L, "1mg" to 5L, "tata 1mg" to 5L, "netmeds" to 5L,
        "medplus" to 5L, "apollo pharmacy" to 5L, "hospital" to 5L, "clinic" to 5L,
        "diagnostic" to 5L, "pathology" to 5L, "lab test" to 5L, "medicine" to 5L,
        "doctor" to 5L, "consultation" to 5L, "dental" to 5L, "eye care" to 5L,

        // Income categories
        "salary" to 101L, "wages" to 101L, "payroll" to 101L,
        "freelance" to 102L, "upwork" to 102L, "fiverr" to 102L, "contract" to 102L,
        "investment" to 103L, "dividend" to 103L, "interest" to 103L, "mutual fund" to 103L,
        "stock" to 103L, "equity" to 103L, "sip" to 103L, "rd" to 103L, "fd interest" to 103L,
        "rental" to 107L, "rent received" to 107L,
        "gift" to 104L, "cash gift" to 104L,
        "refund" to 105L, "reversal" to 105L,
        "cashback" to 108L, "reward" to 108L
    )

    // Category name to ID mapping for default categories
    private val categoryNameToId = mapOf(
        "Food & Dining" to 1L, "Shopping" to 2L, "Groceries" to 7L,
        "Transport" to 3L, "Bills & Utilities" to 4L, "Entertainment" to 8L,
        "Health" to 5L, "Unknown" to 6L,
        "Salary" to 101L, "Freelance" to 102L, "Investments" to 103L,
        "Rental Income" to 107L, "Gifts" to 104L, "Refunds" to 105L,
        "Cashback & Rewards" to 108L, "Unknown" to 106L
    )

    private fun getCategoryName(categoryId: Long): String {
        return when (categoryId) {
            1L -> "Food & Dining"
            2L -> "Shopping"
            3L -> "Transport"
            4L -> "Bills & Utilities"
            5L -> "Health"
            6L -> "Unknown"
            7L -> "Groceries"
            8L -> "Entertainment"
            101L -> "Salary"
            102L -> "Freelance"
            103L -> "Investments"
            104L -> "Gifts"
            105L -> "Refunds"
            106L -> "Unknown"
            107L -> "Rental Income"
            108L -> "Cashback & Rewards"
            else -> "Unknown"
        }
    }

    fun normalize(description: String): NormalizationResult {
        val upiCleaned = cleanUpiText(description)
        val hasUpiPrefix = upiCleaned != description
        val lowerDesc = upiCleaned.lowercase()

        var normalizedName: String? = if (hasUpiPrefix) upiCleaned else null
        var suggestedCategoryId = 6L // Default to "Unknown" expense

        // Check merchant mappings first
        for ((keyword, catId) in merchantToCategory) {
            if (lowerDesc.contains(keyword)) {
                normalizedName = if (hasUpiPrefix) upiCleaned else keyword.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString() }
                suggestedCategoryId = catId
                break
            }
        }

        // If no merchant match, try keyword-based category detection
        if (suggestedCategoryId == 6L) {
            when {
                lowerDesc.contains("upi") || lowerDesc.contains("neft") || lowerDesc.contains("rtgs") || lowerDesc.contains("imps") -> {
                    // Generic digital payment - check if credit (income) or debit (expense)
                    // This will be handled by the caller based on debit/credit
                }
                lowerDesc.contains("withdrawal") || lowerDesc.contains("atm") -> {
                    suggestedCategoryId = 6L // Unknown expense
                }
                lowerDesc.contains("deposit") -> {
                    suggestedCategoryId = 106L // Unknown Income
                }
            }
        }

        return NormalizationResult(
            originalDescription = description,
            normalizedMerchant = normalizedName,
            suggestedCategory = Category.create(
                name = getCategoryName(suggestedCategoryId),
                color = 0xFF9E9E9E.toInt(),
                icon = "category",
                type = if (suggestedCategoryId >= 100) CategoryType.INCOME else CategoryType.EXPENSE,
                displayOrder = 99L,
                isSystem = true,
                createdAtMillis = System.currentTimeMillis(),
                id = suggestedCategoryId
            )
        )
    }

    companion object {
        /**
         * Cleans UPI transaction text by stripping prefixes like "UPI somenumber/4randomletters/"
         * and returning the actual merchant/payee name.
         * Example: "UPI 309534979947/AIRP/GUJARAT METRO RAIL" -> "GUJARAT METRO RAIL"
         */
        fun cleanUpiText(raw: String): String {
            val trimmed = raw.trim()
            if (!trimmed.startsWith("UPI", ignoreCase = true)) {
                return trimmed
            }

            // Pattern 1: UPI somenumber/4randomletters/merchant
            // e.g. "UPI 309534979947/AIRP/GUJARAT METRO RAIL"
            val regexFull = "^UPI[\\s/\\-]+(\\d{6,22})[/\\s\\-]+([A-Za-z0-9]{2,8})[/\\s\\-]+(.+)$".toRegex(RegexOption.IGNORE_CASE)
            regexFull.find(trimmed)?.let { match ->
                val remainder = cleanMerchantTail(match.groupValues[3])
                if (remainder.isNotBlank()) return remainder
            }

            // Pattern 2: UPI/(CR|DR)/somenumber/merchant
            // e.g. "UPI/DR/309599999999/SWIGGY"
            val regexCrDrWithRef = "^UPI[\\s/\\-]+(?:CR|DR|PAY)[/\\s\\-]+(\\d{6,22})[/\\s\\-]+(.+)$".toRegex(RegexOption.IGNORE_CASE)
            regexCrDrWithRef.find(trimmed)?.let { match ->
                val remainder = cleanMerchantTail(match.groupValues[2])
                if (remainder.isNotBlank()) return remainder
            }

            // Pattern 3: UPI/(CR|DR)/merchant
            // e.g. "UPI/DR/SWIGGY FOOD ORDER"
            val regexCrDr = "^UPI[\\s/\\-]+(?:CR|DR|PAY)[/\\s\\-]+(.+)$".toRegex(RegexOption.IGNORE_CASE)
            regexCrDr.find(trimmed)?.let { match ->
                val remainder = cleanMerchantTail(match.groupValues[1])
                if (remainder.isNotBlank()) return remainder
            }

            // Pattern 4: UPI somenumber/merchant
            // e.g. "UPI/309534979947/SWIGGY"
            val regexSimple = "^UPI[\\s/\\-]+(\\d{6,22})[/\\s\\-]+(.+)$".toRegex(RegexOption.IGNORE_CASE)
            regexSimple.find(trimmed)?.let { match ->
                val remainder = cleanMerchantTail(match.groupValues[2])
                if (remainder.isNotBlank()) return remainder
            }

            // Pattern 5: UPI/merchant
            val regexBasic = "^UPI[/\\s\\-]+(.+)$".toRegex(RegexOption.IGNORE_CASE)
            regexBasic.find(trimmed)?.let { match ->
                val remainder = cleanMerchantTail(match.groupValues[1])
                if (remainder.isNotBlank()) return remainder
            }

            return trimmed
        }

        private fun cleanMerchantTail(tail: String): String {
            var cleaned = tail.trim()
            // Strip trailing /UPI or /CR or /DR or /MOB or /TRANSFER
            cleaned = cleaned.replace("(?i)[/\\s]+(?:UPI|CR|DR|MOB|TRANSFER|TRF)$".toRegex(), "").trim()
            // Strip trailing or leading slashes / dashes
            cleaned = cleaned.trim('/', '-', ' ')
            // Normalize multiple whitespace
            return cleaned.replace("\\s+".toRegex(), " ")
        }
    }

    fun normalizeForType(description: String, isExpense: Boolean): NormalizationResult {
        val result = normalize(description)
        // If it's income but we got an expense category, map to income equivalent
        if (!isExpense && result.suggestedCategory.type == CategoryType.EXPENSE) {
            val incomeEquivalent = mapOf(
                1L to 106L, // Food -> Unknown Income
                2L to 106L, // Shopping -> Unknown Income
                3L to 106L, // Transport -> Unknown Income
                4L to 106L, // Bills -> Unknown Income
                5L to 106L, // Health -> Unknown Income
                6L to 106L, // Unknown -> Unknown Income
                7L to 106L, // Groceries -> Unknown Income
                8L to 106L  // Entertainment -> Unknown Income
            )
            val newCatId = incomeEquivalent[result.suggestedCategory.id] ?: 106L
            return NormalizationResult(
                originalDescription = result.originalDescription,
                normalizedMerchant = result.normalizedMerchant,
                suggestedCategory = Category.create(
                    name = getCategoryName(newCatId),
                    color = 0xFF9E9E9E.toInt(),
                    icon = "category",
                    type = CategoryType.INCOME,
                    displayOrder = 99L,
                    isSystem = true,
                    createdAtMillis = System.currentTimeMillis(),
                    id = newCatId
                )
            )
        }
        return result
    }
}