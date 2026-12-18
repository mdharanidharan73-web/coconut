package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class PaymentStatus(val label: String) {
    PAID("Paid"),
    PARTIAL("Partially Paid"),
    UNPAID("Pending")
}

object BillingConstants {
    const val DEFAULT_IMPORTANT_NOTE =
        "Coconut cutting service is provided free of charge. Kindly note that coconut husks and cutting waste will be left at the event venue. We kindly request you to arrange waste disposal through the venue's housekeeping or garbage collection team. Our catering team will not collect or transport the coconut waste after the service."

    const val DEFAULT_THANK_YOU =
        "Thank you for choosing MADESH TENDER COCONUT for your event! We appreciate your business."
}

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String,
    val address: String,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "invoices",
    indices = [
        Index(value = ["invoiceNumber"], unique = true),
        Index(value = ["customerId"])
    ]
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceNumber: String,
    val invoiceDateMillis: Long,
    val customerId: Long? = null,
    val customerName: String,
    val customerPhone: String,
    val eventName: String,
    val eventDateMillis: Long,
    val deliveryAddress: String,
    val eventLocation: String = "",
    val deliveryInstructions: String = "",
    val coconutQuantity: Int,
    val pricePerCoconut: Double,
    val transportationCharges: Double,
    val additionalCharges: Double = 0.0,
    val otherExpenses: Double = 0.0,
    val advancePayment: Double = 0.0,
    val paymentStatusOverride: String? = null,
    val importantNoteEnabled: Boolean = true,
    val importantNoteText: String = BillingConstants.DEFAULT_IMPORTANT_NOTE,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val coconutAmount: Double
        get() = coconutQuantity * pricePerCoconut

    val totalExtraCharges: Double
        get() = transportationCharges + additionalCharges + otherExpenses

    val grandTotal: Double
        get() = coconutAmount + totalExtraCharges

    val balanceDue: Double
        get() = (grandTotal - advancePayment).coerceAtLeast(0.0)

    val effectiveStatus: PaymentStatus
        get() {
            val override = paymentStatusOverride?.let { raw ->
                PaymentStatus.entries.firstOrNull { it.name == raw }
            }
            if (override != null) return override
            return when {
                grandTotal > 0.0 && advancePayment >= grandTotal - 0.01 -> PaymentStatus.PAID
                advancePayment > 0.01 -> PaymentStatus.PARTIAL
                else -> PaymentStatus.UNPAID
            }
        }
}

@Entity(
    tableName = "payment_records",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["invoiceId"])]
)
data class PaymentRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceId: Long,
    val amount: Double,
    val paymentDateMillis: Long,
    val paymentMode: String,
    val referenceNote: String = ""
)

@Entity(tableName = "business_settings")
data class BusinessSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val businessName: String = "MADESH TENDER COCONUT",
    val businessTagline: String = "COCONUT CATERING SERVICES",
    val ownerName: String = "Madesh",
    val phone: String = "",
    val address: String = "India",
    val gstOrRegNo: String = "",
    val upiId: String = "",
    val defaultPricePerCoconut: Double = 45.0,
    val defaultTransportCharge: Double = 500.0,
    val defaultImportantNote: String = BillingConstants.DEFAULT_IMPORTANT_NOTE,
    val defaultThankYouMessage: String = BillingConstants.DEFAULT_THANK_YOU,
    val invoicePrefix: String = "MTC",
    val nextInvoiceSequence: Int = 1001,
    val currencySymbol: String = "₹",
    val themeMode: String = "Light",
    val showLogoOnPdf: Boolean = true
)
