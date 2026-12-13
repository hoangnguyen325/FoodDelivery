import json
from pathlib import Path

DATA_DIR = Path(__file__).resolve().parent.parent / "data" / "processed"


def load_json(filename):
    path = DATA_DIR / filename
    if not path.exists():
        return []
    with path.open("r", encoding="utf-8") as f:
        return json.load(f)


def check_data():
    restaurants = load_json("restaurants.json")
    dishes = load_json("menu_items.json")

    restaurant_ids = {r["external_id"] for r in restaurants}
    errors = []
    warnings = []

    # Kiểm tra nhà hàng
    for r in restaurants:
        if not r.get("name"):
            errors.append(f"Restaurant thiếu tên: {r.get('external_id')}")

        if not r.get("address") or r["address"] == "Chưa cập nhật":
            warnings.append(f"Restaurant thiếu địa chỉ: {r.get('name')}")

    # Kiểm tra món ăn
    dish_ids = set()

    for d in dishes:
        dish_id = d.get("external_id")

        if dish_id in dish_ids:
            errors.append(f"Món ăn trùng ID: {dish_id}")
        dish_ids.add(dish_id)

        if d.get("restaurant_external_id") not in restaurant_ids:
            errors.append(f"Món ăn không có nhà hàng: {d.get('name')}")

        if not d.get("name"):
            errors.append(f"Món ăn thiếu tên: {dish_id}")

        try:
            if float(d.get("price", 0)) <= 0:
                errors.append(f"Giá không hợp lệ: {d.get('name')}")
        except (ValueError, TypeError):
            errors.append(f"Giá không hợp lệ: {d.get('name')}")

        if not d.get("image_url"):
            warnings.append(f"Món ăn thiếu ảnh: {d.get('name')}")

    print("\n===== DATA QUALITY REPORT =====")
    print("Nhà hàng:", len(restaurants))
    print("Món ăn:", len(dishes))
    print("Lỗi:", len(errors))
    print("Cảnh báo:", len(warnings))

    for item in errors:
        print("[ERROR]", item)

    for item in warnings:
        print("[WARNING]", item)

    if not errors:
        print("\nKhông phát hiện lỗi nghiêm trọng.")


if __name__ == "__main__":
    check_data()
