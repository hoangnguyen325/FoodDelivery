
import hashlib
import re
import unicodedata
from decimal import Decimal

from processors.cleaner import parse_vnd_price
from models.schemas import Restaurant, Dish


def generate_dish_id(restaurant_id: str, dish_name: str) -> str:
    # Chuẩn hóa tên món
    normalized_name = unicodedata.normalize(
        "NFC", dish_name.strip().lower()
    )
    normalized_name = re.sub(r"\s+", " ", normalized_name)

    # ID ổn định theo nhà hàng + tên món
    raw_id = f"{restaurant_id}:{normalized_name}"

    return hashlib.sha256(
        raw_id.encode("utf-8")
    ).hexdigest()[:16]


def parse_restaurant(data: dict) -> Restaurant:
    return Restaurant(
        external_id=data["external_id"],
        name=data["name"],
        address=data.get("address") or "Chưa cập nhật",
        latitude=data.get("latitude"),
        longitude=data.get("longitude"),
        is_open=data.get("is_open", True),
        image_url=data.get("image_url"),
        source_url=data.get("source_url")
    )


def parse_dishes(data: dict, restaurant_external_id: str) -> list[Dish]:
    dishes = []
    seen_ids = set()

    for item in data.get("dishes", []):
        name = item.get("name", "").strip()

        if not name:
            continue

        dish_id = generate_dish_id(
            restaurant_external_id, name
        )

        # Loại bỏ món trùng trong cùng lần xử lý
        if dish_id in seen_ids:
            continue

        price = parse_vnd_price(item.get("price", ""))

        if not price:
            continue

        seen_ids.add(dish_id)

        dishes.append(
            Dish(
                external_id=dish_id,
                restaurant_external_id=restaurant_external_id,
                name=name,
                description=item.get("description"),
                price=Decimal(str(price)),
                category=item.get("category"),
                is_available=item.get("is_available", True),
                image_url=item.get("image_url"),
                source_url=item.get("source_url")
            )
        )

    return dishes
