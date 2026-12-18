package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.BillingRepository
import com.example.data.BusinessSettingsEntity
import com.example.data.CustomerEntity
import com.example.data.InvoiceEntity
import com.example.data.PaymentRecordEntity
import com.example.data.PaymentStatus
import com.example.pdf.InvoicePdfGenerator
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

data class DailyTrendPoint(
    val dayLabel: String,
    val revenue: Double,
    val orderCount: Int,
    val coconutQty: Int
)

data class DashboardUiState(
    val settings: BusinessSettingsEntity = BusinessSettingsEntity(),
    val totalRevenue: Double = 0.0,
    val totalOrders: Int = 0,
    val pendingPayments: Double = 0.0,
    val totalCustomers: Int = 0,
    val dailySales: Double = 0.0,
    val monthlySales: Double = 0.0,
    val totalCollected: Double = 0.0,
    val paidInvoicesCount: Int = 0,
    val unpaidOrPartialCount: Int = 0,
    val sevenDayTrend: List<DailyTrendPoint> = emptyList(),
    val upcomingOrPendingAlerts: List<InvoiceEntity> = emptyList(),
    val recentOrders: List<InvoiceEntity> = emptyList()
)

data class ReportsUiState(
    val currencySymbol: String = "₹",
    val dailyRevenue: Double = 0.0,
    val monthlyRevenue: Double = 0.0,
    val totalRevenue: Double = 0.0,
    val totalCoconutQuantity: Int = 0,
    val totalOrders: Int = 0,
    val totalTransportCharges: Double = 0.0,
    val totalAdditionalAndOther: Double = 0.0,
    val totalCollected: Double = 0.0,
    val outstandingBalances: Double = 0.0,
    val sevenDayTrend: List<DailyTrendPoint> = emptyList()
)

data class CustomerWithStats(
    val customer: CustomerEntity,
    val orderCount: Int,
    val totalBilled: Double,
    val pendingBalance: Double,
    val orders: List<InvoiceEntity>
)

data class PaymentWithInvoice(
    val payment: PaymentRecordEntity,
    val invoiceNumber: String,
    val customerName: String,
    val eventName: String
)

sealed interface PdfPreviewState {
    data object Loading : PdfPreviewState
    data class Ready(
        val invoice: InvoiceEntity,
        val settings: BusinessSettingsEntity,
        val pdfFile: File,
        val pageBitmaps: List<Bitmap>
    ) : PdfPreviewState
    data class Error(val message: String) : PdfPreviewState
}

class BillingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BillingRepository = BillingRepository(
        AppDatabase.getInstance(application)
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultSettings()
        }
    }

    val settings: StateFlow<BusinessSettingsEntity> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BusinessSettingsEntity()
    )

    val allInvoices: StateFlow<List<InvoiceEntity>> = repository.allInvoices.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allCustomers: StateFlow<List<CustomerEntity>> = repository.allCustomers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val dashboardState: StateFlow<DashboardUiState> = combine(
        repository.allInvoices,
        repository.allCustomers,
        repository.settings
    ) { invoices, customers, currentSettings ->
        val now = System.currentTimeMillis()
        val totalRevenue = invoices.sumOf { it.grandTotal }
        val dailySales = invoices.filter { FormatUtils.isSameDay(it.invoiceDateMillis, now) }
            .sumOf { it.grandTotal }
        val monthlySales = invoices.filter { FormatUtils.isSameMonth(it.invoiceDateMillis, now) }
            .sumOf { it.grandTotal }
        val totalCollected = invoices.sumOf { it.advancePayment.coerceAtMost(it.grandTotal) }
        val pendingAmount = invoices.sumOf { it.balanceDue }
        val paidCount = invoices.count { it.effectiveStatus == PaymentStatus.PAID }
        val unpaidOrPartial = invoices.count { it.effectiveStatus != PaymentStatus.PAID }

        val trend = buildSevenDayTrend(invoices, now)
        val alerts = invoices.filter {
            it.balanceDue > 0.01 || FormatUtils.isSameDay(it.eventDateMillis, now)
        }.take(6)

        DashboardUiState(
            settings = currentSettings,
            totalRevenue = totalRevenue,
            totalOrders = invoices.size,
            pendingPayments = pendingAmount,
            totalCustomers = customers.size,
            dailySales = dailySales,
            monthlySales = monthlySales,
            totalCollected = totalCollected,
            paidInvoicesCount = paidCount,
            unpaidOrPartialCount = unpaidOrPartial,
            sevenDayTrend = trend,
            upcomingOrPendingAlerts = alerts,
            recentOrders = invoices.take(5)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    val reportsState: StateFlow<ReportsUiState> = combine(
        repository.allInvoices,
        repository.settings
    ) { invoices, currentSettings ->
        val now = System.currentTimeMillis()
        val dailyRevenue = invoices.filter { FormatUtils.isSameDay(it.invoiceDateMillis, now) }
            .sumOf { it.grandTotal }
        val monthlyRevenue = invoices.filter { FormatUtils.isSameMonth(it.invoiceDateMillis, now) }
            .sumOf { it.grandTotal }

        ReportsUiState(
            currencySymbol = currentSettings.currencySymbol.ifBlank { "₹" },
            dailyRevenue = dailyRevenue,
            monthlyRevenue = monthlyRevenue,
            totalRevenue = invoices.sumOf { it.grandTotal },
            totalCoconutQuantity = invoices.sumOf { it.coconutQuantity },
            totalOrders = invoices.size,
            totalTransportCharges = invoices.sumOf { it.transportationCharges },
            totalAdditionalAndOther = invoices.sumOf { it.additionalCharges + it.otherExpenses },
            totalCollected = invoices.sumOf { it.advancePayment.coerceAtMost(it.grandTotal) },
            outstandingBalances = invoices.sumOf { it.balanceDue },
            sevenDayTrend = buildSevenDayTrend(invoices, now)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReportsUiState()
    )

    val customersWithStats: StateFlow<List<CustomerWithStats>> = combine(
        repository.allCustomers,
        repository.allInvoices
    ) { customers, invoices ->
        customers.map { customer ->
            val matchedInvoices = invoices.filter { inv ->
                inv.customerId == customer.id ||
                    (customer.phone.isNotBlank() && inv.customerPhone == customer.phone) ||
                    inv.customerName.equals(customer.name, ignoreCase = true)
            }
            CustomerWithStats(
                customer = customer,
                orderCount = matchedInvoices.size,
                totalBilled = matchedInvoices.sumOf { it.grandTotal },
                pendingBalance = matchedInvoices.sumOf { it.balanceDue },
                orders = matchedInvoices
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val paymentsWithInvoice: StateFlow<List<PaymentWithInvoice>> = combine(
        repository.allPayments,
        repository.allInvoices
    ) { payments, invoices ->
        val invoiceMap = invoices.associateBy { it.id }
        payments.map { p ->
            val inv = invoiceMap[p.invoiceId]
            PaymentWithInvoice(
                payment = p,
                invoiceNumber = inv?.invoiceNumber ?: "#${p.invoiceId}",
                customerName = inv?.customerName ?: "Customer",
                eventName = inv?.eventName ?: ""
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private fun buildSevenDayTrend(invoices: List<InvoiceEntity>, nowMillis: Long): List<DailyTrendPoint> {
        val points = mutableListOf<DailyTrendPoint>()
        for (daysAgo in 6 downTo 0) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }
            val dayMillis = cal.timeInMillis
            val dayInvoices = invoices.filter { FormatUtils.isSameDay(it.invoiceDateMillis, dayMillis) }
            points.add(
                DailyTrendPoint(
                    dayLabel = FormatUtils.formatDayShort(dayMillis),
                    revenue = dayInvoices.sumOf { it.grandTotal },
                    orderCount = dayInvoices.size,
                    coconutQty = dayInvoices.sumOf { it.coconutQuantity }
                )
            )
        }
        return points
    }

    fun observeInvoice(id: Long): Flow<InvoiceEntity?> = repository.observeInvoiceById(id)

    fun observePaymentsForInvoice(invoiceId: Long): Flow<List<PaymentRecordEntity>> =
        repository.observePaymentsForInvoice(invoiceId)

    suspend fun getNextInvoiceNumber(): String = repository.getNextInvoiceNumber()

    suspend fun getSettingsOnce(): BusinessSettingsEntity = repository.getSettingsOnce()

    suspend fun getInvoiceById(id: Long): InvoiceEntity? = repository.getInvoiceById(id)

    suspend fun getCustomerById(id: Long): CustomerEntity? = repository.getCustomerById(id)

    suspend fun saveInvoice(invoice: InvoiceEntity): Result<Long> = runCatching {
        repository.saveInvoice(invoice)
    }

    suspend fun deleteInvoice(id: Long) {
        repository.deleteInvoice(id)
    }

    suspend fun saveCustomer(customer: CustomerEntity): Result<Long> = runCatching {
        repository.saveCustomer(customer)
    }

    suspend fun deleteCustomer(id: Long) {
        repository.deleteCustomer(id)
    }

    suspend fun recordPayment(
        invoiceId: Long,
        amount: Double,
        paymentMode: String,
        referenceNote: String,
        paymentDateMillis: Long = System.currentTimeMillis()
    ): Result<Unit> = runCatching {
        repository.recordPayment(invoiceId, amount, paymentMode, referenceNote, paymentDateMillis)
    }

    suspend fun deletePayment(payment: PaymentRecordEntity) {
        repository.deletePayment(payment)
    }

    suspend fun saveSettings(updated: BusinessSettingsEntity): Result<Unit> = runCatching {
        repository.saveSettings(updated)
    }

    suspend fun exportBackupJson(): Result<String> = runCatching {
        withContext(Dispatchers.IO) {
            repository.exportBackupJson()
        }
    }

    suspend fun restoreBackupJson(rawJson: String): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            repository.restoreBackupJson(rawJson)
        }
    }

    suspend fun generatePdfAndBitmaps(
        context: Context,
        invoiceId: Long
    ): PdfPreviewState = withContext(Dispatchers.IO) {
        try {
            val invoice = repository.getInvoiceById(invoiceId)
                ?: return@withContext PdfPreviewState.Error("Invoice not found.")
            val currentSettings = repository.getSettingsOnce()
            val file = InvoicePdfGenerator.generateInvoicePdf(context, invoice, currentSettings)
            val bitmaps = InvoicePdfGenerator.renderPdfToBitmaps(file)
            PdfPreviewState.Ready(
                invoice = invoice,
                settings = currentSettings,
                pdfFile = file,
                pageBitmaps = bitmaps
            )
        } catch (e: Exception) {
            PdfPreviewState.Error(e.message ?: "Failed to generate invoice PDF.")
        }
    }

    suspend fun ensurePdfFileForInvoice(
        context: Context,
        invoice: InvoiceEntity
    ): Result<Pair<File, BusinessSettingsEntity>> = runCatching {
        withContext(Dispatchers.IO) {
            val currentSettings = repository.getSettingsOnce()
            val file = InvoicePdfGenerator.generateInvoicePdf(context, invoice, currentSettings)
            file to currentSettings
        }
    }
}
