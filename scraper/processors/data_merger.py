
import json
from pathlib import Path


DATA_DIR = Path(__file__).resolve().parent.parent / "data" / "processed"


def load_json(filename):
    path = DATA_DIR / filename

    if not path.exists():
        return []

    with path.open("r", encoding="utf-8") as file:
        return json.load(file)


def save_json(data, filename):
    DATA_DIR.mkdir(parents=True, exist_ok=True)

    with (DATA_DIR / filename).open("w", encoding="utf-8") as file:
        json.dump(data, file, ensure_ascii=False, indent=4)


def merge_records(old_records, new_records, key):
    merged = {item[key]: item for item in old_records}

    for item in new_records:
        merged[item[key]] = item

    return list(merged.values())


def merge_data(restaurants, dishes):
    old_restaurants = load_json("restaurants.json")
    old_dishes = load_json("menu_items.json")

    all_restaurants = merge_records(
        old_restaurants, restaurants, "external_id"
    )

    all_dishes = merge_records(
        old_dishes, dishes, "external_id"
    )

    save_json(all_restaurants, "restaurants.json")
    save_json(all_dishes, "menu_items.json")

    return len(all_restaurants), len(all_dishes)
