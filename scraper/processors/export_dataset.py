import json
from pathlib import Path

BASE = Path("data/processed")
RESTAURANT_FILE = BASE / "restaurants.json"
MENU_FILE = BASE / "lotteria_menu_items_preview.json"
OUTPUT_FILE = BASE / "lotteria_dataset.json"

def load_json(path):
    with path.open("r", encoding="utf-8") as f:
        return json.load(f)

def main():
    restaurants = load_json(RESTAURANT_FILE)
    menu_items = load_json(MENU_FILE)

    if len(restaurants) != 1:
        raise ValueError("Can kiem tra lai so luong nha hang.")

    restaurant = restaurants[0]
    restaurant_id = restaurant["external_id"]

    for item in menu_items:
        if item.get("restaurant_external_id") != restaurant_id:
            raise ValueError(
                f"Mon {item.get('name')} khong khop ID nha hang."
            )

    dataset = {
        "source": "ShopeeFood",
        "restaurant_count": len(restaurants),
        "menu_item_count": len(menu_items),
        "restaurants": restaurants,
        "menu_items": menu_items
    }

    OUTPUT_FILE.parent.mkdir(parents=True, exist_ok=True)

    with OUTPUT_FILE.open("w", encoding="utf-8") as f:
        json.dump(dataset, f, ensure_ascii=False, indent=2)

    print("===== DATASET EXPORT REPORT =====")
    print("Nha hang:", len(restaurants))
    print("Mon an:", len(menu_items))
    print("ID lien ket:", "OK")
    print("Output:", OUTPUT_FILE)

if __name__ == "__main__":
    main()
