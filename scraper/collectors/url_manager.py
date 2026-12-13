
import json
from pathlib import Path

URL_FILE = Path(__file__).resolve().parent.parent / "data" / "urls.json"


def load_urls():
    if not URL_FILE.exists():
        return []

    with URL_FILE.open("r", encoding="utf-8") as file:
        return json.load(file)


def save_urls(urls):
    URL_FILE.parent.mkdir(parents=True, exist_ok=True)

    unique_urls = list(dict.fromkeys(urls))

    with URL_FILE.open("w", encoding="utf-8") as file:
        json.dump(unique_urls, file, ensure_ascii=False, indent=4)

    return len(unique_urls)


def add_url(url):
    urls = load_urls()

    if url not in urls:
        urls.append(url)

    save_urls(urls)
    return len(urls)
