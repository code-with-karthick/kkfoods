from django.urls import include, path
from rest_framework.routers import DefaultRouter
from .views import CategoryViewSet, FoodItemViewSet, HotelViewSet, OrderViewSet, dashboard_stats

router = DefaultRouter()
router.register("categories", CategoryViewSet)
router.register("hotels", HotelViewSet)
router.register("foods", FoodItemViewSet)
router.register("orders", OrderViewSet)

urlpatterns = [
    path("stats/", dashboard_stats, name="dashboard-stats"),
    path("", include(router.urls)),
]
