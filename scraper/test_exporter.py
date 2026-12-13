from models.schemas import Restaurant, Dish
from exporters.json_exporter import export_json

restaurants = [
    Restaurant(
        external_id="restaurant_001",
        name="Quan Pho Ha Noi",
        address="Cau Giay, Ha Noi",
        latitude=21.0285,
        longitude=105.8542,
        rating=4.5
    ),
    Restaurant(
        external_id="restaurant_002",
        name="Bun Cha Ha Noi",
        address="Dong Da, Ha Noi",
        latitude=21.015,
        longitude=105.829,
        rating=4.7
    )
]

dishes = [
    Dish(
        external_id="dish_001",
        restaurant_external_id="restaurant_001",
        name="Pho bo tai",
        price="45000",
        category="Mon nuoc"
    ),
    Dish(
        external_id="dish_002",
        restaurant_external_id="restaurant_002",
        name="Bun cha",
        price="50000",
        category="Mon nuong"
    )
]

restaurant_file = export_json(restaurants, "restaurants.json")
dish_file = export_json(dishes, "menu_items.json")

print("Restaurants saved:", restaurant_file)
print("Dishes saved:", dish_file)
print("JSON export successful!")
