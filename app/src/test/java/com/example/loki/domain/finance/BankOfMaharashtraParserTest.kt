package com.example.loki.domain.finance

import com.example.loki.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BankOfMaharashtraParserTest {

    private lateinit var normalizer: MerchantNormalizer
    private lateinit var parser: BankOfMaharashtraParser

    @Before
    fun setup() {
        normalizer = MerchantNormalizer()
        parser = BankOfMaharashtraParser(normalizer)
    }

    @Test
    fun testParseMultiLineTransactionWithContinuationAndRunningBalance() {
        // Sample simulating the exact Bank of Maharashtra PDF text extraction structure
        val sampleText = """
            BANK OF MAHARASHTRA
            Statement for Account No 12345678901
            Opening Balance : 922.81
            Total Debit : 96,015.89
            Total Credit : 1,08,497.30
            Closing Balance : 13,404.22
            Total Transactions : 332
            
            Sr No  Date        Particulars                          Cheque/Ref No   Debit     Credit    Balance    Channel
            1      01/07/2026  UPI 309534979947/AIRP/GUJARAT METRO RAIL
                               309534979947                         40.00                     882.81    UPI
                               CORPORATI
            2      02/07/2026  BY TRANSFER-NEFT*HDFC001*SALARY
                               N123456789                           10,000.00                 10,882.81 NEFT
            3      03/07/2026  UPI/DR/SWIGGY FOOD ORDER
                               309599999999                         350.00                    10,532.81 UPI
        """.trimIndent()

        val result = parser.parseText(sampleText)

        assertEquals(3, result.transactions.size)

        // Transaction 1: Wrapped multi-line description and debit, UPI prefix ignored
        val tx1 = result.transactions[0]
        assertEquals("GUJARAT METRO RAIL CORPORATI", tx1.description)
        assertEquals("GUJARAT METRO RAIL CORPORATI", tx1.merchant)
        assertEquals("309534979947", tx1.referenceNumber)
        assertEquals(4000L, tx1.amountPaise)
        assertEquals(TransactionType.EXPENSE, tx1.type)
        assertEquals(88281L, tx1.balanceAfterPaise)

        // Transaction 2: Salary Credit (Balance increased from 882.81 to 10882.81)
        val tx2 = result.transactions[1]
        assertEquals(1000000L, tx2.amountPaise)
        assertEquals(TransactionType.INCOME, tx2.type)
        assertEquals(1088281L, tx2.balanceAfterPaise)

        // Transaction 3: Swiggy Debit (Balance decreased from 10882.81 to 10532.81)
        val tx3 = result.transactions[2]
        assertEquals("SWIGGY FOOD ORDER", tx3.description)
        assertEquals("SWIGGY FOOD ORDER", tx3.merchant)
        assertEquals(35000L, tx3.amountPaise)
        assertEquals(TransactionType.EXPENSE, tx3.type)
        assertEquals(1053281L, tx3.balanceAfterPaise)

        // Verify summary values were parsed
        assertEquals(922.81, result.openingBalance!!, 0.01)
        assertEquals(13404.22, result.closingBalance!!, 0.01)
        assertEquals(96015.89, result.totalDebits!!, 0.01)
        assertEquals(108497.30, result.totalCredits!!, 0.01)
        assertEquals(332, result.expectedTransactionCount)
    }

    @Test
    fun testCleanUpiText() {
        assertEquals("GUJARAT METRO RAIL", MerchantNormalizer.cleanUpiText("UPI 309534979947/AIRP/GUJARAT METRO RAIL"))
        assertEquals("GUJARAT METRO RAIL CORPORATI", MerchantNormalizer.cleanUpiText("UPI 309534979947/AIRP/GUJARAT METRO RAIL CORPORATI"))
        assertEquals("SWIGGY", MerchantNormalizer.cleanUpiText("UPI/309534979947/AIRP/SWIGGY"))
        assertEquals("ZOMATO", MerchantNormalizer.cleanUpiText("UPI/DR/309534979947/ZOMATO"))
        assertEquals("FLIPKART INDIA", MerchantNormalizer.cleanUpiText("UPI-309534979947/AIRP/FLIPKART INDIA/UPI"))
        assertEquals("BY TRANSFER-NEFT*HDFC001*SALARY", MerchantNormalizer.cleanUpiText("BY TRANSFER-NEFT*HDFC001*SALARY"))
    }
}
