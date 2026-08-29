package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.*
import com.example.ui.screens.AdminProductScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.theme.DjandesTheme
import com.example.ui.theme.ChocoBrown
import com.example.ui.theme.GoldWarm
import com.example.viewmodel.PosViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Catalog : Screen("catalog", "Katalog", Icons.Default.Storefront)
    object Cart : Screen("cart", "Keranjang", Icons.Default.ShoppingBag)
    object Orders : Screen("orders", "Nota", Icons.Default.ReceiptLong)
    object Reports : Screen("reports", "Laporan", Icons.Default.Analytics)
    object Admin : Screen("admin", "Admin", Icons.Default.AdminPanelSettings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: PosViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            DjandesTheme {
                DjandesApp(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DjandesApp(viewModel: PosViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Catalog.route

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val cartItems by viewModel.cartItems.collectAsState()

    // Dialog States from ViewModel
    val selectedDetailProduct by viewModel.selectedProductDetail.collectAsState()
    val selectedBoxVariantDetail by viewModel.selectedBoxVariantDetail.collectAsState()
    val editingOrder by viewModel.editingOrder.collectAsState()
    val isCheckoutOpen by viewModel.isCheckoutOpen.collectAsState()
    val activeReceiptOrder by viewModel.activeReceiptOrder.collectAsState()
    val isReceiptOpen by viewModel.isReceiptOpen.collectAsState()
    val fullScreenImage by viewModel.fullScreenImageView.collectAsState()
    val isPrinterSettingsOpen by viewModel.isPrinterSettingsOpen.collectAsState()

    // Bluetooth permission launcher for Android 12+
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.all { it }
        if (granted) {
            viewModel.refreshPairedDevices()
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val hasConnect = ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            val hasScan = ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
            if (!hasConnect || !hasScan) {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN
                    )
                )
            }
        }
    }

    // React to snackbar messages (quick auto-dismiss for snappy UX)
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
        }
    }

    val screens = listOf(
        Screen.Catalog,
        Screen.Cart,
        Screen.Orders,
        Screen.Reports,
        Screen.Admin
    )

    // Top level box to host Scaffold, Dialogs, and Top-level Floating Toast Notification
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    screens.forEach { screen ->
                        val isSelected = currentRoute == screen.route
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (currentRoute != screen.route) {
                                    navController.navigate(screen.route) {
                                        popUpTo(Screen.Catalog.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (screen == Screen.Cart && cartItems.isNotEmpty()) {
                                            Badge(
                                                containerColor = ChocoBrown,
                                                contentColor = Color.White
                                            ) {
                                                Text("${cartItems.sumOf { it.quantity }}")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = screen.icon,
                                        contentDescription = screen.label
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = screen.label,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = ChocoBrown,
                                indicatorColor = ChocoBrown,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_item_${screen.route}")
                        )
                    }
                }
            },
            snackbarHost = { /* Handled by high-visibility top floating banner */ },
            contentWindowInsets = WindowInsets.systemBars
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Catalog.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable(Screen.Catalog.route) {
                    CatalogScreen(
                        viewModel = viewModel,
                        onNavigateToCart = {
                            navController.navigate(Screen.Cart.route) {
                                popUpTo(Screen.Catalog.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
                composable(Screen.Cart.route) {
                    CartScreen(
                        viewModel = viewModel,
                        onNavigateToCatalog = {
                            navController.navigate(Screen.Catalog.route) {
                                popUpTo(Screen.Catalog.route) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(Screen.Orders.route) {
                    HistoryScreen(
                        viewModel = viewModel,
                        onNavigateToCart = {
                            navController.navigate(Screen.Cart.route) {
                                popUpTo(Screen.Catalog.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
                composable(Screen.Reports.route) {
                    ReportsScreen(viewModel = viewModel)
                }
                composable(Screen.Admin.route) {
                    AdminProductScreen(viewModel = viewModel)
                }
            }

            // Global Product Detail Dialog (with multi-image thumbnail gallery & image zoom)
            selectedDetailProduct?.let { product ->
                val inCart = cartItems.any { it.productId == product.id }
                ProductDetailDialog(
                    product = product,
                    isInCart = inCart,
                    onDismiss = { viewModel.hideProductDetail() },
                    onAddToCart = { prod, qty -> viewModel.addToCart(prod, qty) },
                    onRemoveFromCart = { viewModel.removeCartItem(product.id) },
                    onMultiImageClick = { images, initialIdx ->
                        viewModel.openFullImageView(
                            images = images,
                            initialIndex = initialIdx,
                            title = product.name,
                            subtitle = "${formatRupiah(product.price)} • ${product.cat}"
                        )
                    },
                    onImageClick = { imgUrl ->
                        viewModel.openFullImageView(
                            images = product.getImageList(),
                            initialIndex = 0,
                            title = product.name,
                            subtitle = "${formatRupiah(product.price)} • ${product.cat}"
                        )
                    }
                )
            }

            // Global Box Variant Detail Dialog
            selectedBoxVariantDetail?.let { variant ->
                val packagingTypes by viewModel.allPackagingTypes.collectAsState()
                val packagingType = packagingTypes.find { it.id_tipe.equals(variant.id_tipe, ignoreCase = true) }
                BoxDetailDialog(
                    variant = variant,
                    packagingType = packagingType,
                    onDismiss = { viewModel.hideBoxVariantDetail() },
                    onMultiImageClick = { images, initialIdx ->
                        viewModel.openFullImageView(
                            images = images,
                            initialIndex = initialIdx,
                            title = "Box: ${variant.name}",
                            subtitle = variant.desc
                        )
                    },
                    onImageClick = { imgUrl ->
                        viewModel.openFullImageView(
                            images = variant.getImageList(),
                            initialIndex = 0,
                            title = "Box: ${variant.name}",
                            subtitle = variant.desc
                        )
                    }
                )
            }

            // Global Edit Past Order Dialog
            editingOrder?.let { order ->
                EditOrderDialog(
                    order = order,
                    onDismiss = { viewModel.closeEditOrder() },
                    onSave = { updatedOrder ->
                        viewModel.updateExistingOrder(updatedOrder)
                    }
                )
            }

            // Global Checkout Bottom Sheet (2 Steps: Box selection -> Schedule & Payment)
            if (isCheckoutOpen) {
                CheckoutBottomSheet(
                    viewModel = viewModel,
                    onDismiss = { viewModel.closeCheckout() }
                )
            }

            // Global Receipt Preview Dialog
            if (isReceiptOpen && activeReceiptOrder != null) {
                ReceiptDialog(
                    order = activeReceiptOrder!!,
                    viewModel = viewModel,
                    onDismiss = { viewModel.closeReceipt() }
                )
            }

            // Global Full Screen Image Viewer Dialog
            fullScreenImage?.let { state ->
                FullScreenImageViewerDialog(
                    images = state.images,
                    initialIndex = state.initialIndex,
                    title = state.title,
                    subtitle = state.subtitle,
                    onDismiss = { viewModel.closeFullImageView() }
                )
            }

            // Global Bluetooth Printer Settings Dialog
            if (isPrinterSettingsOpen) {
                BluetoothSettingsDialog(
                    viewModel = viewModel,
                    onDismiss = { viewModel.closePrinterSettings() }
                )
            }
        }

        // ==========================================
        // TOP FLOATING TOAST NOTIFICATION OVERLAY
        // (Appears in front, never blocks bottom buttons, fast auto-dismiss)
        // ==========================================
        AnimatedVisibility(
            visible = snackbarMessage != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(9999f)
        ) {
            snackbarMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .statusBarsPadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF231F1D),
                        tonalElevation = 10.dp,
                        shadowElevation = 10.dp,
                        border = BorderStroke(1.5.dp, GoldWarm),
                        modifier = Modifier
                            .clickable { viewModel.clearSnackbar() }
                            .testTag("top_floating_toast_notification")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = GoldWarm,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = msg,
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
