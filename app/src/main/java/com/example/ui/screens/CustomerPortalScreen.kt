package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Sort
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CartEntry
import com.example.data.FoodSortOption
import com.example.data.Hotel
import com.example.data.MADURAI_AREAS
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.UiState
import com.example.data.formatRupees
import com.example.ui.KkFoodsViewModel
import com.example.ui.components.FoodDishCard
import com.example.ui.components.HotelPreviewCard
import com.example.ui.components.KkFoodImage
import com.example.ui.components.LiveTrackingMap3D
import com.example.ui.components.OrderProgressTracker
import com.example.ui.components.PaymentDetailsState
import com.example.ui.components.PaymentModeSelector
import com.example.ui.components.RatingBadge
import com.example.ui.theme.KkCreamSurface
import com.example.ui.theme.KkOrangePrimary
import com.example.ui.theme.KkOrangeSoftContainer
import com.example.ui.theme.KkPureWhite
import com.example.ui.theme.KkVegGreen
import com.example.ui.theme.KkVegGreenBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerPortalScreen(
    viewModel: KkFoodsViewModel,
    showOrdersTab: Boolean,
    onToggleOrdersTab: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val hotelsState by viewModel.activeHotelsState.collectAsStateWithLifecycle()
    val foodsState by viewModel.availableFoodsState.collectAsStateWithLifecycle()
    val filteredFoods by viewModel.filteredFoods.collectAsStateWithLifecycle()
    val ordersState by viewModel.customerOrdersState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val selectedArea by viewModel.selectedArea.collectAsStateWithLifecycle()
    val vegOnly by viewModel.vegOnly.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val selectedHotelId by viewModel.selectedHotelId.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val deliveryAddress by viewModel.deliveryAddress.collectAsStateWithLifecycle()
    val busyAction by viewModel.busyAction.collectAsStateWithLifecycle()

    var showCartSheet by remember { mutableStateOf(false) }

    val hotels = (hotelsState as? UiState.Success)?.data.orEmpty()
    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val allFoods = (foodsState as? UiState.Success)?.data.orEmpty()
    val activeHotelDetail = hotels.firstOrNull { it.id == selectedHotelId }

    BackHandler(enabled = activeHotelDetail != null || showOrdersTab) {
        if (activeHotelDetail != null) viewModel.openHotel(null)
        else onToggleOrdersTab(false)
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (showOrdersTab) {
            CustomerOrdersSection(
                ordersState = ordersState,
                onCancelOrder = viewModel::cancelOrder,
                onBackToMenu = { onToggleOrdersTab(false) },
            )
        } else if (activeHotelDetail != null) {
            HotelDetailMenuScreen(
                hotel = activeHotelDetail,
                items = allFoods.filter { it.hotelId == activeHotelDetail.id },
                cart = cart,
                onBack = { viewModel.openHotel(null) },
                onAdd = viewModel::addToCart,
                onRemove = viewModel::removeFromCart,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero Search Bar
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = viewModel::setSearchQuery,
                            placeholder = { Text("Search biryani, dosa, Simmakkal...") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = KkOrangePrimary)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = KkPureWhite,
                                unfocusedContainerColor = KkPureWhite,
                                focusedBorderColor = KkOrangePrimary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_food_input"),
                        )
                    }
                }

                // Madurai Area Chips
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = selectedArea == null,
                                onClick = { viewModel.setArea(null) },
                                label = { Text("All Madurai") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KkOrangePrimary,
                                    selectedLabelColor = KkPureWhite,
                                    selectedLeadingIconColor = KkPureWhite,
                                ),
                            )
                        }
                        items(MADURAI_AREAS) { area ->
                            FilterChip(
                                selected = selectedArea == area,
                                onClick = { viewModel.setArea(if (selectedArea == area) null else area) },
                                label = { Text(area) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KkOrangeSoftContainer,
                                    selectedLabelColor = KkOrangePrimary,
                                ),
                            )
                        }
                    }
                }

                // Category Chips + Veg Toggle + Sort
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item {
                            FilterChip(
                                selected = vegOnly,
                                onClick = viewModel::toggleVegOnly,
                                label = { Text("Veg Only") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KkVegGreenBg,
                                    selectedLabelColor = KkVegGreen,
                                ),
                                modifier = Modifier.testTag("veg_only_toggle"),
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedCategoryId == null,
                                onClick = { viewModel.setCategory(null) },
                                label = { Text("All Dishes") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KkOrangePrimary,
                                    selectedLabelColor = KkPureWhite,
                                ),
                            )
                        }
                        items(categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { viewModel.setCategory(if (selectedCategoryId == cat.id) null else cat.id) },
                                label = { Text(cat.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KkOrangeSoftContainer,
                                    selectedLabelColor = KkOrangePrimary,
                                ),
                            )
                        }
                    }
                }

                // Sort Chips Row
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item {
                            Icon(
                                imageVector = Icons.Rounded.Sort,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        items(FoodSortOption.entries) { option ->
                            FilterChip(
                                selected = sortOption == option,
                                onClick = { viewModel.setSortOption(option) },
                                label = { Text(option.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KkCreamSurface,
                                    selectedLabelColor = KkOrangePrimary,
                                ),
                            )
                        }
                    }
                }

                // Empty State with Seed action (for Admin)
                if (foodsState is UiState.Success && allFoods.isEmpty() && hotels.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = KkPureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Surface(
                                    color = KkOrangeSoftContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(64.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Restaurant,
                                            contentDescription = null,
                                            tint = KkOrangePrimary,
                                            modifier = Modifier.size(32.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Menu is Empty", style = MaterialTheme.typography.headlineMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isAdmin) {
                                        "Load the authentic Madurai & surroundings hotels, categories, and 12 signature dishes into Firestore with one tap."
                                    } else {
                                        "No active hotels yet. Register your hotel in the Hotel portal or ask the admin to load the Madurai menu."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (isAdmin) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = viewModel::seedMaduraiMenu,
                                        enabled = !busyAction,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = KkOrangePrimary),
                                        modifier = Modifier.testTag("seed_madurai_button"),
                                    ) {
                                        Text("Load Sample Madurai Menu")
                                    }
                                }
                            }
                        }
                    }
                }

                // Loading indicator
                if (foodsState is UiState.Loading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = KkOrangePrimary)
                        }
                    }
                }

                // Error state
                if (foodsState is UiState.Error) {
                    item {
                        val msg = (foodsState as UiState.Error).message
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            Text(msg, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                        }
                    }
                }

                // Featured Hotels Horizontal Carousel
                val displayedHotels = if (selectedArea == null) hotels else hotels.filter { it.area.equals(selectedArea, true) }
                if (displayedHotels.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Hotels in Madurai & Around",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "${displayedHotels.size} open",
                                style = MaterialTheme.typography.labelMedium,
                                color = KkOrangePrimary,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(displayedHotels, key = { it.id }) { hotel ->
                                HotelPreviewCard(
                                    hotel = hotel,
                                    onClick = { viewModel.openHotel(hotel.id) },
                                )
                            }
                        }
                    }
                }

                // Popular Dishes Section Header
                if (filteredFoods.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Dishes (${filteredFoods.size})",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "Tap + to order",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                items(filteredFoods, key = { it.id }) { item ->
                    FoodDishCard(
                        item = item,
                        quantityInCart = cart[item.id]?.quantity ?: 0,
                        onAdd = { viewModel.addToCart(item) },
                        onRemove = { viewModel.removeFromCart(item.id) },
                        onOpenHotel = { viewModel.openHotel(item.hotelId) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }

        // Persistent Cart Summary Bar above bottom navigation (left of AI FAB)
        if (cart.isNotEmpty() && !showOrdersTab) {
            val totalQty = cart.values.sumOf { it.quantity }
            val totalAmt = cart.values.sumOf { it.lineFinalTotal }
            Surface(
                onClick = { showCartSheet = true },
                color = KkOrangePrimary,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, end = 92.dp, bottom = 14.dp)
                    .fillMaxWidth()
                    .testTag("view_cart_bar"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = KkPureWhite)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "$totalQty item(s)",
                                style = MaterialTheme.typography.labelMedium,
                                color = KkPureWhite.copy(alpha = 0.9f),
                            )
                            Text(
                                text = formatRupees(totalAmt),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = KkPureWhite,
                            )
                        }
                    }
                    Text(
                        text = "View Cart →",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = KkPureWhite,
                    )
                }
            }
        }
    }

    if (showCartSheet) {
        CartCheckoutSheet(
            entries = cart.values.toList(),
            initialAddress = deliveryAddress,
            busy = busyAction,
            onDismiss = { showCartSheet = false },
            onAdd = viewModel::addToCart,
            onRemove = viewModel::removeFromCart,
            onPlaceOrder = { method, address ->
                viewModel.placeCartOrder(method, address) {
                    showCartSheet = false
                    onToggleOrdersTab(true)
                }
            },
        )
    }
}

@Composable
private fun HotelDetailMenuScreen(
    hotel: Hotel,
    items: List<com.example.data.FoodItem>,
    cart: Map<String, CartEntry>,
    onBack: () -> Unit,
    onAdd: (com.example.data.FoodItem) -> Unit,
    onRemove: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp),
            ) {
                KkFoodImage(
                    imageKey = hotel.imageKey,
                    imageUrl = hotel.imageUrl,
                    contentDescription = hotel.name,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)),
                )
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = KkPureWhite,
                    modifier = Modifier
                        .padding(14.dp)
                        .align(Alignment.TopStart),
                ) {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = KkOrangePrimary,
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                ) {
                    RatingBadge(rating = hotel.rating)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = hotel.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = KkPureWhite,
                    )
                    Text(
                        text = "${hotel.address} • ${hotel.deliveryTimeMins} mins",
                        style = MaterialTheme.typography.bodySmall,
                        color = KkPureWhite.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        items(items, key = { it.id }) { item ->
            FoodDishCard(
                item = item,
                quantityInCart = cart[item.id]?.quantity ?: 0,
                onAdd = { onAdd(item) },
                onRemove = { onRemove(item.id) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun CustomerOrdersSection(
    ordersState: UiState<List<Order>>,
    onCancelOrder: (String) -> Unit,
    onBackToMenu: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Live Orders & History", style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = onBackToMenu) { Text("Browse Menu") }
            }
        }

        when (ordersState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = KkOrangePrimary)
                }
            }
            is UiState.Error -> item {
                Text(ordersState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                if (ordersState.data.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = KkPureWhite),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = KkOrangePrimary,
                                    modifier = Modifier.size(44.dp),
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("No orders yet", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Order your favorite Madurai dish from the menu or via the AI chatbot.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(ordersState.data, key = { it.id }) { order ->
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = KkPureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(order.hotelName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            "Order #${order.id.takeLast(6).uppercase()} • ${order.paymentMethodEnum.label}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (order.placedViaAi) {
                                        Surface(color = KkOrangeSoftContainer, shape = RoundedCornerShape(8.dp)) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KkOrangePrimary, modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("AI Order", style = MaterialTheme.typography.labelSmall, color = KkOrangePrimary)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                order.items.forEach { line ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("${line.quantity}× ${line.name}", style = MaterialTheme.typography.bodyMedium)
                                        Text(formatRupees(line.finalUnitPrice * line.quantity), style = MaterialTheme.typography.bodyMedium)
                                    }
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Saved ${formatRupees(order.discountTotal)}", style = MaterialTheme.typography.labelMedium, color = KkVegGreen)
                                    Text("Total ${formatRupees(order.total)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                LiveTrackingMap3D(
                                    hotelName = order.hotelName,
                                    deliveryAddress = order.deliveryAddress,
                                    status = order.statusEnum,
                                )

                                Spacer(modifier = Modifier.height(12.dp))
                                OrderProgressTracker(status = order.statusEnum)

                                if (order.statusEnum == OrderStatus.PLACED) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = { onCancelOrder(order.id) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.align(Alignment.End),
                                    ) {
                                        Text("Cancel Order", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CartCheckoutSheet(
    entries: List<CartEntry>,
    initialAddress: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onAdd: (com.example.data.FoodItem) -> Unit,
    onRemove: (String) -> Unit,
    onPlaceOrder: (PaymentMethod, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var address by remember(initialAddress) { mutableStateOf(initialAddress) }
    var paymentState by remember { mutableStateOf(PaymentDetailsState()) }

    val subtotal = entries.sumOf { it.lineSubtotal }
    val finalTotal = entries.sumOf { it.lineFinalTotal }
    val savings = (subtotal - finalTotal).coerceAtLeast(0.0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KkPureWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text("Your Cart & Checkout", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(12.dp))

            entries.forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.foodItem.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(formatRupees(entry.lineFinalTotal), style = MaterialTheme.typography.labelLarge, color = KkOrangePrimary)
                            if (entry.lineDiscount > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    formatRupees(entry.lineSubtotal),
                                    style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Surface(color = KkOrangeSoftContainer, shape = RoundedCornerShape(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onRemove(entry.foodItem.id) }) {
                                Text("−", style = MaterialTheme.typography.titleLarge, color = KkOrangePrimary)
                            }
                            Text("${entry.quantity}", style = MaterialTheme.typography.labelLarge)
                            IconButton(onClick = { onAdd(entry.foodItem) }) {
                                Text("+", style = MaterialTheme.typography.titleLarge, color = KkOrangePrimary)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Delivery Address (Madurai)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            Spacer(modifier = Modifier.height(14.dp))
            PaymentModeSelector(
                state = paymentState,
                onChange = { paymentState = it },
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Paying via", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(paymentState.summaryLabel, style = MaterialTheme.typography.labelLarge, color = KkOrangePrimary)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Discount Savings", color = KkVegGreen, style = MaterialTheme.typography.labelLarge)
                Text("-${formatRupees(savings)}", color = KkVegGreen, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total Payable", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                Text(formatRupees(finalTotal), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = KkOrangePrimary)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { onPlaceOrder(paymentState.selectedOption.firestoreMethod, address) },
                enabled = !busy && address.trim().length >= 3 && entries.isNotEmpty() && paymentState.isValid,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KkOrangePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("place_order_button"),
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = KkPureWhite, strokeWidth = 2.dp)
                else Text("Place Order • ${formatRupees(finalTotal)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
