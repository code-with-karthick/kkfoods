package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class KkFoodsRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")
    }

    fun isCurrentUserAdminEmail(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == BOOTSTRAPPED_ADMIN_EMAIL
    }

    private fun <T> Flow<T>.handleFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // Check /admins/{uid} doc in addition to verified admin email
    suspend fun checkAdminStatus(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.isEmailVerified && user.email == BOOTSTRAPPED_ADMIN_EMAIL) return true
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // User profile
    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .handleFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun upsertUserProfile(
        displayName: String,
        phone: String = "",
        deliveryAddress: String = "",
        preferredPortal: PortalRole = PortalRole.CUSTOMER,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifBlank { "KK Customer" }.take(80)
            val safePhone = phone.trim().take(24)
            val safeAddress = deliveryAddress.trim().take(300)
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "displayName" to safeName,
                        "phone" to safePhone,
                        "deliveryAddress" to safeAddress,
                        "preferredPortal" to preferredPortal.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "phone" to safePhone,
                    "deliveryAddress" to safeAddress,
                    "preferredPortal" to preferredPortal.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // Categories (rule requires existing().sortOrder >= 0)
    fun observeCategories(): Flow<List<Category>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("categories")
                .whereGreaterThanOrEqualTo("sortOrder", 0)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, "categories")
        )
    }

    suspend fun saveCategory(
        categoryId: String?,
        name: String,
        iconKey: String,
        sortOrder: Int,
    ): Result<Unit> {
        var docPath = "categories/${categoryId ?: "new"}"
        return try {
            requireUserId()
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Category name cannot be empty" }
            val ref = if (categoryId.isNullOrBlank()) {
                db.collection("categories").document()
            } else {
                db.collection("categories").document(categoryId)
            }
            docPath = ref.path
            if (categoryId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "name" to cleanName,
                        "iconKey" to iconKey.trim().ifBlank { "restaurant" }.take(40),
                        "sortOrder" to sortOrder.coerceIn(0, 999),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to cleanName,
                        "iconKey" to iconKey.trim().ifBlank { "restaurant" }.take(40),
                        "sortOrder" to sortOrder.coerceIn(0, 999),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val docPath = "categories/$categoryId"
        return try {
            requireUserId()
            db.document(docPath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // Hotels
    fun observeActiveHotels(): Flow<List<Hotel>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("hotels")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Hotel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<Hotel> { it.featured }.thenByDescending { it.rating })
                }
                .handleFirestoreErrors(uid, OperationType.LIST, "hotels")
        )
    }

    fun observeOwnedHotels(): Flow<List<Hotel>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("hotels")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Hotel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, "hotels")
        )
    }

    fun observeAllHotelsForAdmin(): Flow<List<Hotel>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("hotels")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Hotel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, "hotels")
        )
    }

    suspend fun saveHotel(
        existingHotel: Hotel?,
        name: String,
        area: String,
        address: String,
        rating: Double,
        deliveryTimeMins: Int,
        imageKey: String,
        imageUrl: String,
        acceptingOrders: Boolean,
        active: Boolean = true,
        featured: Boolean = false,
        asAdmin: Boolean = false,
    ): Result<String> {
        var docPath = "hotels/${existingHotel?.id ?: "new"}"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            val cleanArea = area.trim().take(80)
            val cleanAddress = address.trim().take(240)
            require(cleanName.isNotEmpty() && cleanArea.isNotEmpty() && cleanAddress.isNotEmpty()) {
                "Hotel name, area, and address are required."
            }
            val ref = if (existingHotel == null || existingHotel.id.isBlank()) {
                db.collection("hotels").document()
            } else {
                db.collection("hotels").document(existingHotel.id)
            }
            docPath = ref.path
            val safeImageUrl = imageUrl.trim().take(500)
            if (existingHotel == null || existingHotel.id.isBlank()) {
                val payload = buildMap<String, Any> {
                    put("ownerId", uid)
                    put("name", cleanName)
                    put("area", cleanArea)
                    put("address", cleanAddress)
                    put("rating", rating.coerceIn(0.0, 5.0))
                    put("active", active)
                    put("featured", if (asAdmin) featured else false)
                    put("acceptingOrders", acceptingOrders)
                    put("deliveryTimeMins", deliveryTimeMins.coerceIn(5, 180))
                    put("imageKey", imageKey.trim().ifBlank { "biryani" }.take(60))
                    if (safeImageUrl.isNotEmpty()) put("imageUrl", safeImageUrl)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("name", cleanName)
                    put("area", cleanArea)
                    put("address", cleanAddress)
                    put("rating", rating.coerceIn(0.0, 5.0))
                    if (asAdmin) {
                        put("active", active)
                        put("featured", featured)
                    }
                    put("acceptingOrders", acceptingOrders)
                    put("deliveryTimeMins", deliveryTimeMins.coerceIn(5, 180))
                    put("imageKey", imageKey.trim().ifBlank { "biryani" }.take(60))
                    if (safeImageUrl.isNotEmpty()) put("imageUrl", safeImageUrl)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.update(payload).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleHotelAcceptingOrders(hotelId: String, accepting: Boolean): Result<Unit> {
        val docPath = "hotels/$hotelId"
        return try {
            requireUserId()
            db.document(docPath).update(
                mapOf("acceptingOrders" to accepting, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateHotelAdminFlags(hotelId: String, active: Boolean, featured: Boolean): Result<Unit> {
        val docPath = "hotels/$hotelId"
        return try {
            requireUserId()
            db.document(docPath).update(
                mapOf(
                    "active" to active,
                    "featured" to featured,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteHotel(hotelId: String): Result<Unit> {
        val docPath = "hotels/$hotelId"
        return try {
            requireUserId()
            db.document(docPath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // Food items
    fun observeAvailableFoodItems(): Flow<List<FoodItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("foodItems")
                .whereEqualTo("available", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FoodItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.rating }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, "foodItems")
        )
    }

    fun observeOwnedFoodItems(): Flow<List<FoodItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("foodItems")
                .whereEqualTo("hotelOwnerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FoodItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, "foodItems")
        )
    }

    fun observeAllFoodItemsForAdmin(): Flow<List<FoodItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("foodItems")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FoodItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, "foodItems")
        )
    }

    suspend fun saveFoodItem(
        existingItem: FoodItem?,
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
    ): Result<Unit> {
        var docPath = "foodItems/${existingItem?.id ?: "new"}"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty() && price > 0.0) { "Dish name and positive price are required." }
            val clampedDiscount = discountPercent.coerceIn(0, 90)
            val computedFinal = computeFinalPrice(price, clampedDiscount)
            val ref = if (existingItem == null || existingItem.id.isBlank()) {
                db.collection("foodItems").document()
            } else {
                db.collection("foodItems").document(existingItem.id)
            }
            docPath = ref.path
            val safeImageUrl = imageUrl.trim().take(500)
            if (existingItem == null || existingItem.id.isBlank()) {
                val payload = buildMap<String, Any> {
                    put("hotelId", hotel.id)
                    put("hotelName", hotel.name.take(100))
                    put("hotelArea", hotel.area.take(80))
                    put("hotelOwnerId", hotel.ownerId.ifBlank { uid })
                    put("categoryId", category.id)
                    put("categoryName", category.name.take(60))
                    put("name", cleanName)
                    put("description", description.trim().take(400))
                    put("price", price.coerceIn(1.0, 100000.0))
                    put("rating", rating.coerceIn(0.0, 5.0))
                    put("discountPercent", clampedDiscount)
                    put("finalPrice", computedFinal)
                    put("veg", veg)
                    put("available", available)
                    put("imageKey", imageKey.trim().ifBlank { "biryani" }.take(60))
                    if (safeImageUrl.isNotEmpty()) put("imageUrl", safeImageUrl)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("hotelName", hotel.name.take(100))
                    put("hotelArea", hotel.area.take(80))
                    put("categoryId", category.id)
                    put("categoryName", category.name.take(60))
                    put("name", cleanName)
                    put("description", description.trim().take(400))
                    put("price", price.coerceIn(1.0, 100000.0))
                    put("rating", rating.coerceIn(0.0, 5.0))
                    put("discountPercent", clampedDiscount)
                    put("finalPrice", computedFinal)
                    put("veg", veg)
                    put("available", available)
                    put("imageKey", imageKey.trim().ifBlank { "biryani" }.take(60))
                    if (safeImageUrl.isNotEmpty()) put("imageUrl", safeImageUrl)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFoodAvailability(foodItemId: String, available: Boolean): Result<Unit> {
        val docPath = "foodItems/$foodItemId"
        return try {
            requireUserId()
            db.document(docPath).update(
                mapOf("available" to available, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFoodItem(foodItemId: String): Result<Unit> {
        val docPath = "foodItems/$foodItemId"
        return try {
            requireUserId()
            db.document(docPath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // Orders
    fun observeCustomerOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .whereEqualTo("customerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, "orders")
        )
    }

    fun observeHotelOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .whereEqualTo("hotelOwnerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, "orders")
        )
    }

    fun observeAllOrdersForAdmin(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, "orders")
        )
    }

    suspend fun placeOrdersFromCart(
        cartEntries: List<CartEntry>,
        paymentMethod: PaymentMethod,
        deliveryAddress: String,
        placedViaAi: Boolean = false,
    ): Result<List<String>> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            val userName = (auth.currentUser?.displayName ?: "KK Customer").take(100)
            val cleanAddress = deliveryAddress.trim().take(300)
            require(cleanAddress.length >= 3) { "Please enter a valid delivery address." }
            require(cartEntries.isNotEmpty()) { "Cart is empty." }

            val groupedByHotel = cartEntries.groupBy { it.foodItem.hotelId }
            val createdIds = mutableListOf<String>()

            for ((hotelId, entries) in groupedByHotel) {
                val sampleItem = entries.first().foodItem
                val hotelDoc = db.collection("hotels").document(hotelId).get().await()
                val verifiedOwnerId = hotelDoc.getString("ownerId") ?: sampleItem.hotelOwnerId
                val subtotal = entries.sumOf { it.lineSubtotal }
                val total = entries.sumOf { it.lineFinalTotal }
                val discountTotal = (subtotal - total).coerceAtLeast(0.0)
                val itemsList = entries.map { entry ->
                    mapOf(
                        "foodItemId" to entry.foodItem.id,
                        "name" to entry.foodItem.name.take(100),
                        "quantity" to entry.quantity.coerceIn(1, 50),
                        "unitPrice" to entry.foodItem.price,
                        "discountPercent" to entry.foodItem.discountPercent,
                        "finalUnitPrice" to entry.foodItem.computedFinalPrice,
                        "veg" to entry.foodItem.veg,
                    )
                }
                val orderRef = db.collection("orders").document()
                docPath = orderRef.path
                val payload = mapOf(
                    "customerId" to uid,
                    "customerName" to userName,
                    "hotelId" to hotelId,
                    "hotelName" to sampleItem.hotelName.take(100),
                    "hotelOwnerId" to verifiedOwnerId,
                    "items" to itemsList,
                    "subtotal" to subtotal,
                    "discountTotal" to discountTotal,
                    "total" to total,
                    "paymentMethod" to paymentMethod.name,
                    "paymentStatus" to if (paymentMethod == PaymentMethod.COD) PaymentStatus.PENDING.name else PaymentStatus.PAID.name,
                    "deliveryAddress" to cleanAddress,
                    "status" to OrderStatus.PLACED.name,
                    "placedViaAi" to placedViaAi,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                orderRef.set(payload).await()
                createdIds.add(orderRef.id)
            }
            Result.success(createdIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        markPaidIfDelivered: Boolean = true,
    ): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            val payload = buildMap<String, Any> {
                put("status", newStatus.name)
                if (markPaidIfDelivered && newStatus == OrderStatus.DELIVERED) {
                    put("paymentStatus", PaymentStatus.PAID.name)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.document(docPath).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelOrderByCustomer(orderId: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            db.document(docPath).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // Seed authentic Madurai & surroundings catalog (equivalent to manage.py seed_madurai)
    suspend fun seedMaduraiCatalog(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val categoryById = MaduraiSeedData.categories.associateBy { it.id }
            val hotelById = MaduraiSeedData.hotels.associateBy { it.id }

            for (cat in MaduraiSeedData.categories) {
                val ref = db.collection("categories").document(cat.id)
                batch.set(
                    ref,
                    mapOf(
                        "name" to cat.name,
                        "iconKey" to cat.iconKey,
                        "sortOrder" to cat.sortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()

            val hotelBatch = db.batch()
            for (hotel in MaduraiSeedData.hotels) {
                val ref = db.collection("hotels").document(hotel.id)
                hotelBatch.set(
                    ref,
                    mapOf(
                        "ownerId" to uid,
                        "name" to hotel.name,
                        "area" to hotel.area,
                        "address" to hotel.address,
                        "rating" to hotel.rating,
                        "active" to true,
                        "featured" to hotel.featured,
                        "acceptingOrders" to true,
                        "deliveryTimeMins" to hotel.deliveryTimeMins,
                        "imageKey" to hotel.imageKey,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            hotelBatch.commit().await()

            val foodBatch = db.batch()
            for (food in MaduraiSeedData.foodItems) {
                val hotel = hotelById[food.hotelId] ?: continue
                val cat = categoryById[food.categoryId] ?: continue
                val ref = db.collection("foodItems").document(food.id)
                foodBatch.set(
                    ref,
                    mapOf(
                        "hotelId" to hotel.id,
                        "hotelName" to hotel.name,
                        "hotelArea" to hotel.area,
                        "hotelOwnerId" to uid,
                        "categoryId" to cat.id,
                        "categoryName" to cat.name,
                        "name" to food.name,
                        "description" to food.description,
                        "price" to food.price,
                        "rating" to food.rating,
                        "discountPercent" to food.discountPercent,
                        "finalPrice" to computeFinalPrice(food.price, food.discountPercent),
                        "veg" to food.veg,
                        "available" to true,
                        "imageKey" to food.imageKey,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            foodBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_madurai")
            Result.failure(e)
        }
    }
}
