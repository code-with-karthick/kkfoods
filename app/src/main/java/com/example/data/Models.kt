package com.example.data

import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToInt

const val BOOTSTRAPPED_ADMIN_EMAIL = "karthickraja4444321@gmail.com"

val MADURAI_AREAS = listOf(
    "Simmakkal",
    "KK Nagar",
    "Thiruparankundram",
    "Melur",
    "Usilampatti",
    "Thirumangalam",
)

enum class PortalRole(val label: String) {
    CUSTOMER("Customer"),
    HOTEL("Hotel"),
    ADMIN("Admin");

    companion object {
        fun fromRaw(raw: String?): PortalRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    CARD("Card"),
    COD("Cash on Delivery");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    PAID("Paid");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PLACED("Placed", 0),
    ACCEPTED("Accepted", 1),
    PREPARING("Preparing", 2),
    OUT_FOR_DELIVERY("Out for Delivery", 3),
    DELIVERED("Delivered", 4),
    CANCELLED("Cancelled", -1);

    fun nextStatus(): OrderStatus? = when (this) {
        PLACED -> ACCEPTED
        ACCEPTED -> PREPARING
        PREPARING -> OUT_FOR_DELIVERY
        OUT_FOR_DELIVERY -> DELIVERED
        DELIVERED, CANCELLED -> null
    }

    val isTerminal: Boolean
        get() = this == DELIVERED || this == CANCELLED

    companion object {
        val TRACKING_STEPS = listOf(PLACED, ACCEPTED, PREPARING, OUT_FOR_DELIVERY, DELIVERED)
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PLACED
    }
}

enum class FoodSortOption(val label: String) {
    RATING("Top Rated"),
    DISCOUNT("Biggest Discount"),
    PRICE_LOW("Price: Low to High"),
    PRICE_HIGH("Price: High to Low"),
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val phone: String = "",
    val deliveryAddress: String = "",
    val preferredPortal: String = PortalRole.CUSTOMER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val iconKey: String = "restaurant",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Hotel(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val area: String = "Simmakkal",
    val address: String = "",
    val rating: Double = 4.5,
    val active: Boolean = true,
    val featured: Boolean = false,
    val acceptingOrders: Boolean = true,
    val deliveryTimeMins: Long = 30L,
    val imageKey: String = "biryani",
    val imageUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FoodItem(
    @DocumentId val id: String = "",
    val hotelId: String = "",
    val hotelName: String = "",
    val hotelArea: String = "",
    val hotelOwnerId: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val rating: Double = 4.5,
    val discountPercent: Long = 0L,
    val finalPrice: Double = 0.0,
    val veg: Boolean = false,
    val available: Boolean = true,
    val imageKey: String = "biryani",
    val imageUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val computedFinalPrice: Double
        get() = computeFinalPrice(price, discountPercent.toInt())
}

@Keep
@IgnoreExtraProperties
data class OrderItemSnapshot(
    val foodItemId: String = "",
    val name: String = "",
    val quantity: Long = 1L,
    val unitPrice: Double = 0.0,
    val discountPercent: Long = 0L,
    val finalUnitPrice: Double = 0.0,
    val veg: Boolean = false,
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val hotelId: String = "",
    val hotelName: String = "",
    val hotelOwnerId: String = "",
    val items: List<OrderItemSnapshot> = emptyList(),
    val subtotal: Double = 0.0,
    val discountTotal: Double = 0.0,
    val total: Double = 0.0,
    val paymentMethod: String = PaymentMethod.UPI.name,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val deliveryAddress: String = "",
    val status: String = OrderStatus.PLACED.name,
    val placedViaAi: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: OrderStatus get() = OrderStatus.fromRaw(status)
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
}

data class CartEntry(
    val foodItem: FoodItem,
    val quantity: Int,
) {
    val lineSubtotal: Double get() = foodItem.price * quantity
    val lineFinalTotal: Double get() = foodItem.computedFinalPrice * quantity
    val lineDiscount: Double get() = (lineSubtotal - lineFinalTotal).coerceAtLeast(0.0)
}

data class AiMatchedOrderItem(
    val foodItem: FoodItem,
    val quantity: Int,
)

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val matchedItems: List<AiMatchedOrderItem> = emptyList(),
    val isError: Boolean = false,
    val orderPlacedId: String? = null,
)

fun computeFinalPrice(price: Double, discountPercent: Int): Double {
    val clampedDiscount = discountPercent.coerceIn(0, 90)
    val raw = price * (100 - clampedDiscount) / 100.0
    return (raw * 100.0).roundToInt() / 100.0
}

fun resolveFoodDrawable(imageKey: String): Int = when (imageKey.lowercase()) {
    "kothu", "parotta" -> R.drawable.img_kothu_parotta
    "dosa", "tiffin", "veg" -> R.drawable.img_dosa_combo
    "jigarthanda", "drink", "dessert" -> R.drawable.img_jigarthanda
    else -> R.drawable.img_biryani_mutton
}

fun formatRupees(amount: Double): String {
    return if (amount % 1.0 == 0.0) "₹${amount.toInt()}" else "₹${"%.2f".format(amount)}"
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
