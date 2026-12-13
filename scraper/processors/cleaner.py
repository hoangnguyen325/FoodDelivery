import re
from decimal import Decimal


def clean_text(value):
    if value is None:
        return None

    value = str(value)
    value = re.sub(r"\s+", " ", value)
    return value.strip()


def parse_vnd_price(value):
    """
    Chuyen gia tien VND thanh Decimal.
    Vi du: '45.000đ' -> Decimal('45000')
    """
    if isinstance(value, Decimal):
        return value

    digits = re.sub(r"[^0-9]", "", str(value))

    if not digits:
        raise ValueError(f"Gia tien khong hop le: {value}")

    return Decimal(digits)
