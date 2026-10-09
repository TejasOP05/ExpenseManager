package com.example.loki.data

import com.example.loki.domain.model.DocumentCategory
import com.example.loki.domain.model.DocumentStatus
import com.example.loki.domain.model.FinanceOverview
import com.example.loki.domain.model.LokiBill
import com.example.loki.domain.model.LokiChatMessage
import com.example.loki.domain.model.LokiDocument
import com.example.loki.domain.model.LokiReminder
import com.example.loki.domain.model.LokiToolCall
import com.example.loki.domain.model.LokiTransaction
import com.example.loki.domain.model.MessageSender
import com.example.loki.domain.model.ReminderPriority
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

interface LokiRepository {
    fun getDocuments(): Flow<List<LokiDocument>>
    fun getReminders(): Flow<List<LokiReminder>>
    fun getBills(): Flow<List<LokiBill>>
    fun getFinanceOverview(): Flow<FinanceOverview>
    fun getRecentTransactions(): Flow<List<LokiTransaction>>
    fun getChatMessages(): Flow<List<LokiChatMessage>>
    suspend fun sendChatMessage(userText: String): LokiChatMessage
    fun toggleEmptyState(empty: Boolean)
}

class DefaultLokiRepository : LokiRepository {

    private val initialDocuments = listOf(
        LokiDocument(
            id = "doc-1",
            title = "HDFC Ergo Car Insurance Policy",
            category = DocumentCategory.INSURANCE,
            fileName = "car_insurance_hdfc_2026.pdf",
            fileSize = "1.8 MB",
            importDate = "Yesterday, 4:15 PM",
            extractedDate = "28 Oct 2026",
            extractedAmount = 14250.0,
            status = DocumentStatus.VERIFIED
        ),
        LokiDocument(
            id = "doc-2",
            title = "Apartment 402 Lease Agreement",
            category = DocumentCategory.RENTAL,
            fileName = "lease_agreement_signed.pdf",
            fileSize = "4.2 MB",
            importDate = "3 days ago",
            extractedDate = "30 Nov 2026",
            extractedAmount = 32000.0,
            status = DocumentStatus.VERIFIED
        ),
        LokiDocument(
            id = "doc-3",
            title = "Tata Power Electricity Bill",
            category = DocumentCategory.BILLS,
            fileName = "tata_power_oct_2026.pdf",
            fileSize = "450 KB",
            importDate = "5 days ago",
            extractedDate = "15 Oct 2026",
            extractedAmount = 2480.0,
            status = DocumentStatus.VERIFIED
        ),
        LokiDocument(
            id = "doc-4",
            title = "MacBook Pro Warranty Receipt",
            category = DocumentCategory.WARRANTIES,
            fileName = "apple_store_invoice_1849.pdf",
            fileSize = "890 KB",
            importDate = "1 week ago",
            extractedDate = "14 Feb 2027",
            extractedAmount = 199900.0,
            status = DocumentStatus.VERIFIED
        )
    )

    private val initialReminders = listOf(
        LokiReminder(
            id = "rem-1",
            title = "Electricity Bill Payment Due",
            dueDateText = "Tomorrow, Oct 11",
            daysRemaining = 1,
            priority = ReminderPriority.URGENT,
            category = "Utilities",
            sourceDocumentTitle = "Tata Power Electricity Bill"
        ),
        LokiReminder(
            id = "rem-2",
            title = "Car Insurance Renewal Deadline",
            dueDateText = "Oct 28, 2026",
            daysRemaining = 18,
            priority = ReminderPriority.HIGH,
            category = "Insurance",
            sourceDocumentTitle = "HDFC Ergo Car Insurance Policy"
        ),
        LokiReminder(
            id = "rem-3",
            title = "Apartment Lease Notice Period (30 Days)",
            dueDateText = "Oct 31, 2026",
            daysRemaining = 21,
            priority = ReminderPriority.NORMAL,
            category = "Housing",
            sourceDocumentTitle = "Apartment 402 Lease Agreement"
        )
    )

    private val initialBills = listOf(
        LokiBill(
            id = "bill-1",
            payee = "Tata Power",
            amount = 2480.0,
            dueDateText = "Tomorrow (Oct 11)",
            daysRemaining = 1,
            isPaid = false,
            isRecurring = true,
            sourceDocumentName = "tata_power_oct_2026.pdf"
        ),
        LokiBill(
            id = "bill-2",
            payee = "Airtel Xstream Fiber",
            amount = 1179.0,
            dueDateText = "Oct 16, 2026",
            daysRemaining = 6,
            isPaid = false,
            isRecurring = true
        ),
        LokiBill(
            id = "bill-3",
            payee = "HDFC Ergo General Insurance",
            amount = 14250.0,
            dueDateText = "Oct 28, 2026",
            daysRemaining = 18,
            isPaid = false,
            isRecurring = false,
            sourceDocumentName = "car_insurance_hdfc_2026.pdf"
        )
    )

    private val initialOverview = FinanceOverview(
        monthlySpendTotal = 56830.0,
        upcomingBillsTotal = 17909.0,
        pendingBillsCount = 3,
        activeSubscriptionsCount = 5
    )

    private val initialTransactions = listOf(
        LokiTransaction("tx-1", "Swiggy Food Delivery", 480.0, "Today", "Dining", isDebit = true),
        LokiTransaction("tx-2", "Monthly Salary Deposit", 125000.0, "Oct 01", "Income", isDebit = false),
        LokiTransaction("tx-3", "Apartment Rent Oct", 32000.0, "Oct 02", "Housing", isDebit = true),
        LokiTransaction("tx-4", "Nature's Basket Grocery", 3450.0, "Oct 05", "Groceries", isDebit = true),
        LokiTransaction("tx-5", "Netflix Subscription", 649.0, "Oct 07", "Entertainment", isDebit = true)
    )

    private val initialChatMessages = listOf(
        LokiChatMessage(
            id = "msg-1",
            sender = MessageSender.USER,
            messageText = "Find my car insurance policy and check when it renews.",
            timestampText = "10:30 AM"
        ),
        LokiChatMessage(
            id = "msg-2",
            sender = MessageSender.LOKI,
            messageText = "I found your policy in the vault. Your HDFC Ergo policy expires on October 28, 2026. Would you like me to schedule a reminder 7 days before renewal?",
            timestampText = "10:31 AM",
            toolCall = LokiToolCall(
                toolName = "search_documents",
                inputDescription = "query = 'car insurance'",
                executionResultSummary = "Found 1 matching document: 'HDFC Ergo Car Insurance Policy' (id: doc-1)"
            ),
            groundedEvidence = "Source: car_insurance_hdfc_2026.pdf (Page 1: Policy Term Expiry 28/10/2026)"
        )
    )

    private val _documents = MutableStateFlow(initialDocuments)
    private val _reminders = MutableStateFlow(initialReminders)
    private val _bills = MutableStateFlow(initialBills)
    private val _overview = MutableStateFlow(initialOverview)
    private val _transactions = MutableStateFlow(initialTransactions)
    private val _chatMessages = MutableStateFlow(initialChatMessages)

    override fun getDocuments(): Flow<List<LokiDocument>> = _documents.asStateFlow()
    override fun getReminders(): Flow<List<LokiReminder>> = _reminders.asStateFlow()
    override fun getBills(): Flow<List<LokiBill>> = _bills.asStateFlow()
    override fun getFinanceOverview(): Flow<FinanceOverview> = _overview.asStateFlow()
    override fun getRecentTransactions(): Flow<List<LokiTransaction>> = _transactions.asStateFlow()
    override fun getChatMessages(): Flow<List<LokiChatMessage>> = _chatMessages.asStateFlow()

    override suspend fun sendChatMessage(userText: String): LokiChatMessage {
        val userMsg = LokiChatMessage(
            id = "msg-${System.currentTimeMillis()}",
            sender = MessageSender.USER,
            messageText = userText,
            timestampText = "Just now"
        )
        val updatedList = _chatMessages.value + userMsg
        _chatMessages.value = updatedList

        // Deterministic response based on request intent for Milestone 1 preview
        val lokiResponse = when {
            userText.contains("bill", ignoreCase = true) -> {
                LokiChatMessage(
                    id = "msg-${System.currentTimeMillis() + 1}",
                    sender = MessageSender.LOKI,
                    messageText = "You have 3 upcoming bills totaling ₹17,909 due this month. The earliest is Tata Power (₹2,480) due tomorrow.",
                    timestampText = "Just now",
                    toolCall = LokiToolCall(
                        toolName = "search_bills",
                        inputDescription = "status = UNPAID",
                        executionResultSummary = "Found 3 bills: Tata Power (₹2,480), Airtel Fiber (₹1,179), HDFC Ergo (₹14,250)"
                    ),
                    groundedEvidence = "Verified against stored bills database and tata_power_oct_2026.pdf"
                )
            }
            userText.contains("remind", ignoreCase = true) -> {
                LokiChatMessage(
                    id = "msg-${System.currentTimeMillis() + 1}",
                    sender = MessageSender.LOKI,
                    messageText = "I have noted this reminder and scheduled it locally. All notification triggers execute directly on your device.",
                    timestampText = "Just now",
                    toolCall = LokiToolCall(
                        toolName = "create_reminder",
                        inputDescription = "title = '${userText.take(30)}...'",
                        executionResultSummary = "Reminder scheduled in local database"
                    )
                )
            }
            else -> {
                LokiChatMessage(
                    id = "msg-${System.currentTimeMillis() + 1}",
                    sender = MessageSender.LOKI,
                    messageText = "I understand: \"$userText\". I can run local tools to search your document vault, calculate finance totals, or schedule reminders with zero cloud data transfer.",
                    timestampText = "Just now",
                    toolCall = LokiToolCall(
                        toolName = "search_documents",
                        inputDescription = "query = '$userText'",
                        executionResultSummary = "Local search completed"
                    )
                )
            }
        }

        _chatMessages.value = _chatMessages.value + lokiResponse
        return lokiResponse
    }

    override fun toggleEmptyState(empty: Boolean) {
        if (empty) {
            _documents.value = emptyList()
            _reminders.value = emptyList()
            _bills.value = emptyList()
            _overview.value = FinanceOverview(0.0, 0.0, 0, 0)
            _transactions.value = emptyList()
        } else {
            _documents.value = initialDocuments
            _reminders.value = initialReminders
            _bills.value = initialBills
            _overview.value = initialOverview
            _transactions.value = initialTransactions
        }
    }
}
