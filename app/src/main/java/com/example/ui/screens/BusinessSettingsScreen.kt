package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BillingConstants
import com.example.pdf.ShareHelper
import com.example.ui.components.CoconutBrandLogo
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestTintSoft
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.viewmodel.BillingViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessSettingsScreen(
    viewModel: BillingViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentSettings by viewModel.settings.collectAsStateWithLifecycle()

    var businessName by remember { mutableStateOf("") }
    var tagline by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var gstNo by remember { mutableStateOf("") }
    var upiId by remember { mutableStateOf("") }
    var defaultPrice by remember { mutableStateOf("") }
    var defaultTransport by remember { mutableStateOf("") }
    var invoicePrefix by remember { mutableStateOf("") }
    var nextSeq by remember { mutableStateOf("") }
    var currencySymbol by remember { mutableStateOf("₹") }
    var themeMode by remember { mutableStateOf("Light") }
    var showLogoOnPdf by remember { mutableStateOf(true) }
    var defaultNote by remember { mutableStateOf("") }
    var thankYouMessage by remember { mutableStateOf("") }

    var pendingBackupJson by remember { mutableStateOf<String?>(null) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentSettings) {
        businessName = currentSettings.businessName
        tagline = currentSettings.businessTagline
        ownerName = currentSettings.ownerName
        phone = currentSettings.phone
        address = currentSettings.address
        gstNo = currentSettings.gstOrRegNo
        upiId = currentSettings.upiId
        defaultPrice = currentSettings.defaultPricePerCoconut.toLong().toString()
        defaultTransport = currentSettings.defaultTransportCharge.toLong().toString()
        invoicePrefix = currentSettings.invoicePrefix
        nextSeq = currentSettings.nextInvoiceSequence.toString()
        currencySymbol = currentSettings.currencySymbol.ifBlank { "₹" }
        themeMode = currentSettings.themeMode.ifBlank { "Light" }
        showLogoOnPdf = currentSettings.showLogoOnPdf
        defaultNote = currentSettings.defaultImportantNote
        thankYouMessage = currentSettings.defaultThankYouMessage
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingBackupJson
        if (uri != null && json != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("Backup exported successfully")
            } catch (e: Exception) {
                onShowMessage("Export failed: ${e.message}")
            }
        }
        pendingBackupJson = null
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    it.readText()
                }
                if (!content.isNullOrBlank()) {
                    pendingRestoreJson = content
                } else {
                    onShowMessage("Selected backup file is empty")
                }
            } catch (e: Exception) {
                onShowMessage("Could not read backup file: ${e.message}")
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Business Settings", fontWeight = FontWeight.Bold) },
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
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SettingsCard(title = "Business Profile & Logo") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CoconutBrandLogo(size = 44.dp)
                    Column {
                        Text(
                            text = "MADESH TENDER COCONUT",
                            style = MaterialTheme.typography.titleSmall,
                            color = ForestGreen
                        )
                        Text(
                            text = "Minimal coconut vector branding",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text("Business Name") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Business Category / Tagline") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text("Owner / Greeting Name") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Business Contact Number") },
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Business Address") },
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("UPI ID (on PDF)") },
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = gstNo,
                        onValueChange = { gstNo = it },
                        label = { Text("GST / Reg No") },
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SettingsCard(title = "Defaults, Currency & Invoice Numbering") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = defaultPrice,
                        onValueChange = { defaultPrice = it },
                        label = { Text("Default Coconut Price ($currencySymbol)") },
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = defaultTransport,
                        onValueChange = { defaultTransport = it },
                        label = { Text("Default Transport ($currencySymbol)") },
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = invoicePrefix,
                        onValueChange = { invoicePrefix = it },
                        label = { Text("Invoice Prefix") },
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nextSeq,
                        onValueChange = { nextSeq = it },
                        label = { Text("Next Sequence #") },
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Currency Symbol", style = MaterialTheme.typography.labelMedium, color = SecondaryText)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("₹", "$", "€", "£").forEach { sym ->
                        FilterChip(
                            selected = currencySymbol == sym,
                            onClick = { currencySymbol = sym },
                            label = { Text(sym) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ForestTintSoft,
                                selectedLabelColor = ForestGreen
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            SettingsCard(title = "PDF Branding & Theme") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show Coconut Logo on A4 PDF", style = MaterialTheme.typography.titleSmall, color = PrimaryText)
                        Text("Display vector emblem in PDF header", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                    }
                    Switch(
                        checked = showLogoOnPdf,
                        onCheckedChange = { showLogoOnPdf = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = ForestGreen
                        )
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("App Theme", style = MaterialTheme.typography.labelMedium, color = SecondaryText)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Light", "Dark", "System").forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { themeMode = mode },
                            label = { Text(mode) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ForestTintSoft,
                                selectedLabelColor = ForestGreen
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = defaultNote,
                    onValueChange = { defaultNote = it },
                    label = { Text("Default Important Note") },
                    shape = RoundedCornerShape(12.dp),
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = thankYouMessage,
                    onValueChange = { thankYouMessage = it },
                    label = { Text("PDF Thank-You Message") },
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = {
                    scope.launch {
                        val updated = currentSettings.copy(
                            businessName = businessName.trim().ifBlank { "MADESH TENDER COCONUT" },
                            businessTagline = tagline.trim().ifBlank { "COCONUT CATERING SERVICES" },
                            ownerName = ownerName.trim().ifBlank { "Madesh" },
                            phone = phone.trim(),
                            address = address.trim(),
                            gstOrRegNo = gstNo.trim(),
                            upiId = upiId.trim(),
                            defaultPricePerCoconut = defaultPrice.toDoubleOrNull() ?: 45.0,
                            defaultTransportCharge = defaultTransport.toDoubleOrNull() ?: 0.0,
                            invoicePrefix = invoicePrefix.trim().ifBlank { "MTC" },
                            nextInvoiceSequence = nextSeq.toIntOrNull() ?: currentSettings.nextInvoiceSequence,
                            currencySymbol = currencySymbol.ifBlank { "₹" },
                            themeMode = themeMode,
                            showLogoOnPdf = showLogoOnPdf,
                            defaultImportantNote = defaultNote.trim().ifBlank { BillingConstants.DEFAULT_IMPORTANT_NOTE },
                            defaultThankYouMessage = thankYouMessage.trim().ifBlank { BillingConstants.DEFAULT_THANK_YOU }
                        )
                        viewModel.saveSettings(updated).onSuccess {
                            onShowMessage("Business settings saved")
                        }.onFailure {
                            onShowMessage("Failed to save settings")
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_settings_button")
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Business Settings", fontWeight = FontWeight.Bold)
            }

            SettingsCard(title = "Data Backup & Restore") {
                Text(
                    text = "Export all orders, customers, payment records, and business settings to a JSON backup file, or restore an existing backup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                viewModel.exportBackupJson().onSuccess { json ->
                                    pendingBackupJson = json
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.ENGLISH).format(Date())
                                    exportBackupLauncher.launch("madesh_coconut_backup_$stamp.json")
                                }.onFailure {
                                    onShowMessage("Failed to generate backup")
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_backup_button")
                    ) {
                        Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup")
                    }

                    OutlinedButton(
                        onClick = {
                            restoreBackupLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("restore_backup_button")
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        scope.launch {
                            viewModel.exportBackupJson().onSuccess { json ->
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.ENGLISH).format(Date())
                                ShareHelper.shareJsonBackup(context, json, "madesh_coconut_backup_$stamp.json")
                            }.onFailure {
                                onShowMessage("Failed to prepare backup share")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Backup File", color = ForestGreen)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    pendingRestoreJson?.let { rawJson ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("Restore Backup?") },
            text = {
                Text("Restoring this backup will replace your current local invoices, customers, payments, and settings with the selected backup.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val jsonToRestore = rawJson
                        pendingRestoreJson = null
                        scope.launch {
                            viewModel.restoreBackupJson(jsonToRestore).onSuccess {
                                onShowMessage("Backup restored successfully")
                            }.onFailure { err ->
                                onShowMessage(err.message ?: "Invalid backup file")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Restore Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PrimaryText
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
