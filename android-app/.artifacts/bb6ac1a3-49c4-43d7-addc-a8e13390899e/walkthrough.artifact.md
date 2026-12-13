# Walkthrough - Thêm nút "Gọi cho khách hàng" và ràng buộc hoàn tất giao hàng

Đã thêm tính năng gọi điện thoại cho khách hàng từ màn hình chi tiết giao hàng của tài xế và áp dụng ràng buộc trạng thái: nút "Hoàn tất giao hàng" chỉ được bật sau khi tài xế đã gọi cho khách hàng ít nhất một lần.

## Changes

### Giao diện và Logic Giao hàng

#### [MODIFY] [activity_driver_order_detail.xml](file:///C:/Users/Asus/AndroidStudioProjects/FoodDelivery-main/android-app/app/src/main/res/layout/activity_driver_order_detail.xml)
- Thêm nút "Gọi cho khách hàng" (`btnCallCustomer`) trong khu vực thông tin khách hàng.

#### [MODIFY] [DriverOrderDetailActivity.java](file:///C:/Users/Asus/AndroidStudioProjects/FoodDelivery-main/android-app/app/src/main/java/com/fooddelivery/app/ui/driver/DriverOrderDetailActivity.java)
- Thêm bộ theo dõi trạng thái `calledOrderIds` để ghi nhận các đơn hàng mà tài xế đã bấm gọi khách hàng.
- Thêm sự kiện bấm nút "Gọi cho khách hàng": kiểm tra số điện thoại, ghi nhận đã gọi, cập nhật giao diện, và mở ứng dụng gọi điện mặc định qua `Intent.ACTION_DIAL`.
- Ràng buộc nút "Hoàn tất giao hàng" (`btnStepAction` khi ở trạng thái `DELIVERING`):
  - Bị vô hiệu hóa (`enabled = false`, alpha = 0.6) nếu tài xế chưa gọi cho khách hàng trên đơn đó.
  - Khi tài xế bấm vào lúc chưa gọi, hiển thị thông báo nhắc nhở (`Toast`): *"Vui lòng gọi cho khách hàng trước khi hoàn tất giao hàng"*.
  - Sẽ được bật (`enabled = true`, alpha = 1.0) ngay sau khi tài xế bấm nút "Gọi cho khách hàng".

## Verification Results

### Automated Tests
- Build thành công toàn bộ dự án với Gradle task `app:assembleDebug` mà không có lỗi biên dịch.
