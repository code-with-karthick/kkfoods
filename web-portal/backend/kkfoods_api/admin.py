from django.contrib import admin
from .models import Category, FoodItem, Hotel, Order


@admin.register(Category)
class CategoryAdmin(admin.ModelAdmin):
    list_display = ("name", "icon_key", "sort_order")
    list_editable = ("icon_key", "sort_order")
    search_fields = ("name",)


@admin.register(Hotel)
class HotelAdmin(admin.ModelAdmin):
    list_display = ("name", "area", "rating", "delivery_time_mins", "is_active", "is_featured", "accepting_orders")
    list_filter = ("area", "is_active", "is_featured", "accepting_orders")
    list_editable = ("rating", "is_active", "is_featured", "accepting_orders")
    search_fields = ("name", "area", "address")


@admin.register(FoodItem)
class FoodItemAdmin(admin.ModelAdmin):
    list_display = (
        "name",
        "hotel",
        "category",
        "price",
        "discount_percent",
        "final_price",
        "rating",
        "is_veg",
        "is_available",
    )
    list_filter = ("hotel", "category", "is_veg", "is_available")
    list_editable = ("price", "discount_percent", "rating", "is_veg", "is_available")
    search_fields = ("name", "description", "hotel__name", "hotel__area")
    readonly_fields = ("final_price",)


@admin.register(Order)
class OrderAdmin(admin.ModelAdmin):
    list_display = ("id", "customer_name", "hotel", "total", "payment_method", "payment_status", "status", "created_at")
    list_filter = ("status", "payment_method", "payment_status", "hotel")
    list_editable = ("status", "payment_status")
    search_fields = ("customer_name", "delivery_address", "items_summary")
