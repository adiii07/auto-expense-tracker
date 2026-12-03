package com.example

import com.example.parser.SmsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsParserTest {

    @Test
    fun testAxisBankMultilineUpiDebitedSmsParsing() {
        val sms = """
            INR 2011.00 debited
            A/c no. XX5576
            02-08-26, 10:47:41
            UPI/P2A/212206133709/SIVA KUMARI VALLABH
            Not you? SMS BLOCKUPI Cust ID to 919951860002
            Axis Bank
        """.trimIndent()

        val result = SmsParser.parse(sms)

        assertNotNull(result)
        assertEquals(2011.0, result!!.amount, 0.01)
        assertEquals("Siva Kumari Vallabh", result.merchantName)
        assertEquals("UPI", result.paymentMethod)
        assertEquals("Expense", result.transactionType)
        assertEquals("A/c **5576", result.accountNumber)
    }

    @Test
    fun testSbiCreditedTransferSmsParsing() {
        val sms = "Dear UPI User, your A/c XXXXXX6177-credited by Rs.50.00 on 05-08-26 transfer from ADITYA VASANT  NAMBIDI Ref No 621755642536 -SBI"

        val result = SmsParser.parse(sms)

        assertNotNull(result)
        assertEquals(50.0, result!!.amount, 0.01)
        assertEquals("Aditya Vasant Nambidi", result.merchantName)
        assertEquals("UPI", result.paymentMethod)
        assertEquals("Income", result.transactionType)
        assertEquals("A/c **6177", result.accountNumber)
    }

    @Test
    fun testUpiSwiggySmsParsing() {
        val sms = "Paid Rs. 340.00 to Swiggy via UPI ref 432198. A/c **4321 debited."
        val result = SmsParser.parse(sms)

        assertNotNull(result)
        assertEquals(340.0, result!!.amount, 0.01)
        assertEquals("Swiggy", result.merchantName)
        assertEquals("UPI", result.paymentMethod)
        assertEquals("Expense", result.transactionType)
        assertEquals("Food & Dining", result.suggestedCategory)
        assertTrue(result.isCategorized)
    }

    @Test
    fun testCreditCardAmazonSmsParsing() {
        val sms = "Spent Rs 1,499.00 on HDFC Credit Card xx8899 at Amazon India."
        val result = SmsParser.parse(sms)

        assertNotNull(result)
        assertEquals(1499.0, result!!.amount, 0.01)
        assertEquals("Amazon India", result.merchantName)
        assertEquals("Card", result.paymentMethod)
        assertEquals("Expense", result.transactionType)
        assertEquals("Shopping", result.suggestedCategory)
        assertTrue(result.isCategorized)
    }

    @Test
    fun testNetflixSubscriptionSmsParsing() {
        val sms = "INR 649.00 auto-debited from A/c **4321 for Netflix subscription."
        val result = SmsParser.parse(sms)

        assertNotNull(result)
        assertEquals(649.0, result!!.amount, 0.01)
        assertEquals("Netflix", result.merchantName)
        assertEquals("Subscription", result.paymentMethod)
        assertEquals("Expense", result.transactionType)
        assertEquals("Subscriptions", result.suggestedCategory)
        assertTrue(result.isCategorized)
    }

    @Test
    fun testUncategorizedUpiSmsParsing() {
        val sms = "Debited Rs 250.00 via UPI to CHAI CORNER INDIRANAGAR. Ref: 981273."
        val result = SmsParser.parse(sms)

        assertNotNull(result)
        assertEquals(250.0, result!!.amount, 0.01)
        assertEquals("Chai Corner Indiranagar", result.merchantName)
        assertEquals("UPI", result.paymentMethod)
        assertEquals("Uncategorized", result.suggestedCategory)
    }
}

