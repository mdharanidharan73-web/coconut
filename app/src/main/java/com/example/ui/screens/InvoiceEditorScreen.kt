package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BillingConstants
import com.example.data.CustomerEntity
import com.example.data.InvoiceEntity
import com.example.data.PaymentStatus
import com.example.ui.components.DatePickerField
import com.example.ui.components.PaymentSuccessOverlay
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoconutCream
import com.example.ui.theme.CoconutGreen
import com.example.ui.theme.FinancialTotalStyle
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestTintSoft
import com.example.ui.theme.HuskBrown
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.util.FormatUtils
import com.example.viewmodel.BillingViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceEditorScreen(
    viewModel: BillingViewModel,
    existingInvoiceId: Long?,
    prefillCustomerId: Long?,
    customers: List<CustomerEntity>,
    onBack: () -> Unit,
    onSavedAndPreview: (Long) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var showSuccessOverlay by remember { mutableStateOf(false) }
    var currencySymbol by remember { mutableStateOf("₹") }

    var loadedId by remember { mutableLongStateOf(0L) }
    var linkedCustomerId by remember { mutableStateOf<Long?>(prefillCustomerId) }
    var invoiceNumber by remember { mutableStateOf("") }
    var invoiceDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var deliveryAddress by remember { mutableStateOf("") }
    var eventName by remember { mutableStateOf("") }
    var eventDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var eventLocation by remember { mutableStateOf("") }
    var deliveryInstructions by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("100") }
    var priceText by remember { mutableStateOf("") }
    var transportText by remember { mutableStateOf("0") }
    var additionalText by remember { mutableStateOf("0") }
    var otherExpensesText by remember { mutableStateOf("0") }
    var advanceText by remember { mutableStateOf("0") }
    var statusOverride by remember { mutableStateOf<String?>(null) }
    var importantNoteEnabled by remember { mutableStateOf(true) }
    var importantNoteText by remember { mutableStateOf(BillingConstants.DEFAULT_IMPORTANT_NOTE) }
    var createdAtMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var showCustomerPicker by remember { mutableStateOf(false) }
    var showSliceCue by remember { mutableStateOf(true) }

    // Validation error states
    var invoiceNumberError by remember { mutableStateOf<String?>(null) }
    var customerNameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var quantityError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }
    var advanceError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(existingInvoiceId, prefillCustomerId) {
        isLoading = true
        val settings = viewModel.getSettingsOnce()
        currencySymbol = settings.currencySymbol.ifBlank { "₹" }
        if (existingInvoiceId != null && existingInvoiceId > 0L) {
            val inv = viewModel.getInvoiceById(existingInvoiceId)
            if (inv != null) {
                loadedId = inv.id
                linkedCustomerId = inv.customerId
                invoiceNumber = inv.invoiceNumber
                invoiceDateMillis = inv.invoiceDateMillis
                customerName = inv.customerName
                customerPhone = inv.customerPhone
                deliveryAddress = inv.deliveryAddress
                eventName = inv.eventName
                eventDateMillis = inv.eventDateMillis
                eventLocation = inv.eventLocation
                deliveryInstructions = inv.deliveryInstructions
                quantityText = inv.coconutQuantity.toString()
                priceText = inv.pricePerCoconut.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
                transportText = inv.transportationCharges.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
                additionalText = inv.additionalCharges.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
                otherExpensesText = inv.otherExpenses.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
                advanceText = inv.advancePayment.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
                statusOverride = inv.paymentStatusOverride
                importantNoteEnabled = inv.importantNoteEnabled
                importantNoteText = inv.importantNoteText
                createdAtMillis = inv.createdAtMillis
            }
        } else {
            invoiceNumber = viewModel.getNextInvoiceNumber()
            priceText = settings.defaultPricePerCoconut.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
            transportText = settings.defaultTransportCharge.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
            importantNoteText = settings.defaultImportantNote.ifBlank { BillingConstants.DEFAULT_IMPORTANT_NOTE }
            if (prefillCustomerId != null && prefillCustomerId > 0L) {
                viewModel.getCustomerById(prefillCustomerId)?.let { c ->
                    linkedCustomerId = c.id
                    customerName = c.name
                    customerPhone = c.phone
                    deliveryAddress = c.address
                }
            }
        }
        isLoading = false
    }

    // Live automatic calculations
    val qty = quantityText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val rate = priceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val transport = transportText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val additional = additionalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val otherExpenses = otherExpensesText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val advance = advanceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val coconutAmount = qty * rate
    val grandTotal = coconutAmount + transport + additional + otherExpenses
    val balanceDue = (grandTotal - advance).coerceAtLeast(0.0)

    val computedAutoStatus = when {
        grandTotal > 0.0 && advance >= grandTotal - 0.01 -> PaymentStatus.PAID
        advance > 0.01 -> PaymentStatus.PARTIAL
        else -> PaymentStatus.UNPAID
    }

    fun validateAndBuildInvoice(): InvoiceEntity? {
        var valid = true
        if (invoiceNumber.isBlank()) {
            invoiceNumberError = "Invoice number is required"
            valid = false
        }
        if (customerName.isBlank()) {
            customerNameError = "Customer name is required"
            valid = false
        }
        val cleanPhone = customerPhone.trim()
        if (cleanPhone.isNotEmpty() && cleanPhone.filter { it.isDigit() }.length < 10) {
            phoneError = "Enter a valid 10-digit mobile number"
            valid = false
        }
        val parsedQty = quantityText.toIntOrNull()
        if (parsedQty == null || parsedQty <= 0) {
            quantityError = "Enter quantity > 0"
            valid = false
        }
        val parsedRate = priceText.toDoubleOrNull()
        if (parsedRate == null || parsedRate <= 0.0) {
            priceError = "Enter rate > 0"
            valid = false
        }
        val parsedTransport = transportText.toDoubleOrNull() ?: 0.0
        val parsedAdditional = additionalText.toDoubleOrNull() ?: 0.0
        val parsedOther = otherExpensesText.toDoubleOrNull() ?: 0.0
        val parsedAdvance = advanceText.toDoubleOrNull() ?: 0.0
        if (parsedAdvance < 0.0) {
            advanceError = "Cannot be negative"
            valid = false
        }
        if (!valid) return null

        return InvoiceEntity(
            id = loadedId,
            invoiceNumber = invoiceNumber.trim(),
            invoiceDateMillis = invoiceDateMillis,
            customerId = linkedCustomerId,
            customerName = customerName.trim(),
            customerPhone = cleanPhone,
            eventName = eventName.trim(),
            eventDateMillis = eventDateMillis,
            deliveryAddress = deliveryAddress.trim(),
            eventLocation = eventLocation.trim(),
            deliveryInstructions = deliveryInstructions.trim(),
            coconutQuantity = parsedQty!!,
            pricePerCoconut = parsedRate!!,
            transportationCharges = parsedTransport.coerceAtLeast(0.0),
            additionalCharges = parsedAdditional.coerceAtLeast(0.0),
            otherExpenses = parsedOther.coerceAtLeast(0.0),
            advancePayment = parsedAdvance.coerceAtLeast(0.0),
            paymentStatusOverride = statusOverride,
            importantNoteEnabled = importantNoteEnabled,
            importantNoteText = importantNoteText.trim(),
            createdAtMillis = createdAtMillis,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (loadedId > 0L) "Edit Catering Order" else "Create Catering Order",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = PrimaryText,
                        navigationIconContentColor = PrimaryText
                    )
                )
            },
            bottomBar = {
                if (!isLoading) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Grand Total ${FormatUtils.formatCurrency(grandTotal, currencySymbol)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SecondaryText
                                    )
                                    Text(
                                        text = "Balance: ${FormatUtils.formatCurrency(balanceDue, currencySymbol)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ForestGreen,
                                        modifier = Modifier.testTag("live_balance_due_text")
                                    )
                                }
                                Text(
                                    text = "$qty coconuts",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HuskBrown
                                )
                            }

                            Button(
                                onClick = {
                                    val inv = validateAndBuildInvoice() ?: return@Button
                                    isSaving = true
                                    scope.launch {
                                        viewModel.saveInvoice(inv).onSuccess { savedId ->
                                            showSuccessOverlay = true
                                            delay(650)
                                            showSuccessOverlay = false
                                            onSavedAndPreview(savedId)
                                        }.onFailure { err ->
                                            onShowMessage(err.message ?: "Failed to save order")
                                        }
                                        isSaving = false
                                    }
                                },
                                enabled = !isSaving,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("save_preview_pdf_button")
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "SAVE ORDER / GENERATE BILL",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            if (isLoading) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = ForestGreen)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // SECTION A – CUSTOMER DETAILS
                    EditorSectionCard(
                        sectionTag = "SECTION A",
                        title = "Customer Details",
                        trailingAction = if (customers.isNotEmpty()) {
                            {
                                TextButton(onClick = { showCustomerPicker = true }) {
                                    Icon(
                                        imageVector = Icons.Outlined.People,
                                        contentDescription = null,
                                        tint = ForestGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Pick Saved", color = ForestGreen)
                                }
                            }
                        } else null
                    ) {
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = {
                                customerName = it
                                customerNameError = null
                            },
                            label = { Text("Customer Name *") },
                            shape = RoundedCornerShape(12.dp),
                            isError = customerNameError != null,
                            supportingText = customerNameError?.let { { Text(it) } },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_name_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = {
                                customerPhone = it
                                phoneError = null
                            },
                            label = { Text("Mobile Number") },
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            isError = phoneError != null,
                            supportingText = phoneError?.let { { Text(it) } },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_phone_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = deliveryAddress,
                            onValueChange = { deliveryAddress = it },
                            label = { Text("Customer Address") },
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delivery_address_input")
                        )
                    }

                    // SECTION B – EVENT DETAILS
                    EditorSectionCard(sectionTag = "SECTION B", title = "Event Details") {
                        OutlinedTextField(
                            value = eventName,
                            onValueChange = { eventName = it },
                            label = { Text("Event Name (e.g. Wedding, Temple Festival)") },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("event_name_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        DatePickerField(
                            label = "Event Date",
                            dateMillis = eventDateMillis,
                            onDateSelected = { eventDateMillis = it }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = eventLocation,
                            onValueChange = { eventLocation = it },
                            label = { Text("Event Location / Venue Hall") },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("event_location_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = deliveryInstructions,
                            onValueChange = { deliveryInstructions = it },
                            label = { Text("Delivery Instructions (optional)") },
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delivery_instructions_input")
                        )
                    }

                    // SECTION C – COCONUT DETAILS (with realistic product photo + 2D slice cue + stepper)
                    EditorSectionCard(
                        sectionTag = "SECTION C",
                        title = "Coconut Details",
                        trailingAction = {
                            AnimatedVisibility(visible = showSliceCue) {
                                CoconutSliceMiniCue(
                                    triggerKey = qty,
                                    onDismiss = { showSliceCue = false }
                                )
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_coconut_product_thumb),
                                contentDescription = "Fresh green tender coconut",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Fresh Tender Coconut",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PrimaryText
                                )
                                Text(
                                    text = "Includes complimentary cutting service",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoconutGreen
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Amount: ${FormatUtils.formatCurrency(coconutAmount, currencySymbol)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ForestGreen
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Quantity with +/- stepper and direct text input
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CoconutCream,
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val next = (qty - 25).coerceAtLeast(0)
                                        quantityText = next.toString()
                                        quantityError = null
                                    }
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity by 25", tint = ForestGreen)
                                }
                            }

                            OutlinedTextField(
                                value = quantityText,
                                onValueChange = {
                                    quantityText = it
                                    quantityError = null
                                },
                                label = { Text("Coconut Quantity *") },
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                isError = quantityError != null,
                                supportingText = quantityError?.let { { Text(it) } },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("coconut_quantity_input")
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ForestTintSoft,
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val next = qty + 25
                                        quantityText = next.toString()
                                        quantityError = null
                                    }
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase quantity by 25", tint = ForestGreen)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = priceText,
                            onValueChange = {
                                priceText = it
                                priceError = null
                            },
                            label = { Text("Price per Coconut ($currencySymbol) *") },
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = priceError != null,
                            supportingText = priceError?.let { { Text(it) } },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("price_per_coconut_input")
                        )
                    }

                    // SECTION D – ADDITIONAL CHARGES
                    EditorSectionCard(sectionTag = "SECTION D", title = "Additional Charges") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = transportText,
                                onValueChange = { transportText = it },
                                label = { Text("Transportation ($currencySymbol)") },
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("transport_charges_input")
                            )
                            OutlinedTextField(
                                value = additionalText,
                                onValueChange = { additionalText = it },
                                label = { Text("Service Charges ($currencySymbol)") },
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("additional_charges_input")
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = otherExpensesText,
                            onValueChange = { otherExpensesText = it },
                            label = { Text("Other Expenses ($currencySymbol)") },
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("other_expenses_input")
                        )
                    }

                    // SECTION E – PAYMENT DETAILS & INVOICE INFO
                    EditorSectionCard(sectionTag = "SECTION E", title = "Payment & Invoice Details") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = invoiceNumber,
                                onValueChange = {
                                    invoiceNumber = it
                                    invoiceNumberError = null
                                },
                                label = { Text("Invoice Number *") },
                                shape = RoundedCornerShape(12.dp),
                                isError = invoiceNumberError != null,
                                supportingText = invoiceNumberError?.let { { Text(it) } },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("invoice_number_input")
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                DatePickerField(
                                    label = "Invoice Date",
                                    dateMillis = invoiceDateMillis,
                                    onDateSelected = { invoiceDateMillis = it }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = advanceText,
                            onValueChange = {
                                advanceText = it
                                advanceError = null
                            },
                            label = { Text("Advance Payment ($currencySymbol)") },
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = advanceError != null,
                            supportingText = advanceError?.let { { Text(it) } },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("advance_payment_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Payment Status",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = statusOverride == null,
                                    onClick = { statusOverride = null },
                                    label = { Text("Auto (${computedAutoStatus.label})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ForestTintSoft,
                                        selectedLabelColor = ForestGreen
                                    )
                                )
                            }
                            items(PaymentStatus.entries) { st ->
                                FilterChip(
                                    selected = statusOverride == st.name,
                                    onClick = { statusOverride = st.name },
                                    label = { Text(st.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CoconutCream,
                                        selectedLabelColor = PrimaryText
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CoconutCream,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SummaryRow("Coconut Amount", FormatUtils.formatCurrency(coconutAmount, currencySymbol))
                                SummaryRow(
                                    "Transport + Additional + Other",
                                    FormatUtils.formatCurrency(transport + additional + otherExpenses, currencySymbol)
                                )
                                HorizontalDivider(color = BorderSubtle)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Grand Total", style = MaterialTheme.typography.titleSmall, color = PrimaryText)
                                    Text(
                                        text = FormatUtils.formatCurrency(grandTotal, currencySymbol),
                                        style = FinancialTotalStyle,
                                        color = ForestGreen
                                    )
                                }
                                SummaryRow("Advance Paid", "- ${FormatUtils.formatCurrency(advance, currencySymbol)}")
                                SummaryRow(
                                    "Balance Amount",
                                    FormatUtils.formatCurrency(balanceDue, currencySymbol),
                                    bold = true,
                                    valueColor = if (balanceDue > 0.01) HuskBrown else ForestGreen
                                )
                            }
                        }
                    }

                    // IMPORTANT NOTE SECTION
                    EditorSectionCard(
                        sectionTag = "INVOICE NOTE",
                        title = "Important Note",
                        trailingAction = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (importantNoteEnabled) "Included" else "Hidden",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (importantNoteEnabled) ForestGreen else SecondaryText
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = importantNoteEnabled,
                                    onCheckedChange = { importantNoteEnabled = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = ForestGreen
                                    ),
                                    modifier = Modifier.testTag("important_note_switch")
                                )
                            }
                        }
                    ) {
                        if (importantNoteEnabled) {
                            OutlinedTextField(
                                value = importantNoteText,
                                onValueChange = { importantNoteText = it },
                                label = { Text("Editable Waste Disposal Note") },
                                shape = RoundedCornerShape(12.dp),
                                minLines = 4,
                                maxLines = 7,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("important_note_input")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(
                                onClick = { importantNoteText = BillingConstants.DEFAULT_IMPORTANT_NOTE }
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset to Default Note", color = ForestGreen)
                            }
                        } else {
                            Text(
                                text = "Important note is hidden for this bill.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        PaymentSuccessOverlay(
            visible = showSuccessOverlay,
            message = "Order Saved! Preparing Bill..."
        )
    }

    if (showCustomerPicker) {
        AlertDialog(
            onDismissRequest = { showCustomerPicker = false },
            title = { Text("Select Existing Customer") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(280.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(customers, key = { it.id }) { c ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    linkedCustomerId = c.id
                                    customerName = c.name
                                    customerPhone = c.phone
                                    if (c.address.isNotBlank()) deliveryAddress = c.address
                                    customerNameError = null
                                    phoneError = null
                                    showCustomerPicker = false
                                },
                            colors = CardDefaults.cardColors(containerColor = CoconutCream),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(c.name, style = MaterialTheme.typography.titleSmall, color = PrimaryText)
                                if (c.phone.isNotBlank()) {
                                    Text(c.phone, style = MaterialTheme.typography.bodySmall, color = ForestGreen)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomerPicker = false }) { Text("Close") }
            }
        )
    }
}

/**
 * Lightweight, skippable 2D coconut cutting slice transition indicator when quantity updates.
 */
@Composable
private fun CoconutSliceMiniCue(
    triggerKey: Int,
    onDismiss: () -> Unit
) {
    val sliceProgress = remember { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        sliceProgress.snapTo(0f)
        sliceProgress.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(ForestTintSoft)
            .clickable(onClick = onDismiss)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            drawOval(
                color = ForestGreen,
                topLeft = Offset(size.width * 0.15f, size.height * 0.25f),
                size = Size(size.width * 0.70f, size.height * 0.65f)
            )
            // Subtle slice line glide across top crown
            val p = sliceProgress.value
            drawLine(
                color = AccentTeal,
                start = Offset(size.width * 0.12f, size.height * 0.30f),
                end = Offset(size.width * (0.12f + 0.76f * p), size.height * 0.30f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "Fresh Cut",
            style = MaterialTheme.typography.labelSmall,
            color = ForestGreen
        )
    }
}

@Composable
private fun EditorSectionCard(
    sectionTag: String,
    title: String,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BorderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = sectionTag,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CoconutGreen
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryText
                    )
                }
                trailingAction?.invoke()
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = PrimaryText
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = SecondaryText
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium,
            color = valueColor
        )
    }
}
