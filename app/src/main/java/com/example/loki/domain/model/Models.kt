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
    val status: DocumentStatus = DocumentStatus.VERIFIED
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

data class LokiTransaction(
    val id: String,
    val description: String,
    val amount: Double,
    val dateText: String,
    val category: String,
    val isDebit: Boolean = true
)

data class FinanceOverview(
    val monthlySpendTotal: Double,
    val upcomingBillsTotal: Double,
    val pendingBillsCount: Int,
    val activeSubscriptionsCount: Int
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
