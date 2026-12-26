from django.contrib import admin
from django.urls import include, path

admin.site.site_header = "KK Foods Madurai Admin"
admin.site.site_title = "KK Foods Admin"
admin.site.index_title = "Hotels, Categories, Dishes & Live Orders"

urlpatterns = [
    path("admin/", admin.site.urls),
    path("api/", include("kkfoods_api.urls")),
]
