from models.schemas import Restaurant, Dish

restaurant = Restaurant(
    external_id="restaurant_001",
    name="Quan an mau Ha Noi",
    address="Quan Cau Giay, Ha Noi",
    latitude=21.0285,
    longitude=105.8542,
    rating=4.5
)

dish = Dish(
    external_id="dish_001",
    restaurant_external_id="restaurant_001",
    name="Pho bo",
    price="45000",
    category="Mon nuoc"
)

print("RESTAURANT:")
print(restaurant.model_dump())

print("\nDISH:")
print(dish.model_dump())

print("\nSchema validation successful!")
