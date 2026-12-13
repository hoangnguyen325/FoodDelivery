"""Build clean, deduplicated seed JSON from raw ShopeeFood restaurant and menu dumps."""

import json
from collections import OrderedDict
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parents[2]
RAW_RESTAURANTS_DIR = BASE_DIR / "scraper" / "data" / "raw" / "restaurants"
RAW_MENUS_DIR = BASE_DIR / "scraper" / "data" / "raw" / "menus"
BACKEND_SEED_OUTPUT = BASE_DIR / "backend" / "src" / "main" / "resources" / "seed" / "shopeefood_seed.json"
PROCESSED_OUTPUT = BASE_DIR / "scraper" / "data" / "processed" / "all_restaurants_dataset.json"

RESTAURANT_REGISTRY = [
    (
        "lotteria_detail.json",
        "lotteria_menu.json",
        "lotteria@demo.com",
        "123456",
        "Chủ Quán Lotteria Phạm Văn Đồng",
    ),
    (
        "mi_cay_seoul_detail.json",
        "mi_cay_seoul_menu.json",
        "micayseoul@demo.com",
        "123456",
        "Chủ Quán Mì Cay Seoul",
    ),
    (
        "net_hue_hang_bong_details.json",
        "net_hue_hang_bong_menu.json",
        "nethue@demo.com",
        "123456",
        "Chủ Quán Nét Huế Hàng Bông",
    ),
    (
        "PizzaHut_detail.json",
        "PizzaHut_menu.json",
        "pizzahut@demo.com",
        "123456",
        "Chủ Quán Pizza Hut Tôn Đức Thắng",
    ),
    (
        "Starbucks_coffee_detail.json",
        "Starbucks_coffee_menu.json",
        "starbucks@demo.com",
        "123456",
        "Chủ Quán Starbucks Hàng Điếu",
    ),
    (
        "thien_vuong_ga_met&ga_khong_loi_thoat_detail.json",
        "thien_vuong_ga_met&ga_khong_loi_thoat_menu.json",
        "thienvuong@demo.com",
        "123456",
        "Chủ Quán Thiên Vương Gà Mẹt",
    ),
]


def walk_dicts(value):
    if isinstance(value, dict):
        yield value
        for child in value.values():
            yield from walk_dicts(child)
    elif isinstance(value, list):
        for child in value:
            yield from walk_dicts(child)


def truncate(text, max_len):
    if text is None:
        return None
    cleaned = " ".join(str(text).split()).strip()
    if not cleaned:
        return None
    return cleaned[:max_len]


def pick_restaurant_image(restaurant_obj):
    photos = []
    for group in restaurant_obj.get("res_photos") or []:
        photos.extend(group.get("photos") or [])
    valid = [
        p for p in photos
        if isinstance(p.get("value"), str)
        and p["value"].startswith("https://")
        and len(p["value"]) <= 500
    ]
    if not valid:
        return None
    return max(valid, key=lambda p: p.get("width") or 0).get("value")


def pick_dish_image(photos):
    valid = [
        p for p in (photos or [])
        if isinstance(p.get("value"), str)
        and p["value"].startswith("https://")
        and len(p["value"]) <= 500
    ]
    if not valid:
        return None
    ge_400 = [p for p in valid if (p.get("width") or 0) >= 400]
    if ge_400:
        best = min(ge_400, key=lambda p: (p.get("width") or 0) - 400)
    else:
        best = max(valid, key=lambda p: p.get("width") or 0)
    return best.get("value")


def build_banner_text(detail, dish_count):
    rating = detail.get("rating") or {}
    avg = rating.get("avg")
    total_review = rating.get("total_review")
    parts = []
    if avg is not None:
        if total_review:
            parts.append(f"Đánh giá {avg}★ ({total_review}+ lượt)")
        else:
            parts.append(f"Đánh giá {avg}★")
    parts.append(f"Thực đơn {dish_count} món đa dạng")
    parts.append("Giao nhanh tại Hà Nội")
    return truncate(" • ".join(parts), 1000)


def parse_menu_items(menu_path):
    raw = json.loads(menu_path.read_text(encoding="utf-8"))
    menu_infos = (raw.get("reply") or {}).get("menu_infos") or []
    dishes = OrderedDict()

    for category in menu_infos:
        category_name = truncate(category.get("dish_type_name"), 120) or ""
        for item in category.get("dishes") or []:
            if item.get("is_deleted", False):
                continue

            name = truncate(item.get("name"), 150)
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

            description = truncate(item.get("description"), 2000)
            if not description and category_name:
                description = f"Danh mục: {category_name}"

            key = str(item_id)
            if key not in dishes:
                dishes[key] = {
                    "name": name,
                    "description": description or "",
                    "price": str(int(round(price))),
                    "available": bool(
                        item.get("is_available", True) and item.get("is_active", True)
                    ),
                    "imageUrl": pick_dish_image(item.get("photos")),
                }

    return list(dishes.values())


def parse_restaurant_entry(detail_file, menu_file, owner_email, owner_password, owner_full_name):
    detail_path = RAW_RESTAURANTS_DIR / detail_file
    menu_path = RAW_MENUS_DIR / menu_file
    if not detail_path.exists():
        raise FileNotFoundError(f"Missing restaurant detail JSON: {detail_path}")
    if not menu_path.exists():
        raise FileNotFoundError(f"Missing menu JSON: {menu_path}")

    raw = json.loads(detail_path.read_text(encoding="utf-8"))
    reply = raw.get("reply") or {}
    detail = reply.get("delivery_detail") or {}

    candidates = [
        obj for obj in walk_dicts(reply)
        if obj.get("name")
        and obj.get("address")
        and isinstance(obj.get("position"), dict)
    ]
    if not candidates:
        raise ValueError(f"Cannot locate restaurant object in {detail_file}")

    restaurant_obj = candidates[0]
    position = restaurant_obj["position"]
    latitude = position.get("latitude")
    longitude = position.get("longitude")
    if latitude is None or longitude is None:
        raise ValueError(f"Missing coordinates in {detail_file}")

    phones = [
        truncate(p, 30)
        for p in (detail.get("phones") or [])
        if isinstance(p, str) and p.strip()
    ]
    owner_phone = phones[0] if phones else "0902000099"

    menu_items = parse_menu_items(menu_path)
    image_url = pick_restaurant_image(restaurant_obj)

    return {
        "ownerEmail": owner_email,
        "ownerPassword": owner_password,
        "ownerFullName": truncate(owner_full_name, 120),
        "ownerPhone": owner_phone,
        "name": truncate(restaurant_obj.get("name"), 150),
        "address": truncate(restaurant_obj.get("address"), 255),
        "latitude": float(latitude),
        "longitude": float(longitude),
        "open": True,
        "imageUrl": image_url,
        "bannerImageUrl": image_url,
        "bannerText": build_banner_text(detail, len(menu_items)),
        "menuItems": menu_items,
    }


def main():
    seed_entries = [
        parse_restaurant_entry(*entry)
        for entry in RESTAURANT_REGISTRY
    ]

    BACKEND_SEED_OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    BACKEND_SEED_OUTPUT.write_text(
        json.dumps(seed_entries, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )

    PROCESSED_OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    PROCESSED_OUTPUT.write_text(
        json.dumps(seed_entries, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )

    total_dishes = sum(len(r["menuItems"]) for r in seed_entries)
    print("===== SHOPEEFOOD SEED BUILD REPORT =====")
    print(f"Restaurants: {len(seed_entries)}")
    print(f"Total deduplicated dishes: {total_dishes}")
    for r in seed_entries:
        with_img = sum(1 for m in r["menuItems"] if m["imageUrl"])
        print(
            f"- {r['name']} | {r['ownerEmail']} / {r['ownerPassword']} | "
            f"coords=({r['latitude']}, {r['longitude']}) | dishes={len(r['menuItems'])} (img={with_img})"
        )
    print(f"Backend seed: {BACKEND_SEED_OUTPUT}")
    print(f"Processed copy: {PROCESSED_OUTPUT}")


if __name__ == "__main__":
    main()
