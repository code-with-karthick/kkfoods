from decimal import Decimal, ROUND_HALF_UP
from django.core.validators import MaxValueValidator, MinValueValidator
from django.db import models

MADURAI_AREAS = [
    ("Simmakkal", "Simmakkal"),
    ("KK Nagar", "KK Nagar"),
    ("Thiruparankundram", "Thiruparankundram"),
    ("Melur", "Melur"),
    ("Usilampatti", "Usilampatti"),
    ("Thirumangalam", "Thirumangalam"),
]


class Category(models.Model):
    name = models.CharField(max_length=60, unique=True)
    icon_key = models.CharField(max_length=40, default="biryani")
    sort_order = models.PositiveIntegerField(default=0)

    class Meta:
        ordering = ["sort_order", "name"]
        verbose_name_plural = "Categories"

    def __str__(self):
        return self.name


class Hotel(models.Model):
    name = models.CharField(max_length=100)
    area = models.CharField(max_length=80, choices=MADURAI_AREAS, default="Simmakkal")
    address = models.CharField(max_length=240)
    rating = models.DecimalField(
        max_digits=2,
        decimal_places=1,
        default=Decimal("4.5"),
        validators=[MinValueValidator(0), MaxValueValidator(5)],
    )
    delivery_time_mins = models.PositiveIntegerField(default=30)
    is_active = models.BooleanField(default=True)
    is_featured = models.BooleanField(default=False)
    accepting_orders = models.BooleanField(default=True)
    image_key = models.CharField(max_length=40, default="biryani")
    image_url = models.URLField(blank=True, default="")
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        ordering = ["-is_featured", "-rating", "name"]

    def __str__(self):
        return f"{self.name} ({self.area})"


class FoodItem(models.Model):
    hotel = models.ForeignKey(Hotel, on_delete=models.CASCADE, related_name="menu_items")
    category = models.ForeignKey(Category, on_delete=models.PROTECT, related_name="food_items")
    name = models.CharField(max_length=100)
    description = models.TextField(blank=True, default="")
    price = models.DecimalField(max_digits=8, decimal_places=2, validators=[MinValueValidator(1)])
    rating = models.DecimalField(
        max_digits=2,
        decimal_places=1,
        default=Decimal("4.5"),
        validators=[MinValueValidator(0), MaxValueValidator(5)],
    )
    discount_percent = models.PositiveIntegerField(
        default=0,
        validators=[MinValueValidator(0), MaxValueValidator(90)],
    )
    final_price = models.DecimalField(max_digits=8, decimal_places=2, editable=False, default=Decimal("0.00"))
    is_veg = models.BooleanField(default=False)
    is_available = models.BooleanField(default=True)
    image_key = models.CharField(max_length=40, default="biryani")
    image_url = models.URLField(blank=True, default="")
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        ordering = ["-rating", "name"]

    def save(self, *args, **kwargs):
        factor = Decimal(100 - min(90, max(0, int(self.discount_percent)))) / Decimal(100)
        self.final_price = (Decimal(self.price) * factor).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)
        super().save(*args, **kwargs)

    def __str__(self):
        return f"{self.name} — ₹{self.final_price} ({self.hotel.area})"


class Order(models.Model):
    STATUS_CHOICES = [
        ("PLACED", "Placed"),
        ("ACCEPTED", "Accepted"),
        ("PREPARING", "Preparing"),
        ("OUT_FOR_DELIVERY", "Out for Delivery"),
        ("DELIVERED", "Delivered"),
        ("CANCELLED", "Cancelled"),
    ]
    PAYMENT_CHOICES = [("UPI", "UPI"), ("CARD", "Card"), ("COD", "Cash on Delivery")]
    PAYMENT_STATUS = [("PENDING", "Pending"), ("PAID", "Paid")]

    customer_name = models.CharField(max_length=100)
    hotel = models.ForeignKey(Hotel, on_delete=models.CASCADE, related_name="orders")
    items_summary = models.TextField(help_text="e.g., 2× Mutton Biryani, 1× Jigarthanda")
    subtotal = models.DecimalField(max_digits=9, decimal_places=2, default=Decimal("0.00"))
    discount_total = models.DecimalField(max_digits=9, decimal_places=2, default=Decimal("0.00"))
    total = models.DecimalField(max_digits=9, decimal_places=2, default=Decimal("0.00"))
    payment_method = models.CharField(max_length=10, choices=PAYMENT_CHOICES, default="UPI")
    payment_status = models.CharField(max_length=10, choices=PAYMENT_STATUS, default="PENDING")
    delivery_address = models.CharField(max_length=300)
    status = models.CharField(max_length=20, choices=STATUS_CHOICES, default="PLACED")
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        ordering = ["-created_at"]

    def __str__(self):
        return f"Order #{self.id} — {self.hotel.name} ({self.status})"
