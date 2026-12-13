import json
import hashlib
from pathlib import Path
from collections import OrderedDict

INPUT = Path("data/raw/lotteria_menu.json")
OUTPUT = Path("data/processed/lotteria_menu_items_preview.json")

SOURCE_URL = "https://shopeefood.vn/ha-noi/ga-ran-burger-lotteria-mega-market-pham-van-dong"

def restaurant_id(url):
    return hashlib.md5(url.encode("utf-8")).hexdigest()[:16]

def parse_menu(data):
    menu_infos = data.get("reply", {}).get("menu_infos", [])
    dishes = OrderedDict()

    for category in menu_infos:
        category_name = category.get("dish_type_name", "").strip()

        for item in category.get("dishes", []):
            if item.get("is_deleted", False):
                continue

            name = (item.get("name") or "").strip()
            item_id = item.get("id")

            if not name or not item_id:
                continue

            original_price = (item.get("price") or {}).get("value")
            discount_price = (item.get("discount_price") or {}).get("value")

            price = (
                discount_price
                if isinstance(discount_price, (int, float)) and discount_price > 0
                else original_price
            )

            if not isinstance(price, (int, float)) or price <= 0:
                continue

            photos = item.get("photos") or []
            valid_photos = [
                photo for photo in photos
                if isinstance(photo.get("value"), str)
                and photo["value"].startswith("https://")
            ]
            best_photo = max(
                valid_photos,
                key=lambda photo: photo.get("width", 0),
                default={}
            )

            key = str(item_id)

            if key not in dishes:
                dishes[key] = {
                    "external_id": key,
                    "restaurant_external_id": restaurant_id(SOURCE_URL),
                    "name": name,
                    "description": item.get("description"),
                    "price": price,
                    "original_price": original_price,
                    "category": category_name or None,
                    "categories": [category_name] if category_name else [],
                    "is_available": (
                        item.get("is_available", True)
                        and item.get("is_active", True)
                    ),
                    "image_url": best_photo.get("value"),
                    "source_url": SOURCE_URL
                }
            elif category_name and category_name not in dishes[key]["categories"]:
                dishes[key]["categories"].append(category_name)

    return list(dishes.values())

def main():
    if not INPUT.exists():
        print(f"Khong tim thay file: {INPUT}")
        print("Hay dat lotteria_menu.json vao data/raw/")
        return

    with INPUT.open("r", encoding="utf-8") as file:
        raw_data = json.load(file)

    if raw_data.get("result") != "success":
        print("Du lieu khong co result = success")
        return

    result = parse_menu(raw_data)

    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    with OUTPUT.open("w", encoding="utf-8") as file:
        json.dump(result, file, ensure_ascii=False, indent=2)

    print("\n===== SHOPEEFOOD PARSER REPORT =====")
    print(f"So mon sau khi loai trung: {len(result)}")
    print(f"Co anh: {sum(bool(x['image_url']) for x in result)}")
    print(f"Thieu anh: {sum(not x['image_url'] for x in result)}")
    print(f"File ket qua: {OUTPUT}")

if __name__ == "__main__":
    main()
