package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.InvoiceEntity
import com.example.pdf.ShareHelper
import com.example.ui.components.BrandedSplashOverlay
import com.example.ui.components.PaymentSuccessOverlay
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.screens.BusinessSettingsScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InvoiceEditorScreen
import com.example.ui.screens.InvoicePreviewScreen
import com.example.ui.screens.OrderHistoryScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestTintSoft
import com.example.ui.theme.MadeshTheme
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.util.FormatUtils
import com.example.viewmodel.BillingViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object AppRoutes {
    const val DASHBOARD = "dashboard"
    const val ORDERS = "orders"
    const val CUSTOMERS = "customers"
    const val PROFILE = "profile"
    const val PAYMENTS = "payments"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val INVOICE_EDITOR = "invoice_editor?invoiceId={invoiceId}&customerId={customerId}"
    const val INVOICE_PREVIEW = "invoice_preview/{invoiceId}"

    fun editorRoute(invoiceId: Long = 0L, customerId: Long = 0L): String =
        "invoice_editor?invoiceId=$invoiceId&customerId=$customerId"

    fun previewRoute(invoiceId: Long): String = "invoice_preview/$invoiceId"
}

private enum class BottomNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isCreateAction: Boolean = false
) {
    DASHBOARD(
        AppRoutes.DASHBOARD,
        "Dashboard",
        Icons.Filled.Dashboard,
        Icons.Outlined.Dashboard
    ),
    ORDERS(
        AppRoutes.ORDERS,
        "Orders",
        Icons.AutoMirrored.Filled.ReceiptLong,
        Icons.AutoMirrored.Outlined.ReceiptLong
    ),
    CREATE_BILL(
        "create_bill_action",
        "Create Bill",
        Icons.Filled.Add,
        Icons.Filled.Add,
        isCreateAction = true
    ),
    CUSTOMERS(
        AppRoutes.CUSTOMERS,
        "Customers",
        Icons.Filled.People,
        Icons.Outlined.People
    ),
    PROFILE(
        AppRoutes.PROFILE,
        "Profile",
        Icons.Filled.Person,
        Icons.Outlined.Person
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BillingViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            var showSplash by rememberSaveable { mutableStateOf(true) }

            MadeshTheme(themeMode = settings.themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    MadeshBillingApp(viewModel = viewModel)

                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        BrandedSplashOverlay(
                            businessName = settings.businessName,
                            businessTagline = settings.businessTagline,
                            onFinished = { showSplash = false }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MadeshBillingApp(
    viewModel: BillingViewModel
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val allInvoices by viewModel.allInvoices.collectAsStateWithLifecycle()
    val allCustomers by viewModel.allCustomers.collectAsStateWithLifecycle()
    val customersWithStats by viewModel.customersWithStats.collectAsStateWithLifecycle()
    val paymentsWithInvoice by viewModel.paymentsWithInvoice.collectAsStateWithLifecycle()

    val currencySymbol = settings.currencySymbol.ifBlank { "₹" }
    var paymentTargetInvoice by remember { mutableStateOf<InvoiceEntity?>(null) }
    var showPaymentSuccess by remember { mutableStateOf(false) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isTopLevelRoute = BottomNavDestination.entries.any { !it.isCreateAction && it.route == currentRoute }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun quickShareInvoice(invoice: InvoiceEntity) {
        scope.launch {
            viewModel.ensurePdfFileForInvoice(context, invoice).onSuccess { (file, currentSettings) ->
                ShareHelper.sharePdfOnWhatsApp(context, file, invoice, currentSettings)
            }.onFailure { err ->
                showMessage(err.message ?: "Unable to share invoice")
            }
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(AppRoutes.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 680.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isTopLevelRoute && useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        BottomNavDestination.entries.forEach { dest ->
                            val selected = !dest.isCreateAction && currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (dest.isCreateAction) {
                                        navController.navigate(AppRoutes.editorRoute())
                                    } else {
                                        navigateTopLevel(dest.route)
                                    }
                                },
                                icon = {
                                    if (dest.isCreateAction) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = ForestGreen
                                        ) {
                                            Icon(
                                                imageVector = dest.selectedIcon,
                                                contentDescription = dest.label,
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .padding(8.dp)
                                                    .size(20.dp)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    }
                                },
                                label = { Text(dest.label, maxLines = 1) }
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        if (isTopLevelRoute && currentRoute != AppRoutes.DASHBOARD) {
                            val title = when (currentRoute) {
                                AppRoutes.ORDERS -> "Order Management"
                                AppRoutes.CUSTOMERS -> "Customers"
                                AppRoutes.PROFILE -> "Business Profile"
                                else -> "Madesh Bill Maker"
                            }
                            TopAppBar(
                                title = { Text(title, fontWeight = FontWeight.Bold) },
                                actions = {
                                    IconButton(
                                        onClick = { navController.navigate(AppRoutes.SETTINGS) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = "Business Settings",
                                            tint = PrimaryText
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    titleContentColor = PrimaryText
                                )
                            )
                        }
                    },
                    bottomBar = {
                        if (isTopLevelRoute && !useNavigationRail) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, BorderSubtle),
                                tonalElevation = 2.dp
                            ) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp
                                ) {
                                    BottomNavDestination.entries.forEach { dest ->
                                        val selected = !dest.isCreateAction && currentRoute == dest.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                if (dest.isCreateAction) {
                                                    navController.navigate(AppRoutes.editorRoute())
                                                } else {
                                                    navigateTopLevel(dest.route)
                                                }
                                            },
                                            icon = {
                                                if (dest.isCreateAction) {
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = ForestGreen
                                                    ) {
                                                        Icon(
                                                            imageVector = dest.selectedIcon,
                                                            contentDescription = dest.label,
                                                            tint = Color.White,
                                                            modifier = Modifier
                                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                                .size(20.dp)
                                                        )
                                                    }
                                                } else {
                                                    Icon(
                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                        contentDescription = dest.label
                                                    )
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = dest.label,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontWeight = if (dest.isCreateAction || selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = when {
                                                        dest.isCreateAction -> ForestGreen
                                                        selected -> ForestGreen
                                                        else -> SecondaryText
                                                    }
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = ForestGreen,
                                                selectedTextColor = ForestGreen,
                                                unselectedIconColor = SecondaryText,
                                                unselectedTextColor = SecondaryText,
                                                indicatorColor = ForestTintSoft
                                            ),
                                            modifier = Modifier.testTag("nav_${dest.route}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = if (isTopLevelRoute) {
                            Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                        } else {
                            Modifier.fillMaxSize()
                        }

                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.DASHBOARD,
                            modifier = contentModifier
                        ) {
                            composable(AppRoutes.DASHBOARD) {
                                DashboardScreen(
                                    state = dashboardState,
                                    onCreateNewBill = { navController.navigate(AppRoutes.editorRoute()) },
                                    onOpenOrderHistory = { navigateTopLevel(AppRoutes.ORDERS) },
                                    onOpenCustomers = { navigateTopLevel(AppRoutes.CUSTOMERS) },
                                    onOpenPayments = { navController.navigate(AppRoutes.PAYMENTS) },
                                    onOpenReports = { navController.navigate(AppRoutes.REPORTS) },
                                    onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
                                    onPreviewInvoice = { inv ->
                                        navController.navigate(AppRoutes.previewRoute(inv.id))
                                    },
                                    onEditInvoice = { inv ->
                                        navController.navigate(AppRoutes.editorRoute(invoiceId = inv.id))
                                    },
                                    onShareInvoice = { inv -> quickShareInvoice(inv) },
                                    onRecordPayment = { inv -> paymentTargetInvoice = inv }
                                )
                            }

                            composable(AppRoutes.ORDERS) {
                                OrderHistoryScreen(
                                    invoices = allInvoices,
                                    currencySymbol = currencySymbol,
                                    onCreateNewBill = { navController.navigate(AppRoutes.editorRoute()) },
                                    onPreviewInvoice = { inv ->
                                        navController.navigate(AppRoutes.previewRoute(inv.id))
                                    },
                                    onEditInvoice = { inv ->
                                        navController.navigate(AppRoutes.editorRoute(invoiceId = inv.id))
                                    },
                                    onShareInvoice = { inv -> quickShareInvoice(inv) },
                                    onRecordPayment = { inv -> paymentTargetInvoice = inv },
                                    onDeleteInvoice = { inv ->
                                        scope.launch {
                                            viewModel.deleteInvoice(inv.id)
                                            showMessage("Deleted ${inv.invoiceNumber}")
                                        }
                                    }
                                )
                            }

                            composable(AppRoutes.CUSTOMERS) {
                                CustomersScreen(
                                    customers = customersWithStats,
                                    currencySymbol = currencySymbol,
                                    onSaveCustomer = { customer ->
                                        scope.launch {
                                            viewModel.saveCustomer(customer).onSuccess {
                                                showMessage("Saved ${customer.name}")
                                            }
                                        }
                                    },
                                    onDeleteCustomer = { customer ->
                                        scope.launch {
                                            viewModel.deleteCustomer(customer.id)
                                            showMessage("Deleted ${customer.name}")
                                        }
                                    },
                                    onCreateBillForCustomer = { customer ->
                                        navController.navigate(AppRoutes.editorRoute(customerId = customer.id))
                                    },
                                    onPreviewInvoice = { inv ->
                                        navController.navigate(AppRoutes.previewRoute(inv.id))
                                    }
                                )
                            }

                            composable(AppRoutes.PROFILE) {
                                ProfileScreen(
                                    settings = settings,
                                    pendingAmountText = FormatUtils.formatCurrencyCompact(
                                        dashboardState.pendingPayments,
                                        currencySymbol
                                    ),
                                    onOpenPayments = { navController.navigate(AppRoutes.PAYMENTS) },
                                    onOpenReports = { navController.navigate(AppRoutes.REPORTS) },
                                    onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
                                    onSelectTheme = { mode ->
                                        scope.launch {
                                            viewModel.saveSettings(settings.copy(themeMode = mode))
                                        }
                                    }
                                )
                            }

                            composable(AppRoutes.PAYMENTS) {
                                PaymentsScreen(
                                    invoices = allInvoices,
                                    payments = paymentsWithInvoice,
                                    currencySymbol = currencySymbol,
                                    onBack = { navController.popBackStack() },
                                    onRecordPayment = { inv -> paymentTargetInvoice = inv },
                                    onPreviewInvoice = { inv ->
                                        navController.navigate(AppRoutes.previewRoute(inv.id))
                                    },
                                    onDeletePayment = { payment ->
                                        scope.launch {
                                            viewModel.deletePayment(payment)
                                            showMessage("Payment record removed")
                                        }
                                    }
                                )
                            }

                            composable(AppRoutes.REPORTS) {
                                ReportsScreen(
                                    state = reportsState,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = AppRoutes.INVOICE_EDITOR,
                                arguments = listOf(
                                    navArgument("invoiceId") {
                                        type = NavType.LongType
                                        defaultValue = 0L
                                    },
                                    navArgument("customerId") {
                                        type = NavType.LongType
                                        defaultValue = 0L
                                    }
                                )
                            ) { entry ->
                                val invoiceId = entry.arguments?.getLong("invoiceId") ?: 0L
                                val customerId = entry.arguments?.getLong("customerId") ?: 0L
                                InvoiceEditorScreen(
                                    viewModel = viewModel,
                                    existingInvoiceId = invoiceId.takeIf { it > 0L },
                                    prefillCustomerId = customerId.takeIf { it > 0L },
                                    customers = allCustomers,
                                    onBack = { navController.popBackStack() },
                                    onSavedAndPreview = { savedId ->
                                        navController.navigate(AppRoutes.previewRoute(savedId)) {
                                            popUpTo(AppRoutes.DASHBOARD) { inclusive = false }
                                        }
                                    },
                                    onShowMessage = ::showMessage
                                )
                            }

                            composable(
                                route = AppRoutes.INVOICE_PREVIEW,
                                arguments = listOf(
                                    navArgument("invoiceId") { type = NavType.LongType }
                                )
                            ) { entry ->
                                val invoiceId = entry.arguments?.getLong("invoiceId") ?: 0L
                                InvoicePreviewScreen(
                                    viewModel = viewModel,
                                    invoiceId = invoiceId,
                                    onBack = { navController.popBackStack() },
                                    onEditInvoice = { editId ->
                                        navController.navigate(AppRoutes.editorRoute(invoiceId = editId))
                                    },
                                    onRecordPayment = { inv -> paymentTargetInvoice = inv },
                                    onShowMessage = ::showMessage
                                )
                            }

                            composable(AppRoutes.SETTINGS) {
                                BusinessSettingsScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onShowMessage = ::showMessage
                                )
                            }
                        }
                    }
                }
            }
        }

        PaymentSuccessOverlay(
            visible = showPaymentSuccess,
            message = "Payment Recorded!"
        )
    }

    paymentTargetInvoice?.let { target ->
        RecordPaymentDialog(
            invoice = target,
            currencySymbol = currencySymbol,
            onDismiss = { paymentTargetInvoice = null },
            onConfirm = { amount, mode, note ->
                val invId = target.id
                paymentTargetInvoice = null
                scope.launch {
                    viewModel.recordPayment(
                        invoiceId = invId,
                        amount = amount,
                        paymentMode = mode,
                        referenceNote = note
                    ).onSuccess {
                        showPaymentSuccess = true
                        delay(700)
                        showPaymentSuccess = false
                    }.onFailure { err ->
                        showMessage(err.message ?: "Failed to record payment")
                    }
                }
            }
        )
    }
}
