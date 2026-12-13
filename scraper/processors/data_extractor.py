
import re
import hashlib
from urllib.parse import urljoin
from bs4 import BeautifulSoup


def make_id(value: str) -> str:
    return hashlib.md5(value.encode("utf-8")).hexdigest()[:16]


def extract_data(html: str, url: str) -> dict:
    soup = BeautifulSoup(html, "html.parser")

    # Metadata
    metadata = {}
    for tag in soup.find_all("meta"):
        key = tag.get("property") or tag.get("name")
        value = tag.get("content")
        if key and value:
            metadata[key.lower()] = value.strip()

    # Tên trang
    title = soup.title.get_text(strip=True) if soup.title else ""

    # Ưu tiên Open Graph
    page_name = (
        metadata.get("og:title")
        or title
        or ""
    )

    description = metadata.get("description", "")
    image_url = metadata.get("og:image")

    if image_url:
        image_url = urljoin(url, image_url)

    # Thu thập ảnh
    images = []
    for img in soup.find_all("img"):
        src = img.get("src") or img.get("data-src")
        if src:
            images.append(urljoin(url, src))

    images = list(dict.fromkeys(images))

    # Thu thập giá
    text = soup.get_text(" ", strip=True)

    price_pattern = re.compile(
        r"(?:\d{1,3}(?:[.,]\d{3})+|\d+)\s*(?:đ|₫|VND)",
        re.IGNORECASE
    )

    prices = list(dict.fromkeys(price_pattern.findall(text)))

    return {
        "external_id": make_id(url),
        "name": page_name,
        "description": description,
        "image_url": image_url,
        "images": images,
        "prices": prices,
        "source_url": url
    }
