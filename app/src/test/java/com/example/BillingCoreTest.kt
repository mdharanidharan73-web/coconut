package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.BillingConstants
import com.example.data.BillingRepository
import com.example.data.BusinessSettingsEntity
import com.example.data.InvoiceEntity
import com.example.data.PaymentStatus
import com.example.pdf.ShareHelper
import com.example.util.FormatUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BillingCoreTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: BillingRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = BillingRepository(db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `invoice formulas calculate coconut amount, extra charges, grand total, balance due, and status`() {
        val invoice = InvoiceEntity(
            invoiceNumber = "MTC-2026-1001",
            invoiceDateMillis = 1700000000000L,
            customerName = "Arjun Events",
            customerPhone = "9876543210",
            eventName = "Temple Wedding",
            eventDateMillis = 1700086400000L,
            deliveryAddress = "Madurai",
            eventLocation = "Meenakshi Mandapam",
            deliveryInstructions = "Deliver by 6 AM",
            coconutQuantity = 250,
            pricePerCoconut = 45.0,
            transportationCharges = 800.0,
            additionalCharges = 250.0,
            otherExpenses = 150.0,
            advancePayment = 5000.0
        )

        assertEquals(11250.0, invoice.coconutAmount, 0.001)
        assertEquals(1200.0, invoice.totalExtraCharges, 0.001)
        assertEquals(12450.0, invoice.grandTotal, 0.001)
        assertEquals(7450.0, invoice.balanceDue, 0.001)
        assertEquals(PaymentStatus.PARTIAL, invoice.effectiveStatus)
        assertEquals("Partially Paid", invoice.effectiveStatus.label)
    }

    @Test
    fun `unpaid order remains Pending and only becomes Paid after full payment`() = runTest {
        val invoiceId = repository.saveInvoice(
            InvoiceEntity(
                invoiceNumber = "MTC-2026-1001",
                invoiceDateMillis = System.currentTimeMillis(),
                customerName = "Kavitha Catering",
                customerPhone = "9840012345",
                eventName = "Housewarming",
                eventDateMillis = System.currentTimeMillis(),
                deliveryAddress = "Coimbatore",
                coconutQuantity = 100,
                pricePerCoconut = 50.0,
                transportationCharges = 500.0,
                additionalCharges = 0.0,
                otherExpenses = 0.0,
                advancePayment = 0.0
            )
        )

        val customers = repository.allCustomers.first()
        assertEquals(1, customers.size)
        assertEquals("Kavitha Catering", customers.first().name)

        val unpaid = repository.getInvoiceById(invoiceId)!!
        assertEquals(5500.0, unpaid.grandTotal, 0.001)
        assertEquals(5500.0, unpaid.balanceDue, 0.001)
        assertEquals(PaymentStatus.UNPAID, unpaid.effectiveStatus)
        assertEquals("Pending", unpaid.effectiveStatus.label)

        repository.recordPayment(
            invoiceId = invoiceId,
            amount = 5500.0,
            paymentMode = "UPI",
            referenceNote = "Full settlement"
        )

        val settled = repository.getInvoiceById(invoiceId)!!
        assertEquals(5500.0, settled.advancePayment, 0.001)
        assertEquals(0.0, settled.balanceDue, 0.001)
        assertEquals(PaymentStatus.PAID, settled.effectiveStatus)
    }

    @Test
    fun `backup export and restore preserves invoices, extended fields, customers, and settings`() = runTest {
        repository.saveSettings(
            BusinessSettingsEntity(
                businessName = "MADESH TENDER COCONUT",
                upiId = "madesh@upi",
                currencySymbol = "₹",
                themeMode = "Dark",
                showLogoOnPdf = false
            )
        )
        repository.saveInvoice(
            InvoiceEntity(
                invoiceNumber = "MTC-2026-2001",
                invoiceDateMillis = 1700000000000L,
                customerName = "Senthil",
                customerPhone = "9000011111",
                eventName = "Reception",
                eventDateMillis = 1700000000000L,
                deliveryAddress = "Salem",
                eventLocation = "Grand Palace Hall",
                deliveryInstructions = "Side gate entry",
                coconutQuantity = 150,
                pricePerCoconut = 40.0,
                transportationCharges = 400.0,
                otherExpenses = 100.0,
                advancePayment = 1000.0
            )
        )

        val json = repository.exportBackupJson()
        db.clearAllTables()
        assertEquals(0, repository.allInvoices.first().size)

        repository.restoreBackupJson(json)
        val restoredInvoices = repository.allInvoices.first()
        val restoredSettings = repository.getSettingsOnce()

        assertEquals(1, restoredInvoices.size)
        val restored = restoredInvoices.first()
        assertEquals("MTC-2026-2001", restored.invoiceNumber)
        assertEquals("Grand Palace Hall", restored.eventLocation)
        assertEquals("Side gate entry", restored.deliveryInstructions)
        assertEquals(100.0, restored.otherExpenses, 0.001)
        assertEquals("madesh@upi", restoredSettings.upiId)
        assertEquals("Dark", restoredSettings.themeMode)
        assertEquals(false, restoredSettings.showLogoOnPdf)
    }

    @Test
    fun `WhatsApp summary, date helpers, and currency formatting produce expected results`() {
        val invoice = InvoiceEntity(
            id = 1L,
            invoiceNumber = "MTC-2026-1005",
            invoiceDateMillis = 1700000000000L,
            customerName = "Ramesh Kumar",
            customerPhone = "9876500000",
            eventName = "Engagement Ceremony",
            eventDateMillis = 1700000000000L,
            deliveryAddress = "Chennai",
            coconutQuantity = 200,
            pricePerCoconut = 45.0,
            transportationCharges = 600.0,
            additionalCharges = 0.0,
            otherExpenses = 200.0,
            advancePayment = 4000.0,
            importantNoteEnabled = true,
            importantNoteText = BillingConstants.DEFAULT_IMPORTANT_NOTE
        )
        val settings = BusinessSettingsEntity(upiId = "madesh@okaxis")

        val summary = ShareHelper.buildWhatsAppSummaryMessage(invoice, settings)
        assertTrue(summary.contains("MADESH TENDER COCONUT"))
        assertTrue(summary.contains("Ramesh Kumar"))
        assertTrue(summary.contains("MTC-2026-1005"))
        assertTrue(summary.contains("200 Tender Coconuts"))
        assertTrue(summary.contains("Other Expenses"))
        assertTrue(summary.contains("PARTIALLY PAID"))

        val formatted = FormatUtils.formatCurrencyCompact(9800.0, "₹")
        assertTrue(formatted.contains("₹"))
        assertTrue(formatted.contains("9,800"))

        assertTrue(FormatUtils.isWithinDayRange(1700000000000L, 1699900000000L, 1700100000000L))
        assertNotNull(FormatUtils.generateInvoiceNumber("mtc", 42))
    }
}
