from processors.cleaner import clean_text, parse_vnd_price
from processors.validator import validate_restaurant, validate_dish

raw_restaurant = {
    "external_id": "restaurant_001",
    "name": "  Quan   Pho Ha Noi  ",
    "address": "  Cau Giay, Ha Noi ",
    "latitude": 21.0285,
    "longitude": 105.8542,
    "rating": 4.5
}

raw_dish = {
    "external_id": "dish_001",
    "restaurant_external_id": "restaurant_001",
    "name": "  Pho   bo tai  ",
    "price": "45.000đ",
    "category": "Mon nuoc"
}

raw_restaurant["name"] = clean_text(raw_restaurant["name"])
raw_restaurant["address"] = clean_text(raw_restaurant["address"])

raw_dish["name"] = clean_text(raw_dish["name"])
raw_dish["category"] = clean_text(raw_dish["category"])
raw_dish["price"] = parse_vnd_price(raw_dish["price"])

restaurant = validate_restaurant(raw_restaurant)
dish = validate_dish(raw_dish)

print("RESTAURANT:")
print(restaurant.model_dump())

print("\nDISH:")
print(dish.model_dump())

print("\nCleaning and validation successful!")
