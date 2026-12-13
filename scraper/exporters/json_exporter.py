import json
from pathlib import Path
from typing import Any


def export_json(data: list[Any], filename: str) -> Path:
    output_dir = Path(__file__).resolve().parent.parent / "data" / "processed"
    output_dir.mkdir(parents=True, exist_ok=True)

    output_path = output_dir / filename

    records = [
        item.model_dump(mode="json")
        if hasattr(item, "model_dump")
        else item
        for item in data
    ]

    with output_path.open("w", encoding="utf-8") as file:
        json.dump(records, file, ensure_ascii=False, indent=4)

    return output_path
