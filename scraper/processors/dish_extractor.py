
import re
from urllib.parse import urljoin
from bs4 import BeautifulSoup


PRICE_PATTERN = re.compile(
    r"(?:\d{1,3}(?:[.,]\d{3})+|\d+)\s*(?:đ|₫|VND)",
    re.IGNORECASE
)


def extract_dishes(html: str, url: str) -> list[dict]:
    soup = BeautifulSoup(html, "html.parser")
    dishes = []

    # Tìm các phần tử có cấu trúc dữ liệu món ăn
    for item in soup.select('[itemtype*="Product"]'):
        name_tag = item.select_one('[itemprop="name"]')
        price_tag = item.select_one('[itemprop="price"]')
        image_tag = item.select_one('[itemprop="image"]')

        if not name_tag or not price_tag:
            continue

        name = (
            name_tag.get("content")
            or name_tag.get_text(" ", strip=True)
        )

        price = (
            price_tag.get("content")
            or price_tag.get_text(" ", strip=True)
        )

        image = None
        if image_tag:
            image = (
                image_tag.get("content")
                or image_tag.get("src")
            )

        if not PRICE_PATTERN.search(price):
            price = f"{price}đ" if price.isdigit() else price

        dishes.append({
            "name": name,
            "price": price,
            "image_url": urljoin(url, image) if image else None,
            "source_url": url
        })

    return dishes
