
from collectors.url_manager import add_url, load_urls
from collectors.batch_collector import collect_all


def show_menu():
    print("\n====== FOOD DATA COLLECTOR ======")
    print("1. Thêm URL nhà hàng")
    print("2. Xem danh sách URL")
    print("3. Bắt đầu thu thập")
    print("4. Thoát")
    print("================================")


def main():
    while True:
        show_menu()
        choice = input("Chọn chức năng: ").strip()

        if choice == "1":
            url = input("Nhập URL: ").strip()

            if not url.startswith(("http://", "https://")):
                print("URL không hợp lệ!")
                continue

            total = add_url(url)
            print(f"Đã lưu URL. Tổng số URL: {total}")

        elif choice == "2":
            urls = load_urls()

            if not urls:
                print("Chưa có URL nào.")

            for index, url in enumerate(urls, 1):
                print(f"{index}. {url}")

        elif choice == "3":
            collect_all()

        elif choice == "4":
            print("Đã thoát.")
            break

        else:
            print("Lựa chọn không hợp lệ!")


if __name__ == "__main__":
    main()
