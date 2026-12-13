import json
from pathlib import Path

from processors.image_downloader import download_image

INPUT = Path("data/processed/lotteria_menu_items_preview.json")
OUTPUT = INPUT
ERROR_LOG = Path("data/processed/image_download_errors.json")


def main():
    with INPUT.open("r", encoding="utf-8") as f:
        dishes = json.load(f)

    success = 0
    skipped = 0
    failed = []

    for index, dish in enumerate(dishes, start=1):
        external_id = str(dish.get("external_id", "")).strip()
        image_url = dish.get("image_url")

        if not external_id or not image_url:
            skipped += 1
            continue

        # Bỏ qua nếu ảnh cục bộ đã tồn tại
        local_path = Path("data") / str(image_url)
        if not image_url.startswith(("http://", "https://")) and local_path.is_file():
            skipped += 1
            print(f"[{index}/{len(dishes)}] Da co: {dish.get('name')}")
            continue

        result = download_image(image_url, external_id, "dish")

        if result:
            dish["image_url"] = result
            success += 1
            print(f"[{index}/{len(dishes)}] OK: {dish.get('name')}")
        else:
            failed.append({
                "external_id": external_id,
                "name": dish.get("name"),
                "image_url": image_url
            })
            print(f"[{index}/{len(dishes)}] LOI: {dish.get('name')}")

    with OUTPUT.open("w", encoding="utf-8") as f:
        json.dump(dishes, f, ensure_ascii=False, indent=2)

    with ERROR_LOG.open("w", encoding="utf-8") as f:
        json.dump(failed, f, ensure_ascii=False, indent=2)

    print("\n===== IMAGE DOWNLOAD REPORT =====")
    print("Tong mon:", len(dishes))
    print("Tai thanh cong:", success)
    print("Bo qua:", skipped)
    print("That bai:", len(failed))
    print("File JSON:", OUTPUT)
    print("File loi:", ERROR_LOG)


if __name__ == "__main__":
    main()
