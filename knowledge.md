# Loki — Project Knowledge Base

> **Snapshot date:** 2026-10-24
> **Git baseline:** `master` at `fee933a` (`Phase 4.1: Fix Real LLM Connectivity and Simplify Finance UI`) plus a substantial uncommitted working tree.
> **Status:** This documents the **legacy implementation** as written by Antigravity. The product scope is being redefined. Treat this file as an inventory of what exists, not as the new product spec.

---

## 0. How to use this file

This is the shared memory for the project. Read it before changing code.

- Start with [What Loki currently is](#1-what-loki-currently-is) and [Reality check](#12-reality-check-what-is-real-vs-demo).
- For agent behaviour, read [RAG / Agent pipeline](#8-rag--agent-pipeline).
- For backend work, read [Backend gateway](#9-backend-gateway).
- Existing product claims should be verified against code. `final_report.md` is a historical report, not an authoritative spec.

**Important:** the working tree contains many untracked files and uncommitted edits. The files on disk are the current source of truth, not `HEAD`.

---

## 1. What Loki currently is

Loki is a **local-first Android personal assistant** intended to combine:

1. **Document vault** — import PDFs/images, extract text with PDFBox/ML Kit, store metadata + extracted text in Room.
2. **Finance manager** — manual transactions, CSV import, bank-statement PDF import, spending analytics.
3. **Calendar/reminders** — local events and WorkManager notifications.
4. **AI assistant** — named “Loki” — that answers questions using local document chunks and structured finance/calendar facts, optionally calling a hosted LLM gateway.

The original positioning is privacy-first: SQLite, documents, OCR and financial calculations should stay on-device; only sanitized/minimal context is sent to the cloud when the user enables it.

The app is fundamentally a **Milestone 1 / Phase 4 prototype**, not a finished product. Several screens still use sample data.

---

## 2. Project status and history

### Git

| Item | Value |
|---|---|
| Branch | `master` |
| HEAD | `fee933a` — Phase 4.1: Fix Real LLM Connectivity and Simplify Finance UI |
| Previous commit | `b5b043e` — Milestone 1: foundation, branding, navigation, dashboard |
| Working tree | 5 modified files + 30 untracked paths |

The uncommitted work includes the agent/RAG layer, local database entities, finance parsing, statistics, workers, the FastAPI backend, Docker/deployment files and `final_report.md`.

### Verification on 2026-10-24

| Check | Result |
|---|---|
| `.\gradlew testDebugUnitTest` | **BUILD SUCCESSFUL**, 52 tests across 15 suites, 0 failures |
| `python -m pytest backend/tests -q` | **9 passed** |
| `.\gradlew assembleDebug` | **BUILD SUCCESSFUL** |
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk`, ~73.8 MB |

`androidTest` exists but contains no test files. The 52 tests are JVM unit tests only.

### Historical documents

- `final_report.md` — Antigravity’s report for the Phase 4.1 fixes: hosted chatbot connectivity and bank-statement import. Useful for intent/history, but verify claims against code. For example, it says statement import is fixed but does not mention that the import bypasses cloud consent.

---

## 3. Technology stack

### Android

| Area | Choice |
|---|---|
| Language | Kotlin 2.3.20 |
| Build | AGP 9.0.1, Gradle Wrapper, JDK 17 |
| SDK | min 26, compile/target 36 |
| UI | Jetpack Compose + Material 3, Compose BOM `2026.03.01` |
| Architecture | Single-module app, ViewModel + StateFlow, manual factories (no Hilt/Koin) |
| DB | Room 2.6.1 (KSP), SQLite, DB version 5 |
| Async | Kotlin coroutines + Flow |
| Background | WorkManager 2.10.0 |
| Documents | PDFBox Android 2.0.27.0, ML Kit Text Recognition 16.0.1 |
| Charts | Vico 1.15.0 + custom Canvas donut |
| Navigation | Manual enum state in `MainNavigation`; Navigation3 dependencies are declared but not used |
| HTTP | `HttpURLConnection` (no OkHttp/Retrofit) |
| Tests | JUnit 4, kotlinx-coroutines-test, MockK, org.json |

### Backend

| Area | Choice |
|---|---|
| Language | Python 3.10 |
| Framework | FastAPI 0.143.0 + Uvicorn |
| Models | Pydantic 2.13.4 |
| HTTP client | httpx 0.28.1 |
| Tests | pytest 9.1.1 |
| Hosting | Google Cloud Run, Docker |
| LLM providers | Gemini or OpenAI via OpenAI-compatible HTTP API; deterministic mock provider; legacy Ollama client in Android |

---

## 4. Repository map

```text
Loki/
├── app/
│   └── src/main/java/com/example/loki/
│       ├── MainActivity.kt                 share-sheet import + Compose entry
│       ├── LokiApplication.kt              app-level service locator (DB + repository)
│       ├── Navigation.kt                   manual bottom-nav scaffold
│       ├── agent/
│       │   ├── FinanceAgentViewModel.kt    chat state, cloud settings, pending tx
│       │   ├── FinanceIntentParser.kt      legacy regex intent parser
│       │   ├── FinanceToolRegistry.kt      legacy finance tool execution
│       │   └── llm/
│       │       ├── LlmModels.kt            provider-neutral message/tool models
│       │       ├── HostedRagLlmProvider.kt HTTP client for FastAPI gateway
│       │       ├── LokiKnowledgeOrchestrator.kt  main RAG + tool-loop agent
│       │       ├── FinanceAgentOrchestrator.kt   legacy finance-only agent loop
│       │       ├── OllamaLlmProvider.kt    legacy local Ollama client
│       │       ├── OllamaJsonParser.kt     legacy Ollama JSON adapter
│       │       └── FakeLlmProvider.kt      test/dev fake
│       ├── data/
│       │   ├── LokiRepository.kt           repository interface + default implementation
│       │   └── local/                      Room entities, DAOs, DB, file storage
│       ├── domain/
│       │   ├── model/                      UI/domain models
│       │   ├── extraction/                 PDF/image text extraction helpers
│       │   ├── finance/                    CSV/PDF statement import + merchant rules
│       │   ├── privacy/                    consent settings + PII redactor
│       │   └── rag/                        chunking, embeddings, retrieval, facts
│       ├── theme/                          teal/amber Material 3 theme
│       ├── ui/                             Home, Documents, Finance, Calendar, Statistics, Agent
│       └── worker/                         document extraction + reminders
├── app/src/test/                           52 JVM unit tests
├── backend/
│   ├── main.py                             FastAPI app + endpoints
│   ├── config.py                           provider/key/model detection
│   ├── models.py                           request/response Pydantic models
│   ├── providers.py                        Mock + OpenAI-compatible providers
│   ├── tests/test_backend.py               9 backend tests
│   ├── Dockerfile                          Cloud Run image
│   ├── deploy_cloud_run.ps1 / .sh          deployment scripts
│   ├── README.md                           Cloud Run deployment guide
│   ├── .env                                local secrets — ignored by git, never commit/read into logs
│   └── .env.example                        placeholders
├── Dockerfile                              root Cloud Run image (alternative)
├── final_report.md                         Phase 4.1 historical report
├── scratch_regex.kts                       leftover regex scratch script
└── knowledge.md                            this file
```

The `scratch/` directory exists but is empty.

---

## 5. Runtime architecture

```text
┌──────────────────────────── Android app ─────────────────────────────┐
│ MainActivity                                                          │
│   └─ MainNavigation (manual bottom nav, no Navigation3)               │
│       ├─ HomeScreen ─────────── HomeViewModel ──────────┐             │
│       ├─ DocumentsScreen ────── DocumentsViewModel ─────┤             │
│       │    └─ DocumentDetailsScreen                      │             │
│       ├─ FinanceScreen ──────── FinanceViewModel ────────┤             │
│       │    └─ StatisticsScreen  StatisticsViewModel      │             │
│       ├─ CalendarScreen ─────── EventViewModel ──────────┤             │
│       └─ LokiAgentScreen ────── FinanceAgentViewModel    │             │
│                                                         ▼             │
│                                        DefaultLokiRepository          │
│                                         ├─ Room: documents            │
│                                         ├─ Room: transactions         │
│                                         ├─ Room: events               │
│                                         └─ Room: document_chunks      │
│                                                                       │
│  Agent path: FinanceAgentViewModel                                    │
│    └─ LokiKnowledgeOrchestrator                                       │
│        ├─ HybridDocumentRetriever (local chunks)                       │
│        ├─ StructuredKnowledgeRegistry (Room facts)                     │
│        └─ HostedRagLlmProvider ── HTTP ──> FastAPI gateway             │
│                                                                       │
│  Workers: DocumentExtractionWorker, ReminderWorker                     │
└───────────────────────────────────────────────────────────────────────┘
                                      │
                                      ▼
                       FastAPI gateway (/api/chat, /health)
                         ├─ MockLlmProvider (no key)
                         └─ HostedOpenAiProvider
                              └─ Gemini / OpenAI-compatible API
```

There is **no dependency-injection framework**. `LokiApplication` exposes `repository` and `database`; screens obtain them via `LocalContext.current.applicationContext as LokiApplication`.

`MainNavigation` does not use the declared Navigation3 dependencies. Screens are switched through a `currentDestination` enum, and Statistics is an overlay controlled by a boolean.

---

## 6. Data layer

### 6.1 Room database

`LokiDatabase` — version 5, `exportSchema = false`.

Tables:

| Entity | Table | Key fields |
|---|---|---|
| `DocumentEntity` | `documents` | `id` String PK, title, category, originalFileName, internalFilePath, mimeType, fileSize (display string), importDateMillis, extractedDate (display string), extractedAmount (Double), status, extractedText, extractionTimestampMillis, extractionError |
| `TransactionEntity` | `transactions` | `id` Long auto, dateMillis, description, `amountPaise` Long, type, category, accountLabel?, source, importReference?, createdAtMillis |
| `EventEntity` | `events` | `id` Long auto, title, description?, startTimeMillis, endTimeMillis?, location?, reminderMinutesBefore?, recurrenceRule?, createdAtMillis, updatedAtMillis, linkedDocumentId? |
| `DocumentChunkEntity` | `document_chunks` | `chunkId` Long auto, documentId FK (cascade), documentTitle, pageNumber, chunkIndex, textContent, embeddingVectorJson? |

Enums `TransactionType` and `TransactionCategory` are stored as their names through `Converters`.

Migrations: 1→2 (document extraction columns), 2→3 (transactions), 3→4 (events), 4→5 (document chunks + index). There is no `fallbackToDestructiveMigration`; any new schema change requires the next migration.

### 6.2 Money and dates

- **All persisted money is integer paise (`Long`).** This is deliberate: never persist `Double` money.
- UI/domain models expose `Double` only for display/calculation (`LokiTransaction.amount`, `FinanceOverview`).
- Dates/timestamps are epoch millis, except display strings in `DocumentEntity` (`extractedDate`) and older demo models.
- There are precision inconsistencies in importers: statement parsing uses `round(amount * 100)`, CSV and fallback PDF parsing use truncation `(amount * 100).toLong()`. Prefer rounding for new work.

### 6.3 Repository behaviour

`DefaultLokiRepository` has two modes:

- **Real mode** (used by the app): constructed with a `LokiDatabase`; documents/transactions/events/chunks come from Room.
- **Demo/test mode** (used by tests / no-arg constructor): documents, reminders, bills, overview and transactions come from in-memory sample data.

Important consequences:

- `getDocuments()` / `getFinanceOverview()` / `getRecentTransactions()` use Room only when the DAO exists.
- `getReminders()` and `getBills()` **always return fixed sample data**; there is no bills/reminders table.
- `sendChatMessage()` is a legacy deterministic demo method and is not used by the Agent screen.
- `toggleEmptyState()` clears/restores in-memory demo flows, not the real Room tables. Home’s empty-state toggle is a demo control.

### 6.4 File storage

`DocumentStorageHelper` copies imported content into `context.filesDir/documents/` with a UUID filename. It stores the original display name, MIME type and size in Room.

There is no encryption at rest, no scoped-storage abstraction beyond the content resolver, and no automatic cleanup of orphaned files beyond document deletion.

---

## 7. Screens and features

### 7.1 Home (`HomeScreen`, `HomeViewModel`)

- Prompt banner with quick prompts that prefill/navigate to the Agent.
- Quick actions: Import Doc, Add Expense, Set Reminder, Ask Loki.
- Metric cards, reminders, bills, document snapshot, privacy footer.
- Empty-state demo toggle.

**Caveats:** the monthly-spend and upcoming-bills values in `HomeScreen` are hardcoded (`₹56,830`, `₹17,909`) even though `HomeUiState` contains the actual `FinanceOverview`. The reminders and bills shown are demo data. As a result, the empty state is effectively only reachable through the demo toggle.

### 7.2 Documents (`DocumentsScreen`, `DocumentsViewModel`, `DocumentDetailsScreen`)

Implemented:

- Import via `OpenDocument` picker (`*/*`) and Android `ACTION_SEND` / `ACTION_SEND_MULTIPLE`.
- Copy into internal storage; metadata row in Room.
- Search and category filter (in-memory).
- Rename, delete, open details.
- Background extraction worker using PDFBox for PDFs and ML Kit OCR for images.
- After extraction: save text, first detected date, largest detected currency amount, and chunk/embed the document for RAG.

**Caveats:**

- `importDocument()` does **not** enqueue `DocumentExtractionWorker`. It only inserts a row with `PENDING_OCR`. Extraction starts only when the user opens details and presses Retry, or if some other caller enqueues it. Share-sheet imports have the same problem.
- `DocumentDetailsScreen` is a stub: it renders labels such as `"File Name: "` without interpolating values, and does not show extracted text/error fields correctly.
- `getDocuments()` mapping omits `extractedText`, `extractionTimestampMillis` and `extractionError`, so details cannot display them even if the screen were finished.
- Imported documents always get category `OTHER`; there is no category picker at import time.
- Scanned PDFs with no text layer are not OCR’d; PDFBox returns empty text and ML Kit is only used for image MIME types.
- `DocumentIndexingService.ensureAllDocumentsIndexed()` is effectively a no-op stub.

### 7.3 Finance (`FinanceScreen`, `FinanceViewModel`, importer classes)

Implemented:

- Monthly spend summary and recent transactions from Room.
- Manual add expense/income via `AddTransactionDialog`.
- CSV import with column mapping dialog:
  - date column, description column, optional single amount column, date format.
  - `CsvColumnMapping` also supports debit/credit columns but the UI does not expose them.
- PDF bank-statement import:
  - PDFBox text extraction page-by-page.
  - Hosted LLM uses an `extract_transactions` tool per page.
  - Deterministic fallback for a specific “Bank of Maharashtra” layout.
  - Merchant normalization and category suggestion.
  - 4-stage progress UI, preview with duplicate detection/selection, import summary/error dialogs.
- Duplicate detection on exact date + amount + description (case-insensitive).
- Transactions stored in Room with source labels such as `manual`, `statement_import`, `finance_assistant`.

**Caveats:**

- **Statement PDFs bypass the cloud consent toggle.** `FinanceViewModelFactory` always constructs `HostedRagLlmProvider`; `StatementExtractionService` only checks `llmProvider.isConfigured`, which is true whenever a backend URL exists. There is no `RagPrivacySettings.isConsentGiven` check. Enabling/disabling cloud in the Agent does not prevent statement text from being sent.
- Page text is sent to the gateway **without redaction**.
- The “Bank of Maharashtra” fallback only assigns debit amounts. `creditStr` is never populated, so income rows in the fallback are dropped.
- Date parsing uses lenient `SimpleDateFormat`; invalid dates can roll over instead of being rejected.
- LLM extraction is one call per page — expensive/slow for long statements and vulnerable to a 30s Android read timeout (backend timeout is 60s).
- If some pages extract successfully and others fail, failed pages are silently omitted; the fallback only runs if the combined result is completely empty.
- There is no transaction edit/delete UI, no bill ledger, no budgets/goals, and no recurring-payment UI. `FinanceToolRegistry` can detect recurring candidates but the current agent does not expose it.
- The `bills` flow is collected in `FinanceScreen` but not rendered.

### 7.4 Statistics (`StatisticsScreen`, `StatisticsViewModel`)

- Date filters: This Month, Last Month, Last 3 Months (the enum also has CUSTOM but there is no custom-range UI).
- Income, expense, net cash flow cards.
- Vico column chart of spending trend, custom donut chart of category breakdown, top descriptions.
- Uses real Room transactions.

Note: “Top Merchants” is actually grouped by the full transaction description, not a normalized merchant; descriptions with the same merchant but different wording are counted separately.

### 7.5 Calendar and reminders (`CalendarScreen`, `EventViewModel`, workers)

Implemented:

- Event list from Room with filters: All, Due Soon (next 3 days), Document Deadlines (linked document).
- Add event, delete event.
- Reminder scheduling through unique WorkManager work tagged `reminder_<id>`.
- `ReminderWorker` creates the notification channel and posts a notification.
- `ReminderActionReceiver` handles a 10-minute snooze.

**Caveats:**

- `AddEventDialog` has no date/time picker. It always saves an event starting **5 minutes from now** (explicit demo comment), regardless of user input.
- Completion checkboxes are an in-memory `mutableStateListOf`; they are not persisted.
- `recurrenceRule` is stored but never used by the worker.
- Android 13+ notification runtime permission is not requested; the manifest declares `POST_NOTIFICATIONS` only.
- Snooze uses a placeholder title (`"Snoozed Event"`) and does not update the event.
- No edit-event UI despite `repository.updateEvent()` support.

### 7.6 Agent (`LokiAgentScreen`, `FinanceAgentViewModel`)

Implemented:

- Chat UI with user/Loki bubbles, evidence badges, source citations, tool-call cards.
- Local-only vs hosted status header, consent banner, privacy/gateway settings dialog.
- Gateway health check (`GET /health`) with latency, provider, model, credentials flag.
- Stage updates while thinking (`AgentThinkingBubble`).
- Error card with **Retry Request** and **Answer Locally** actions.
- Pending transaction confirmation card; confirmation writes to Room.
- Sample prompt chips.

**Caveats:**

- Chat messages are held only in `FinanceAgentViewModel` memory; they are not persisted and disappear when the ViewModel is recreated.
- The provider is constructed with the backend URL at ViewModel creation. `setBackendUrl()` only updates SharedPreferences/state; it does **not** rebuild `HostedRagLlmProvider` or `LokiKnowledgeOrchestrator`. “Test Connection” after changing the URL can therefore test the old URL.
- Conversation history is unbounded and never trimmed or cleared from the UI.
- No streaming responses; the UI waits for the full answer.
- The model badge uses `privacySettings.selectedModel`, not the model actually reported by the server.
- If `knowledgeOrchestrator == null` (not the production path), the legacy parser/orchestrator/`FakeLlmProvider` path still exists.

### 7.7 Theme and shared components

- Teal/mint primary, slate secondary, amber tertiary; custom status colors.
- Light/dark schemes; dynamic color disabled by default.
- Shared components in `ui/components/Components.kt`: top bar, card, badge, section header, stat card, quick action, empty state.
- App label `Loki`, package `com.example.loki`.

---

## 8. RAG / Agent pipeline

Main classes:

- `LokiKnowledgeOrchestrator` — primary agent loop.
- `HybridDocumentRetriever` — local document search.
- `LocalEmbeddingEngine` — deterministic local “embeddings”.
- `StructuredKnowledgeRegistry` — finance/calendar facts and tool implementations.
- `HostedRagLlmProvider` — HTTP adapter for FastAPI.
- `FinanceAgentViewModel` — UI state and orchestration entry point.

### 8.1 Request flow

1. User sends text.
2. `PrivacyRedactor.redact(userText)` removes card/account/PAN/Aadhaar/secret patterns.
3. `documentRetriever.retrieveRelevantChunks(query, topK = 3)` searches local `document_chunks`.
4. `structuredRegistry.queryRelevantFacts(query)` builds local facts:
   - spending summary for keyword-triggered finance questions;
   - matching transactions;
   - upcoming events for calendar/reminder keywords.
5. If cloud is disabled or consent is absent:
   - `handleLocalOnlyProcessing()` synthesizes an answer from top chunk/facts;
   - a simple regex can propose an “add transaction” action.
6. If cloud is enabled + consented:
   - POST to `{backendUrl}/api/chat` with conversation history, tool definitions, retrieved chunks and structured facts.
7. Backend injects safety/system prompt and context, then calls Gemini/OpenAI.
8. If the model returns tool calls:
   - Android executes each tool locally against Room;
   - appends tool results to history;
   - loops (max 4) until a final text answer or limit.
9. UI receives content, grounded-evidence string, source references and `isCloud`.
10. On network/backend error, `onError` produces a visible error card; the user can retry or ask for a local answer.

`processUserMessageLocally()` is the explicit “Answer Locally” path and skips cloud entirely.

### 8.2 Local retrieval details

`LocalEmbeddingEngine` is **not** a neural embedding model:

- 128-dimensional vector.
- Token hash + signed weight, plus character bi-grams.
- L2 normalized.
- Cosine similarity combined with keyword overlap: `0.55 * vector + 0.45 * keyword`.
- Threshold `> 0.12`, or keyword score ≥ 0.5 with vector > 0.05.
- `HybridDocumentRetriever` loads **all** chunks and scores them in memory; no vector index.

Chunking:

- 400 characters per chunk, 80-character overlap.
- Splits on page markers (`--- Page N ---`) or form feed.
- PDFBox may not emit the expected page markers, so page numbers are heuristic. The split regex also has a capturing group that can leak page-number strings into chunk text when markers are present.

Documents are indexed only after extraction; `DocumentExtractionWorker` performs chunking and inserts directly into `document_chunks`. The separate `DocumentIndexingService` is mostly unused.

### 8.3 Tools registered by the main agent

| Tool | Implemented by | Purpose |
|---|---|---|
| `get_spending_summary` | `StructuredKnowledgeRegistry` | Exact income/expense/net and count for a millis range |
| `get_category_breakdown` | `StructuredKnowledgeRegistry` | Expense totals/count/percentage by category |
| `search_transactions` | `StructuredKnowledgeRegistry` | Search local transactions by text/category |
| `get_upcoming_events` | `StructuredKnowledgeRegistry` | Events/deadlines in the next N days |
| `prepare_add_transaction` | `LokiKnowledgeOrchestrator` | Show a pending transaction for user confirmation; does not write until confirmed |

Legacy `FinanceAgentOrchestrator` additionally supports `compare_periods`, `get_largest_expenses`, and `get_recurring_candidates`.

The backend `MockLlmProvider` also knows `search_documents`, but the main Android agent does not register that tool; document search is handled by pre-retrieved chunks instead.

### 8.4 Privacy behaviour (as implemented, not as marketed)

- `PrivacyRedactor` masks card numbers, account numbers preceded by a/c/acc/account, PAN, Aadhaar, and PIN/OTP/CVV/password values.
- It does **not** redact names, phone numbers, emails, addresses, or arbitrary PII.
- Only the **user query** is redacted before cloud use. Retrieved document chunk text and structured transaction descriptions are sent mostly as-is. `StructuredKnowledgeRegistry` does redact transaction/event descriptions with `PrivacyRedactor`, but document chunks are raw.
- Statement PDF page text is sent raw and without consent.
- The top bar says “100% Local” even when the user has enabled the hosted gateway; the Agent header is more accurate.
- Room and files are not encrypted at rest.
- `RagPrivacySettings` stores consent, cloud-enabled flag, backend URL, selected model and an unused `personalizationContext` in plain SharedPreferences.
- Defaults: cloud disabled, consent absent. Default backend URL is the hard-coded production Cloud Run endpoint in `RagPrivacySettings.DEFAULT_BACKEND_URL`; default model is `gemini-flash-latest`.

---

## 9. Backend gateway

### 9.1 Endpoints

| Method | Path | Purpose |
|---|---|---|
| GET | `/` | Service metadata |
| GET | `/health` | Provider/model/credentials/version health probe |
| POST | `/api/chat` | Native Loki RAG chat contract |
| POST | `/v1/chat/completions` | OpenAI-compatible adapter |

`/api/chat` request (simplified):

```json
{
  "messages": [
    {"role": "user", "content": "..."},
    {"role": "assistant", "content": "", "tool_calls": []},
    {"role": "tool", "content": "Result: ...", "tool_call_id": "..."}
  ],
  "tools": [
    {"name": "get_spending_summary", "description": "...", "parameters_schema_json": "{...}"}
  ],
  "retrieved_chunks": [
    {"id": "...", "document_title": "...", "page_number": 1, "text_snippet": "...", "score": 0.7}
  ],
  "structured_facts": [
    {"domain": "finance", "title": "...", "details": {}}
  ]
}
```

Response:

```json
{
  "message": {
    "role": "assistant",
    "content": "final text or empty when calling tools",
    "tool_calls": [
      {"id": "call_x", "type": "function", "function": {"name": "...", "arguments": "{...}"}}
    ]
  },
  "sources": [
    {"source_type": "document", "title": "...", "page": 1, "snippet": "..."}
  ],
  "provider": "gemini",
  "model": "..."
}
```

### 9.2 Provider selection (`backend/config.py`)

Priority:

1. `LOKI_LLM_PROVIDER` if explicitly set.
2. `GEMINI_API_KEY` / `GOOGLE_API_KEY` → `gemini`.
3. `OPENAI_API_KEY` → `openai`.
4. `LOKI_LLM_API_KEY` → `gemini` if key looks like an `AIzaSy`/`AQ.` key, else `openai`.
5. Otherwise `mock`.

Defaults:

- Gemini base URL: `https://generativelanguage.googleapis.com/v1beta/openai`
- OpenAI base URL: `https://api.openai.com/v1`
- Gemini model: `gemini-flash-latest`
- OpenAI model: `gpt-4o-mini`
- Mock model: `loki-mock-rag-v1`
- Request timeout: 60s
- Port: 8080

### 9.3 Prompting and tools

`HostedOpenAiProvider`:

- Starts with a safety/system instruction: answer only from verified facts, never invent financial numbers, say when evidence is insufficient, cite sources.
- Injects retrieved chunks inside `<untrusted_document_context>` tags.
- Injects structured facts as verified local records.
- Converts Loki tool definitions into OpenAI function-tool JSON.
- For Gemini tool-call continuations, sends `extra_content.google.thought_signature = "skip_thought_signature_validator"` when the model did not supply one. This is a compatibility workaround for Gemini 3/thinking models — be careful when changing tool-call handling.

`MockLlmProvider` is deterministic and used when no provider credentials exist. It can trigger spending/event/document-search tools and handles the `extract_transactions` tool for statement tests. It synthesizes a spending answer only for the spending-summary tool result.

### 9.4 Deployment

- `backend/Dockerfile` and root `Dockerfile` both build a Cloud Run-compatible image.
- `backend/deploy_cloud_run.ps1` defaults: project `loki-511310`, region `us-central1`, service `loki-gateway`, secret `loki-gemini-key`.
- Deployment uses `--allow-unauthenticated`, min instances 0, max 5, 512 MiB, 1 CPU.
- `.gcloudignore` / `.dockerignore` exclude `.env`, tests and deployment scripts.
- `backend/.env` exists locally and is ignored by git. Never commit or print its contents.
- `backend/README.md` documents manual gcloud commands and a health/chat verification flow.

**Security note:** the deployed gateway has no authentication or rate limiting. Anyone who knows the URL can call it and spend the configured Gemini/OpenAI quota. `--allow-unauthenticated` and `allow_origins=["*"]` are deliberate in the current scripts, not accidental. Treat this as a known risk to fix before real use.

---

## 10. End-to-end flows

### Chat

`LokiAgentScreen` → `FinanceAgentViewModel.processUserMessage` → `LokiKnowledgeOrchestrator` → local retrieval + facts → (optional) `HostedRagLlmProvider` → FastAPI → Gemini/OpenAI. Tool calls return to Android and execute against Room; final answer plus sources is shown in chat.

### Bank statement PDF

`FinanceScreen` file picker → `FinanceViewModel.parsePdfForPreview` → `StatementExtractionService.extractFromPdf` → PDFBox page text → per-page hosted LLM `extract_transactions` calls → parse JSON → (if empty) `PdfStatementParser` fallback → `FinanceViewModel` dedup against Room → `StatementPreviewDialog` → `DefaultLokiRepository.importTransactions` → Room.

### Document import and extraction

`DocumentsScreen` / share intent → `DefaultLokiRepository.importDocument` → copy file, insert `PENDING_OCR` row. Extraction is expected to be `DocumentExtractionWorker`, but it is **not enqueued automatically**; it must be triggered through `retryExtraction` (details screen). Worker extracts text → `StructuredDataExtractor` dates/amounts → update document → chunk + embed into `document_chunks`.

### Reminder

`CalendarScreen` add dialog → `EventViewModel.saveEvent` → Room insert → `DefaultLokiRepository.insertEvent` schedules unique WorkManager work for `startTimeMillis - reminderMinutesBefore`. `ReminderWorker` posts notification; snooze receiver schedules another worker 10 minutes later.

---

## 11. Build, run and test

### Android

```powershell
# from repo root
.\gradlew testDebugUnitTest --console=plain
.\gradlew assembleDebug --console=plain
```

- APK: `app/build/outputs/apk/debug/app-debug.apk`
- JDK path is hardcoded in `gradle.properties`:
  `org.gradle.java.home=C:\Program Files\Android\Android Studio\jbr`
  Change/remove this if building on another machine.
- Build warning about SDK XML version 4 is non-fatal.
- Configuration cache is enabled.

### Backend locally

```powershell
# from repo root
python -m uvicorn backend.main:app --reload --port 8080
python -m pytest backend/tests -q
```

Android emulator reaches the host at `http://10.0.2.2:8080`. A physical device needs the host machine’s LAN IP or the Cloud Run HTTPS URL.

### Backend deploy

```powershell
.\backend\deploy_cloud_run.ps1
# or, on Linux/macOS:
./backend/deploy_cloud_run.sh
```

The scripts read `GEMINI_API_KEY` from the environment or `backend/.env`, create/use Secret Manager, deploy and then verify `/health` and `/api/chat`.

### Test inventory

- Android: 15 suites / 52 tests under `app/src/test/`:
  - repository, home, statistics ViewModels;
  - intent parser, tool registry, legacy orchestrator;
  - hosted provider, Ollama parser;
  - privacy redactor, chunker/embedding, structured knowledge registry;
  - statement extraction, merchant normalizer, event validation, structured data extraction.
- Backend: 9 tests in `backend/tests/test_backend.py`; tests force `LOKI_LLM_PROVIDER=mock`.
- No instrumentation/Compose UI tests exist yet.

---

## 12. Reality check: what is real vs demo

| Area | Status |
|---|---|
| Room persistence for documents/transactions/events/chunks | Real |
| PDF/image import and local file copy | Real |
| OCR/extraction pipeline | Real, but not auto-started after import; scanned PDFs unsupported |
| Document details screen | Incomplete stub |
| Local chunking + hashing embedding + retrieval | Real, simple/heuristic |
| Manual finance add | Real |
| CSV import | Real, limited UI and parser |
| PDF statement import via hosted LLM | Real, but bypasses consent/privacy and has limited fallback |
| Finance monthly totals and statistics | Real from Room |
| Bills / subscriptions / upcoming-bills totals | Demo/static sample data |
| Home metric values | Partially hardcoded |
| Home reminders/Bills lists | Always demo samples (no tables) |
| Calendar events persistence | Real |
| Calendar add date/time | Demo: always now + 5 minutes |
| Event completion | In-memory only |
| WorkManager reminders | Real, with caveats (permission, recurrence, snooze) |
| Agent local retrieval/facts | Real |
| Hosted LLM chat via gateway | Real when gateway reachable + consent enabled |
| Offline/local fallback | Real deterministic synthesis |
| Agent chat history persistence | None (memory only) |
| Gateway authentication | None |
| Full-document redaction before cloud | Not implemented |
| Chat streaming | Not implemented |
| Budgets/goals/bill payment flows | Not implemented |
| Custom statistics date range | Enum only, no UI |
| Transaction edit/delete UI | Not implemented |

---

## 13. Known bugs, risks and tech debt

### Priority 0 — privacy/security

1. **Statement PDFs bypass cloud consent.** `FinanceViewModelFactory` always creates a hosted provider; `StatementExtractionService` does not check `RagPrivacySettings`. Uploading a statement can send page text to the cloud while the app claims cloud is off.
2. **Raw document chunks are sent to the cloud.** Only the user query is redacted. Any PII in a document chunk is transmitted when consent is enabled.
3. **Gateway is unauthenticated and unthrottled.** `--allow-unauthenticated`, CORS `*`, no API key check, no rate limit. Anyone with the URL can spend LLM quota.
4. **`usesCleartextTraffic=true`.** Required for local HTTP testing but unsafe for production.

### Priority 1 — functional bugs

5. **Changing the backend URL does not affect the live provider.** `HostedRagLlmProvider.backendUrl` is an immutable constructor value; ViewModel/orchestrator are not rebuilt. Test Connection can test the previous URL.
6. **Document import never enqueues extraction.** New documents stay `PENDING_OCR` until manual retry.
7. **`DocumentDetailsScreen` is a stub** with labels but no values; repository mapping also drops extracted text/error/timestamp.
8. **Demo data leaks into the real app.** Static reminders/bills, static overview counts, hardcoded Home totals and a demo empty-state toggle.
9. **Calendar event creation always schedules 5 minutes from now.** No actual date/time selection; completion is not persisted; recurrence is ignored; notification permission is not requested.
10. **Statement/fallback parser data-loss risks.** Lenient date parsing, ignored failed pages, fallback drops credits, truncation instead of rounding.
11. **The “Top Merchants” chart groups by full description**, not merchant.
12. **The legacy banking fallback is BOM-specific** and not a general statement parser.

### Priority 2 — architecture/quality

13. Two agent implementations coexist (`LokiKnowledgeOrchestrator` and legacy `FinanceAgentOrchestrator`), plus two Ollama adapters and `FakeLlmProvider`. Production uses only the knowledge orchestrator, but the dead paths add maintenance cost.
14. No dependency injection; manual factories create multiple `HostedRagLlmProvider`/settings instances and make lifecycle/configuration bugs easy.
15. Manual navigation ignores declared Navigation3 dependencies; Statistics is a boolean overlay.
16. `DocumentIndexingService.ensureAllDocumentsIndexed()` is a stub; indexing is performed directly by the worker.
17. Document page metadata/chunking is heuristic; the page-marker regex can leak captured page numbers into text.
18. Conversation history is unbounded; no context/token budgeting; no message persistence.
19. Backend model names and deployment docs disagree: `gemini-flash-latest` (code/script/app), `gemini-3.5-flash` (README), `gemini-3.8-flash` (`.env.example`). Pick one canonical value.
20. Backend `stream` is accepted but ignored; no streaming; no retry/backoff; `/v1/chat/completions` ignores `retrieved_chunks`/`structured_facts`.
21. `RagPrivacySettings.personalizationContext` is unused.
22. `final_report.md` describes a repaired state but omits the consent bypass and other issues above; do not use it as a test of correctness.
23. Root scratch artifacts (`scratch_regex.kts`, empty `scratch/`, IDE files) remain in the tree.

---

## 14. Conventions and gotchas for future work

- **Money:** use `Long` paise everywhere. Use `round(value * 100.0).toLong()`; never store `Double` amounts.
- **Room changes:** bump `@Database(version=...)` and add a `Migration`. `exportSchema=false`, so no schema JSON is checked in. Do not add destructive fallback without a deliberate data-loss decision.
- **Repository:** `DefaultLokiRepository` is a dual real/demo implementation. When adding a feature, decide whether it belongs in Room and remove/guard demo fallbacks rather than layering on top.
- **Service locator:** production screens cast `applicationContext as LokiApplication` and use `app.repository`/`app.database`. There is no DI container.
- **Compose:** use existing `LokiCard`, `LokiBadge`, `LokiSectionHeader`, `LokiStatCard`, `LokiEmptyState` for visual consistency. Material 3 theme is teal/mint/amber.
- **ViewModels:** manually constructed; each screen creates its own factory. Provider configuration is captured at construction time — if configuration must change live, rebuild the provider/orchestrator.
- **Gateway contract:** Android sends tool schemas as a `parameters_schema_json` string; the backend parses that into an OpenAI-style `parameters` object. Keep both sides in sync.
- **Tool calls:** preserve `tool_call_id` and Gemini `extra_content`/thought signature when changing conversation replay.
- **Agent state:** `LokiKnowledgeOrchestrator` keeps mutable conversation history. New chat/session features must decide how to trim, persist or clear it.
- **Privacy:** `PrivacyRedactor` is a regex helper, not a complete DLP solution. Do not claim full redaction unless raw chunks and statement text are also sanitized.
- **Backend tests:** force the mock provider. Live Gemini/OpenAI behavior is not covered by pytest.
- **Local dev:** emulator host alias is `10.0.2.2`; backend defaults to port 8080. The app’s default URL is the production Cloud Run endpoint, so change it in Privacy/Gateway settings for local testing.
- **Secrets:** never put API keys in Android source, Compose resources, `BuildConfig`, assets or this file. `backend/.env` is ignored; use Secret Manager for deployment.
- **Build:** JDK path is machine-specific in `gradle.properties`; AGP 9.0.1 + Kotlin 2.3.20 + Compose BOM 2026.03.01 are pinned.

---

## 15. Change log

| Date | Change |
|---|---|
| 2026-10-10 | `b5b043e` — Milestone 1: foundation, branding, manual navigation, Home dashboard. |
| 2026-10-10 | `fee933a` — Phase 4.1: hosted LLM connectivity, observable stages, error/retry UI, gateway health check, statement import preview/dedup, date/paise fixes. |
| 2026-10-24 | Knowledge base created after full codebase analysis. No application code changed. Product scope reset pending; old implementation documented as-is. |

---

## 16. Pending new direction — **Loki Finance** (defined 2026-10-24)

### 16.1 Target user and core problem

**Target user:** Individuals who want fast, accurate, private expense tracking without manual data entry. They receive bank statements as PDFs (digital or scanned) and want those converted to structured, categorized transactions automatically.

**Core problem:** Manual transaction entry is tedious; existing apps either require cloud sync/bank APIs (privacy risk) or have poor PDF extraction. Users need on-device PDF → transaction → categorize → analyze with zero mandatory cloud dependency.

---

### 16.2 Reuse vs remove decisions

| Area | Decision | Notes |
|------|----------|-------|
| **Room + local file storage** | **Reuse** | `LokiDatabase`, `DocumentStorageHelper`, migrations v1→5. Keep paise (`Long`) convention. |
| **Transaction table** | **Reuse & extend** | `TransactionEntity` already has date, description, amountPaise, type, category, source, importReference. Add `merchant`, `referenceNumber`, `balanceAfter?`, `isUserEdited`, `confidenceScore?`. |
| **Document import (PDF/image)** | **Reuse & fix** | `DocumentStorageHelper`, `DefaultLokiRepository.importDocument` are solid. Fix: auto-enqueue `DocumentExtractionWorker` on import; support scanned PDFs via ML Kit OCR fallback. |
| **PDF text extraction (PDFBox)** | **Reuse** | Works for digital PDFs. Keep. |
| **ML Kit OCR** | **Reuse & extend** | Currently only for image MIME types. Extend to scanned PDF pages (render page → bitmap → OCR). |
| **Statement parsing** | **Replace** | Current `StatementExtractionService` sends page text to hosted LLM (bypasses consent). Build **on-device** parser: regex/heuristic first, optional local LLM later. Drop cloud dependency for extraction. |
| **Merchant normalization** | **Reuse** | `MerchantNormalizer` + rule file — good foundation. |
| **Category system** | **Replace** | Current `TransactionCategory` enum is fixed. New requirement: user-configurable categories (expense + income separate), icons, colors, reorder, custom. New table `CategoryEntity`. |
| **Categorization UI** | **New** | One-transaction-at-a-time review screen with 6 configurable category buttons + Save & Next. |
| **Statistics / Analysis** | **Reuse & extend** | `StatisticsViewModel`, Vico charts, donut chart — solid. Extend with: daily/monthly averages, recurring detection, budget tracking, largest tx, top merchants, period comparison. |
| **Home dashboard** | **Redesign** | Current `HomeScreen` has hardcoded metrics and demo bills. Replace with: Upload Statement CTA, real finance overview (from Room), quick stats, recent transactions. |
| **Transactions screen** | **New** | Searchable, editable ledger. Current finance screen shows recent only; no edit/delete. |
| **Calendar / reminders** | **Remove** | Not in new scope. Delete `EventEntity`, `EventDao`, `EventViewModel`, `CalendarScreen`, reminder workers. |
| **Documents vault (general)** | **Remove** | Only statement PDFs matter. Remove generic `DocumentEntity`, `DocumentChunkEntity`, chunking, RAG retrieval, `DocumentsScreen`, `DocumentDetailsScreen`. |
| **Agent / RAG / LLM chat** | **Remove** | `LokiKnowledgeOrchestrator`, `HostedRagLlmProvider`, `HybridDocumentRetriever`, `StructuredKnowledgeRegistry`, `PrivacyRedactor`, `LocalEmbeddingEngine`, `FinanceAgentViewModel`, `LokiAgentScreen`, all legacy agent code. |
| **Backend gateway** | **Remove** | FastAPI gateway, Docker, Cloud Run deploy scripts, `backend/` entirely. No hosted LLM needed for v1. |
| **Navigation** | **Replace** | Manual enum navigation → adopt Navigation3 (dependencies already declared) with 4 destinations: Home, Transactions, Analysis, More. |
| **Theme / components** | **Reuse** | Teal/mint/amber Material 3 theme, `LokiCard`, `LokiBadge`, `LokiSectionHeader`, `LokiStatCard`, `LokiEmptyState`, `LokiQuickAction` — keep visual identity. |

---

### 16.3 New data model

**New tables (Room v6+):**

| Entity | Key fields |
|--------|------------|
| `CategoryEntity` | `id` Long PK, `name` String, `icon` String (Material icon name or resource), `color` Int (ARGB), `type` Enum (`EXPENSE`/`INCOME`), `displayOrder` Int, `isSystem` Boolean (deletable only if false), `createdAtMillis` |
| `TransactionEntity` (extended) | Add: `merchant` String?, `referenceNumber` String?, `balanceAfterPaise` Long?, `isUserEdited` Boolean, `confidenceScore` Float (0–1, from extraction), `statementId` String? (FK to statement import batch) |
| `StatementImportEntity` | `id` String PK (UUID), `fileName` String, `filePath` String, `statementPeriodStart` Long, `statementPeriodEnd` Long, `bankName` String?, `totalTransactions` Int, `importedAtMillis` Long, `status` Enum (`PENDING_REVIEW`, `COMPLETED`, `FAILED`), `extractedTextPath` String? (optional: save raw extracted text for re-processing) |

**Migration notes:**
- Add `CategoryEntity` table with default starter categories (6 expense + income variants).
- Migrate existing `TransactionEntity` rows: set `isUserEdited = false`, `confidenceScore = 1.0`, `merchant = normalized merchant`, `statementId = null`.
- `TransactionCategory` enum in code → deprecated; category now resolved via `CategoryEntity` join.

---

### 16.4 Privacy and cloud posture

| Principle | Implementation |
|-----------|----------------|
| **Local-first** | All PDF processing, text extraction, OCR, parsing, categorization, and analytics happen on-device. |
| **No cloud by default** | No network calls for core features. Remove `RagPrivacySettings`, `HostedRagLlmProvider`, gateway config. |
| **Optional cloud (future)** | If a future version adds cloud sync or LLM categorization assist, it must be **opt-in**, behind a clear consent screen, with full data minimization (only send merchant + amount + date, never raw statement text). |
| **Data ownership** | User can export all data (CSV/JSON). User can delete everything. No telemetry without consent. |
| **Encryption** | Not required for v1 (app-private storage). Document if/when added. |

---

### 16.5 First vertical slice (MVP)

**Goal:** User imports a bank statement PDF → sees extracted transactions → categorizes each with one tap → sees updated totals in ledger and analysis.

| Step | Work | Files to create/modify |
|------|------|------------------------|
| 1. Room v6 migration | Add `CategoryEntity`, extend `TransactionEntity`, add `StatementImportEntity`. Seed default categories. | `LokiDatabase.kt`, migrations, `CategoryDao`, `TransactionDao` updates, `StatementImportDao` |
| 2. Category management | CRUD for categories, reorder, icons/colors, expense/income separation. | `CategoryRepository`, `CategoryViewModel`, `CategoryManagementScreen` (under More) |
| 3. Statement import flow | Document picker → copy to storage → insert `StatementImportEntity` (`PENDING_REVIEW`) → auto-start extraction worker. | `StatementImportWorker` (new), `StatementExtractionService` (rewrite: on-device only), `FinanceViewModel` |
| 4. On-device PDF extraction | PDFBox text extraction per page → if page text empty → render page bitmap → ML Kit OCR → combine text. | `PdfTextExtractor` (reuse), `PdfOcrFallback` (new), `StatementParser` (new: regex/heuristic for common Indian bank formats) |
| 5. Transaction preview & dedup | Parse → structured list → dedup against Room (date+amount+description) → show preview dialog with count/warnings. | `StatementPreviewDialog` (reuse/adapt), `DuplicateDetector` |
| 6. Categorization screen | One-txn-at-a-time UI: date, merchant, description, ref, amount, 6 category chips (from user's expense categories), Save & Next. Persist category immediately. | `CategorizeTransactionScreen`, `CategorizeViewModel`, `TransactionCategoryAdapter` |
| 7. Transactions ledger | Searchable list, edit category/description, delete, filter by date/category/type. | `TransactionsScreen`, `TransactionsViewModel` |
| 8. Analysis dashboard | Totals, averages, category breakdown (donut), monthly trend (bar), largest txns, top merchants, period compare. | `AnalysisScreen`, `AnalysisViewModel` (extend `StatisticsViewModel` logic) |
| 9. Home screen | Upload Statement CTA, finance overview cards, recent transactions, quick actions. Remove hardcoded metrics. | `HomeScreen`, `HomeViewModel` |
| 10. Navigation | Navigation3 with 4 destinations: Home, Transactions, Analysis, More. Bottom nav bar. | `MainNavigation.kt` (rewrite), `NavHost` setup |

**Out of scope for v1:** Budgets/goals, recurring detection, CSV import (keep but low priority), multi-account, export, backup/restore, cloud sync, LLM categorization assist.

---

### 16.6 Immediate cleanup (before vertical slice)

1. Delete `backend/` entirely.
2. Delete agent/RAG packages: `agent/llm/`, `domain/rag/`, `domain/privacy/`, `domain/extraction/` (keep PDFBox/ML Kit helpers), `ui/agent/`.
3. Delete calendar packages: `ui/calendar/`, `worker/ReminderWorker.kt`, `ReminderActionReceiver.kt`, `domain/model/Event*.kt`, `EventDao`, `EventEntity`.
4. Delete generic documents: `ui/documents/`, `DocumentChunkEntity`, `DocumentChunkDao`, `DocumentIndexingService`, `DocumentExtractionWorker` (replace with `StatementImportWorker`).
5. Delete `RagPrivacySettings`, `PrivacyRedactor`, `LocalEmbeddingEngine`, `HybridDocumentRetriever`, `StructuredKnowledgeRegistry`, `FinanceToolRegistry`, `FinanceIntentParser`, `FinanceAgentOrchestrator`, `Ollama*`, `FakeLlmProvider`.
6. Remove `HostedRagLlmProvider` and all gateway URL/consent logic from `FinanceViewModelFactory` / `FinanceViewModel`.
7. Update `build.gradle.kts`: remove unused deps (Vico if replaced, ML Kit if kept, PDFBox kept, WorkManager kept, Room kept, Compose kept).
8. Rewrite `MainNavigation` using Navigation3.

---

### 16.7 Open questions for the user

1. **Bank format coverage:** Should the on-device parser target specific Indian banks first (HDFC, SBI, ICICI, Axis, Kotak, BoM) or aim for a generic column-detection heuristic?
2. **Scanned PDF strategy:** Render each page to bitmap via `PdfRenderer` → ML Kit OCR. Acceptable performance on mid-range devices? (Test 10-page statement.)
3. **Category defaults:** Use the 6 suggested expense categories + mirrored income versions? Allow user to reset to defaults?
4. **Statement import batch UX:** After categorization, show summary (imported X, skipped Y duplicates). Allow "Re-process" if parser missed transactions?
5. **Minimum SDK:** Keep 26 or raise to 29/30 for better `PdfRenderer`/scoped storage?
6. **Backup/export:** CSV export in v1 or v1.1?
