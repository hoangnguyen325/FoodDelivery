
from processors.data_extractor import extract_data
from processors.dish_extractor import extract_dishes
from processors.data_parser import parse_restaurant, parse_dishes
from processors.data_merger import merge_data


def process_page(html: str, url: str):
    raw_data = extract_data(html, url)

    raw_data["dishes"] = extract_dishes(html, url)

    restaurant = parse_restaurant(raw_data)

    dishes = parse_dishes(
        raw_data,
        restaurant.external_id
    )

    total_restaurants, total_dishes = merge_data(
        [restaurant.model_dump(mode="json")],
        [dish.model_dump(mode="json") for dish in dishes]
    )

    return {
        "restaurant": restaurant,
        "dishes": dishes,
        "total_restaurants": total_restaurants,
        "total_dishes": total_dishes
    }
