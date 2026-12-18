package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val settings: BusinessSettingsEntity,
    val customers: List<CustomerEntity>,
    val invoices: List<InvoiceEntity>,
    val payments: List<PaymentRecordEntity>
)

object BackupManager {

    private const val SCHEMA_VERSION = 2

    fun serializeToJson(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("app", "MADESH TENDER COCONUT - BILL MAKER")
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val s = payload.settings
        root.put(
            "settings",
            JSONObject().apply {
                put("id", s.id)
                put("businessName", s.businessName)
                put("businessTagline", s.businessTagline)
                put("ownerName", s.ownerName)
                put("phone", s.phone)
                put("address", s.address)
                put("gstOrRegNo", s.gstOrRegNo)
                put("upiId", s.upiId)
                put("defaultPricePerCoconut", s.defaultPricePerCoconut)
                put("defaultTransportCharge", s.defaultTransportCharge)
                put("defaultImportantNote", s.defaultImportantNote)
                put("defaultThankYouMessage", s.defaultThankYouMessage)
                put("invoicePrefix", s.invoicePrefix)
                put("nextInvoiceSequence", s.nextInvoiceSequence)
                put("currencySymbol", s.currencySymbol)
                put("themeMode", s.themeMode)
                put("showLogoOnPdf", s.showLogoOnPdf)
            }
        )

        val customersArr = JSONArray()
        payload.customers.forEach { c ->
            customersArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phone", c.phone)
                    put("address", c.address)
                    put("notes", c.notes)
                    put("createdAtMillis", c.createdAtMillis)
                }
            )
        }
        root.put("customers", customersArr)

        val invoicesArr = JSONArray()
        payload.invoices.forEach { inv ->
            invoicesArr.put(
                JSONObject().apply {
                    put("id", inv.id)
                    put("invoiceNumber", inv.invoiceNumber)
                    put("invoiceDateMillis", inv.invoiceDateMillis)
                    if (inv.customerId != null) put("customerId", inv.customerId) else put("customerId", JSONObject.NULL)
                    put("customerName", inv.customerName)
                    put("customerPhone", inv.customerPhone)
                    put("eventName", inv.eventName)
                    put("eventDateMillis", inv.eventDateMillis)
                    put("deliveryAddress", inv.deliveryAddress)
                    put("eventLocation", inv.eventLocation)
                    put("deliveryInstructions", inv.deliveryInstructions)
                    put("coconutQuantity", inv.coconutQuantity)
                    put("pricePerCoconut", inv.pricePerCoconut)
                    put("transportationCharges", inv.transportationCharges)
                    put("additionalCharges", inv.additionalCharges)
                    put("otherExpenses", inv.otherExpenses)
                    put("advancePayment", inv.advancePayment)
                    if (inv.paymentStatusOverride != null) put("paymentStatusOverride", inv.paymentStatusOverride) else put("paymentStatusOverride", JSONObject.NULL)
                    put("importantNoteEnabled", inv.importantNoteEnabled)
                    put("importantNoteText", inv.importantNoteText)
                    put("createdAtMillis", inv.createdAtMillis)
                    put("updatedAtMillis", inv.updatedAtMillis)
                }
            )
        }
        root.put("invoices", invoicesArr)

        val paymentsArr = JSONArray()
        payload.payments.forEach { p ->
            paymentsArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("invoiceId", p.invoiceId)
                    put("amount", p.amount)
                    put("paymentDateMillis", p.paymentDateMillis)
                    put("paymentMode", p.paymentMode)
                    put("referenceNote", p.referenceNote)
                }
            )
        }
        root.put("payments", paymentsArr)

        return root.toString(2)
    }

    fun parseFromJson(rawJson: String): BackupPayload {
        val root = JSONObject(rawJson)
        val version = root.optInt("schemaVersion", 0)
        require(version >= 1 && root.has("invoices")) {
            "Invalid backup file format."
        }

        val sObj = root.optJSONObject("settings")
        val settings = if (sObj != null) {
            BusinessSettingsEntity(
                id = 1,
                businessName = sObj.optString("businessName", "MADESH TENDER COCONUT"),
                businessTagline = sObj.optString("businessTagline", "COCONUT CATERING SERVICES"),
                ownerName = sObj.optString("ownerName", "Madesh"),
                phone = sObj.optString("phone", ""),
                address = sObj.optString("address", "India"),
                gstOrRegNo = sObj.optString("gstOrRegNo", ""),
                upiId = sObj.optString("upiId", ""),
                defaultPricePerCoconut = sObj.optDouble("defaultPricePerCoconut", 45.0),
                defaultTransportCharge = sObj.optDouble("defaultTransportCharge", 500.0),
                defaultImportantNote = sObj.optString("defaultImportantNote", BillingConstants.DEFAULT_IMPORTANT_NOTE),
                defaultThankYouMessage = sObj.optString("defaultThankYouMessage", BillingConstants.DEFAULT_THANK_YOU),
                invoicePrefix = sObj.optString("invoicePrefix", "MTC"),
                nextInvoiceSequence = sObj.optInt("nextInvoiceSequence", 1001),
                currencySymbol = sObj.optString("currencySymbol", "₹"),
                themeMode = sObj.optString("themeMode", "Light"),
                showLogoOnPdf = sObj.optBoolean("showLogoOnPdf", true)
            )
        } else {
            BusinessSettingsEntity()
        }

        val customers = mutableListOf<CustomerEntity>()
        val cArr = root.optJSONArray("customers") ?: JSONArray()
        for (i in 0 until cArr.length()) {
            val obj = cArr.getJSONObject(i)
            customers.add(
                CustomerEntity(
                    id = obj.getLong("id"),
                    name = obj.getString("name"),
                    phone = obj.optString("phone", ""),
                    address = obj.optString("address", ""),
                    notes = obj.optString("notes", ""),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                )
            )
        }

        val invoices = mutableListOf<InvoiceEntity>()
        val iArr = root.getJSONArray("invoices")
        for (i in 0 until iArr.length()) {
            val obj = iArr.getJSONObject(i)
            invoices.add(
                InvoiceEntity(
                    id = obj.getLong("id"),
                    invoiceNumber = obj.getString("invoiceNumber"),
                    invoiceDateMillis = obj.getLong("invoiceDateMillis"),
                    customerId = if (obj.isNull("customerId")) null else obj.optLong("customerId"),
                    customerName = obj.getString("customerName"),
                    customerPhone = obj.optString("customerPhone", ""),
                    eventName = obj.optString("eventName", ""),
                    eventDateMillis = obj.optLong("eventDateMillis", obj.getLong("invoiceDateMillis")),
                    deliveryAddress = obj.optString("deliveryAddress", ""),
                    eventLocation = obj.optString("eventLocation", ""),
                    deliveryInstructions = obj.optString("deliveryInstructions", ""),
                    coconutQuantity = obj.getInt("coconutQuantity"),
                    pricePerCoconut = obj.getDouble("pricePerCoconut"),
                    transportationCharges = obj.optDouble("transportationCharges", 0.0),
                    additionalCharges = obj.optDouble("additionalCharges", 0.0),
                    otherExpenses = obj.optDouble("otherExpenses", 0.0),
                    advancePayment = obj.optDouble("advancePayment", 0.0),
                    paymentStatusOverride = if (obj.isNull("paymentStatusOverride")) null else obj.optString("paymentStatusOverride"),
                    importantNoteEnabled = obj.optBoolean("importantNoteEnabled", true),
                    importantNoteText = obj.optString("importantNoteText", BillingConstants.DEFAULT_IMPORTANT_NOTE),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            )
        }

        val payments = mutableListOf<PaymentRecordEntity>()
        val pArr = root.optJSONArray("payments") ?: JSONArray()
        for (i in 0 until pArr.length()) {
            val obj = pArr.getJSONObject(i)
            payments.add(
                PaymentRecordEntity(
                    id = obj.getLong("id"),
                    invoiceId = obj.getLong("invoiceId"),
                    amount = obj.getDouble("amount"),
                    paymentDateMillis = obj.getLong("paymentDateMillis"),
                    paymentMode = obj.optString("paymentMode", "Cash"),
                    referenceNote = obj.optString("referenceNote", "")
                )
            )
        }

        return BackupPayload(
            settings = settings,
            customers = customers,
            invoices = invoices,
            payments = payments
        )
    }
}
