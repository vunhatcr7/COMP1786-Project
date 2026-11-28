# COMP1786 2026–27

## Chạy bài logbook trong Android Studio

1. Chọn **File → Open** và mở thư mục chứa README này.
2. Đợi Gradle Sync. Project dùng Android SDK 36.1 và Gradle Wrapper. Chọn JDK đi kèm Android Studio cho Gradle.
3. Chọn thiết bị Android hoặc emulator. Chọn cấu hình chạy tương ứng rồi bấm **Run**.

| Bài | Module và bản chạy | Chức năng để demo |
| --- | --- | --- |
| 1. BMI | `bmi`, `debug` | Nhập cân nặng và chiều cao, chọn kg/lb và cm/in, xem BMI và nhóm có nhãn/màu, thử dữ liệu sai. |
| 2. Event Manager | `events`, `basicDebug` | Thêm sự kiện với tên, ngày, địa điểm, người tổ chức và loại. Xem toàn bộ thông tin trong danh sách. |
| 3. Android Persistence | `events`, `persistentDebug` | Thêm trạng thái, lưu SQLite, sửa/xoá và kiểm tra dữ liệu sau khi mở lại. |

Đổi bản chạy của `events` trong **Build → Select Build Variant**. Hai bản có mã ứng dụng riêng nên có thể cài cùng lúc. Bản Exercise 2 giữ danh sách trong bộ nhớ và có thể khôi phục danh sách khi Android tạo lại màn hình. Bản Exercise 3 đọc dữ liệu từ SQLite.

## Kiểm tra và chụp ảnh cho logbook

- **Exercise 1.** Nhập 70 kg và 175 cm. Kết quả dự kiến là 22.86 và Healthy weight. Đổi sang 154.32 lb và 68.90 in để kiểm tra quy đổi. Sau đó nhập chiều cao bằng 0 để kiểm tra thông báo lỗi. Mốc BMI cho người từ 20 tuổi dùng [CDC Adult BMI Categories](https://www.cdc.gov/bmi/adult-calculator/bmi-categories.html). Khoảng 20–500 kg và 80–275 cm là giới hạn nhập liệu chọn cho bài demo.
- **Exercise 2.** Thêm hai sự kiện mẫu. Thử ngày `31/02/2027` và trường bắt buộc để trống, sau đó nhập ngày hợp lệ và chụp danh sách.
- **Exercise 3.** Tạo sự kiện Upcoming, đóng và mở lại app, rồi đổi thành Completed. Xoá một sự kiện khác và mở lại để kiểm tra cả hai thay đổi. Chụp ảnh ở các bước có bằng chứng rõ ràng.

Trong PDF logbook, điền thông tin cá nhân và người làm cùng nếu có, tự đánh giá kèm lý do, chèn ảnh chạy thật có chú thích, rồi dán các đoạn mã liên quan dưới dạng chữ và giải thích. Có thể xem `Bmi.java` cho công thức, `events/MainActivity.java` cho form và kiểm tra ngày, và `EventDatabase.java` cho SQLite. Điền link GitHub theo hướng dẫn của lớp. Exercise 3 là mục riêng trong đề dù ảnh chụp template chỉ hiện đến Exercise 2.

## Coursework chính

Bản `events:adminDebug` mở rộng mã từ Exercise 3. Admin dùng mã ứng dụng riêng nên các bản demo có cơ sở dữ liệu độc lập.

User App (G–H) nằm trong `event_guide` và dùng Flutter/Dart. Cài Flutter SDK, mở riêng thư mục này trong Android Studio với plugin Flutter, rồi chọn thiết bị và chạy `lib/main.dart`. Từ Terminal trong thư mục này cũng có thể dùng `flutter pub get` và `flutter run`.

Bản Flutter dùng cùng URL Firebase và đọc dữ liệu tại `/comp1786/catalogue.json`. Danh mục gần nhất và mục yêu thích được lưu trên thiết bị. Trên bản Flutter mới, hãy nhập lại URL và đánh dấu lại các sự kiện yêu thích.

| Mục | Cách chạy thử |
| --- | --- |
| A | Nhập email sai, sửa lại, chọn **Review → Back to edit**. Sửa nội dung và xác nhận. Thử thêm sự kiện cùng tên và ngày. |
| B–C | Thêm hai phiên vào sự kiện, kiểm tra số lượng và thử sửa/xoá một phiên. Xoá sự kiện rồi kiểm tra rằng một sự kiện khác vẫn giữ các phiên riêng. |
| D | Tìm tên bằng vài ký tự đầu hoặc từ khoá trong mô tả, lọc ngày và organiser. Mở kết quả và tìm một phiên theo tên hoặc mô tả. |
| E | Cài đặt Firebase bên dưới. Upload nhiều sự kiện, tắt mạng rồi sửa một sự kiện. Mở mạng, thử lại upload và kiểm tra thay đổi. |
| F | Chọn **Export schedule** trong chi tiết sự kiện, lưu tệp TXT và mở để kiểm tra các phiên theo thứ tự giờ. |
| G–H | Kết nối User App với cùng URL, tìm tên và ngày. Đánh dấu một sự kiện, bật **Favourites only**, mở lại app và kiểm tra mục yêu thích. |

### Kết nối Firebase

1. Trong [Firebase Console](https://console.firebase.google.com/), tạo project và **Realtime Database**. Sao chép URL gốc HTTPS của database. Dùng dữ liệu sự kiện mẫu cho phần demo.
2. Bật **Authentication → Sign-in method → Email/Password**, tạo tài khoản admin thử nghiệm trong **Users** và lấy UID. Lấy Web API key trong **Project settings**.
3. Trong mục **Realtime Database → Rules**, dùng nội dung `cloud/database.rules.json` và thay cả hai chỗ `REPLACE_WITH_ADMIN_UID` bằng UID rồi bấm **Publish**. Rule cho phép người xem đọc danh mục công khai, và giới hạn ghi cũng như đọc bản đầy đủ có email/điện thoại theo UID quản trị.
4. Trong Admin chọn **Cloud upload**. Nhập URL, Web API key, email và mật khẩu tài khoản thử nghiệm. Chọn **Sign in and upload**. Trong User App mở **Cloud catalogue**, nhập cùng URL và chọn **Connect and refresh**.
5. Dùng một máy Admin làm nguồn dữ liệu cho project demo. Upload gửi toàn bộ ảnh chụp dữ liệu SQLite, gồm phiên, và thay dữ liệu cũ trên cloud. Sau khi đăng nhập, thay đổi hoặc xoá dữ liệu sẽ gửi ảnh chụp mới trong phiên Admin hiện tại. Nếu mạng lỗi, dữ liệu vẫn ở SQLite và có thể chọn **Retry upload**. Khi mở phiên Admin mới hoặc token hết hạn, đăng nhập lại để đồng bộ. User App hiển thị bản danh mục gần nhất đã tải khi mất mạng.

Tham khảo [Firebase Authentication REST API](https://firebase.google.com/docs/reference/rest/auth), [Realtime Database REST Authentication](https://firebase.google.com/docs/database/rest/auth) và [Realtime Database Rules](https://firebase.google.com/docs/database/security/rules-conditions).

### Report và demo

Report coursework chính dùng template riêng. Điền A–H theo kết quả đã kiểm tra, viết phần reflection dựa trên trải nghiệm của bạn, đánh giá cả hai app về giao diện, bảo mật, kích thước màn hình và mức độ sẵn sàng triển khai. Dùng ảnh thật kèm chú thích, liệt kê tệp mã bạn viết và thêm link video demo cả hai app. Với video, lần lượt quay Admin tạo sự kiện, tạo phiên, tìm kiếm, xuất lịch và đồng bộ, sau đó chuyển sang User App tìm sự kiện và lưu yêu thích.
