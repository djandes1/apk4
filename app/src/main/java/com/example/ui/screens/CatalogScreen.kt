package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.CartItem
import com.example.data.model.ProductEntity
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatRupiah
import com.example.ui.theme.*
import com.example.viewmodel.PosViewModel

enum class CatalogSortOption(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    DEFAULT("Rekomendasi", Icons.Default.AutoAwesome),
    PRICE_LOW_HIGH("Harga: Termurah", Icons.Default.ArrowDownward),
    PRICE_HIGH_LOW("Harga: Termahal", Icons.Default.ArrowUpward),
    NAME_A_Z("Nama: A - Z", Icons.Default.SortByAlpha),
    BESTSELLER("Paling Laris", Icons.Default.Star)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    viewModel: PosViewModel,
    onNavigateToCart: () -> Unit
) {
    val products by viewModel.allProducts.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val cartItems by viewModel.cartItems.collectAsState()
    val cartSubtotal by viewModel.cartSubtotal.collectAsState()
    val cartTotalCount by viewModel.cartTotalCount.collectAsState()
    val storeProfile by viewModel.storeProfile.collectAsState()

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Sorting state
    var currentSort by remember { mutableStateOf(CatalogSortOption.DEFAULT) }
    var showSortMenu by remember { mutableStateOf(false) }

    // Active mode state based on storeProfile.catalogDisplayMode ("GRID", "TEXT", "TAB")
    var internalSelectedTab by remember(storeProfile.catalogDisplayMode) {
        mutableIntStateOf(if (storeProfile.catalogDisplayMode == "TEXT") 1 else 0) // 0: Visual Grid, 1: Text Menu
    }

    val activeDisplayMode = remember(storeProfile.catalogDisplayMode, internalSelectedTab) {
        when (storeProfile.catalogDisplayMode) {
            "TEXT" -> "TEXT"
            "TAB" -> if (internalSelectedTab == 1) "TEXT" else "GRID"
            else -> "GRID"
        }
    }

    // Dynamic Category List with counts
    val dynamicCategoriesWithCounts = remember(products) {
        val cats = products.map { it.cat.trim() }.filter { it.isNotBlank() }.distinct()
        val baseCats = if (cats.isEmpty()) listOf("Hantaran", "Kue Basah", "Kue Kering") else cats
        
        val list = mutableListOf<Pair<String, Int>>()
        list.add("Semua" to products.size)
        baseCats.forEach { cat ->
            val count = products.count { it.cat.equals(cat, ignoreCase = true) }
            list.add(cat to count)
        }
        val favCount = products.count { it.bestseller }
        if (favCount > 0) list.add("⭐ Favorit" to favCount)
        
        val promoCount = products.count { it.isPromo }
        if (promoCount > 0) list.add("🏷️ Promo" to promoCount)
        
        val newCount = products.count { it.isNew }
        if (newCount > 0) list.add("✨ Baru" to newCount)
        
        list
    }

    // Filter and Sort Products
    val processedProducts = remember(products, searchQuery, selectedCategory, currentSort) {
        val filtered = products.filter { product ->
            val matchesSearch = product.name.contains(searchQuery, ignoreCase = true) ||
                    product.desc.contains(searchQuery, ignoreCase = true) ||
                    product.cat.contains(searchQuery, ignoreCase = true)
            val matchesCategory = when (selectedCategory) {
                "Semua" -> true
                "⭐ Favorit", "Favorit" -> product.bestseller
                "🏷️ Promo", "Promo" -> product.isPromo
                "✨ Baru", "Baru" -> product.isNew
                else -> product.cat.equals(selectedCategory, ignoreCase = true)
            }
            matchesSearch && matchesCategory
        }

        when (currentSort) {
            CatalogSortOption.DEFAULT -> filtered
            CatalogSortOption.PRICE_LOW_HIGH -> filtered.sortedBy { it.price }
            CatalogSortOption.PRICE_HIGH_LOW -> filtered.sortedByDescending { it.price }
            CatalogSortOption.NAME_A_Z -> filtered.sortedBy { it.name.lowercase() }
            CatalogSortOption.BESTSELLER -> filtered.sortedWith(
                compareByDescending<ProductEntity> { it.bestseller }
                    .thenByDescending { it.isPromo }
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        val isLandscape = maxWidth > maxHeight || maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // ==========================================
            // ATTRACTIVE & RESPONSIVE BRAND HERO HEADER
            // ==========================================
            Surface(
                color = ChocoBrown,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(ChocoBrown, Maroon40)
                            )
                        )
                ) {
                    if (isLandscape) {
                        // Landscape Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White,
                                    border = BorderStroke(2.dp, GoldWarm),
                                    shadowElevation = 3.dp,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    AsyncImage(
                                        model = storeProfile.logo,
                                        contentDescription = "Logo",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp)
                                            .clip(CircleShape)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = storeProfile.name.uppercase(),
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 1.sp,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = GoldWarm.copy(alpha = 0.25f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "KATALOG RESMI",
                                                color = Gold80,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${storeProfile.tagline} • ${storeProfile.address}",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (cartTotalCount > 0) {
                                Surface(
                                    onClick = onNavigateToCart,
                                    shape = RoundedCornerShape(20.dp),
                                    color = GoldWarm,
                                    modifier = Modifier.padding(start = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "$cartTotalCount Item • ${formatRupiah(cartSubtotal)}",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Black
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Portrait Header
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                border = BorderStroke(2.dp, GoldWarm),
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(48.dp)
                            ) {
                                AsyncImage(
                                    model = storeProfile.logo,
                                    contentDescription = "Logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(3.dp)
                                        .clip(CircleShape)
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = storeProfile.name.uppercase(),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.1.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(top = 1.dp)
                            ) {
                                Surface(
                                    color = GoldWarm.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = storeProfile.tagline.uppercase(),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = Gold80,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            if (storeProfile.address.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = Gold80,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = storeProfile.address,
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.9f),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // TAB SWITCHER (ONLY IF "TAB" MODE ENABLED)
            // ==========================================
            if (storeProfile.catalogDisplayMode == "TAB") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TabRow(
                        selectedTabIndex = internalSelectedTab,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = ChocoBrown,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[internalSelectedTab]),
                                color = ChocoBrown
                            )
                        }
                    ) {
                        Tab(
                            selected = internalSelectedTab == 0,
                            onClick = { internalSelectedTab = 0 },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Katalog Foto", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }
                            },
                            modifier = Modifier.testTag("tab_catalog_visual")
                        )
                        Tab(
                            selected = internalSelectedTab == 1,
                            onClick = { internalSelectedTab = 1 },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.FormatListBulleted, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Menu Teks", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }
                            },
                            modifier = Modifier.testTag("tab_catalog_text")
                        )
                    }
                }
            }

            // ==========================================
            // MODERN & ATTRACTIVE SEARCH & FILTER CONTROLS
            // ==========================================
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    // Search Bar + Sort Action Button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = { Text("Cari jajanan, parcel, box, roti...", fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = ChocoBrown) },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = {
                                        viewModel.setSearchQuery("")
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                    }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            }),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChocoBrown,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("search_bar_catalog")
                        )

                        // Sorting Dropdown Trigger Button
                        Box {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (currentSort != CatalogSortOption.DEFAULT) ChocoBrown else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, if (currentSort != CatalogSortOption.DEFAULT) ChocoBrown else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { showSortMenu = true }
                                    .testTag("btn_sort_catalog")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = currentSort.icon,
                                        contentDescription = "Urutkan",
                                        tint = if (currentSort != CatalogSortOption.DEFAULT) Color.White else ChocoBrown,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = if (currentSort != CatalogSortOption.DEFAULT) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Sorting Dropdown Menu
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                Text(
                                    text = "URUTKAN PRODUK",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                                HorizontalDivider()
                                CatalogSortOption.values().forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = option.icon,
                                                    contentDescription = null,
                                                    tint = if (currentSort == option) ChocoBrown else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = option.title,
                                                    fontWeight = if (currentSort == option) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (currentSort == option) ChocoBrown else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        },
                                        trailingIcon = {
                                            if (currentSort == option) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = ChocoBrown, modifier = Modifier.size(16.dp))
                                            }
                                        },
                                        onClick = {
                                            currentSort = option
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Enhanced Category Filter Chips with item count badges
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(dynamicCategoriesWithCounts) { (cat, count) ->
                            val isSelected = selectedCategory == cat || 
                                (selectedCategory == "Favorit" && cat == "⭐ Favorit") || 
                                (selectedCategory == "Promo" && cat == "🏷️ Promo") || 
                                (selectedCategory == "Baru" && cat == "✨ Baru")

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) ChocoBrown else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) ChocoBrown else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        viewModel.setSelectedCategory(cat)
                                    }
                                    .testTag("chip_category_$cat")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = cat,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "$count",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Active Filter & Results Count bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Menampilkan ${processedProducts.size} produk",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (selectedCategory != "Semua" || searchQuery.isNotBlank() || currentSort != CatalogSortOption.DEFAULT) {
                        Text(
                            text = "Reset Filter",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ChocoBrown,
                            modifier = Modifier
                                .clickable {
                                    viewModel.setSelectedCategory("Semua")
                                    viewModel.setSearchQuery("")
                                    currentSort = CatalogSortOption.DEFAULT
                                }
                                .padding(4.dp)
                        )
                    }
                }
            }

            // ==========================================
            // MAIN CONTENT: VISUAL GRID vs TEXT MENU LIST
            // ==========================================
            if (processedProducts.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Icon(
                                Icons.Default.SearchOff,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Tidak ada produk yang cocok",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Coba gunakan kata kunci pencarian lain atau klik 'Reset Filter'",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                if (activeDisplayMode == "TEXT") {
                    // ==========================================
                    // TEXT-BASED MENU LIST LAYOUT
                    // ==========================================
                    TextMenuCatalogView(
                        products = processedProducts,
                        cartItems = cartItems,
                        onProductClick = { product ->
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            viewModel.showProductDetail(product)
                        },
                        onAddToCart = { product -> viewModel.addToCart(product) },
                        onRemoveFromCart = { product -> viewModel.removeCartItem(product.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else {
                    // ==========================================
                    // VISUAL PHOTO GRID LAYOUT
                    // ==========================================
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 160.dp),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 90.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(processedProducts, key = { it.id }) { product ->
                            val isInCart = cartItems.any { it.productId == product.id }
                            ProductCardItem(
                                product = product,
                                isInCart = isInCart,
                                onCardClick = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    viewModel.showProductDetail(product)
                                },
                                onAddToCart = { viewModel.addToCart(product) },
                                onRemoveFromCart = { viewModel.removeCartItem(product.id) }
                            )
                        }
                    }
                }
            }

            // Floating Bottom Bar for Quick Checkout
            if (cartTotalCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Column {
                            Text(
                                text = "$cartTotalCount Item di Keranjang",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatRupiah(cartSubtotal),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ChocoBrown
                            )
                        }

                        Button(
                            onClick = onNavigateToCart,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldWarm, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("btn_floating_checkout")
                        ) {
                            Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Lihat Keranjang",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// TEXT-BASED MENU VIEW COMPONENT
// ==========================================
@Composable
fun TextMenuCatalogView(
    products: List<ProductEntity>,
    cartItems: List<CartItem>,
    onProductClick: (ProductEntity) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onRemoveFromCart: (ProductEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    // Group products by Category
    val groupedProducts = remember(products) {
        products.groupBy { if (it.cat.isNotBlank()) it.cat else "Lainnya" }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
    ) {
        groupedProducts.forEach { (categoryName, categoryProducts) ->
            // Category Section Header
            item(key = "header_$categoryName") {
                Surface(
                    color = ChocoBrown.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = categoryName.uppercase(),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = ChocoBrown
                        )
                        Text(
                            text = "${categoryProducts.size} item",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Products in this Category
            items(categoryProducts, key = { it.id }) { product ->
                val isInCart = cartItems.any { it.productId == product.id }
                val cartItem = cartItems.find { it.productId == product.id }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(1.5.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onProductClick(product) }
                        .testTag("text_menu_item_${product.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        // Text info on left
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = product.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (product.bestseller) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    StatusBadge("Favorit", GoldWarm, Color.White)
                                }
                                if (product.isPromo) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    StatusBadge("Promo", WarningOrange, Color.White)
                                }
                                if (product.isNew) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    StatusBadge("Baru", SuccessGreen, Color.White)
                                }
                            }

                            if (product.desc.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = product.desc,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatRupiah(product.price),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ChocoBrown
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Action Button on right
                        if (product.isOutOfStock) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.LightGray.copy(alpha = 0.4f)
                            ) {
                                Text(
                                    text = "Habis",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        } else if (isInCart) {
                            Button(
                                onClick = { onRemoveFromCart(product) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OutOfStockRed),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("btn_remove_cart_text_${product.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Hapus (${cartItem?.quantity ?: 1})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = { onAddToCart(product) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ChocoBrown),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("btn_add_cart_text_${product.id}")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tambah", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// VISUAL GRID PRODUCT CARD COMPONENT
// ==========================================
@Composable
fun ProductCardItem(
    product: ProductEntity,
    isInCart: Boolean,
    onCardClick: () -> Unit,
    onAddToCart: () -> Unit,
    onRemoveFromCart: () -> Unit
) {
    val images = remember(product) { product.getImageList() }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
            .testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Thumbnail with Badges & Multi-image badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                AsyncImage(
                    model = product.img,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Top badges: Bestseller / Promo / New / Fallback Category
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (product.bestseller) {
                        StatusBadge("Favorit", GoldWarm, Color.White)
                    }
                    if (product.isPromo) {
                        StatusBadge("Promo", WarningOrange, Color.White)
                    }
                    if (product.isNew) {
                        StatusBadge("Baru", SuccessGreen, Color.White)
                    }
                    if (!product.bestseller && !product.isPromo && !product.isNew) {
                        StatusBadge(
                            text = if (product.cat.isNotBlank()) product.cat else "Hantaran",
                            backgroundColor = ChocoMedium,
                            textColor = Color.White
                        )
                    }
                }

                // Multi-image counter badge in bottom right of image
                if (images.size > 1) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${images.size}",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (product.isOutOfStock) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "STOK HABIS",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // Info Section
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = product.name,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatRupiah(product.price),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldWarm
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Toggle Button: "+ Keranjang" vs "Hapus"
                if (isInCart) {
                    Button(
                        onClick = onRemoveFromCart,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OutOfStockRed,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .testTag("btn_remove_cart_${product.id}")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Hapus",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Hapus",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = onAddToCart,
                        enabled = !product.isOutOfStock,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChocoBrown,
                            disabledContainerColor = Color.LightGray
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .testTag("btn_quick_add_${product.id}")
                    ) {
                        Icon(
                            Icons.Default.AddShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+ Keranjang",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
