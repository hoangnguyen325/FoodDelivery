import json
import hashlib
from pathlib import Path

from processors.image_downloader import download_image

INPUT = Path("data/raw/lotteria_detail.json")
OUTPUT = Path("data/processed/restaurants.json")

SOURCE_URL = (
    "https://shopeefood.vn/ha-noi/"
    "ga-ran-burger-lotteria-mega-market-pham-van-dong"
)


def walk_dicts(value):
    if isinstance(value, dict):
        yield value
        for child in value.values():
            yield from walk_dicts(child)
    elif isinstance(value, list):
        for child in value:
            yield from walk_dicts(child)


def main():
    if not INPUT.exists():
        print("Khong tim thay:", INPUT)
        return

    with INPUT.open("r", encoding="utf-8") as f:
        raw = json.load(f)

    reply = raw.get("reply", {})
    detail = reply.get("delivery_detail", {})

    # Tim object chua ten, dia chi, toa do va anh nha hang
    candidates = [
        obj for obj in walk_dicts(reply)
        if obj.get("name")
        and obj.get("address")
        and isinstance(obj.get("position"), dict)
    ]

    if not candidates:
        print("Khong tim thay object thong tin nha hang.")
        return

    restaurant = candidates[0]
    position = restaurant.get("position", {})

    # Chon anh co kich thuoc lon nhat
    photos = []
    for group in restaurant.get("res_photos", []):
        photos.extend(group.get("photos", []))

    valid_photos = [
        p for p in photos
        if isinstance(p.get("value"), str)
        and p["value"].startswith("https://")
    ]

    image_url = max(
        valid_photos,
        key=lambda p: p.get("width", 0),
        default={}
    ).get("value")

    external_id = hashlib.md5(
        SOURCE_URL.encode("utf-8")
    ).hexdigest()[:16]

    local_image = None
    if image_url:
        local_image = download_image(
            image_url,
            external_id,
            "restaurant"
        )

    result = {
        "external_id": external_id,
        "source_restaurant_id": str(detail.get("restaurant_id", "")),
        "name": restaurant.get("name"),
        "address": restaurant.get("address"),
        "latitude": position.get("latitude"),
        "longitude": position.get("longitude"),
        "phone": (detail.get("phones") or [None])[0],
        "rating": detail.get("rating", {}).get("avg"),
        "review_count": detail.get("rating", {}).get("total_review"),
        "image_url": local_image or image_url,
        "source_url": SOURCE_URL,
        "is_open": detail.get("is_now_delivery")
    }

    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    with OUTPUT.open("w", encoding="utf-8") as f:
        json.dump([result], f, ensure_ascii=False, indent=2)

    print("\n===== RESTAURANT PARSER REPORT =====")
    print("Ten:", result["name"])
    print("Dia chi:", result["address"])
    print("Toa do:", result["latitude"], result["longitude"])
    print("Anh:", result["image_url"])
    print("File:", OUTPUT)


if __name__ == "__main__":
    main()
