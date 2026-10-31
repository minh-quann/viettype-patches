# Kiểm chứng VietType 0.1.0

Ngày: 31/10/2026, múi giờ Asia/Saigon.

## Đầu vào và đầu ra

- APK nguồn: `com.monet.inputmethod.hyper`, 3.3.0 / 999999.
- SHA-256 nguồn: `f0271552c359cdf04bfac303d9d31580c80a08c03bebf6e7b5c5647de1b1647c`.
- MPP: `dist/viettype-0.1.0.mpp`, 1.095.769 byte.
- SHA-256 MPP: `073e9bfe08e78a09218b180f5f06d8e7a699fa8a06ab04c8fc0999be34a3062e`.
- Bản sao trên điện thoại: `/sdcard/Download/VietType/viettype-0.1.0.mpp`; SHA-256 trên thiết bị khớp bản cục bộ.

## Kết quả

| Kiểm tra | Kết quả |
|---|---|
| Build MPP, nhận diện hai patch bằng Morphe Desktop 1.20.0 / Patcher 2.0.0 | Đạt |
| Vá đúng APK nguồn với `--validate`, build lại APK chưa ký | Đạt, hai patch thành công, không có patch lỗi |
| Bộ Telex và truy vấn từ điển trên JVM | 77 kiểm tra đạt |
| Cấu trúc APK/MPP, hook, tài nguyên đã biên dịch | 121 kiểm tra đạt |
| Kiểm thử Android trên HONOR WKL-AN20, SDK 37 | 44 kiểm tra đạt |
| Nạp MPP DEX bằng API của Morphe Manager 2.3.0-dev.7 đang cài | ResourcePatch và BytecodePatch đều nạp được |
| Nạp chỉ mục từ điển bằng luồng bất đồng bộ của extension | Đạt |
| Kiểm tra placeholder trong bảng dịch | Đạt |

Các kiểm tra Android bao gồm nhập “tiếng Việt”, liên kết key parameter WeType, vùng composing thật, xóa dấu từng phím, xóa emoji, vùng chọn, đổi con trỏ, đổi editor, kết thúc phiên nhập, ngoại lệ mật khẩu/email/số, hiển thị và chọn gợi ý, chuyển VI/EN và nạp các lớp đã vá qua ART. Gói kiểm thử có editor riêng; không nhập văn bản vào app của người dùng.

Kiểm tra artifact xác nhận các thư viện native, bốn bundle Hermes, loader NPatch và cấu hình NPatch giữ nguyên byte; đủ mười lời gọi hook đã được chèn vào bốn lớp gốc. Module hiệu ứng có 66 chuỗi tài nguyên được dịch và ba nhãn chữ Hán viết trực tiếp trong DEX được thay bằng tiếng Việt.

Lần vá cuối dịch 601 mục tài nguyên Android. Bảng tra cứu có 945 cặp nguồn–đích. Chỉ mục gợi ý gồm 88.167 hàng tiền tố được tạo từ danh sách tần suất 50.000 mục.

## Phạm vi chưa xác nhận

Chưa cài đè app đã vá lên bản đang dùng; chưa kiểm thử toàn bộ màn hình của ứng dụng sau cài đặt, chạm phím thật liên tục, xoay màn hình, giao diện từng app nhập liệu hoặc hiệu ứng kính lỏng sau ký bằng khóa Morphe. Kiểm tra API Manager xác nhận khả năng nạp bundle; lần vá đầy đủ được thực hiện bằng Morphe Desktop, chưa thao tác vá qua giao diện Manager.

Vì vậy 0.1.0 được ghi là bản thử nghiệm, chưa phải xác nhận hoạt động hoàn hảo trong mọi ứng dụng. Bàn phím mặc định và app bàn phím đang cài trên điện thoại không được thay đổi trong quá trình tạo bản vá.
