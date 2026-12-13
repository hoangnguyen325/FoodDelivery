from pathlib import Path
from io import BytesIO
from urllib.parse import urlparse
import requests

from PIL import Image, UnidentifiedImageError


BASE_DIR = Path(__file__).resolve().parent.parent
IMAGE_DIRS = {
    "restaurant": BASE_DIR / "data" / "images" / "restaurants",
    "dish": BASE_DIR / "data" / "images" / "dishes",
}

ALLOWED_FORMATS = {
    "JPEG": ".jpg",
    "PNG": ".png",
    "WEBP": ".webp",
}


def download_image(url: str, external_id: str, image_type: str) -> str | None:
    if image_type not in IMAGE_DIRS:
        raise ValueError("image_type must be restaurant or dish")

    if not url or not url.startswith(("http://", "https://")):
        return None

    output_dir = IMAGE_DIRS[image_type]
    output_dir.mkdir(parents=True, exist_ok=True)

    try:
        response = requests.get(
            url,
            timeout=20,
            headers={"User-Agent": "FoodDelivery-Student-Demo/1.0"}
        )
        response.raise_for_status()

        image = Image.open(BytesIO(response.content))
        image.verify()

        image = Image.open(BytesIO(response.content))
        image_format = image.format

        if image_format not in ALLOWED_FORMATS:
            return None

        extension = ALLOWED_FORMATS[image_format]
        filename = f"{external_id}{extension}"
        output_path = output_dir / filename

        image.convert("RGB").save(
            output_path,
            format="JPEG" if extension == ".jpg" else image_format
        )

        return output_path.relative_to(BASE_DIR / "data").as_posix()

    except (requests.RequestException, UnidentifiedImageError, OSError, ValueError):
        return None
