# VietType Local Patches

Bản vá cục bộ cho **WeType kính lỏng 3.3.0**, package `com.monet.inputmethod.hyper`, versionCode `999999`.

Tệp dùng trong Morphe: **`dist/viettype-0.1.0.mpp`**. Bản đầu tiên này được đánh dấu thử nghiệm để phân biệt với một bản đã kiểm thử đầy đủ giao diện thực tế.

## Tính năng

- Việt hóa tài nguyên Android, nhãn bố cục bàn phím, văn bản React Native và trang tùy chỉnh hiệu ứng của WeTypeHook. Bảng dịch có 945 cặp nguồn–đích, kiểm tra giữ nguyên các biến định dạng.
- Gõ Telex: `aa aw ee oo ow uw dd`, `w → ư`, dấu `s f r x j`, hoàn tác bằng cách gõ lặp và xóa dấu bằng `z`.
- Chọn chế độ VI/EN bằng nút trên thanh gợi ý. Nhấn giữ nút để xem hướng dẫn.
- Gợi ý hoàn thành từ tiếng Việt từ danh sách tần suất 50.000 mục, xử lý cục bộ. Chạm một từ để chọn và thêm dấu cách.
- Giữ lại phần bàn phím và module tạo hiệu ứng kính lỏng; bổ sung một hàng gợi ý tiếng Việt phía trên bàn phím.
- Ô mật khẩu, email, URL và số đi theo đường nhập gốc của WeType. EN cũng dùng bộ xử lý gốc; tính năng tiếng Việt hoạt động trên bố cục QWERTY.

Đây là gợi ý hoàn thành từ, chưa có mô hình dự đoán từ kế tiếp theo ngữ cảnh hay học từ cá nhân. Nội dung tải từ máy chủ, văn bản nằm sẵn trong ảnh, log gỡ lỗi và các chuỗi ví dụ pinyin không thuộc bảng dịch giao diện. Các tính năng giọng nói và AI của ứng dụng gốc không được đổi thành dịch vụ tiếng Việt.

## Dùng trong Morphe

1. Nhập tệp MPP cục bộ vào Morphe Manager.
2. Chọn chính APK `备用液态玻璃输入法_V3.3.0_V3 (1).APK` trong Download.
3. Chọn cả hai patch **Việt hóa WeType** và **Telex và gợi ý tiếng Việt**, rồi vá bằng Morphe. Patch Telex phụ thuộc vào patch Việt hóa.
4. Dùng khóa ký hiện tại của Morphe cho bản cài đặt. Nếu bản gốc đang cài có chữ ký khác, không thể cập nhật đè trực tiếp; công cụ build này không tự gỡ hoặc thay bản đó.

APK nguồn SHA-256:

```text
f0271552c359cdf04bfac303d9d31580c80a08c03bebf6e7b5c5647de1b1647c
```

APK trong `dist` là đầu ra **chưa ký**, chỉ dùng kiểm chứng build. Tệp MPP không chứa APK nguồn, khóa Morphe của người dùng hoặc các thư viện native Tencent.

## Build cục bộ trên Windows

Cần JDK 21, Python 3 và PowerShell. ADB chỉ cần khi chạy kiểm thử trên điện thoại.

```powershell
./scripts/bootstrap.ps1
./build.ps1
./test.ps1
```

Bootstrap tải công cụ phát hành công khai theo phiên bản và SHA-256 cố định. Dự án dùng Java API của Morphe Patcher 2.0.0, đóng gói cả JVM class và Android DEX trong MPP. Không cần token GitHub hay GitHub Packages. Công cụ được đặt ở thư mục `../tools` và không commit vào Git.

Sau khi có APK thử trong `dist`:

```powershell
./verify-artifacts.ps1
./scripts/android-test.ps1
```

Kiểm thử Android cài **gói kiểm thử riêng** `vn.honor.viettype.tests`, rồi gỡ gói đó sau khi chạy; không thay bàn phím mặc định hoặc cập nhật app đang dùng. Có thể dùng `-KeepInstalled` để giữ gói kiểm thử khi cần chẩn đoán. Kiểm thử dùng InputConnection Android thật với một editor kiểm thử, nạp DEX đã vá qua ART và nạp MPP bằng API của Morphe Manager đang cài. Nó chưa thay thế việc mở app đã vá và kiểm tra toàn bộ giao diện, thao tác chạm, bố cục ngang/dọc và hiệu ứng kính lỏng trên màn hình.

Sửa bản dịch trong `translations/android-vi.tsv`, `translations/hermes-vi.tsv` và `translations/extra.json`; build sẽ tạo lại bảng JSON. Các tệp `*-source.json` giữ chỉ mục nguồn cố định cho TSV. Không cần giải mã APK lại để sửa bản dịch.

## Kiểm chứng

Các kết quả đã xác nhận được ghi trong `VALIDATION.md`. Mỗi lần build MPP có tệp SHA-256 đi kèm. Các log thao tác tạm được để trong `logs` hoặc thư mục phân tích bên ngoài Git.

## Giấy phép và nguồn

Mã patch và extension: GPL-3.0-or-later. Danh sách tần suất tiếng Việt: [FrequencyWords](https://github.com/hermitdave/FrequencyWords), dữ liệu OpenSubtitles 2018/OPUS, CC BY-SA 4.0, giữ nguyên tệp nguồn. Gson 2.13.2 dùng trong MPP theo Apache-2.0. Xem `resources/viettype/NOTICE.txt` và `third-party`.

Tham khảo cấu trúc bundle: [Morphe patches template](https://github.com/MorpheApp/morphe-patches-template), [Hushfacebook](https://github.com/SysAdminDoc/Hushfacebook). Dự án này độc lập với Tencent, WeTypeHook, HONOR và Morphe.

Repo chỉ được commit cục bộ; không cấu hình remote hoặc workflow phát hành GitHub.
