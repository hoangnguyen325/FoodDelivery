# PROJECT CONTEXT & HANDOFF: FOOD DELIVERY MOBILE APP

> Tài liệu này tổng hợp đầy đủ kế hoạch kiến trúc (12 mục đã cập nhật theo các yêu cầu bổ sung), quy ước phát triển bắt buộc, trạng thái triển khai hiện tại và lộ trình tiếp theo của dự án **FoodDelivery** tại `D:/FoodDelivery`.

---

## 0. Quy ước bắt buộc cho mọi phiên làm việc

1. **Phạm vi thư mục:** Toàn bộ mã nguồn và tài liệu nằm trong `D:/FoodDelivery`. Chỉ tạo/chỉnh sửa file trong `D:/FoodDelivery`, tuyệt đối không đụng vào file ngoài thư mục dự án. Khi chỉnh sửa file đã tồn tại, phải báo cáo rõ file nào đã sửa.
2. **Tách biệt Backend & Android:**
   - `D:/FoodDelivery/backend/` là project Maven Spring Boot độc lập.
   - `D:/FoodDelivery/android-app/` là Android Gradle Project độc lập để mở trực tiếp bằng Android Studio.
3. **Ràng buộc Android Studio & Ngôn ngữ:**
   - Android Native thuần **Java** + **XML Layout** (`res/layout/*.xml`).
   - Kiến trúc UI truyền thống: `Activity`, `Fragment`, `RecyclerView`, `RecyclerView.Adapter`, `BottomNavigationView`.
   - Cấu hình Gradle dùng **Groovy DSL** (`build.gradle`, `settings.gradle`), không dùng `.kts` (Kotlin DSL).
   - **Không** sử dụng Kotlin, Jetpack Compose, Flutter, React Native hoặc WebView.
4. **Chi phí bằng 0:** Toàn bộ hệ thống dùng công nghệ mã nguồn mở/miễn phí và chạy được 100% local để phát triển và demo.

---

## 1. Kiến trúc tổng thể của hệ thống

Hệ thống sử dụng kiến trúc **Client – Server tập trung (Monolithic Backend + Single Multi-Role Android App)**:
- **Android App (`android-app/`):** Một ứng dụng Android duy nhất. Sau khi đăng nhập, dựa trên `role` (`CUSTOMER`, `RESTAURANT`, `DRIVER`) trong response/JWT, app điều hướng tới cụm Activity/Fragment tương ứng.
- **Backend (`backend/`):** Spring Boot Monolith xử lý toàn bộ nghiệp vụ, phân quyền RBAC, xác thực JWT, quản lý trạng thái đơn hàng và điều phối dữ liệu realtime qua WebSocket.
- **Database:** PostgreSQL lưu trữ tập trung người dùng, nhà hàng, thực đơn, đơn hàng, chi tiết món và đánh giá.

---

## 2. Stack công nghệ cuối cùng & Lý do lựa chọn

| Thành phần | Công nghệ đã chọn | Ghi chú / Lý do |
| :--- | :--- | :--- |
| **Mobile** | Android Native (Java 17, XML Layout, Material Components) | Tương thích trực tiếp Android Studio, không Kotlin/Compose. |
| **Android Build** | Gradle `8.7` + AGP `8.5.2` (Groovy DSL), `compileSdk 34`, `minSdk 24` | Chuẩn Android Studio hiện đại. |
| **HTTP Client** | Retrofit `2.11.0` + OkHttp `4.12.0` + Gson | Gắn `AuthInterceptor` tự động chèn `Authorization: Bearer <token>`. |
| **Maps & GPS** | `osmdroid-android:6.1.18` (OpenStreetMap) + `play-services-location:21.3.0` | Miễn phí, không cần API key/billing như Google Maps. |
| **Realtime (Mobile)** | OkHttp WebSocket (JSON thuần) | Nhẹ, tránh xung đột Gradle từ thư viện STOMP cũ. |
| **Backend** | Java 17 + Spring Boot `3.3.5` (Maven) | Ổn định, dễ bảo trì và chạy local. |
| **Security** | Spring Security + JWT (`jjwt 0.12.6`) | Stateless, phân quyền chặt chẽ theo URL prefix và Role. |
| **Realtime (Server)** | Spring WebSocket (`TextWebSocketHandler`, Raw JSON) | Dễ xác thực JWT qua `?token=` và quản lý session theo `userId`/`Role`. |
| **Database & ORM** | PostgreSQL + Spring Data JPA / Hibernate (`H2` cho test) | Quản lý quan hệ dữ liệu chặt chẽ, chạy test độc lập được với profile `test`. |

---

## 3. Sơ đồ giao tiếp giữa Android, Backend và Database

```text
[Android App (Java + XML)]
   ├── Role CUSTOMER / RESTAURANT / DRIVER
   │      ├── REST API (HTTPS/HTTP JSON + JWT Header) ──▶ [Spring Security + JwtAuthenticationFilter]
   │      │                                                      └──▶ [Controllers] ──▶ [Services] ──▶ [JPA] ──▶ [PostgreSQL]
   │      └── WebSocket (ws://host:8080/ws?token=JWT)  ◀──▶ [OrderWebSocketHandler + WebSocketSessionManager]
   │                                                               ├── Driver gửi LOCATION_UPDATE ──▶ Forward DRIVER_LOCATION tới Customer
   │                                                               └── OrderService phát NEW_ORDER / ORDER_STATUS_CHANGED / ORDER_AVAILABLE
```

---

## 4. Phân chia module & Chức năng (MVP vs Mở rộng)

### A. Backend (`backend/`)
- **Auth & User (MVP - Đã xong):** Đăng ký theo role (tự khởi tạo `Restaurant` nếu role là `RESTAURANT`), đăng nhập JWT, xem/sửa hồ sơ `/api/v1/users/me`.
- **Restaurant & Menu (MVP - Đã xong):** Tìm kiếm nhà hàng, xem thực đơn công khai, chủ quán cập nhật thông tin quán và thêm/sửa/ẩn món.
- **Order & Review (MVP - Đã xong):** Đặt hàng (tính phí ship theo khoảng cách Haversine), State Machine trạng thái đơn, nhận đơn không trùng tài xế, đánh giá đơn `COMPLETED`.
- **Realtime & Tracking (MVP - Đã xong):** WebSocket `/ws` phát sự kiện đơn hàng theo thời gian thực và chuyển tiếp GPS tài xế; lưu vị trí mới nhất trong RAM (`TrackingService`).

### B. Android App (`android-app/`)
- **Auth & Common (MVP - Đã xong):** `SplashActivity`, `LoginActivity`, `RegisterActivity`, `TokenManager`, `CartManager`, `ApiClient`.
- **Customer (MVP - Đã xong phần cơ bản):** `CustomerMainActivity` (`CustomerHomeFragment`, `CustomerOrdersFragment`, `ProfileFragment`), `RestaurantDetailActivity`, `CartActivity`, `OrderDetailActivity` (đặt hàng, xem trạng thái, gửi đánh giá). *Cần bổ sung bản đồ OpenStreetMap + WebSocket realtime ở Giai đoạn 6.*
- **Restaurant (MVP - Chưa làm, Giai đoạn 5):** Quản lý đơn hàng của quán (Nhận / Từ chối / Báo sẵn sàng), quản lý thực đơn (Thêm / Sửa / Bật-tắt món), cập nhật trạng thái mở/đóng cửa quán.
- **Driver (MVP - Chưa làm, Giai đoạn 5–6):** Xem danh sách đơn `READY_FOR_PICKUP`, nhận đơn, cập nhật `PICKED_UP` → `DELIVERING` → `COMPLETED`, xem lịch sử giao hàng, chạy Foreground Service gửi GPS định kỳ qua WebSocket.
- **Mở rộng (làm sau nếu còn thời gian):** Upload ảnh món ăn local, voucher giảm giá, thông báo local notification khi có WebSocket event.

---

## 5. Thiết kế Database (PostgreSQL)

6 bảng cốt lõi đã được ánh xạ trong `com.fooddelivery.entity`:
1. `users` (`id`, `email`, `password_hash`, `full_name`, `phone`, `role`, `is_active`, `created_at`)
2. `restaurants` (`id`, `owner_id` FK 1-1 -> `users`, `name`, `address`, `latitude`, `longitude`, `is_open`, `image_url`)
3. `menu_items` (`id`, `restaurant_id` FK -> `restaurants`, `name`, `description`, `price`, `is_available`, `image_url`)
4. `orders` (`id`, `customer_id` FK, `restaurant_id` FK, `driver_id` FK nullable, `status`, `food_total`, `delivery_fee`, `total_amount`, `delivery_address`, `delivery_lat`, `delivery_lng`, `payment_method`, `created_at`)
5. `order_items` (`id`, `order_id` FK -> `orders`, `menu_item_id` FK -> `menu_items`, `quantity`, `unit_price`)
6. `reviews` (`id`, `order_id` FK 1-1 -> `orders`, `customer_id` FK, `restaurant_id` FK, `rating`, `comment`, `created_at`)

*Quyết định thiết kế:* Không ghi tọa độ GPS realtime vào PostgreSQL mỗi 3–5 giây; lưu tạm trong `ConcurrentHashMap` tại `TrackingService` và xóa khi đơn `COMPLETED` hoặc `CANCELLED`.

---

## 6. REST API & WebSocket Contract đã triển khai

### REST API (`/api/v1`)
- **Auth & User:** `POST /auth/register`, `POST /auth/login`, `GET /users/me`, `PUT /users/me`
- **Public Restaurants:** `GET /restaurants?keyword=`, `GET /restaurants/{id}`, `GET /restaurants/{id}/menu`, `GET /restaurants/{id}/reviews`
- **Customer Orders (`ROLE_CUSTOMER`):** `POST /orders`, `GET /orders/my`, `GET /orders/{id}`, `GET /orders/{id}/location`, `POST /orders/{id}/reviews`
- **Restaurant Owner (`ROLE_RESTAURANT`):** `GET/PUT /restaurant/profile`, `GET/POST /restaurant/menu`, `PUT/DELETE /restaurant/menu/{itemId}`, `GET /restaurant/orders?status=`, `GET /restaurant/orders/{id}`, `PATCH /restaurant/orders/{id}/status`
- **Driver (`ROLE_DRIVER`):** `GET /driver/orders/available`, `POST /driver/orders/{id}/accept`, `GET /driver/orders/{id}`, `PATCH /driver/orders/{id}/status`, `GET /driver/orders/history`

### WebSocket (`/ws?token=<JWT>`)
- **Driver → Server:** `{"type":"LOCATION_UPDATE","orderId":12,"lat":10.762,"lng":106.660}`
- **Server → Customer:** `{"type":"DRIVER_LOCATION","orderId":12,"driverId":5,"lat":10.762,"lng":106.660,"timestamp":"..."}`
- **Server → Users:** `{"type":"NEW_ORDER" | "ORDER_STATUS_CHANGED" | "ORDER_AVAILABLE","orderId":12,"status":"...","restaurantId":1,"driverId":5,"message":"..."}`

---

## 7. Luồng nghiệp vụ đặt hàng (Order State Machine)

`PENDING` (Khách đặt) → `CONFIRMED` (Nhà hàng nhận, hoặc `CANCELLED`) → `READY_FOR_PICKUP` (Nhà hàng làm xong, phát `ORDER_AVAILABLE` cho Tài xế) → Tài xế gọi `accept` (gán `driver_id`) → `PICKED_UP` → `DELIVERING` (Tài xế gửi GPS realtime) → `COMPLETED` (Khách có thể gửi Review).

---

## 8. Cơ chế GPS Live Location

- Xin quyền Android: `ACCESS_FINE_LOCATION`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION`, `POST_NOTIFICATIONS`.
- Tài xế dùng `FusedLocationProviderClient` trong một `ForegroundService` gửi tọa độ mỗi 3–5 giây qua `OkHttp WebSocket` lên `/ws?token=...`.
- Backend kiểm tra đúng tài xế của đơn và đơn đang trong trạng thái giao hàng, lưu tạm vào `TrackingService` và chuyển tiếp tới `customerId`.
- Khách hàng hiển thị Marker nhà hàng, khách hàng và tài xế trên `org.osmdroid.views.MapView` (`OrderDetailActivity`) và cập nhật vị trí realtime.
- Khi demo trên Android Emulator, dùng **Extended Controls → Location → Routes** để giả lập tài xế di chuyển.

---

## 9. Cấu trúc thư mục thực tế hiện tại

```text
D:/FoodDelivery/
├── context.md
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/fooddelivery/
│       │   │   ├── FoodDeliveryApplication.java
│       │   │   ├── config/ (SecurityConfig, WebSocketConfig)
│       │   │   ├── controller/ (AuthController, UserController, PublicRestaurantController, RestaurantOwnerController, CustomerOrderController, DriverOrderController)
│       │   │   ├── dto/ (Auth, User, Restaurant, MenuItem, Order, Review, LocationMessage, OrderEventMessage)
│       │   │   ├── entity/ (User, Restaurant, MenuItem, Order, OrderItem, Review)
│       │   │   ├── enums/ (Role, OrderStatus, PaymentMethod)
│       │   │   ├── exception/ (GlobalExceptionHandler)
│       │   │   ├── repository/ (UserRepository, RestaurantRepository, MenuItemRepository, OrderRepository, ReviewRepository)
│       │   │   ├── security/ (JwtUtil, JwtAuthenticationFilter, CustomUserDetails, CustomUserDetailsService)
│       │   │   ├── service/ (AuthService, RestaurantService, OrderService, ReviewService, TrackingService, RealtimeNotificationService)
│       │   │   └── websocket/ (OrderWebSocketHandler, WebSocketSessionManager)
│       │   └── resources/application.yml
│       └── test/
│           ├── java/com/fooddelivery/ (AuthControllerTest, OrderFlowTest, WebSocketFlowTest)
│           └── resources/application-test.yml
└── android-app/
    ├── build.gradle (Groovy, AGP 8.5.2)
    ├── settings.gradle (Groovy)
    ├── gradle.properties
    ├── gradle/wrapper/gradle-wrapper.properties (Gradle 8.7)
    └── app/
        ├── build.gradle (compileSdk 34, minSdk 24, Java 17)
        ├── proguard-rules.pro
        └── src/main/
            ├── AndroidManifest.xml
            ├── java/com/fooddelivery/app/
            │   ├── data/
            │   │   ├── api/ (ApiClient, ApiService, AuthInterceptor)
            │   │   ├── local/ (TokenManager, CartManager)
            │   │   └── model/ (14 DTO classes)
            │   ├── ui/
            │   │   ├── auth/ (SplashActivity, LoginActivity, RegisterActivity)
            │   │   ├── customer/ (CustomerMainActivity, CustomerHomeFragment, CustomerOrdersFragment, ProfileFragment, RestaurantDetailActivity, CartActivity, OrderDetailActivity + 4 Adapters)
            │   │   ├── restaurant/ (RestaurantMainActivity - placeholder cho GĐ 5)
            │   │   └── driver/ (DriverMainActivity - placeholder cho GĐ 5)
            │   └── utils/ (Constants, CurrencyUtils)
            └── res/
                ├── layout/ (15 XML layout files)
                ├── menu/bottom_nav_customer.xml
                └── values/ (colors.xml, strings.xml, themes.xml)
```

---

## 10. Lộ trình triển khai & Tiến độ hiện tại

- [x] **Giai đoạn 1 (Xong):** Khởi tạo Spring Boot Backend, PostgreSQL entities/repositories, Spring Security + JWT + Auth/Profile API.
- [x] **Giai đoạn 2 (Xong):** REST API Nhà hàng, Thực đơn, Đặt hàng (State Machine + Haversine), Đánh giá + Integration test.
- [x] **Giai đoạn 3 (Xong):** WebSocket `/ws` xác thực JWT, `TrackingService`, `RealtimeNotificationService`, forward GPS tài xế realtime + WebSocket test.
- [x] **Giai đoạn 4 (Xong):** Khởi tạo Android Gradle Project chuẩn Android Studio (Groovy + Java + XML), Retrofit/JWT, Auth (Login/Register điều hướng 3 role) và Customer MVP.
- [x] **Giai đoạn 5 (Xong):** Hoàn thiện giao diện & luồng **Nhà hàng** (`RestaurantMainActivity`, quản lý đơn hàng, quản lý thực đơn, thông tin quán) và **Tài xế** (`DriverMainActivity`, nhận đơn, cập nhật trạng thái giao, lịch sử giao hàng, `DriverOrderDetailActivity`) bằng Java + XML.
- [x] **Giai đoạn 6 (Xong):** Tích hợp `WebSocketManager` (OkHttp WebSocket), bản đồ OpenStreetMap (`osmdroid`) trên `OrderDetailActivity` của Khách hàng và màn hình giao hàng của Tài xế, cùng `LocationTrackingService` (Foreground Service + `FusedLocationProviderClient`).
- [x] **Giai đoạn 7 (Xong):** Tạo `DataSeeder` dữ liệu mẫu (tài khoản 3 role, 2 nhà hàng, 7 món ăn, 1 đơn & đánh giá mẫu), bổ sung `DataSeederTest`, hoàn thiện `README.md` (hướng dẫn cài PostgreSQL, chạy Backend, mở `android-app/` bằng Android Studio, Gradle Sync và kịch bản Demo 3 thiết bị/emulator).

---

## 11. Kế hoạch kiểm thử & Phương án Demo (Local)

- **Kiểm thử Backend:** Có thể chạy unit/integration tests bằng Maven (`mvn test` trong `backend/`, dùng profile `test` với H2; lưu ý trên máy hiện chưa cấu hình `mvn` trong `PATH` nên cần mở `backend/` bằng IntelliJ IDEA hoặc cài Maven CLI để chạy).
- **Kiểm thử & Demo Android:**
  - Chạy PostgreSQL (database `food_delivery_db`) và Spring Boot trên cổng `8080`.
  - Mở `D:/FoodDelivery/android-app` trực tiếp trong **Android Studio → Open → chọn `android-app`**.
  - Chờ Gradle Sync hoàn tất. Nếu chạy trên Emulator dùng `Constants.BASE_URL = "http://10.0.2.2:8080/"`; nếu chạy điện thoại thật dùng IP LAN của laptop (và mở port `8080` trên Windows Firewall).
  - Mở 3 Emulator / thiết bị đăng nhập 3 role (`CUSTOMER`, `RESTAURANT`, `DRIVER`) để demo luồng đặt món → xác nhận → nhận giao → xem tài xế di chuyển trên bản đồ OSM → hoàn tất & đánh giá.

---

## 12. Đánh giá chi phí & Rủi ro kỹ thuật cần lưu ý

- **Chi phí = 0đ:** PostgreSQL local, Spring Boot local, OpenStreetMap (`osmdroid`), thanh toán tiền mặt/giả lập (`CASH`, `MOCK_ONLINE`).
- **Rủi ro chính:**
  1. `osmdroid` cần thiết lập `Configuration.getInstance().setUserAgentValue(getPackageName())` trước khi nạp `MapView` để không bị tile server OSM từ chối.
  2. Android 13/14+ yêu cầu xin quyền Runtime `ACCESS_FINE_LOCATION` và `POST_NOTIFICATIONS` trước khi start `ForegroundService` (`foregroundServiceType="location"`).
  3. Mất kết nối WebSocket khi app vào nền: cần cơ chế reconnect và gọi lại REST API `GET /orders/{id}` trong `onResume()`.
  4. Máy phát triển chưa có `mvn` trong `PATH` và Android Studio Gradle Sync cần tải dependencies lần đầu có mạng.
