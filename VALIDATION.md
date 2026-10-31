# BuWin Keyboard 0.1.1 — kiểm tra trên PC

Ngày: 31/10/2026. Không cài app kiểm thử hoặc cập nhật bàn phím trên điện thoại trong đợt sửa 0.1.1.

MPP: `buwin-keyboard-0.1.1.mpp`.

SHA-256: `fa7b1f7c7218d9639af4c40ebb07ec47da246899d87684954c00f880272a09e7`.

APK gốc vẫn có SHA-256 `f0271552c359cdf04bfac303d9d31580c80a08c03bebf6e7b5c5647de1b1647c`.

| Kiểm tra | Kết quả |
|---|---|
| Build MPP và vá đúng APK gốc bằng Morphe Desktop với `--validate` | Đạt, cả hai patch thành công |
| Telex và truy vấn từ điển trên JVM | 77 kiểm tra đạt |
| APK/MPP, hook và tài nguyên đã biên dịch | 117 kiểm tra đạt |
| JSON bàn phím và nhãn ứng dụng đã biên dịch | 333 kiểm tra đạt trên 36 bố cục |
| Đo View Android bằng Robolectric trên PC | 5 bài kiểm tra đạt |
| Phân tích độc lập bốn bundle Hermes bằng hermes-dec | Đạt, code của 23.546 hàm và bảng exception không đổi |

Năm bài kiểm tra View đo bố cục dọc, ngang, kích thước gọn, khung `wrap_content` trong giới hạn chiều cao màn hình, và kiểm tra mã native không thể bật lại phím ngôn ngữ bị bỏ. Chúng xác nhận View gốc không bị thay parent, không bị đổi layout parameters và hàng gợi ý không tăng chiều cao khung nhập.

Các kiểm tra asset xác nhận 31 định nghĩa Enter dùng icon và vẫn giữ function code 2; 16 định nghĩa phím chuyển ngôn ngữ bị ẩn/thu chiều rộng về 0; dấu cách không còn neo vào phím bị bỏ. Tất cả nhãn ứng dụng theo locale cùng nhãn launcher đã biên dịch thành BuWin Keyboard.

Bốn bundle được dịch trực tiếp 502 chuỗi, thay vì chỉ dựa vào renderer cũ. Bảng dịch tổng có 949 cặp nguồn–đích và giữ nguyên placeholder. Các đường TextTransform/Fabric, tiêu đề native và placeholder cũng được nối vào bảng dịch.

Đã kiểm tra cấu trúc và kích thước View trong mô phỏng JVM; chưa có kiểm chứng trực quan toàn bộ giao diện kính lỏng sau cài trên máy thật. Ảnh có chữ nằm bên trong và nội dung máy chủ chưa được bảo đảm Việt hóa. Không dùng các kết quả kiểm thử 0.1.0 để tuyên bố đã kiểm tra phần sửa 0.1.1 trên thiết bị.

MPP mới chỉ được chép vào thư mục Honor trên PC. APK được giữ ở đó là APK gốc, không phải APK đã vá.
