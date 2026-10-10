package com.example.loki.domain.model

enum class DocumentCategory(val displayName: String) {
    ALL("All"),
    INSURANCE("Insurance"),
    BILLS("Bills"),
    RENTAL("Rental Agreements"),
    WARRANTIES("Warranties"),
    IDENTITY("Identity"),
    EDUCATION("Education"),
    OTHER("Other")
}

enum class DocumentStatus {
    VERIFIED,
    PENDING_OCR,
    PROCESSING_OCR,
    OCR_FAILED,
    ARCHIVED
}

data class LokiDocument(
    val id: String,
    val title: String,
    val category: DocumentCategory,
    val fileName: String,
    val fileSize: String,
    val importDate: String,
    val extractedDate: String? = null,
    val extractedAmount: Double? = null,
    val status: DocumentStatus = DocumentStatus.VERIFIED,
    val extractedText: String? = null,
    val extractionTimestampMillis: Long? = null,
    val extractionError: String? = null
)

enum class ReminderPriority {
    URGENT,
    HIGH,
    NORMAL
}

data class LokiReminder(
    val id: String,
    val title: String,
    val dueDateText: String,
    val daysRemaining: Int,
    val priority: ReminderPriority,
    val category: String,
    val isCompleted: Boolean = false,
    val sourceDocumentTitle: String? = null
)

data class LokiBill(
    val id: String,
    val payee: String,
    val amount: Double,
    val dueDateText: String,
    val daysRemaining: Int,
    val isPaid: Boolean = false,
    val isRecurring: Boolean = true,
    val sourceDocumentName: String? = null
)

enum class TransactionType {
    INCOME, EXPENSE
}

enum class TransactionCategory(val displayName: String) {
    FOOD("Food"),
    TRANSPORT("Transport"),
    RENT("Rent"),
    SHOPPING("Shopping"),
    UTILITIES("Utilities"),
    HEALTHCARE("Healthcare"),
    ENTERTAINMENT("Entertainment"),
    EDUCATION("Education"),
    SALARY("Salary"),
    OTHER("Other")
}

data class LokiTransaction(
    val id: String,
    val description: String,
    val amountPaise: Long,
    val dateText: String,
    val category: String,
    val isDebit: Boolean
) {
    val amount: Double get() = amountPaise / 100.0
}

data class FinanceOverview(
    val monthlySpendTotal: Double,
    val upcomingBillsTotal: Double,
    val pendingBillsCount: Int,
    val activeSubscriptionsCount: Int,
    val categoryTotals: Map<String, Double> = emptyMap()
)

enum class MessageSender {
    USER,
    LOKI
}

data class LokiToolCall(
    val toolName: String,
    val inputDescription: String,
    val executionResultSummary: String,
    val isSuccess: Boolean = true
)

data class LokiChatMessage(
    val id: String,
    val sender: MessageSender,
    val messageText: String,
    val timestampText: String,
    val toolCall: LokiToolCall? = null,
    val groundedEvidence: String? = null
)

