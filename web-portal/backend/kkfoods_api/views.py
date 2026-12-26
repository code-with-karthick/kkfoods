from django.db.models import Sum
from rest_framework import decorators, response, viewsets
from .models import Category, FoodItem, Hotel, Order
from .serializers import CategorySerializer, FoodItemSerializer, HotelSerializer, OrderSerializer


class CategoryViewSet(viewsets.ModelViewSet):
    queryset = Category.objects.all()
    serializer_class = CategorySerializer


class HotelViewSet(viewsets.ModelViewSet):
    queryset = Hotel.objects.all()
    serializer_class = HotelSerializer


class FoodItemViewSet(viewsets.ModelViewSet):
    queryset = FoodItem.objects.select_related("hotel", "category").all()
    serializer_class = FoodItemSerializer

    def get_queryset(self):
        qs = super().get_queryset()
        hotel_id = self.request.query_params.get("hotel")
        if hotel_id:
            qs = qs.filter(hotel_id=hotel_id)
        return qs


class OrderViewSet(viewsets.ModelViewSet):
    queryset = Order.objects.select_related("hotel").all()
    serializer_class = OrderSerializer


@decorators.api_view(["GET"])
def dashboard_stats(request):
    active_orders = Order.objects.exclude(status="CANCELLED")
    revenue = active_orders.aggregate(total=Sum("total"))["total"] or 0
    breakdown = {
        code: Order.objects.filter(status=code).count()
        for code, _ in Order.STATUS_CHOICES
    }
    return response.Response(
        {
            "total_orders": Order.objects.count(),
            "revenue": float(revenue),
            "active_hotels": Hotel.objects.filter(is_active=True).count(),
            "menu_items": FoodItem.objects.count(),
            "status_breakdown": breakdown,
        }
    )
