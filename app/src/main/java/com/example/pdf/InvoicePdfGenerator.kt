package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.BusinessSettingsEntity
import com.example.data.InvoiceEntity
import com.example.data.PaymentStatus
import com.example.util.FormatUtils
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

object InvoicePdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    private val COLOR_FOREST = Color.rgb(23, 75, 53)       // #174B35
    private val COLOR_COCONUT = Color.rgb(47, 128, 96)     // #2F8060
    private val COLOR_TEAL = Color.rgb(14, 159, 138)       // #0E9F8A
    private val COLOR_CREAM = Color.rgb(243, 237, 224)     // #F3EDE0
    private val COLOR_CREAM_SOFT = Color.rgb(248, 249, 246)// #F8F9F6
    private val COLOR_HUSK = Color.rgb(152, 107, 77)       // #986B4D
    private val COLOR_TEXT = Color.rgb(32, 41, 35)         // #202923
    private val COLOR_MUTED = Color.rgb(129, 138, 131)     // #818A83
    private val COLOR_BORDER = Color.rgb(232, 236, 232)    // #E8ECE8

    fun generateInvoicePdf(
        context: Context,
        invoice: InvoiceEntity,
        settings: BusinessSettingsEntity
    ): File {
        val dir = File(context.filesDir, "invoices").apply { mkdirs() }
        val safeName = invoice.invoiceNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(dir, "$safeName.pdf")
        val sym = settings.currencySymbol.ifBlank { "₹" }

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        canvas.drawColor(Color.WHITE)

        val contentWidth = PAGE_WIDTH - (MARGIN * 2)

        // 1. Minimal Soft Cream Top Header Band with Forest Green Brand Identity
        val headerHeight = 112f
        val creamHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_CREAM }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), headerHeight, creamHeaderPaint)

        val forestBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_FOREST }
        canvas.drawRect(0f, headerHeight, PAGE_WIDTH.toFloat(), headerHeight + 4f, forestBarPaint)

        val titleStartX = if (settings.showLogoOnPdf) {
            drawMinimalVectorCoconutLogo(canvas, MARGIN, 24f, 44f)
            MARGIN + 56f
        } else {
            MARGIN
        }

        val brandTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_FOREST
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            settings.businessName.ifBlank { "MADESH TENDER COCONUT" },
            titleStartX,
            38f,
            brandTitlePaint
        )

        val taglinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_HUSK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText(
            settings.businessTagline.ifBlank { "COCONUT CATERING SERVICES" },
            titleStartX,
            53f,
            taglinePaint
        )

        val contactParts = buildList {
            if (settings.address.isNotBlank()) add(settings.address)
            if (settings.phone.isNotBlank()) add("Ph: ${settings.phone}")
            if (settings.gstOrRegNo.isNotBlank()) add("Reg/GST: ${settings.gstOrRegNo}")
        }.joinToString("  •  ")

        if (contactParts.isNotBlank()) {
            val contactPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MUTED
                textSize = 8.8f
            }
            drawWrappedText(
                canvas = canvas,
                text = contactParts,
                paint = contactPaint,
                x = titleStartX,
                y = 63f,
                width = (contentWidth * 0.56f).roundToInt()
            )
        }

        // Invoice Badge (Right)
        val invoiceLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_FOREST
            textSize = 19f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.1f
        }
        canvas.drawText("INVOICE", PAGE_WIDTH - MARGIN, 38f, invoiceLabelPaint)

        val invoiceMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 9.8f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("No: ${invoice.invoiceNumber}", PAGE_WIDTH - MARGIN, 57f, invoiceMetaPaint)
        canvas.drawText(
            "Date: ${FormatUtils.formatDate(invoice.invoiceDateMillis)}",
            PAGE_WIDTH - MARGIN,
            72f,
            invoiceMetaPaint
        )

        var y = headerHeight + 22f

        // 2. Customer & Event Info Cards
        val cardGap = 14f
        val colWidth = (contentWidth - cardGap) / 2f
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_CREAM_SOFT }
        val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_COCONUT
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 9.4f
        }

        val custAddressLayout = buildStaticLayout(
            invoice.deliveryAddress.ifBlank { "Address not specified" },
            bodyPaint,
            (colWidth - 24f).roundToInt()
        )
        val eventFullText = buildString {
            append(invoice.eventName.ifBlank { "Coconut Catering Event" })
            if (invoice.eventLocation.isNotBlank()) {
                append("\nVenue: ${invoice.eventLocation}")
            }
            if (invoice.deliveryInstructions.isNotBlank()) {
                append("\nNote: ${invoice.deliveryInstructions}")
            }
        }
        val eventLayout = buildStaticLayout(
            eventFullText,
            bodyPaint,
            (colWidth - 24f).roundToInt()
        )

        val leftCardHeight = 64f + custAddressLayout.height
        val rightCardHeight = 76f + eventLayout.height
        val boxHeight = maxOf(leftCardHeight, rightCardHeight, 102f)

        val leftRect = RectF(MARGIN, y, MARGIN + colWidth, y + boxHeight)
        canvas.drawRoundRect(leftRect, 10f, 10f, cardBgPaint)
        canvas.drawRoundRect(leftRect, 10f, 10f, cardStrokePaint)

        canvas.drawText("BILLED TO", MARGIN + 12f, y + 20f, labelPaint)
        canvas.drawText(
            invoice.customerName.ifBlank { "Customer" },
            MARGIN + 12f,
            y + 36f,
            boldBodyPaint
        )
        val phoneText = if (invoice.customerPhone.isNotBlank()) "Mobile: ${invoice.customerPhone}" else "Mobile: —"
        canvas.drawText(phoneText, MARGIN + 12f, y + 51f, bodyPaint)
        drawStaticLayout(canvas, custAddressLayout, MARGIN + 12f, y + 57f)

        val rightX = MARGIN + colWidth + cardGap
        val rightRect = RectF(rightX, y, rightX + colWidth, y + boxHeight)
        canvas.drawRoundRect(rightRect, 10f, 10f, cardBgPaint)
        canvas.drawRoundRect(rightRect, 10f, 10f, cardStrokePaint)

        canvas.drawText("EVENT DETAILS", rightX + 12f, y + 20f, labelPaint)
        canvas.drawText(
            "Event Date: ${FormatUtils.formatDate(invoice.eventDateMillis)}",
            rightX + 12f,
            y + 35f,
            boldBodyPaint
        )
        drawStaticLayout(canvas, eventLayout, rightX + 12f, y + 42f)

        val status = invoice.effectiveStatus
        val (statusBgColor, statusTextColor) = when (status) {
            PaymentStatus.PAID -> Color.rgb(228, 243, 235) to COLOR_FOREST
            PaymentStatus.PARTIAL -> Color.rgb(247, 239, 226) to COLOR_HUSK
            PaymentStatus.UNPAID -> Color.rgb(252, 236, 236) to Color.rgb(180, 60, 60)
        }
        val statusPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = statusBgColor }
        val statusLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusTextColor
            textSize = 8.6f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val statusStr = status.label.uppercase()
        val pillWidth = statusLabelPaint.measureText(statusStr) + 18f
        val pillTop = y + boxHeight - 28f
        canvas.drawRoundRect(
            RectF(rightX + 12f, pillTop, rightX + 12f + pillWidth, pillTop + 18f),
            9f,
            9f,
            statusPillPaint
        )
        canvas.drawText(statusStr, rightX + 21f, pillTop + 12.5f, statusLabelPaint)

        y += boxHeight + 20f

        // 3. Billing Items Table
        val tableHeaderHeight = 30f
        canvas.drawRoundRect(
            RectF(MARGIN, y, MARGIN + contentWidth, y + tableHeaderHeight),
            8f,
            8f,
            forestBarPaint
        )
        val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val thRightPaint = TextPaint(thPaint).apply { textAlign = Paint.Align.RIGHT }

        val colDescX = MARGIN + 12f
        val colQtyRightX = MARGIN + contentWidth * 0.62f
        val colRateRightX = MARGIN + contentWidth * 0.79f
        val colAmtRightX = MARGIN + contentWidth - 12f

        canvas.drawText("DESCRIPTION", colDescX, y + 19f, thPaint)
        canvas.drawText("QTY", colQtyRightX, y + 19f, thRightPaint)
        canvas.drawText("RATE", colRateRightX, y + 19f, thRightPaint)
        canvas.drawText("AMOUNT", colAmtRightX, y + 19f, thRightPaint)

        y += tableHeaderHeight

        val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 10.2f
        }
        val rowRightPaint = TextPaint(rowPaint).apply { textAlign = Paint.Align.RIGHT }
        val rowBoldRightPaint = TextPaint(rowRightPaint).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val rowSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.6f
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            strokeWidth = 0.8f
        }
        val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_CREAM_SOFT }

        // Row 1: Tender Coconut Supply
        val row1H = 40f
        canvas.drawRect(MARGIN, y, MARGIN + contentWidth, y + row1H, zebraPaint)
        canvas.drawText("Fresh Tender Coconut Catering Supply", colDescX, y + 17f, rowPaint)
        canvas.drawText("Complimentary coconut cutting service included", colDescX, y + 30f, rowSubPaint)
        canvas.drawText("${FormatUtils.formatNumber(invoice.coconutQuantity)} pcs", colQtyRightX, y + 21f, rowRightPaint)
        canvas.drawText(FormatUtils.formatCurrency(invoice.pricePerCoconut, sym), colRateRightX, y + 21f, rowRightPaint)
        canvas.drawText(FormatUtils.formatCurrency(invoice.coconutAmount, sym), colAmtRightX, y + 21f, rowBoldRightPaint)
        y += row1H
        canvas.drawLine(MARGIN, y, MARGIN + contentWidth, y, dividerPaint)

        // Row 2: Transportation Charges
        val row2H = 32f
        canvas.drawText("Transportation & Delivery Charges", colDescX, y + 20f, rowPaint)
        canvas.drawText("—", colQtyRightX, y + 20f, rowRightPaint)
        canvas.drawText("—", colRateRightX, y + 20f, rowRightPaint)
        canvas.drawText(FormatUtils.formatCurrency(invoice.transportationCharges, sym), colAmtRightX, y + 20f, rowBoldRightPaint)
        y += row2H
        canvas.drawLine(MARGIN, y, MARGIN + contentWidth, y, dividerPaint)

        // Row 3: Additional Service Charges
        if (invoice.additionalCharges > 0.0) {
            val row3H = 32f
            canvas.drawRect(MARGIN, y, MARGIN + contentWidth, y + row3H, zebraPaint)
            canvas.drawText("Additional Service Charges", colDescX, y + 20f, rowPaint)
            canvas.drawText("—", colQtyRightX, y + 20f, rowRightPaint)
            canvas.drawText("—", colRateRightX, y + 20f, rowRightPaint)
            canvas.drawText(FormatUtils.formatCurrency(invoice.additionalCharges, sym), colAmtRightX, y + 20f, rowBoldRightPaint)
            y += row3H
            canvas.drawLine(MARGIN, y, MARGIN + contentWidth, y, dividerPaint)
        }

        // Row 4: Other Expenses
        if (invoice.otherExpenses > 0.0) {
            val row4H = 32f
            canvas.drawText("Other Expenses", colDescX, y + 20f, rowPaint)
            canvas.drawText("—", colQtyRightX, y + 20f, rowRightPaint)
            canvas.drawText("—", colRateRightX, y + 20f, rowRightPaint)
            canvas.drawText(FormatUtils.formatCurrency(invoice.otherExpenses, sym), colAmtRightX, y + 20f, rowBoldRightPaint)
            y += row4H
            canvas.drawLine(MARGIN, y, MARGIN + contentWidth, y, dividerPaint)
        }

        y += 18f

        // 4. Totals Panel (Right) + UPI Payment Details (Left)
        val totalsWidth = 240f
        val totalsX = MARGIN + contentWidth - totalsWidth

        if (settings.upiId.isNotBlank()) {
            val upiBox = RectF(MARGIN, y, totalsX - 18f, y + 72f)
            val upiBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(233, 242, 237) }
            canvas.drawRoundRect(upiBox, 10f, 10f, upiBg)
            canvas.drawText("PAYMENT DETAILS", MARGIN + 12f, y + 20f, labelPaint)
            canvas.drawText("UPI ID: ${settings.upiId}", MARGIN + 12f, y + 38f, boldBodyPaint)
            if (settings.ownerName.isNotBlank()) {
                canvas.drawText("Account: ${settings.ownerName}", MARGIN + 12f, y + 54f, bodyPaint)
            }
        }

        val summaryLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 9.8f
        }
        val summaryValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 10.2f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        var ty = y + 14f
        canvas.drawText("Coconut Charges", totalsX + 8f, ty, summaryLabelPaint)
        canvas.drawText(FormatUtils.formatCurrency(invoice.coconutAmount, sym), PAGE_WIDTH - MARGIN - 8f, ty, summaryValuePaint)
        ty += 18f

        canvas.drawText("Transport & Other Charges", totalsX + 8f, ty, summaryLabelPaint)
        canvas.drawText(FormatUtils.formatCurrency(invoice.totalExtraCharges, sym), PAGE_WIDTH - MARGIN - 8f, ty, summaryValuePaint)
        ty += 14f

        // Grand Total Pill
        canvas.drawRoundRect(
            RectF(totalsX, ty, PAGE_WIDTH - MARGIN, ty + 28f),
            8f,
            8f,
            forestBarPaint
        )
        val gtLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val gtValuePaint = TextPaint(gtLabelPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("GRAND TOTAL", totalsX + 10f, ty + 18f, gtLabelPaint)
        canvas.drawText(FormatUtils.formatCurrency(invoice.grandTotal, sym), PAGE_WIDTH - MARGIN - 10f, ty + 18f, gtValuePaint)
        ty += 42f

        val advLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_COCONUT
            textSize = 10.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val advValuePaint = TextPaint(advLabelPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Advance Paid", totalsX + 8f, ty, advLabelPaint)
        canvas.drawText("- ${FormatUtils.formatCurrency(invoice.advancePayment, sym)}", PAGE_WIDTH - MARGIN - 8f, ty, advValuePaint)
        ty += 14f

        val balBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (invoice.balanceDue <= 0.01) Color.rgb(228, 243, 235) else COLOR_CREAM
        }
        canvas.drawRoundRect(RectF(totalsX, ty, PAGE_WIDTH - MARGIN, ty + 30f), 8f, 8f, balBgPaint)
        canvas.drawRoundRect(RectF(totalsX, ty, PAGE_WIDTH - MARGIN, ty + 30f), 8f, 8f, cardStrokePaint)

        val balLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (invoice.balanceDue <= 0.01) COLOR_FOREST else COLOR_HUSK
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val balValuePaint = TextPaint(balLabelPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("BALANCE PAYABLE", totalsX + 10f, ty + 19f, balLabelPaint)
        canvas.drawText(FormatUtils.formatCurrency(invoice.balanceDue, sym), PAGE_WIDTH - MARGIN - 10f, ty + 19f, balValuePaint)

        y = maxOf(ty + 48f, y + 110f)

        // 5. Bordered Important Note Information Section
        if (invoice.importantNoteEnabled && invoice.importantNoteText.isNotBlank()) {
            val noteTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT
                textSize = 9.3f
            }
            val noteLayout = buildStaticLayout(
                invoice.importantNoteText.trim(),
                noteTextPaint,
                (contentWidth - 28f).roundToInt()
            )
            val noteBoxHeight = 36f + noteLayout.height
            val noteRect = RectF(MARGIN, y, MARGIN + contentWidth, y + noteBoxHeight)
            val noteBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_CREAM }
            val noteBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_HUSK
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val noteStripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_HUSK }

            canvas.drawRoundRect(noteRect, 10f, 10f, noteBgPaint)
            canvas.drawRoundRect(noteRect, 10f, 10f, noteBorderPaint)
            canvas.drawRect(MARGIN, y + 6f, MARGIN + 4f, y + noteBoxHeight - 6f, noteStripePaint)

            val noteTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_HUSK
                textSize = 9.2f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.06f
            }
            canvas.drawText("IMPORTANT NOTE", MARGIN + 14f, y + 18f, noteTitlePaint)
            drawStaticLayout(canvas, noteLayout, MARGIN + 14f, y + 25f)
            y += noteBoxHeight + 16f
        }

        // 6. Footer & Thank-You Message
        val footerTop = maxOf(y + 10f, PAGE_HEIGHT - 84f)
        canvas.drawLine(MARGIN, footerTop, PAGE_WIDTH - MARGIN, footerTop, dividerPaint)

        val thankYouText = settings.defaultThankYouMessage.ifBlank {
            "Thank you for choosing ${settings.businessName}!"
        }
        val tyLayout = buildStaticLayout(
            thankYouText,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_FOREST
                textSize = 9.8f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            },
            (contentWidth * 0.62f).roundToInt()
        )
        drawStaticLayout(canvas, tyLayout, MARGIN, footerTop + 12f)

        val sigPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.8f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Authorized Signatory", PAGE_WIDTH - MARGIN, footerTop + 32f, sigPaint)
        canvas.drawText(settings.businessName, PAGE_WIDTH - MARGIN, footerTop + 45f, sigPaint)

        document.finishPage(page)

        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()

        return outFile
    }

    private fun drawMinimalVectorCoconutLogo(canvas: Canvas, left: Float, top: Float, size: Float) {
        val strawPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_HUSK
            strokeWidth = size * 0.075f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(
            left + size * 0.56f,
            top + size * 0.34f,
            left + size * 0.75f,
            top + size * 0.10f,
            strawPaint
        )

        val shellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_FOREST }
        canvas.drawOval(
            RectF(left + size * 0.14f, top + size * 0.24f, left + size * 0.86f, top + size * 0.90f),
            shellPaint
        )

        val creamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawOval(
            RectF(left + size * 0.24f, top + size * 0.22f, left + size * 0.76f, top + size * 0.42f),
            creamPaint
        )

        val waterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_TEAL }
        canvas.drawOval(
            RectF(left + size * 0.34f, top + size * 0.27f, left + size * 0.66f, top + size * 0.37f),
            waterPaint
        )
    }

    fun renderPdfToBitmaps(pdfFile: File): List<Bitmap> {
        if (!pdfFile.exists()) return emptyList()
        val bitmaps = mutableListOf<Bitmap>()
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                val scale = 2.4f
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val width = (page.width * scale).roundToInt()
                        val height = (page.height * scale).roundToInt()
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bitmap)
                    }
                }
            }
        }
        return bitmaps
    }

    private fun buildStaticLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(40))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.05f)
            .build()
    }

    private fun drawStaticLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int
    ) {
        val layout = buildStaticLayout(text, paint, width)
        drawStaticLayout(canvas, layout, x, y)
    }
}
