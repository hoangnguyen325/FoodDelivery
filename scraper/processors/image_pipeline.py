import json
from pathlib import Path

from processors.image_downloader import download_image

BASE_DIR = Path(__file__).resolve().parent.parent
DATA_DIR = BASE_DIR / "data" / "processed"


def process_images(filename: str, image_type: str):
    file_path = DATA_DIR / filename

    with file_path.open("r", encoding="utf-8-sig") as file:
        records = json.load(file)

    success = 0
    failed = 0

    for item in records:
        url = item.get("image_url")

        if not url:
            continue

        if url.startswith(("http://", "https://")):
            local_path = download_image(
                url,
                item["external_id"],
                image_type
            )

            if local_path:
                item["image_url"] = local_path
                success += 1
            else:
                failed += 1

    with file_path.open("w", encoding="utf-8") as file:
        json.dump(records, file, ensure_ascii=False, indent=4)

    print(f"{filename}: {success} ảnh tải thành công, {failed} ảnh lỗi.")


if __name__ == "__main__":
    process_images("restaurants.json", "restaurant")
    process_images("menu_items.json", "dish")
