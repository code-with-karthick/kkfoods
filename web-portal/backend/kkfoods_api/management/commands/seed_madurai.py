from decimal import Decimal
from django.core.management.base import BaseCommand
from kkfoods_api.models import Category, FoodItem, Hotel


class Command(BaseCommand):
    help = "Seed authentic Madurai & surroundings hotels, categories, and food items."

    def handle(self, *args, **options):
        cat_map = {}
        for name, icon, order in [
            ("Biryani", "biryani", 1),
            ("Parotta", "parotta", 2),
            ("Dosa & Tiffin", "dosa", 3),
            ("Veg Specials", "veg", 4),
            ("Jigarthanda", "drink", 5),
        ]:
            obj, _ = Category.objects.get_or_create(
                name=name, defaults={"icon_key": icon, "sort_order": order}
            )
            cat_map[name] = obj

        hotels_data = [
            ("Simmakkal Konar Mess", "Simmakkal", "18 North Veli Street, Simmakkal, Madurai", "4.8", True, 25, "biryani"),
            ("KK Nagar Spice Courtyard", "KK Nagar", "42 80 Feet Road, KK Nagar, Madurai", "4.7", True, 22, "dosa"),
            ("Hilltop Banana Leaf Kitchen", "Thiruparankundram", "11 Sannadhi Street, Thiruparankundram", "4.6", False, 32, "dosa"),
            ("Melur Heritage Biryani House", "Melur", "74 Trichy Main Road, Melur", "4.5", True, 38, "biryani"),
            ("Usilampatti Night Parotta", "Usilampatti", "9 Theni Main Road, Usilampatti", "4.6", False, 35, "kothu"),
            ("Thirumangalam Cool & Dine", "Thirumangalam", "55 Virudhunagar Road, Thirumangalam", "4.7", False, 30, "jigarthanda"),
        ]
        hotel_map = {}
        for name, area, address, rating, featured, mins, img in hotels_data:
            obj, _ = Hotel.objects.get_or_create(
                name=name,
                defaults={
                    "area": area,
                    "address": address,
                    "rating": Decimal(rating),
                    "is_featured": featured,
                    "delivery_time_mins": mins,
                    "image_key": img,
                },
            )
            hotel_map[name] = obj

        foods_data = [
            ("Simmakkal Konar Mess", "Biryani", "Mutton Biryani", "Slow-cooked seeraga samba mutton dum biryani.", "320", "4.9", 20, False, "biryani"),
            ("Simmakkal Konar Mess", "Parotta", "Mutton Kothu Parotta", "Minced parotta tossed with mutton sukka & salna.", "240", "4.8", 10, False, "kothu"),
            ("Simmakkal Konar Mess", "Jigarthanda", "Famous Madurai Jigarthanda", "Chilled nannari, almond gum, basundi & ice cream.", "120", "4.9", 15, True, "jigarthanda"),
            ("KK Nagar Spice Courtyard", "Dosa & Tiffin", "Ghee Roast Masala Dosa", "Crisp golden ghee roast dosa with 3 chutneys.", "140", "4.8", 25, True, "dosa"),
            ("KK Nagar Spice Courtyard", "Veg Specials", "Madurai Veg Tiffin Combo", "Mini dosa, 2 idlis, medu vada, kesari & sambar.", "220", "4.7", 18, True, "dosa"),
            ("Melur Heritage Biryani House", "Biryani", "Melur Special Mutton Biryani", "Signature Melur style tender mutton biryani.", "340", "4.7", 22, False, "biryani"),
        ]
        for hname, cname, fname, desc, price, rating, disc, veg, img in foods_data:
            FoodItem.objects.get_or_create(
                hotel=hotel_map[hname],
                name=fname,
                defaults={
                    "category": cat_map[cname],
                    "description": desc,
                    "price": Decimal(price),
                    "rating": Decimal(rating),
                    "discount_percent": disc,
                    "is_veg": veg,
                    "image_key": img,
                },
            )

        self.stdout.write(self.style.SUCCESS("Seeded Madurai KK Foods catalog successfully."))
