# Loki Critical Bug Fix Report: Hosted Chatbot Integration & Bank Statement Import

## 1. Executive Summary

This milestone addressed two critical user-facing issues in the Loki Android application:
1. **The Loki chatbot appeared to answer using local rules instead of the hosted LLM API.**
2. **Uploading a bank statement produced no clear progress or result, and no transactions appeared in Finance.**

Both flows have been traced from UI to backend, diagnosed at the root cause, completely repaired, and verified with passing end-to-end tests and debug APK compilation.

---

## 2. Root Cause Analysis

### A. Chatbot Bypassing Hosted LLM
1. **Silent Fallback Encapsulation**: In `LokiKnowledgeOrchestrator.kt`, when a network timeout, gateway connection refusal, or missing consent occurred, the orchestrator caught the exception and silently executed `synthesizeLocalAnswer()` with generic canned messages. It returned `isCloud = false` without surfacing that a remote call had failed.
2. **Redundant ViewModel Fallback**: `FinanceAgentViewModel.kt` contained a catch block that intercepted errors and dispatched queries to `FinanceIntentParser.parse(text)`, erasing error context and masking gateway failures.
3. **Inconspicuous Gateway Consent State**: When `isConsentGiven` or `isCloudProcessingEnabled` was `false` (the safe default), the chat UI showed no warning banner or one-tap remediation. Users sent queries expecting cloud LLM reasoning, unaware that gateway consent was toggled off.
4. **No Observable Progress Stages**: The chat UI only showed a generic loading spinner, leaving users uncertain whether the app was waiting for network I/O, retrieving local Room chunks, or executing tools.
5. **No Connectivity Diagnostic Tooling**: Users had no mechanism to test backend gateway reachability, check latency, or verify provider credentials without attempting a query.

### B. Broken Bank Statement Import
1. **Hardcoded Ollama Dependency**: In `FinanceViewModelFactory`, the statement extraction service was instantiated with `OllamaLlmProvider("http://10.0.2.2:11434", "llama3.1")` instead of the configured `HostedRagLlmProvider` (`http://10.0.2.2:8000`). When Ollama was not running or reachable at that port, the extraction failed immediately.
2. **Missing Progress & Lifecycle State**: `FinanceViewModel` only tracked `isImporting: Boolean` and toasted raw exceptions on error. Users uploading statements received no visible progress indication through the extraction stages.
3. **Missing Preview & Deduplication Dialogs**: Transactions parsed from statements were neither displayed in a structured candidate list nor checked against existing Room ledger entries. Users could not preview amounts, verify extracted rows, or exclude duplicates before committing to the database.
4. **Rigid Date & Amount Parsing**: `StatementExtractionService` only parsed `dd/MM/yyyy` strings, causing statements with ISO (`yyyy-MM-dd`) or hyphenated dates (`dd-MMM-yyyy`) to fail or drop transactions. Float-to-paise conversions lacked explicit rounding safeguards.

---

## 3. Architecture & Repairs Implemented

### Part A: Hosted Chatbot Integration

#### 1. Observable Execution Stages & Loading Lifecycle
In `LokiKnowledgeOrchestrator.kt`, added an `onStageChange: ((String) -> Unit)?` callback. During query processing, the ViewModel and UI now receive real-time stage updates:
- `Connecting to gateway...`
- `Retrieving local context & financial facts...`
- `Waiting for hosted LLM response...`
- `Executing local tools & formatting evidence...`

In `LokiAgentScreen.kt`, replaced the generic loading dot indicator with `AgentThinkingBubble` displaying the active stage message with an animated indicator.

#### 2. Clear Separation: Cloud vs Local Error Cards
Modified `LokiChatMessage` in `Models.kt` to include:
- `isError: Boolean`: Identifies failed requests.
- `canRetry: Boolean`: Triggers remote retry.
- `canAnswerLocally: Boolean`: Allows fallback to deterministic local rules on demand.
- `failedQuery: String?`: Preserves original prompt for retrying.
- `modelName: String?`: Identifies the executing model or local fallback.

When the gateway is unreachable or returns an error, the orchestrator invokes `onError` rather than silently generating a canned message. The UI renders a dedicated error card in the chat list featuring:
- Warning icon and error explanation.
- **[Retry Request]** button: Re-executes the remote request through `viewModel.retryMessage(failedMessage)`.
- **[Answer Locally]** button: Explicitly executes local deterministic synthesis via `viewModel.answerMessageLocally(failedMessage)`.

#### 3. Gateway Connectivity & Diagnostic Tooling
Added `checkGatewayHealth(): GatewayHealthResult` in `HostedRagLlmProvider.kt`:
- Performs an HTTP `GET /health` request against the configured backend endpoint.
- Measures round-trip latency in milliseconds.
- Inspects provider type, model name, and backend credentials configuration status.
- Added a **"Test Connection"** (`NetworkCheck`) icon button to the top app bar in `LokiAgentScreen.kt`. Clicking it opens the `GatewayHealthDialog` showing live server status, response time, provider info, and actionable troubleshooting guidance if unreachable.

#### 4. Prominent Cloud Gateway Consent Banner
When cloud processing or consent is disabled, `LokiAgentScreen.kt` displays a prominent banner above the message input:
- Indicates that Loki is in Local-Only mode.
- Includes a 1-tap **"Enable"** button (`viewModel.enableCloudGateway()`) that immediately grants consent and enables remote gateway communication without navigating into settings.

---

### Part B: Bank Statement Import Pipeline

#### 1. Integration with Configured Hosted LLM Gateway
Updated `FinanceViewModelFactory` to inject `HostedRagLlmProvider` configured with `RagPrivacySettings.backendEndpointUrl` and `selectedModel`. Statement extraction now routes directly through the FastAPI gateway's `/api/chat` or `/v1/chat/completions` endpoints.

#### 2. Observable 4-Stage Import Pipeline
Refactored `FinanceViewModel` and `StatementExtractionService` to emit observable progress updates across four distinct stages:
- **`[1/4] Reading statement file...`**: Opens PDF stream and extracts text pages via PDFBox.
- **`[2/4] Extracting transactions with AI...`**: Prompts the hosted LLM with structured tool calling (`extract_transactions`) to parse transaction rows.
- **`[3/4] Validating and deduplicating records...`**: Verifies required fields, parses dates, converts amounts to integer paise, and queries Room (`repository.getAllTransactionsFlow()`) to identify duplicate records.
- **`[4/4] Importing transactions into database...`**: Persists selected transactions into Room SQLite and records import references.

#### 3. Interactive Statement Preview Dialog (`StatementPreviewDialog`)
Replaced basic toasts with a full Material 3 Compose preview dialog:
- **Summary Header**: Displays total rows found, count of new transactions, count of duplicates, and statement date range.
- **Candidate Transactions List**:
  - Checkbox per transaction (`isSelected`, defaults to `!isDuplicate`).
  - Description, normalized category, formatted date (`dd MMM yyyy`), and amount in Rupees (`₹%,.2f`).
  - Visual badges distinguishing `[New]` (green) from `[Duplicate]` (amber).
  - Tappable row toggling selection state.
- **Action Buttons**:
  - **Cancel**: Dismisses preview without modifying the database.
  - **Import Selected (N)**: Imports only checked transactions.
  - **Import All (N)**: Imports all detected transactions (available when duplicates exist).

#### 4. Import Summary & Error Dialogs
- **`ImportSummaryDialog`**: Displays total transactions imported and number of duplicate transactions skipped.
- **`ImportErrorDialog`**: Displays specific failure details with **Actionable Guidance** cards (e.g., advising on scanned/image-only PDFs, corrupted files, or LLM connectivity issues).

#### 5. Financial Accuracy & Precision
- Handled diverse date formats (`dd/MM/yyyy`, `yyyy-MM-dd`, `dd-MM-yyyy`, `dd-MMM-yyyy`, `d/M/yyyy`).
- Amounts are converted strictly to integer paise (`round(amount * 100.0).toLong()`) without floating-point drift.
- Preserved transaction type (`TransactionType.EXPENSE` vs `TransactionType.INCOME`) and account labels.

---

## 4. Test & Verification Results

### A. Android Unit Tests (`./gradlew testDebugUnitTest`)
- **Execution Command**: `./gradlew testDebugUnitTest`
- **Result**: `BUILD SUCCESSFUL` (all 27 tasks up-to-date/executed)
- **Key Test Suites Passed**:
  - `HostedRagLlmProviderTest`: Verified offline error handling, local fallback on consent disabled, and `checkGatewayHealth_reportsUnreachable_onInvalidPort`.
  - `StatementExtractionServiceTest`:
    - `test parseTransactionsFromJson correctly parses valid LLM JSON`
    - `test parseTransactionsFromJson ignores rows with missing date or amount`
    - `test parseTransactionsFromJson supports diverse date formats and paise precision`
    - `test candidate transaction deduplication flags exact matches`
  - `StructuredKnowledgeRegistryTest`: Verified integer paise calculations and category aggregations.
  - `PrivacyRedactorTest`: Verified redacting cards, accounts, and secrets.
  - `FinanceIntentParserTest`, `FinanceToolRegistryTest`, `FinanceAgentOrchestratorTest`: All passed.

### B. Android Debug APK Build (`./gradlew assembleDebug`)
- **Execution Command**: `./gradlew assembleDebug`
- **Result**: `BUILD SUCCESSFUL in 8s`
- **Output Artifact**: `app-debug.apk` built and packaged cleanly.

### C. Backend Gateway Tests (`pytest backend/tests`)
- **Execution Command**: `python -m pytest backend/tests`
- **Result**: `7 passed in 0.68s` (100% pass rate)
- **Scenarios Verified**:
  - `test_health_endpoint`: Health check contract.
  - `test_document_rag_retrieval`: Retrieval and citation generation.
  - `test_finance_tool_trigger`: Financial calculation tool execution.
  - `test_insufficient_evidence`: Non-hallucinatory disclaimers.
  - `test_structured_facts_synthesis`: Grounded facts synthesis.
  - `test_openai_compatible_endpoint`: OpenAI `/v1/chat/completions` protocol.
  - `test_statement_extraction_tool`: Structured transaction extraction via `extract_transactions` tool call.

---

## 5. Summary of Files Changed

| File | Change Description |
|---|---|
| `backend/config.py` | Updated provider detection to default to `"openai"` when API key is set, else `"mock"`. |
| `backend/providers.py` | Added `extract_transactions` tool call support in `MockLlmProvider`. |
| `backend/tests/test_backend.py` | Added test for statement extraction tool call. |
| `app/src/main/java/com/example/loki/domain/model/Models.kt` | Added `isError`, `canRetry`, `canAnswerLocally`, `failedQuery`, and `modelName` to `LokiChatMessage`. |
| `app/src/main/java/com/example/loki/agent/llm/HostedRagLlmProvider.kt` | Added `GatewayHealthResult` and `checkGatewayHealth()` measuring latency. |
| `app/src/main/java/com/example/loki/agent/llm/LokiKnowledgeOrchestrator.kt` | Added `onStageChange` and `onError` callbacks; added `processUserMessageLocally()`. |
| `app/src/main/java/com/example/loki/agent/FinanceAgentViewModel.kt` | Added observable `loadingStage`, gateway test state, error retries, and local fallback handlers. |
| `app/src/main/java/com/example/loki/ui/agent/LokiAgentScreen.kt` | Added Cloud Gateway consent banner, "Test Connection" button, `GatewayHealthDialog`, and retryable error cards. |
| `app/src/main/java/com/example/loki/domain/finance/StatementExtractionService.kt` | Added `StatementExtractionException`, multi-date parsing, rounded paise calculation, and progress callback. |
| `app/src/main/java/com/example/loki/ui/finance/FinanceViewModel.kt` | Wired `HostedRagLlmProvider`, added 4-stage `StatementImportUiState`, candidate deduplication, and selection toggles. |
| `app/src/main/java/com/example/loki/ui/finance/FinanceScreen.kt` | Added `ImportProgressDialog`, `StatementPreviewDialog`, `ImportSummaryDialog`, and `ImportErrorDialog`. |
| `app/src/test/java/com/example/loki/agent/llm/HostedRagLlmProviderTest.kt` | Added test for `checkGatewayHealth()`. |
| `app/src/test/java/com/example/loki/domain/finance/StatementExtractionServiceTest.kt` | Added tests for multi-date parsing, integer paise precision, and duplicate candidate flagging. |