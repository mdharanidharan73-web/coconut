package com.example.pdf

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.BusinessSettingsEntity
import com.example.data.InvoiceEntity
import com.example.util.FormatUtils
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ShareHelper {

    fun getFileUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun buildWhatsAppSummaryMessage(
        invoice: InvoiceEntity,
        settings: BusinessSettingsEntity
    ): String {
        val sym = settings.currencySymbol.ifBlank { "₹" }
        val business = settings.businessName.ifBlank { "MADESH TENDER COCONUT" }
        val customer = invoice.customerName.ifBlank { "Valued Customer" }
        val eventLine = if (invoice.eventName.isNotBlank()) {
            "\nEvent: ${invoice.eventName} (${FormatUtils.formatDate(invoice.eventDateMillis)})"
        } else ""
        val upiLine = if (settings.upiId.isNotBlank() && invoice.balanceDue > 0.0) {
            "\nUPI ID: ${settings.upiId}"
        } else ""

        return buildString {
            append("*$business*\n")
            append("_${settings.businessTagline}_\n\n")
            append("Dear $customer,\n")
            append("Please find your coconut catering invoice details below:\n\n")
            append("Invoice No: *${invoice.invoiceNumber}*\n")
            append("Date: ${FormatUtils.formatDate(invoice.invoiceDateMillis)}")
            append(eventLine)
            append("\nQuantity: ${FormatUtils.formatNumber(invoice.coconutQuantity)} Tender Coconuts @ ${FormatUtils.formatCurrency(invoice.pricePerCoconut, sym)}")
            if (invoice.transportationCharges > 0.0) {
                append("\nTransportation: ${FormatUtils.formatCurrency(invoice.transportationCharges, sym)}")
            }
            if (invoice.additionalCharges > 0.0) {
                append("\nAdditional Service Charges: ${FormatUtils.formatCurrency(invoice.additionalCharges, sym)}")
            }
            if (invoice.otherExpenses > 0.0) {
                append("\nOther Expenses: ${FormatUtils.formatCurrency(invoice.otherExpenses, sym)}")
            }
            append("\n\n*Grand Total:* ${FormatUtils.formatCurrency(invoice.grandTotal, sym)}")
            append("\n*Advance Paid:* ${FormatUtils.formatCurrency(invoice.advancePayment, sym)}")
            append("\n*Balance Payable:* ${FormatUtils.formatCurrency(invoice.balanceDue, sym)}")
            append("\nStatus: *${invoice.effectiveStatus.label.uppercase()}*")
            append(upiLine)
            append("\n\n${settings.defaultThankYouMessage}")
        }
    }

    fun sharePdfOnWhatsApp(
        context: Context,
        pdfFile: File,
        invoice: InvoiceEntity,
        settings: BusinessSettingsEntity
    ) {
        val uri = getFileUri(context, pdfFile)
        val message = buildWhatsAppSummaryMessage(invoice, settings)
        val whatsappPackage = findInstalledWhatsAppPackage(context)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, message)
            putExtra(Intent.EXTRA_SUBJECT, "Invoice ${invoice.invoiceNumber} - ${settings.businessName}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (whatsappPackage != null) {
                setPackage(whatsappPackage)
            }
        }

        try {
            if (whatsappPackage != null) {
                context.startActivity(intent)
            } else {
                val chooser = Intent.createChooser(intent, "Share Invoice via WhatsApp or Apps")
                context.startActivity(chooser)
            }
        } catch (_: Exception) {
            sharePdfGeneral(context, pdfFile, invoice, settings)
        }
    }

    fun sharePdfGeneral(
        context: Context,
        pdfFile: File,
        invoice: InvoiceEntity,
        settings: BusinessSettingsEntity
    ) {
        val uri = getFileUri(context, pdfFile)
        val message = buildWhatsAppSummaryMessage(invoice, settings)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, message)
            putExtra(Intent.EXTRA_SUBJECT, "Invoice ${invoice.invoiceNumber} - ${settings.businessName}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Invoice PDF"))
    }

    fun openPdfExternally(context: Context, pdfFile: File): Boolean {
        val uri = getFileUri(context, pdfFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Open PDF with"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareJsonBackup(context: Context, jsonContent: String, fileName: String) {
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(jsonContent)
        val uri = getFileUri(context, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Madesh Coconut Billing Backup")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Backup File"))
    }

    fun savePdfToDownloads(
        context: Context,
        sourceFile: File,
        displayName: String
    ): Result<String> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MadeshBillMaker")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val itemUri = resolver.insert(collection, values)
                    ?: throw IllegalStateException("Unable to create file in Downloads.")
                resolver.openOutputStream(itemUri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                } ?: throw IllegalStateException("Unable to open Downloads output stream.")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                "Saved to Downloads/MadeshBillMaker/$displayName"
            } else {
                throw UnsupportedOperationException("USE_SAF")
            }
        }
    }

    fun printPdf(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, newAttributes != oldAttributes)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(
            jobName,
            adapter,
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .build()
        )
    }

    private fun findInstalledWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
        val candidates = listOf("com.whatsapp", "com.whatsapp.w4b")
        return candidates.firstOrNull { pkg ->
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
