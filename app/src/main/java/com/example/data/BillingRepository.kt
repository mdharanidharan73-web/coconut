package com.example.data

import androidx.room.withTransaction
import com.example.util.FormatUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BillingRepository(
    private val database: AppDatabase
) {
    private val customerDao = database.customerDao()
    private val invoiceDao = database.invoiceDao()
    private val paymentDao = database.paymentDao()
    private val settingsDao = database.businessSettingsDao()

    val allCustomers: Flow<List<CustomerEntity>> = customerDao.observeAllCustomers()
    val allInvoices: Flow<List<InvoiceEntity>> = invoiceDao.observeAllInvoices()
    val allPayments: Flow<List<PaymentRecordEntity>> = paymentDao.observeAllPayments()
    val settings: Flow<BusinessSettingsEntity> = settingsDao.observeSettings().map {
        it ?: BusinessSettingsEntity()
    }

    fun observeInvoiceById(id: Long): Flow<InvoiceEntity?> = invoiceDao.observeInvoiceById(id)

    fun observePaymentsForInvoice(invoiceId: Long): Flow<List<PaymentRecordEntity>> =
        paymentDao.observePaymentsForInvoice(invoiceId)

    suspend fun ensureDefaultSettings(): BusinessSettingsEntity {
        val existing = settingsDao.getSettingsOnce()
        if (existing != null) return existing
        val defaults = BusinessSettingsEntity()
        settingsDao.upsertSettings(defaults)
        return defaults
    }

    suspend fun getSettingsOnce(): BusinessSettingsEntity {
        return ensureDefaultSettings()
    }

    suspend fun saveSettings(settings: BusinessSettingsEntity) {
        settingsDao.upsertSettings(settings.copy(id = 1))
    }

    suspend fun getNextInvoiceNumber(): String {
        val s = ensureDefaultSettings()
        var seq = s.nextInvoiceSequence
        var candidate = FormatUtils.generateInvoiceNumber(s.invoicePrefix, seq)
        while (invoiceDao.invoiceNumberExists(candidate)) {
            seq += 1
            candidate = FormatUtils.generateInvoiceNumber(s.invoicePrefix, seq)
        }
        return candidate
    }

    suspend fun saveCustomer(customer: CustomerEntity): Long {
        return if (customer.id == 0L) {
            customerDao.insertCustomer(customer)
        } else {
            customerDao.updateCustomer(customer)
            customer.id
        }
    }

    suspend fun getCustomerById(id: Long): CustomerEntity? = customerDao.getCustomerById(id)

    suspend fun deleteCustomer(id: Long) = customerDao.deleteCustomerById(id)

    suspend fun getInvoiceById(id: Long): InvoiceEntity? = invoiceDao.getInvoiceById(id)

    suspend fun saveInvoice(invoice: InvoiceEntity): Long {
        return database.withTransaction {
            val currentSettings = ensureDefaultSettings()
            val trimmedName = invoice.customerName.trim()
            val trimmedPhone = invoice.customerPhone.trim()
            val trimmedAddress = invoice.deliveryAddress.trim()

            // Link or auto-create customer profile for seamless CRM
            val resolvedCustomerId: Long? = when {
                invoice.customerId != null -> {
                    val existing = customerDao.getCustomerById(invoice.customerId)
                    if (existing != null) {
                        customerDao.updateCustomer(
                            existing.copy(
                                name = trimmedName,
                                phone = trimmedPhone.ifEmpty { existing.phone },
                                address = trimmedAddress.ifEmpty { existing.address }
                            )
                        )
                        existing.id
                    } else null
                }
                trimmedPhone.isNotEmpty() -> {
                    val byPhone = customerDao.findByPhone(trimmedPhone)
                    byPhone?.id ?: customerDao.insertCustomer(
                        CustomerEntity(
                            name = trimmedName,
                            phone = trimmedPhone,
                            address = trimmedAddress
                        )
                    )
                }
                trimmedName.isNotEmpty() -> {
                    val byName = customerDao.findByName(trimmedName)
                    byName?.id ?: customerDao.insertCustomer(
                        CustomerEntity(
                            name = trimmedName,
                            phone = trimmedPhone,
                            address = trimmedAddress
                        )
                    )
                }
                else -> null
            }

            val now = System.currentTimeMillis()
            val cleanInvoice = invoice.copy(
                customerId = resolvedCustomerId,
                customerName = trimmedName,
                customerPhone = trimmedPhone,
                deliveryAddress = trimmedAddress,
                updatedAtMillis = now
            )

            if (cleanInvoice.id == 0L) {
                val newId = invoiceDao.insertInvoice(cleanInvoice.copy(createdAtMillis = now))
                if (cleanInvoice.advancePayment > 0.0) {
                    paymentDao.insertPayment(
                        PaymentRecordEntity(
                            invoiceId = newId,
                            amount = cleanInvoice.advancePayment,
                            paymentDateMillis = cleanInvoice.invoiceDateMillis,
                            paymentMode = "Cash",
                            referenceNote = "Initial Advance Payment"
                        )
                    )
                }
                val expectedDefault = FormatUtils.generateInvoiceNumber(
                    currentSettings.invoicePrefix,
                    currentSettings.nextInvoiceSequence
                )
                if (cleanInvoice.invoiceNumber == expectedDefault ||
                    cleanInvoice.invoiceNumber.endsWith(currentSettings.nextInvoiceSequence.toString())
                ) {
                    settingsDao.upsertSettings(
                        currentSettings.copy(nextInvoiceSequence = currentSettings.nextInvoiceSequence + 1)
                    )
                }
                newId
            } else {
                invoiceDao.updateInvoice(cleanInvoice)
                cleanInvoice.id
            }
        }
    }

    suspend fun deleteInvoice(id: Long) {
        database.withTransaction {
            paymentDao.deletePaymentsForInvoice(id)
            invoiceDao.deleteInvoiceById(id)
        }
    }

    suspend fun recordPayment(
        invoiceId: Long,
        amount: Double,
        paymentMode: String,
        referenceNote: String,
        paymentDateMillis: Long = System.currentTimeMillis()
    ) {
        require(amount > 0.0) { "Payment amount must be greater than zero." }
        database.withTransaction {
            val invoice = invoiceDao.getInvoiceById(invoiceId)
                ?: throw IllegalStateException("Invoice not found.")
            paymentDao.insertPayment(
                PaymentRecordEntity(
                    invoiceId = invoiceId,
                    amount = amount,
                    paymentDateMillis = paymentDateMillis,
                    paymentMode = paymentMode,
                    referenceNote = referenceNote.trim()
                )
            )
            val updatedAdvance = invoice.advancePayment + amount
            invoiceDao.updateInvoice(
                invoice.copy(
                    advancePayment = updatedAdvance,
                    paymentStatusOverride = null,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deletePayment(payment: PaymentRecordEntity) {
        database.withTransaction {
            paymentDao.deletePaymentById(payment.id)
            val invoice = invoiceDao.getInvoiceById(payment.invoiceId)
            if (invoice != null) {
                val updatedAdvance = (invoice.advancePayment - payment.amount).coerceAtLeast(0.0)
                invoiceDao.updateInvoice(
                    invoice.copy(
                        advancePayment = updatedAdvance,
                        paymentStatusOverride = null,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun exportBackupJson(): String {
        val settings = ensureDefaultSettings()
        val customers = customerDao.getAllCustomersSnapshot()
        val invoices = invoiceDao.getAllInvoicesSnapshot()
        val payments = paymentDao.getAllPaymentsSnapshot()
        return BackupManager.serializeToJson(
            BackupPayload(
                settings = settings,
                customers = customers,
                invoices = invoices,
                payments = payments
            )
        )
    }

    suspend fun restoreBackupJson(rawJson: String) {
        val payload = BackupManager.parseFromJson(rawJson)
        database.withTransaction {
            paymentDao.clearAll()
            invoiceDao.clearAll()
            customerDao.clearAll()
            settingsDao.upsertSettings(payload.settings.copy(id = 1))
            payload.customers.forEach { customerDao.insertCustomer(it) }
            payload.invoices.forEach { invoiceDao.insertInvoice(it) }
            payload.payments.forEach { paymentDao.insertPayment(it) }
        }
    }
}
