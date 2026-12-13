from pathlib import Path
from playwright.sync_api import sync_playwright

PROFILE = Path("data/chrome_profile").resolve()

def main():
    with sync_playwright() as p:
        context = p.chromium.launch_persistent_context(
            user_data_dir=str(PROFILE),
            channel="chrome",
            headless=False,
            locale="vi-VN",
            viewport={"width": 1366, "height": 900},
        )

        page = context.pages[0] if context.pages else context.new_page()

        try:
            url = input("Dán URL nhà hàng: ").strip()
            if not url.startswith("https://shopeefood.vn/"):
                print("Vui lòng nhập URL ShopeeFood hợp lệ.")
                return

            page.goto(url, wait_until="domcontentloaded", timeout=60000)

            print("\nChrome đã mở trang.")
            print("Bạn có thể tự thao tác trên trình duyệt.")
            input("Nhấn Enter để kết thúc phiên...")

        finally:
            context.close()

if __name__ == "__main__":
    main()
