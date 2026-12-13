from pydantic import ValidationError
from models.schemas import Restaurant, Dish


def validate_restaurant(data):
    return Restaurant.model_validate(data)


def validate_dish(data):
    return Dish.model_validate(data)


def validate_record(model, data):
    try:
        return model.model_validate(data), None
    except ValidationError as error:
        return None, error
