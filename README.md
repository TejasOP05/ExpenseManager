# Loki Finance 🪙

> **Fast, 100% on-device, private personal finance manager and bank statement extractor for Android.**

<p align="center">
  <a href="https://github.com/TejasOP05/ExpenseManager/releases/latest/download/Loki-Finance-v1.0.0.apk">
    <img src="https://img.shields.io/badge/Download%20APK-Direct%20Install-2ea44f?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" />
  </a>
</p>

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-blue.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20%7C%20Material%203-blueviolet.svg)](https://developer.android.com/jetpack/compose)
[![Privacy](https://img.shields.io/badge/Privacy-100%25%20On--Device-success.svg)](#privacy--security)
[![License](https://img.shields.io/badge/License-MIT-orange.svg)](LICENSE)

Loki Finance automates the tedious parts of managing personal finances. Simply import your digital PDF bank statement, and Loki automatically extracts all transactions, reconciles the balances, cleans up messy UPI payee names, and lets you categorize each transaction with one tap—all entirely offline on your device.

---

## 📸 Key Features

### 📄 Native PDF Bank Statement Extraction
- **100% Offline & Fast:** Uses native text extraction (PDFBox-Android) without sending sensitive statements to external servers or cloud APIs.
- **Multi-line Reconstruction:** Accurately stitches transaction particulars that wrap across multiple lines in statement tables.
- **Arithmetic Balance Reconciliation:** Verifies that $\text{Opening Balance} + \text{Total Credits} - \text{Total Debits} = \text{Closing Balance}$ and matches total transaction counts.
- **Automatic Duplicate Detection:** Prevents importing the same transaction twice based on date, reference number, amount, and description.

### ⚡ Intelligent UPI Payee Cleaning
- Automatically detects and removes cryptic UPI transaction prefixes:
  - `UPI 309534979947/AIRP/GUJARAT METRO RAIL` $\rightarrow$ **`GUJARAT METRO RAIL`**
  - `UPI/DR/SWIGGY FOOD ORDER` $\rightarrow$ **`SWIGGY FOOD ORDER`**
  - `UPI-309534979947/AIRP/FLIPKART INDIA/UPI` $\rightarrow$ **`FLIPKART INDIA`**
- Preserves the 12-digit UPI reference number (RRN) in a separate `referenceNumber` field for bookkeeping.

### 🎯 Interactive 1-by-1 Categorization
- Review transactions one at a time on focused cards showing date, clean merchant name, reference pill, amount, and running balance.
- 1-tap categorization buttons with custom colors and icons.
- **Instant Custom Categories:** Type any purpose (e.g. *"Metro Commute"*, *"Freelance Project"*) to instantly create and assign a new category.

### 📊 Comprehensive Financial Analytics
- **Interactive Month Slider:**
  - Swipe **right-to-left** to go to the **next month**.
  - Swipe **left-to-right** to go to the **previous month**.
  - Tap the header anytime to switch to **All-Time Analysis**.
- **Real Calendar-Date Baseline:** Current month is always determined using real system time, with previous statement months accessible via horizontal chips.
- **Cash Flow Ratio:** Visual dual progress bar comparing Income vs Expense surplus or deficit.
- **Weekly Spending Patterns:** Breakdown of spending by day of the week (Mon–Sun) with peak spending day highlights.
- **Velocity & Health Insights:** Savings rate percentage, daily average spend, and average transaction amount.
- **Top Payees & Merchants:** Automatically ranked payees using clean merchant names.
- **Largest Transactions:** Quick view of the top debit transactions.

### 🔒 100% On-Device Privacy
- **Zero Cloud Storage:** Your account numbers, balances, payees, and transactions never leave your phone.
- **Zero Telemetry:** No user tracking or behavioral analytics.
- **Data Reset Tools:** Easily reset categories to default or permanently wipe all transactions anytime from Settings.

---

## 🛠️ Architecture & Tech Stack

Loki is built following modern Android Architecture Components and Clean Architecture principles:

```mermaid
flowchart TD
    subgraph UI ["UI Layer (Jetpack Compose + Material 3)"]
        HomeScreen["HomeScreen"]
        TransactionsScreen["TransactionsScreen"]
        StatementImportScreen["StatementImportScreen"]
        AnalysisScreen["AnalysisScreen"]
        SettingsScreen["SettingsScreen"]
    end

    subgraph ViewModel ["State & Presentation Layer"]
        HomeViewModel["HomeViewModel"]
        FinanceViewModel["FinanceViewModel"]
        TransactionsViewModel["TransactionsViewModel"]
        AnalysisViewModel["AnalysisViewModel"]
    end

    subgraph Domain ["Domain / Engine Layer"]
        BOMParser["BankOfMaharashtraParser"]
        Normalizer["MerchantNormalizer (cleanUpiText)"]
        Models["Transaction, Category, StatementImport"]
    end

    subgraph Data ["Data Layer (Room Database v6)"]
        Repo["DefaultLokiRepository"]
        RoomDB[("LokiDatabase (SQLite)")]
        CategoryDao["CategoryDao"]
        TxDao["TransactionDao"]
        ImportDao["StatementImportDao"]
    end

    UI --> ViewModel
    ViewModel --> Domain
    ViewModel --> Repo
    Repo --> CategoryDao & TxDao & ImportDao
    CategoryDao & TxDao & ImportDao --> RoomDB
    BOMParser --> Normalizer
```

- **UI:** Jetpack Compose, Material 3, Compose Navigation.
- **Database:** Room SQLite (Database v6) with integer paise (`Long`) financial precision to eliminate floating-point rounding errors.
- **Asynchronous Execution:** Kotlin Coroutines & reactive `StateFlow` / `Flow`.
- **Document Processing:** PDFBox-Android (v2.0.27.0).
- **Architecture:** MVVM + Single Source of Truth Repository Pattern.

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio:** Ladybug (2024.2.1+) or Koala / Hedgehog
- **JDK:** Version 17 (recommended: Android Studio embedded JBR)
- **Android SDK:** Compile & Target SDK 36, Min SDK 26 (Android 8.0 Oreo+)

### Build & Run from Command Line

1. **Clone the repository:**
   ```bash
   git clone https://github.com/<your-username>/Loki.git
   cd Loki
   ```

2. **Run Unit Tests:**
   ```powershell
   # Windows PowerShell
   .\gradlew testDebugUnitTest

   # macOS / Linux
   ./gradlew testDebugUnitTest
   ```

3. **Assemble Debug APK:**
   ```powershell
   # Windows PowerShell
   .\gradlew assembleDebug

   # macOS / Linux
   ./gradlew assembleDebug
   ```
   The compiled APK will be generated at:
   `app/build/outputs/apk/debug/app-debug.apk`

4. **Install on Device / Emulator:**
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

---

## 🧭 How to Push to GitHub

To commit and publish this project to your GitHub repository:

1. **Check status and stage all files:**
   ```bash
   git status
   git add .
   ```

2. **Create your commit:**
   ```bash
   git commit -m "Initial release of Loki Finance: on-device statement parser, 1-by-1 categorization, swipeable analysis, and settings"
   ```

3. **Rename branch to `main` (if needed):**
   ```bash
   git branch -M main
   ```

4. **Add your GitHub remote repository (replace with your repo URL):**
   ```bash
   git remote add origin https://github.com/<your-username>/Loki.git
   # If origin already exists, update it:
   # git remote set-url origin https://github.com/<your-username>/Loki.git
   ```

5. **Push to GitHub:**
   ```bash
   git push -u origin main
   ```

---

## 🔒 Privacy & Security

Bank statements contain confidential personal and financial data. Loki Finance was engineered from day one under these principles:
- **No Cloud Backend:** No external servers, no cloud databases.
- **Local SQLite Storage:** Stored directly in your phone's sandbox directory (`/data/data/com.example.loki/databases/`).
- **Data Ownership:** You can wipe your data anytime directly from the Settings screen.

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
