# BuWin Keyboard — bản vá cục bộ

MPP hiện tại: **`dist/buwin-keyboard-0.1.2.mpp`**. Áp dụng lên APK gốc WeType kính lỏng **3.3.0 / 999999**, package `com.monet.inputmethod.hyper`.

Theo yêu cầu của người dùng, từ bản 0.1.1 chỉ kiểm tra trên PC. Không cài gói kiểm thử, cập nhật app hay đổi bàn phím trên điện thoại. Script cài gói kiểm thử đã bị vô hiệu hóa.

## Sửa trong 0.1.2

- Bỏ hẳn phần vẽ và nhận chạm của ứng viên gốc; chỉ hàng tiếng Việt được vẽ trong vùng gợi ý. Giữ nền kính của host. Không dùng lớp nền alpha để che chữ phía dưới.
- Khi native tự bật lại View ứng viên, nó vẫn không được vẽ hoặc nhận chạm.
- MPP trong Honor được ghi đè vào đường dẫn cũ `viettype-0.1.0.mpp`; nội dung là bản 0.1.2.

## Các sửa đổi giữ từ 0.1.1

- Đổi tên ứng dụng, mục chọn bàn phím và launcher thành **BuWin Keyboard**.
- Bỏ LinearLayout bọc ngoài IME gây sai chiều cao. Giữ nguyên View gốc, parent và layout parameters; đặt gợi ý trong vùng ứng viên có sẵn.
- Ẩn phím giữa dấu cách và Enter, mở rộng dấu cách tới Enter; chặn mã native tự bật lại phím đó.
- Enter dùng icon theo thao tác của ô nhập: xuống dòng, gửi, tìm kiếm, tiếp hoặc hoàn tất.
- Việt hóa trực tiếp bảng chuỗi trong bốn bundle Hermes; thêm đường dịch cho Fabric, tiêu đề native và placeholder. Bản trước chỉ chặn ReactRawTextShadowNode nên bỏ sót đường hiển thị mới.
- Giữ Telex, chuyển VI/EN trên thanh gợi ý và từ điển cục bộ 50.000 mục.

Chữ do người dùng nhập và kết quả từ máy chủ không bị thay bằng bản dịch hoặc xóa tự động. Hình minh họa có chữ bên trong chưa được kiểm chứng trực quan trong đợt này. Không tuyên bố đã kiểm thử toàn bộ app sau cài trên máy thật.

## Dùng với Morphe trên PC

Nhập MPP mới, chọn APK **gốc** `liquid-glass-3.3.0-original.apk` trong Honor, bật cả **Việt hóa BuWin Keyboard** và **Telex và gợi ý tiếng Việt**, rồi vá. Dùng khóa Morphe đang dùng nếu cần cùng chữ ký để cập nhật.

Honor chỉ nhận MPP mới và giữ nguyên APK gốc. APK chưa ký trong `dist` là đầu ra kiểm tra build, không phải APK nguồn.

SHA-256 nguồn: `f0271552c359cdf04bfac303d9d31580c80a08c03bebf6e7b5c5647de1b1647c`.

## Kiểm tra trên PC

Cần JDK 21, Python 3, PowerShell và APK gốc ở `../original/liquid-glass-3.3.0.apk`.

```powershell
./scripts/bootstrap.ps1
./build.ps1
./test.ps1
./verify-artifacts.ps1
python tests/check_layout_assets.py
./scripts/test-layout.ps1
```

`checks-ui` dùng Robolectric/JUnit để đo View Android trong JVM trên PC; không tạo hoặc cài APK kiểm thử lên điện thoại. Gradle dùng trong đợt kiểm tra: 9.8.2.

Build dùng công cụ công khai theo phiên bản/SHA-256 cố định; không cần token GitHub. MPP chứa JVM class và Android DEX. Repo chỉ commit cục bộ, không có remote.

Bản dịch ở `translations`. `scripts/translate_hbc.py` giữ string ID và bytecode, cập nhật các con trỏ tuyệt đối khi mở rộng bảng chuỗi Hermes v85. Các bundle được phân tích lại và so sánh code từng hàm.

## Giấy phép

Mã patch/extension: GPL-3.0-or-later. Dữ liệu FrequencyWords/OpenSubtitles: CC BY-SA 4.0; Gson: Apache-2.0. Xem `LICENSE`, `third-party` và `resources/viettype/NOTICE.txt`. APK gốc, khóa ký và thư viện native Tencent không nằm trong Git. MPP chứa bundle giao diện dẫn xuất cho bản APK cố định này, chỉ lưu cục bộ.
