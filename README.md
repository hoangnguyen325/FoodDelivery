# FoodDelivery — Ứng dụng Giao Đồ Ăn (Android Java + Spring Boot + PostgreSQL)

Hệ thống giao đồ ăn hoàn chỉnh gồm **Backend Spring Boot** và **Android App đa vai trò** (`CUSTOMER`, `RESTAURANT`, `DRIVER`), hỗ trợ đặt món, điều phối trạng thái đơn hàng theo State Machine, thông báo realtime qua **WebSocket** và theo dõi vị trí tài xế trực tiếp trên bản đồ **OpenStreetMap (`osmdroid`)**.

---

## 1. Cấu trúc thư mục

```text
D:/FoodDelivery/
├── README.md
├── context.md
├── backend/        # Spring Boot 3.3.5 (Java 17, Maven, PostgreSQL, WebSocket, JWT)
└── android-app/    # Android Native (Java 17, XML Layout, AGP 8.5.2, Gradle 8.7, osmdroid)
```

---

## 2. Yêu cầu môi trường (Chi phí 0đ, chạy local)

- **JDK 17**
- **PostgreSQL** (khuyến nghị 14+)
- **IntelliJ IDEA** (hoặc Maven CLI) để chạy/test `backend/`
- **Android Studio** (khuyến nghị Jellyfish / Ladybug trở lên) để mở và chạy `android-app/`
- **3 Android Emulator** (hoặc kết hợp Emulator + điện thoại thật cùng Wi-Fi) để demo cả 3 vai trò đồng thời.

---

## 3. Cài đặt & Chạy Backend (`backend/`)

### Bước 1: Tạo Database PostgreSQL
Mở `psql` hoặc pgAdmin và chạy:
```sql
CREATE DATABASE food_delivery_db;
```

Cấu hình mặc định trong `backend/src/main/resources/application.yml`:
- URL: `jdbc:postgresql://localhost:5432/food_delivery_db`
- Username / Password mặc định: `postgres` / `postgres` (có thể ghi đè bằng biến môi trường `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
- Cổng server: `8080`.

### Bước 2: Chạy Backend
- **Cách 1 (IntelliJ IDEA):** Mở thư mục `D:/FoodDelivery/backend` → chờ Maven nạp dependencies → chạy class `com.fooddelivery.FoodDeliveryApplication`.
- **Cách 2 (Maven CLI):**
  ```bash
  cd backend
  mvn spring-boot:run
  ```

### Bước 3: Dữ liệu mẫu tự động (`DataSeeder`)
Khi khởi động lần đầu (profile mặc định, không phải `test`), `DataSeeder` tự động tạo sẵn các tài khoản và dữ liệu demo (mật khẩu chung: `123456`):

| Vai trò | Email | Mật khẩu | Ghi chú |
| :--- | :--- | :--- | :--- |
| `CUSTOMER` | `customer@demo.com` | `123456` | Có sẵn 1 đơn hoàn tất & đánh giá mẫu |
| `RESTAURANT` | `quan1@demo.com` | `123456` | **Cơm Tấm Sài Gòn 68** (4 món) |
| `RESTAURANT` | `quan2@demo.com` | `123456` | **Phở Bò Hà Nội Xưa** (3 món) |
| `DRIVER` | `driver@demo.com` | `123456` | Tài xế sẵn sàng nhận đơn |

### Chạy kiểm thử tích hợp Backend
Các test dùng H2 in-memory (`@ActiveProfiles("test")`), không cần PostgreSQL:
```bash
cd backend
mvn test
```
Bộ test gồm:
- `AuthControllerTest` (Đăng ký, đăng nhập, lấy hồ sơ JWT)
- `OrderFlowTest` (Toàn bộ vòng đời đơn hàng qua 3 role + phân quyền RBAC + đánh giá)
- `WebSocketFlowTest` (Driver gửi `LOCATION_UPDATE`, Customer nhận `DRIVER_LOCATION` qua `/ws`)
- `DataSeederTest` (Kiểm tra seed dữ liệu mẫu và tính idempotent)

---

## 4. Mở & Chạy Android App (`android-app/`)

### Bước 1: Mở đúng thư mục Gradle Project
1. Mở **Android Studio** → **Open**.
2. Chọn **`D:/FoodDelivery/android-app`** *(lưu ý: chọn thư mục `android-app`, không chọn thư mục gốc `D:/FoodDelivery`)*.
3. Chờ **Gradle Sync** hoàn tất (`Gradle 8.7`, `AGP 8.5.2`).

### Bước 2: Cấu hình địa chỉ Server (nếu cần)
Mở `android-app/app/src/main/java/com/fooddelivery/app/utils/Constants.java`:
- **Chạy trên Android Emulator:** Giữ nguyên mặc định:
  ```java
  public static final String BASE_URL = "http://10.0.2.2:8080/";
  public static final String WS_BASE_URL = "ws://10.0.2.2:8080/ws";
  ```
- **Chạy trên điện thoại thật cùng Wi-Fi:** Đổi `10.0.2.2` thành IP LAN của máy tính chạy Backend (VD `192.168.1.15`) và mở port `8080` trên Windows Firewall.

### Bước 3: Run App
Chọn thiết bị/Emulator và bấm **Run (`Shift + F10`)**.

---

## 5. Kịch bản Demo End-to-End (3 Emulator / Thiết bị)

Chuẩn bị 3 Emulator đang chạy song song cùng cài app **FoodDelivery**:

1. **Emulator 1 (`CUSTOMER`):**
   - Đăng nhập `customer@demo.com` / `123456`.
   - Chọn **Cơm Tấm Sài Gòn 68**, thêm món vào giỏ, nhập địa chỉ giao hàng và bấm **Đặt hàng**.
   - App mở màn hình chi tiết đơn hàng (`OrderDetailActivity`) hiển thị bản đồ OpenStreetMap với Marker **Nhà hàng (đỏ)** và **Điểm giao (xanh lá)**.

2. **Emulator 2 (`RESTAURANT`):**
   - Đăng nhập `quan1@demo.com` / `123456`.
   - Đơn mới tự xuất hiện ở tab **Đơn hàng** (qua WebSocket `NEW_ORDER`, hoặc bấm **Làm mới**).
   - Bấm **Nhận đơn** (`CONFIRMED`) → sau đó bấm **Báo sẵn sàng** (`READY_FOR_PICKUP`).

3. **Emulator 3 (`DRIVER`):**
   - Đăng nhập `driver@demo.com` / `123456`.
   - Tại tab **Đơn mới**, thấy đơn vừa sẵn sàng → bấm **Nhận đơn giao**.
   - Cấp quyền **Vị trí (Location)** và **Thông báo (Notifications)** khi hệ thống hỏi.
   - Bấm **Xác nhận đã lấy hàng** (`PICKED_UP`) → **Bắt đầu giao hàng** (`DELIVERING`). Foreground Service `LocationTrackingService` sẽ tự chạy và gửi GPS qua WebSocket mỗi 3 giây.
   - Trên Emulator 3, mở **Extended Controls (`...`) → Location → Routes**, chọn tuyến đường quanh Quận 10 / Quận 5 TP.HCM và bấm **Play Route** để giả lập tài xế di chuyển.

4. **Quan sát Realtime trên Emulator 1 (`CUSTOMER`):**
   - Trạng thái đơn tự cập nhật realtime (`Đang chuẩn bị` → `Chờ tài xế` → `Đã lấy hàng` → `Đang giao`).
   - Marker **Tài xế (xanh dương)** di chuyển theo thời gian thực trên bản đồ OpenStreetMap.

5. **Hoàn tất & Đánh giá:**
   - Trên Emulator 3 (`DRIVER`), bấm **Hoàn tất giao hàng** (`COMPLETED`) → Foreground Service tự động dừng.
   - Trên Emulator 1 (`CUSTOMER`), hộp đánh giá tự hiện ra → chọn số sao, nhập nhận xét và bấm **Gửi đánh giá**.

---

## 6. Lưu ý xử lý sự cố nhanh

- **Android không kết nối được Backend:** Kiểm tra Spring Boot đang chạy cổng `8080`; trên Emulator phải dùng `10.0.2.2`, không dùng `localhost`.
- **Bản đồ OpenStreetMap không tải tile:** Đảm bảo Emulator/điện thoại có kết nối Internet để tải tile OSM lần đầu.
- **Tài xế không gửi được vị trí GPS trên Emulator:** Cần mở **Extended Controls → Location** và bấm **Set Location** ít nhất 1 lần để Emulator có tọa độ GPS ban đầu.
