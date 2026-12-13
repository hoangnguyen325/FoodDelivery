# Thêm nút "Gọi cho khách hàng" và ràng buộc hoàn tất giao hàng trên màn hình tài xế

Thêm tính năng gọi điện thoại cho khách hàng từ màn hình chi tiết đơn hàng của tài xế (`DriverOrderDetailActivity`) và áp dụng ràng buộc trạng thái: nút "Hoàn tất giao hàng" chỉ được bật sau khi tài xế đã gọi cho khách hàng ít nhất một lần.

## User Review Required

> [!IMPORTANT]
> - Nút "Gọi cho khách hàng" sẽ sử dụng `Intent.ACTION_DIAL` với số điện thoại của khách hàng (`customerPhone`).
> - Nút "Hoàn tất giao hàng" (khi đơn hàng ở trạng thái `DELIVERING`) sẽ bị vô hiệu hóa (`enabled = false`) cho đến khi tài xế bấm nút "Gọi cho khách hàng" ít nhất một lần trên đơn hàng đó. Nếu tài xế cố gắng bấm khi chưa gọi, ứng dụng sẽ hiển thị thông báo nhắc nhở.

## Proposed Changes

### Giao diện và Logic xử lý đơn hàng tài xế

#### [MODIFY] [activity_driver_order_detail.xml](file:///C:/Users/Asus/AndroidStudioProjects/FoodDelivery-main/android-app/app/src/main/res/layout/activity_driver_order_detail.xml)
- Thêm nút "Gọi cho khách hàng" (`btnCallCustomer`) trong phần thông tin khách hàng.

#### [MODIFY] [DriverOrderDetailActivity.java](file:///C:/Users/Asus/AndroidStudioProjects/FoodDelivery-main/android-app/app/src/main/java/com/fooddelivery/app/ui/driver/DriverOrderDetailActivity.java)
- Thêm cơ chế theo dõi trạng thái đã gọi điện cho từng đơn hàng (`calledOrderIds`).
- Xử lý sự kiện bấm nút "Gọi cho khách hàng": gọi `Intent.ACTION_DIAL` tới số điện thoại khách hàng, đánh dấu đơn hàng đã được gọi, và cập nhật lại trạng thái nút "Hoàn tất giao hàng".
- Ràng buộc nút "Hoàn tất giao hàng" (`btnStepAction` khi ở trạng thái `DELIVERING`):
  - `enabled = true` nếu đã gọi.
  - `enabled = false` nếu chưa gọi, kèm theo Toast / thông báo nhắc nhở khi tài xế bấm vào nút.

## Verification Plan

### Automated Tests
- Build project using Gradle build to ensure no compilation errors.

### Manual Verification
- Đăng nhập tài khoản tài xế, nhận đơn và vào màn hình chi tiết giao hàng.
- Kiểm tra sự xuất hiện của nút "Gọi cho khách hàng" và nút "Hoàn tất giao hàng" (khi ở trạng thái đang giao).
- Kiểm tra khi chưa gọi khách hàng, nút "Hoàn tất giao hàng" bị vô hiệu hóa và thông báo nhắc nhở hiển thị khi bấm.
- Bấm nút "Gọi cho khách hàng", xác nhận ứng dụng gọi điện mặc định mở ra với đúng số điện thoại.
- Quay lại màn hình, xác nhận nút "Hoàn tất giao hàng" được bật và có thể hoàn tất đơn hàng.
