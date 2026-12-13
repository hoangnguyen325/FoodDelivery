# DÀN Ý BÁO CÁO CHUYÊN ĐỀ TỐT NGHIỆP
**Đề tài:** Xây dựng ứng dụng giao đồ ăn (Android Java + Spring Boot + PostgreSQL, 3 vai trò: Khách hàng / Nhà hàng / Tài xế)

Khung lấy theo file mẫu `Chuyen de TN_Mau bao cao.docx`: 4 chương + Kết luận + Tài liệu tham khảo. Mục tiêu ~55 trang (~11.000 từ), khoảng 40 hình, 12 bảng.

## Phần đầu (theo mẫu)
- Trang bìa, Lời cam đoan, Lời cảm ơn, Mục lục
- Danh mục chữ viết tắt (API, JWT, REST, CSDL, RBAC, GPS, OSM, DTO, JPA, WS…)
- Danh mục hình vẽ, Danh mục bảng biểu
- Lời nói đầu (~1 trang: lý do chọn đề tài, bố cục báo cáo)

## CHƯƠNG I: GIỚI THIỆU (~6 trang)
1.1 Bài toán quản lý và giao đồ ăn trực tuyến
1.2 Mục đích và phạm vi nghiên cứu
1.3 Khảo sát ứng dụng hiện có (GrabFood, ShopeeFood, BeFood) → **Bảng 1.1** so sánh chức năng
1.4 Công nghệ sử dụng: Android Native (Java), Spring Boot, PostgreSQL, WebSocket, osmdroid/OpenStreetMap
1.5 Công cụ hỗ trợ: GitHub, Trello, Docker, Postman
1.6 Quy trình triển khai (Docker Compose chạy PostgreSQL, chạy backend, cài app)

## CHƯƠNG II: NGHIÊN CỨU GIẢI PHÁP CÔNG NGHỆ (~10 trang)
2.1 Hệ điều hành Android: kiến trúc 4 lớp, Android Studio, Java
2.2 Spring Boot 3: Spring MVC, Spring Data JPA, Spring Security
2.3 Xác thực JWT và phân quyền theo vai trò (RBAC)
2.4 PostgreSQL và Docker Compose
2.5 WebSocket: thông báo thời gian thực, theo dõi GPS tài xế
2.6 Bản đồ osmdroid, FusedLocationProvider, Foreground Service
2.7 Retrofit + OkHttp (gọi REST API)

## CHƯƠNG III: PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG (~16 trang)
3.1 Chức năng chính
- 3.1.1 Yêu cầu chức năng (**Bảng**: tác nhân; **Bảng**: nhóm chức năng)
- 3.1.2 Yêu cầu phi chức năng (bảo mật, hiệu năng, khả năng dùng)
- 3.1.3 Biểu đồ use case: Khách hàng, Nhà hàng, Tài xế, tổng quát
3.2 Cơ sở dữ liệu
- 3.2.1 Sơ đồ ERD: `users`, `restaurants`, `menu_items`, `orders`, `order_items`, `reviews`, `app_notification`
- 3.2.2 Mô tả chi tiết từng bảng (mỗi bảng 1 bảng: tên thuộc tính, mô tả, kiểu, độ dài)
3.3 Kiến trúc hệ thống
- 3.3.1 Cấu trúc chung (Android ↔ REST/WebSocket ↔ Spring Boot ↔ PostgreSQL)
- 3.3.2 Biểu đồ triển khai
- 3.3.3 Biểu đồ gói (controller / service / repository / entity / security / websocket)
- 3.3.4 Biểu đồ tuần tự và máy trạng thái đơn hàng: PENDING → CONFIRMED → READY_FOR_PICKUP → PICKED_UP → DELIVERING → COMPLETED (hoặc CANCELLED)
3.4 Các mẫu thiết kế (Design Pattern) áp dụng trong hệ thống → **Bảng 3.x** (mẫu, mục đích, vị trí trong code) và biểu đồ lớp minh họa
- Kiến trúc phân lớp Controller – Service – Repository (MVC/Layered)
- Repository (Spring Data JPA: `UserRepository`, `OrderRepository`…)
- DTO (tách `dto/` khỏi `entity/`)
- Dependency Injection (constructor injection trong các Service/Controller)
- State (máy trạng thái đơn hàng: enum `OrderStatus` và luật chuyển trạng thái trong `OrderService`)
- Observer / Publish–Subscribe (`WebSocketSessionManager` + `RealtimeNotificationService` đẩy sự kiện tới đúng người dùng)
- Chain of Responsibility (`JwtAuthenticationFilter` trong chuỗi Spring Security filter)
- Singleton (`CartManager`, `TokenManager`, `ApiClient` trên Android; các bean Spring mặc định là singleton)
- Adapter (các `RecyclerView.Adapter`: `OrderAdapter`, `MenuAdapter`, `RestaurantAdapter`…)
- Facade / Helper (`ApiService` bọc Retrofit; `OsmMapHelper`, `OsrmRouteHelper`)
- Centralized Exception Handling (`GlobalExceptionHandler` với `@RestControllerAdvice`)

3.5 Thiết kế API (bảng endpoint theo vai trò + thông điệp WebSocket)
3.6 Thiết kế giao diện (wireframe/ảnh màn hình theo vai trò)

## CHƯƠNG IV: KIỂM THỬ THỦ CÔNG VÀ KIỂM THỬ TỰ ĐỘNG (~9 trang)
4.1 Cơ sở lý thuyết: khái niệm, vai trò, mục tiêu, nguyên tắc, phương pháp, chiến lược kiểm thử
4.2 Kiểm thử thủ công: bảng test case (đăng ký/đăng nhập, đặt món, nhà hàng xác nhận, tài xế nhận đơn, theo dõi GPS, đánh giá, phân quyền) kèm kết quả Pass/Fail
4.3 Kiểm thử tự động (JUnit + Spring Boot Test, H2): `AuthControllerTest`, `OrderFlowTest`, `WebSocketFlowTest`, `DataSeederTest` → chụp kết quả `mvn test`

## CHƯƠNG V: XÂY DỰNG HỆ THỐNG VÀ KẾT QUẢ ĐẠT ĐƯỢC (~12 trang)
5.1 Quy trình xây dựng các chức năng tiêu biểu (kèm code và giải thích)
- Đăng nhập + sinh/xác thực JWT (`JwtUtil`, `JwtAuthenticationFilter`)
- Tạo đơn và chuyển trạng thái (`OrderService`)
- Phát/nhận vị trí tài xế qua WebSocket (`OrderWebSocketHandler`, `TrackingService`, `LocationTrackingService`)
- Thông báo realtime và đánh giá (`RealtimeNotificationService`, `ReviewService`)
5.2 Thử nghiệm các chức năng (ảnh màn hình và chú thích từng bước)
- Khách hàng: duyệt nhà hàng, giỏ hàng, đặt đơn, theo dõi bản đồ, đánh giá
- Nhà hàng: quản lý thực đơn, xử lý đơn, doanh thu
- Tài xế: nhận đơn, cập nhật trạng thái, gửi GPS, thống kê thu nhập
5.3 Đánh giá kết quả: đã làm được, hạn chế, hướng phát triển (thanh toán online, push FCM, định tuyến tối ưu…) → **Bảng 5.1** so sánh với ứng dụng hiện có

## KẾT LUẬN (~1 trang)
## TÀI LIỆU THAM KHẢO (~10 tài liệu: Spring, Android, PostgreSQL, JWT RFC 7519, WebSocket RFC 6455, osmdroid, giáo trình…)
