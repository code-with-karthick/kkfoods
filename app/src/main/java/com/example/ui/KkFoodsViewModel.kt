package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiChatMessage
import com.example.data.AiMatchedOrderItem
import com.example.data.AiOrderAssistant
import com.example.data.CartEntry
import com.example.data.Category
import com.example.data.FoodItem
import com.example.data.FoodSortOption
import com.example.data.Hotel
import com.example.data.KkFoodsRepository
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PortalRole
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class KkFoodsViewModel(
    private val repository: KkFoodsRepository,
    private val aiAssistant: AiOrderAssistant = AiOrderAssistant(),
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(repository.isCurrentUserAdminEmail())
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _activePortal = MutableStateFlow(PortalRole.CUSTOMER)
    val activePortal: StateFlow<PortalRole> = _activePortal.asStateFlow()

    private val _selectedHotelId = MutableStateFlow<String?>(null)
    val selectedHotelId: StateFlow<String?> = _selectedHotelId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _selectedArea = MutableStateFlow<String?>(null)
    val selectedArea: StateFlow<String?> = _selectedArea.asStateFlow()

    private val _vegOnly = MutableStateFlow(false)
    val vegOnly: StateFlow<Boolean> = _vegOnly.asStateFlow()

    private val _sortOption = MutableStateFlow(FoodSortOption.RATING)
    val sortOption: StateFlow<FoodSortOption> = _sortOption.asStateFlow()

    private val _cart = MutableStateFlow<Map<String, CartEntry>>(emptyMap())
    val cart: StateFlow<Map<String, CartEntry>> = _cart.asStateFlow()

    private val _deliveryAddress = MutableStateFlow("12 Anna Nagar Main Road, Madurai")
    val deliveryAddress: StateFlow<String> = _deliveryAddress.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    // AI Chatbot state
    private val _chatMessages = MutableStateFlow(
        listOf(
            AiChatMessage(
                id = "welcome",
                fromUser = false,
                text = "Vanakkam! Tell me what you crave—like \"Order 2 Mutton Biryani from Simmakkal\" or \"Veg combo under ₹250\". Tap the mic to speak!",
            )
        )
    )
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _ttsEnabled = MutableStateFlow(true)
    val ttsEnabled: StateFlow<Boolean> = _ttsEnabled.asStateFlow()

    private val _latestSpokenReply = MutableStateFlow<Pair<String, String>?>(null)
    val latestSpokenReply: StateFlow<Pair<String, String>?> = _latestSpokenReply.asStateFlow()

    private var adminHotelsJob: Job? = null
    private var adminFoodsJob: Job? = null
    private var adminOrdersJob: Job? = null

    private val _adminHotelsState = MutableStateFlow<UiState<List<Hotel>>>(UiState.Success(emptyList()))
    val adminHotelsState: StateFlow<UiState<List<Hotel>>> = _adminHotelsState.asStateFlow()

    private val _adminFoodsState = MutableStateFlow<UiState<List<FoodItem>>>(UiState.Success(emptyList()))
    val adminFoodsState: StateFlow<UiState<List<FoodItem>>> = _adminFoodsState.asStateFlow()

    private val _adminOrdersState = MutableStateFlow<UiState<List<Order>>>(UiState.Success(emptyList()))
    val adminOrdersState: StateFlow<UiState<List<Order>>> = _adminOrdersState.asStateFlow()

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.message ?: "Unable to sync data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial,
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile().toUiStateFlow(UiState.Success(null))

    val categoriesState: StateFlow<UiState<List<Category>>> =
        repository.observeCategories().toUiStateFlow()

    val activeHotelsState: StateFlow<UiState<List<Hotel>>> =
        repository.observeActiveHotels().toUiStateFlow()

    val availableFoodsState: StateFlow<UiState<List<FoodItem>>> =
        repository.observeAvailableFoodItems().toUiStateFlow()

    val ownedHotelsState: StateFlow<UiState<List<Hotel>>> =
        repository.observeOwnedHotels().toUiStateFlow()

    val ownedFoodsState: StateFlow<UiState<List<FoodItem>>> =
        repository.observeOwnedFoodItems().toUiStateFlow()

    val customerOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeCustomerOrders().toUiStateFlow()

    val hotelOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeHotelOrders().toUiStateFlow()

    val filteredFoods: StateFlow<List<FoodItem>> = combine(
        availableFoodsState,
        searchQuery,
        selectedCategoryId,
        selectedArea,
        vegOnly,
    ) { state, query, catId, area, onlyVeg ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        val q = query.trim().lowercase()
        list.filter { item ->
            val matchQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.hotelName.lowercase().contains(q) ||
                item.hotelArea.lowercase().contains(q) ||
                item.categoryName.lowercase().contains(q)
            val matchCat = catId == null || item.categoryId == catId
            val matchArea = area == null || item.hotelArea.equals(area, ignoreCase = true)
            val matchVeg = !onlyVeg || item.veg
            matchQuery && matchCat && matchArea && matchVeg
        }
    }.combine(sortOption) { list, sort ->
        when (sort) {
            FoodSortOption.RATING -> list.sortedByDescending { it.rating }
            FoodSortOption.DISCOUNT -> list.sortedByDescending { it.discountPercent }
            FoodSortOption.PRICE_LOW -> list.sortedBy { it.computedFinalPrice }
            FoodSortOption.PRICE_HIGH -> list.sortedByDescending { it.computedFinalPrice }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            val admin = repository.checkAdminStatus()
            _isAdmin.value = admin
            if (admin) startAdminListeners()
        }
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null) {
                repository.upsertUserProfile(
                    displayName = user.displayName ?: "KK Customer",
                    deliveryAddress = _deliveryAddress.value,
                    preferredPortal = PortalRole.CUSTOMER,
                )
            }
        }
        viewModelScope.launch {
            userProfileState.collect { state ->
                val addr = (state as? UiState.Success)?.data?.deliveryAddress
                if (!addr.isNullOrBlank()) {
                    _deliveryAddress.value = addr
                }
            }
        }
    }

    private fun startAdminListeners() {
        adminHotelsJob?.cancel()
        adminFoodsJob?.cancel()
        adminOrdersJob?.cancel()

        adminHotelsJob = viewModelScope.launch {
            repository.observeAllHotelsForAdmin()
                .map<List<Hotel>, UiState<List<Hotel>>> { UiState.Success(it) }
                .catch { e ->
                    val fe = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && e is CancellationException) throw e
                    emit(UiState.Error((fe ?: e).message ?: "Failed loading hotels"))
                }
                .collect { _adminHotelsState.value = it }
        }
        adminFoodsJob = viewModelScope.launch {
            repository.observeAllFoodItemsForAdmin()
                .map<List<FoodItem>, UiState<List<FoodItem>>> { UiState.Success(it) }
                .catch { e ->
                    val fe = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && e is CancellationException) throw e
                    emit(UiState.Error((fe ?: e).message ?: "Failed loading foods"))
                }
                .collect { _adminFoodsState.value = it }
        }
        adminOrdersJob = viewModelScope.launch {
            repository.observeAllOrdersForAdmin()
                .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
                .catch { e ->
                    val fe = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && e is CancellationException) throw e
                    emit(UiState.Error((fe ?: e).message ?: "Failed loading orders"))
                }
                .collect { _adminOrdersState.value = it }
        }
    }

    fun selectPortal(portal: PortalRole) {
        _activePortal.value = portal
        if (portal != PortalRole.CUSTOMER) _selectedHotelId.value = null
    }

    fun openHotel(hotelId: String?) { _selectedHotelId.value = hotelId }
    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setCategory(categoryId: String?) { _selectedCategoryId.value = categoryId }
    fun setArea(area: String?) { _selectedArea.value = area }
    fun toggleVegOnly() { _vegOnly.value = !_vegOnly.value }
    fun setSortOption(option: FoodSortOption) { _sortOption.value = option }
    fun setDeliveryAddress(address: String) { _deliveryAddress.value = address }
    fun saveCustomerProfile(displayName: String, phone: String, address: String) {
        val cleanAddress = address.trim()
        if (cleanAddress.length < 3) {
            _bannerMessage.value = "Please enter a valid delivery address."
            return
        }
        _busyAction.value = true
        viewModelScope.launch {
            repository.upsertUserProfile(
                displayName = displayName,
                phone = phone,
                deliveryAddress = cleanAddress,
                preferredPortal = PortalRole.CUSTOMER,
            ).onSuccess {
                _deliveryAddress.value = cleanAddress
                _bannerMessage.value = "Delivery details saved!"
            }.onFailure {
                _bannerMessage.value = it.message ?: "Failed to save details."
            }
            _busyAction.value = false
        }
    }
    fun clearBanner() { _bannerMessage.value = null }
    fun toggleTts() { _ttsEnabled.value = !_ttsEnabled.value }

    fun addToCart(item: FoodItem, count: Int = 1) {
        _cart.update { current ->
            val prev = current[item.id]
            val nextQty = ((prev?.quantity ?: 0) + count).coerceAtMost(50)
            current + (item.id to CartEntry(foodItem = item, quantity = nextQty))
        }
    }

    fun removeFromCart(foodItemId: String) {
        _cart.update { current ->
            val prev = current[foodItemId] ?: return@update current
            if (prev.quantity <= 1) current - foodItemId
            else current + (foodItemId to prev.copy(quantity = prev.quantity - 1))
        }
    }

    fun clearCart() { _cart.value = emptyMap() }

    fun placeCartOrder(paymentMethod: PaymentMethod, address: String, onSuccess: () -> Unit = {}) {
        val entries = _cart.value.values.toList()
        if (entries.isEmpty()) return
        _busyAction.value = true
        viewModelScope.launch {
            val res = repository.placeOrdersFromCart(entries, paymentMethod, address, placedViaAi = false)
            _busyAction.value = false
            res.onSuccess { ids ->
                _cart.value = emptyMap()
                _deliveryAddress.value = address.trim()
                val user = Firebase.auth.currentUser
                if (user != null) {
                    repository.upsertUserProfile(
                        displayName = user.displayName ?: "KK Customer",
                        deliveryAddress = address.trim(),
                        preferredPortal = _activePortal.value,
                    )
                }
                _bannerMessage.value = "Order placed! Tracking ${ids.size} order(s) live."
                onSuccess()
            }.onFailure { e ->
                _bannerMessage.value = e.message ?: "Failed to place order."
            }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            repository.cancelOrderByCustomer(orderId)
                .onSuccess { _bannerMessage.value = "Order cancelled." }
                .onFailure { _bannerMessage.value = it.message ?: "Could not cancel order." }
        }
    }

    fun advanceOrderStatus(order: Order, target: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(order.id, target)
                .onSuccess { _bannerMessage.value = "Order updated to ${target.label}." }
                .onFailure { _bannerMessage.value = it.message ?: "Update failed." }
        }
    }

    fun saveHotel(
        existing: Hotel?,
        name: String,
        area: String,
        address: String,
        rating: Double,
        deliveryMins: Int,
        imageKey: String,
        imageUrl: String,
        acceptingOrders: Boolean,
        active: Boolean = true,
        featured: Boolean = false,
        asAdmin: Boolean = false,
    ) {
        _busyAction.value = true
        viewModelScope.launch {
            repository.saveHotel(
                existingHotel = existing,
                name = name,
                area = area,
                address = address,
                rating = rating,
                deliveryTimeMins = deliveryMins,
                imageKey = imageKey,
                imageUrl = imageUrl,
                acceptingOrders = acceptingOrders,
                active = active,
                featured = featured,
                asAdmin = asAdmin,
            ).onSuccess {
                _bannerMessage.value = if (existing == null) "Hotel added!" else "Hotel updated!"
            }.onFailure {
                _bannerMessage.value = it.message ?: "Could not save hotel."
            }
            _busyAction.value = false
        }
    }

    fun toggleHotelAcceptingOrders(hotelId: String, accepting: Boolean) {
        viewModelScope.launch {
            repository.toggleHotelAcceptingOrders(hotelId, accepting)
                .onFailure { _bannerMessage.value = it.message ?: "Failed updating hotel status." }
        }
    }

    fun updateHotelAdminFlags(hotelId: String, active: Boolean, featured: Boolean) {
        viewModelScope.launch {
            repository.updateHotelAdminFlags(hotelId, active, featured)
                .onFailure { _bannerMessage.value = it.message ?: "Failed updating hotel flags." }
        }
    }

    fun deleteHotel(hotelId: String) {
        viewModelScope.launch {
            repository.deleteHotel(hotelId)
                .onSuccess { _bannerMessage.value = "Hotel deleted." }
                .onFailure { _bannerMessage.value = it.message ?: "Delete failed." }
        }
    }

    fun saveCategory(existingId: String?, name: String, iconKey: String, sortOrder: Int) {
        viewModelScope.launch {
            repository.saveCategory(existingId, name, iconKey, sortOrder)
                .onSuccess { _bannerMessage.value = "Category saved!" }
                .onFailure { _bannerMessage.value = it.message ?: "Category save failed." }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
                .onSuccess { _bannerMessage.value = "Category removed." }
                .onFailure { _bannerMessage.value = it.message ?: "Category delete failed." }
        }
    }

    fun saveFoodItem(
        existing: FoodItem?,
        hotel: Hotel,
        category: Category,
        name: String,
        description: String,
        price: Double,
        rating: Double,
        discountPercent: Int,
        veg: Boolean,
        available: Boolean,
        imageKey: String,
        imageUrl: String,
    ) {
        _busyAction.value = true
        viewModelScope.launch {
            repository.saveFoodItem(
                existingItem = existing,
                hotel = hotel,
                category = category,
                name = name,
                description = description,
                price = price,
                rating = rating,
                discountPercent = discountPercent,
                veg = veg,
                available = available,
                imageKey = imageKey,
                imageUrl = imageUrl,
            ).onSuccess {
                _bannerMessage.value = if (existing == null) "Dish added!" else "Dish updated!"
            }.onFailure {
                _bannerMessage.value = it.message ?: "Could not save dish."
            }
            _busyAction.value = false
        }
    }

    fun toggleFoodAvailability(foodItemId: String, available: Boolean) {
        viewModelScope.launch {
            repository.toggleFoodAvailability(foodItemId, available)
                .onFailure { _bannerMessage.value = it.message ?: "Failed toggling dish." }
        }
    }

    fun deleteFoodItem(foodItemId: String) {
        viewModelScope.launch {
            repository.deleteFoodItem(foodItemId)
                .onSuccess { _bannerMessage.value = "Dish deleted." }
                .onFailure { _bannerMessage.value = it.message ?: "Delete failed." }
        }
    }

    fun seedMaduraiMenu() {
        _busyAction.value = true
        viewModelScope.launch {
            repository.seedMaduraiCatalog()
                .onSuccess {
                    _bannerMessage.value = "Madurai hotels, categories & 12 dishes loaded!"
                }
                .onFailure {
                    _bannerMessage.value = it.message ?: "Could not seed Madurai data (Admin only)."
                }
            _busyAction.value = false
        }
    }

    // Floating AI Chatbot actions
    fun sendAiPrompt(userText: String) {
        val clean = userText.trim()
        if (clean.isEmpty() || _aiLoading.value) return
        val userMsgId = "u_${System.currentTimeMillis()}"
        _chatMessages.update { it + AiChatMessage(id = userMsgId, fromUser = true, text = clean) }
        _aiLoading.value = true

        viewModelScope.launch {
            val menu = (availableFoodsState.value as? UiState.Success)?.data.orEmpty()
            val result = aiAssistant.processOrderQuery(clean, menu)
            _aiLoading.value = false

            result.onSuccess { aiRes ->
                val aiMsgId = "a_${System.currentTimeMillis()}"
                _chatMessages.update {
                    it + AiChatMessage(
                        id = aiMsgId,
                        fromUser = false,
                        text = aiRes.reply,
                        matchedItems = aiRes.matchedItems,
                    )
                }
                if (_ttsEnabled.value) {
                    _latestSpokenReply.value = aiMsgId to aiRes.reply
                }
            }.onFailure { err ->
                _chatMessages.update {
                    it + AiChatMessage(
                        id = "err_${System.currentTimeMillis()}",
                        fromUser = false,
                        text = err.message ?: "AI ordering encountered an error. Please try again.",
                        isError = true,
                    )
                }
            }
        }
    }

    fun addAiMatchedToCart(items: List<AiMatchedOrderItem>) {
        items.forEach { addToCart(it.foodItem, it.quantity) }
        _bannerMessage.value = "Added ${items.sumOf { it.quantity }} item(s) to your cart!"
    }

    fun placeOrderFromAiCard(messageId: String, items: List<AiMatchedOrderItem>) {
        if (items.isEmpty()) return
        val entries = items.map { CartEntry(it.foodItem, it.quantity) }
        _busyAction.value = true
        viewModelScope.launch {
            val res = repository.placeOrdersFromCart(
                cartEntries = entries,
                paymentMethod = PaymentMethod.UPI,
                deliveryAddress = _deliveryAddress.value,
                placedViaAi = true,
            )
            _busyAction.value = false
            res.onSuccess { ids ->
                val orderId = ids.firstOrNull()
                _chatMessages.update { list ->
                    list.map { if (it.id == messageId) it.copy(orderPlacedId = orderId) else it }
                }
                _bannerMessage.value = "AI order placed! Track it live in Orders."
            }.onFailure { e ->
                _bannerMessage.value = e.message ?: "Could not place AI order."
            }
        }
    }
}
