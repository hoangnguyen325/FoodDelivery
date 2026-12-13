
import json
import time
from pathlib import Path
from urllib.parse import urlparse

import requests

from processors.pipeline import process_page
from collectors.url_manager import load_urls

ROOT = Path(__file__).resolve().parent.parent
PROGRESS_FILE = ROOT / "data" / "raw" / "progress.json"

HEADERS = {
    "User-Agent": "FoodDeliveryStudentCrawler/1.0"
}


def load_progress():
    if not PROGRESS_FILE.exists():
        return []

    with PROGRESS_FILE.open("r", encoding="utf-8") as file:
        return json.load(file)


def save_progress(done):
    PROGRESS_FILE.parent.mkdir(parents=True, exist_ok=True)

    with PROGRESS_FILE.open("w", encoding="utf-8") as file:
        json.dump(done, file, ensure_ascii=False, indent=4)


def collect_all():
    urls = load_urls()
    done = load_progress()

    for index, url in enumerate(urls, 1):
        if url in done:
            print(f"[SKIP] {url}")
            continue

        parsed = urlparse(url)

        if parsed.scheme not in ("http", "https") or not parsed.netloc:
            print(f"[INVALID] {url}")
            continue

        print(f"[{index}/{len(urls)}] Processing: {url}")

        try:
            response = requests.get(
                url,
                headers=HEADERS,
                timeout=20
            )
            response.raise_for_status()

            result = process_page(response.text, url)

            done.append(url)
            save_progress(done)

            print(
                f"[OK] Restaurants: {result['total_restaurants']} | "
                f"Dishes: {result['total_dishes']}"
            )

        except Exception as error:
            print(f"[ERROR] {url}: {error}")

        time.sleep(2)


if __name__ == "__main__":
    collect_all()
