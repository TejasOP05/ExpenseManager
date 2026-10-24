package com.example.loki.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@androidx.room.TypeConverters(Converters::class)
@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        StatementImportEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class LokiDatabase : RoomDatabase() {

    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun statementImportDao(): StatementImportDao

    companion object {
        @Volatile
        private var INSTANCE: LokiDatabase? = null

        fun seedDefaultCategories(db: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()
            fun insertCategory(id: Long, name: String, color: Int, icon: String, type: String, displayOrder: Int) {
                db.execSQL("""
                    INSERT OR IGNORE INTO categories (id, name, color, icon, type, displayOrder, isSystem, createdAtMillis)
                    VALUES ($id, '$name', $color, '$icon', '$type', $displayOrder, 1, $now)
                """.trimIndent())
            }

            insertCategory(1L, "Food & Dining", 0xFF26A69A.toInt(), "restaurant", "EXPENSE", 1)
            insertCategory(2L, "Shopping", 0xFF7E57C2.toInt(), "shopping_cart", "EXPENSE", 2)
            insertCategory(7L, "Groceries", 0xFF66BB6A.toInt(), "shopping_cart", "EXPENSE", 3)
            insertCategory(3L, "Transport", 0xFFEF6C00.toInt(), "directions_car", "EXPENSE", 4)
            insertCategory(4L, "Bills & Utilities", 0xFFEC407A.toInt(), "receipt_long", "EXPENSE", 5)
            insertCategory(8L, "Entertainment", 0xFFAB47BC.toInt(), "star", "EXPENSE", 6)
            insertCategory(5L, "Health", 0xFF42A5F5.toInt(), "local_hospital", "EXPENSE", 7)
            insertCategory(6L, "Unknown", 0xFF9E9E9E.toInt(), "category", "EXPENSE", 8)

            insertCategory(101L, "Salary", 0xFF26A69A.toInt(), "account_balance", "INCOME", 1)
            insertCategory(102L, "Freelance", 0xFF7E57C2.toInt(), "laptop", "INCOME", 2)
            insertCategory(103L, "Investments", 0xFFEF6C00.toInt(), "trending_up", "INCOME", 3)
            insertCategory(107L, "Rental Income", 0xFF66BB6A.toInt(), "savings", "INCOME", 4)
            insertCategory(104L, "Gifts", 0xFFEC407A.toInt(), "card_giftcard", "INCOME", 5)
            insertCategory(105L, "Refunds", 0xFF42A5F5.toInt(), "assignment_return", "INCOME", 6)
            insertCategory(108L, "Cashback & Rewards", 0xFFAB47BC.toInt(), "card_giftcard", "INCOME", 7)
            insertCategory(106L, "Unknown", 0xFF9E9E9E.toInt(), "category", "INCOME", 8)
        }

        private fun recreateTransactionsTable(db: SupportSQLiteDatabase) {
            // 1. Create categories table if it doesn't exist
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `categories` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `color` INTEGER NOT NULL,
                    `icon` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `displayOrder` INTEGER NOT NULL,
                    `isSystem` INTEGER NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL
                )
            """.trimIndent())

            // 2. Ensure default categories exist (so FK references are valid)
            seedDefaultCategories(db)

            // 3. Create statement_imports table if it doesn't exist
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `statement_imports` (
                    `id` TEXT NOT NULL,
                    `fileName` TEXT NOT NULL,
                    `filePath` TEXT NOT NULL,
                    `statementPeriodStart` INTEGER NOT NULL,
                    `statementPeriodEnd` INTEGER NOT NULL,
                    `bankName` TEXT,
                    `totalTransactions` INTEGER NOT NULL,
                    `importedAtMillis` INTEGER NOT NULL,
                    `status` TEXT NOT NULL,
                    `extractedTextPath` TEXT,
                    PRIMARY KEY(`id`)
                )
            """.trimIndent())

            // 4. Create new transactions table with the exact schema matching TransactionEntity
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `transactions_new` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `dateMillis` INTEGER NOT NULL,
                    `description` TEXT NOT NULL,
                    `amountPaise` INTEGER NOT NULL,
                    `type` TEXT NOT NULL,
                    `categoryId` INTEGER NOT NULL,
                    `merchant` TEXT,
                    `referenceNumber` TEXT,
                    `balanceAfterPaise` INTEGER,
                    `accountLabel` TEXT,
                    `source` TEXT NOT NULL,
                    `importReference` TEXT,
                    `statementId` TEXT,
                    `isUserEdited` INTEGER NOT NULL,
                    `confidenceScore` REAL NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL,
                    FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                )
            """.trimIndent())

            // 5. Inspect existing transactions table columns to migrate data safely
            try {
                val cursor = db.query("PRAGMA table_info(transactions)")
                val columns = mutableSetOf<String>()
                while (cursor.moveToNext()) {
                    val colNameIndex = cursor.getColumnIndex("name")
                    if (colNameIndex != -1) {
                        columns.add(cursor.getString(colNameIndex))
                    }
                }
                cursor.close()

                if (columns.isNotEmpty()) {
                    val hasCategory = columns.contains("category")
                    val hasCategoryId = columns.contains("categoryId")
                    val hasMerchant = columns.contains("merchant")
                    val hasReferenceNumber = columns.contains("referenceNumber")
                    val hasBalanceAfterPaise = columns.contains("balanceAfterPaise")
                    val hasStatementId = columns.contains("statementId")
                    val hasIsUserEdited = columns.contains("isUserEdited")
                    val hasConfidenceScore = columns.contains("confidenceScore")

                    val categoryIdExpr = when {
                        hasCategoryId && hasCategory -> """
                            COALESCE(
                                categoryId,
                                CASE
                                    WHEN category = 'FOOD' THEN 1
                                    WHEN category = 'TRANSPORT' THEN 3
                                    WHEN category = 'RENT' THEN 4
                                    WHEN category = 'SHOPPING' THEN 2
                                    WHEN category = 'UTILITIES' THEN 4
                                    WHEN category = 'HEALTHCARE' THEN 5
                                    WHEN category = 'SALARY' THEN 101
                                    WHEN type = 'INCOME' THEN 106
                                    ELSE 6
                                END
                            )
                        """.trimIndent()
                        hasCategoryId -> "COALESCE(categoryId, CASE WHEN type = 'INCOME' THEN 106 ELSE 6 END)"
                        hasCategory -> """
                            CASE
                                WHEN category = 'FOOD' THEN 1
                                WHEN category = 'TRANSPORT' THEN 3
                                WHEN category = 'RENT' THEN 4
                                WHEN category = 'SHOPPING' THEN 2
                                WHEN category = 'UTILITIES' THEN 4
                                WHEN category = 'HEALTHCARE' THEN 5
                                WHEN category = 'SALARY' THEN 101
                                WHEN type = 'INCOME' THEN 106
                                ELSE 6
                            END
                        """.trimIndent()
                        else -> "CASE WHEN type = 'INCOME' THEN 106 ELSE 6 END"
                    }

                    val merchantExpr = if (hasMerchant) "merchant" else "NULL"
                    val refExpr = if (hasReferenceNumber) "referenceNumber" else "NULL"
                    val balExpr = if (hasBalanceAfterPaise) "balanceAfterPaise" else "NULL"
                    val stmtExpr = if (hasStatementId) "statementId" else "NULL"
                    val editedExpr = if (hasIsUserEdited) "isUserEdited" else "0"
                    val confExpr = if (hasConfidenceScore) "confidenceScore" else "1.0"

                    db.execSQL("""
                        INSERT INTO `transactions_new` (
                            `id`, `dateMillis`, `description`, `amountPaise`, `type`, `categoryId`,
                            `merchant`, `referenceNumber`, `balanceAfterPaise`, `accountLabel`, `source`,
                            `importReference`, `statementId`, `isUserEdited`, `confidenceScore`, `createdAtMillis`
                        )
                        SELECT
                            `id`, `dateMillis`, `description`, `amountPaise`, `type`,
                            $categoryIdExpr,
                            $merchantExpr, $refExpr, $balExpr, `accountLabel`, `source`,
                            `importReference`, $stmtExpr, $editedExpr, $confExpr, `createdAtMillis`
                        FROM `transactions`
                    """.trimIndent())

                    db.execSQL("DROP TABLE `transactions`")
                }
            } catch (_: Exception) {
                // If query fails, simply ensure old table is replaced
                try { db.execSQL("DROP TABLE IF EXISTS `transactions`") } catch (_: Exception) {}
            }

            db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")

            // 6. Create all 4 indices
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_dateMillis` ON `transactions` (`dateMillis`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_statementId` ON `transactions` (`statementId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_importReference` ON `transactions` (`importReference`)")
        }

        // Migration 1→2: Document extraction columns (legacy)
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE documents ADD COLUMN extractedText TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE documents ADD COLUMN extractionTimestampMillis INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE documents ADD COLUMN extractionError TEXT DEFAULT NULL")
            }
        }

        // Migration 2→3: Transactions table (legacy)
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateMillis` INTEGER NOT NULL,
                        `description` TEXT NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `accountLabel` TEXT,
                        `source` TEXT NOT NULL,
                        `importReference` TEXT,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        // Migration 3→4: Events table (legacy)
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT,
                        `startTimeMillis` INTEGER NOT NULL,
                        `endTimeMillis` INTEGER,
                        `location` TEXT,
                        `reminderMinutesBefore` INTEGER,
                        `recurrenceRule` TEXT,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        `linkedDocumentId` TEXT
                    )
                """.trimIndent())
            }
        }

        // Migration 4→5: Document chunks table (legacy)
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `document_chunks` (
                        `chunkId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `documentId` TEXT NOT NULL,
                        `documentTitle` TEXT NOT NULL,
                        `pageNumber` INTEGER NOT NULL,
                        `chunkIndex` INTEGER NOT NULL,
                        `textContent` TEXT NOT NULL,
                        `embeddingVectorJson` TEXT,
                        FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_document_chunks_documentId` ON `document_chunks` (`documentId`)")
            }
        }

        // Migration 5→6
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                recreateTransactionsTable(db)
            }
        }

        // Migration 6→7
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                recreateTransactionsTable(db)
            }
        }

        // Migration 5→7
        val MIGRATION_5_7 = object : Migration(5, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                recreateTransactionsTable(db)
            }
        }

        private val DB_CALLBACK = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                seedDefaultCategories(db)
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                try {
                    val cursor = db.query("SELECT COUNT(*) FROM categories")
                    if (cursor.moveToFirst() && cursor.getInt(0) == 0) {
                        seedDefaultCategories(db)
                    }
                    cursor.close()
                    // Ensure categories 6 and 106 are named 'Unknown'
                    db.execSQL("UPDATE categories SET name = 'Unknown' WHERE id IN (6, 106) AND name IN ('Other', 'Other Income', 'Others')")
                    // Ensure new categories (Groceries, Entertainment, Rental Income, Cashback) are present
                    val now = System.currentTimeMillis()
                    db.execSQL("INSERT OR IGNORE INTO categories (id, name, color, icon, type, displayOrder, isSystem, createdAtMillis) VALUES (7, 'Groceries', ${0xFF66BB6A.toInt()}, 'shopping_cart', 'EXPENSE', 3, 1, $now)")
                    db.execSQL("INSERT OR IGNORE INTO categories (id, name, color, icon, type, displayOrder, isSystem, createdAtMillis) VALUES (8, 'Entertainment', ${0xFFAB47BC.toInt()}, 'star', 'EXPENSE', 6, 1, $now)")
                    db.execSQL("INSERT OR IGNORE INTO categories (id, name, color, icon, type, displayOrder, isSystem, createdAtMillis) VALUES (107, 'Rental Income', ${0xFF66BB6A.toInt()}, 'savings', 'INCOME', 4, 1, $now)")
                    db.execSQL("INSERT OR IGNORE INTO categories (id, name, color, icon, type, displayOrder, isSystem, createdAtMillis) VALUES (108, 'Cashback & Rewards', ${0xFFAB47BC.toInt()}, 'card_giftcard', 'INCOME', 7, 1, $now)")
                } catch (_: Exception) {}
            }
        }

        fun getDatabase(context: Context): LokiDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LokiDatabase::class.java,
                    "loki_database"
                )
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_5_7
                )
                .addCallback(DB_CALLBACK)
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
