from pathlib import Path
from processors.pipeline import process_page


def process_saved_html(file_path: str, source_url: str):
    path = Path(file_path)

    if not path.exists():
        raise FileNotFoundError(f"Khong tim thay file: {path}")

    if path.suffix.lower() not in (".html", ".htm"):
        raise ValueError("Chi ho tro file HTML")

    html = path.read_text(
        encoding="utf-8",
        errors="replace"
    )

    if not html.strip():
        raise ValueError("File HTML trong")

    return process_page(html, source_url)


def main():
    print("\n===== LOCAL HTML COLLECTOR =====")

    file_path = input("Duong dan file HTML: ").strip().strip('"')
    source_url = input("URL trang goc: ").strip()

    try:
        result = process_saved_html(file_path, source_url)

        print("\n===== KET QUA =====")
        print("Nha hang:", result["restaurant"].name)
        print("So mon an:", len(result["dishes"]))
        print("Tong nha hang:", result["total_restaurants"])
        print("Tong mon an:", result["total_dishes"])
        print("\nXu ly thanh cong!")

    except Exception as error:
        print("\nLoi:", error)


if __name__ == "__main__":
    main()
