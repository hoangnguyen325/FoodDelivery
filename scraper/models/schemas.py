from decimal import Decimal
from typing import Optional

from pydantic import BaseModel, ConfigDict, Field, field_validator


class Restaurant(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    external_id: str
    name: str = Field(min_length=1, max_length=150)
    address: str = Field(min_length=1, max_length=255)

    latitude: Optional[float] = None
    longitude: Optional[float] = None
    is_open: bool = True

    rating: Optional[float] = Field(default=None, ge=0, le=5)
    image_url: Optional[str] = None
    source_url: Optional[str] = None


class Dish(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    external_id: str
    restaurant_external_id: str

    name: str = Field(min_length=1, max_length=150)
    description: Optional[str] = None

    price: Decimal = Field(gt=0)
    category: Optional[str] = None

    is_available: bool = True
    image_url: Optional[str] = None
    image_license: Optional[str] = None
    source_url: Optional[str] = None

    @field_validator("price")
    @classmethod
    def validate_price(cls, value: Decimal) -> Decimal:
        if value.as_tuple().exponent < -2:
            raise ValueError("Price must have at most 2 decimal places")
        return value
