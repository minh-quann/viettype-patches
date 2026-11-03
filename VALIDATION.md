# Sửa toggle cài đặt — 03/11/2026

- Bỏ track/thumb tự vẽ và dùng trực tiếp MMSwitchBtn lấy từ component h0/setting_group_itemview của ứng dụng.
- Kích thước lấy từ SwitchBtnWidth và SwitchBtnHeight của app; giữ nguyên skin và animation gốc.
- Dùng theme gốc của ứng dụng và giữ màu xanh của app cho MMSwitchBtn trên Android mới.
- Các đường mở cài đặt cũ cùng chuyển về trang dùng component gốc. Kiểm tra callback lưu trạng thái, từ chối thay đổi và bind lại hàng.
- Kiểm chứng: 91 kiểm thử adapter đã đạt; bản cuối được Morphe --validate kiểm tra khi build và kiểm tra giao diện trực tiếp. Không chạy lại toàn bộ kiểm thử theo yêu cầu.

SHA-256: `0111cef20271a086b5589446c38ab2d33a15306808567f39934556c1186be8d4`.

# Cập nhật 0.2.7 — 03/11/2026

- Các trang Hỗ trợ nhập liệu, Emoji và Bảng tạm dùng điều khiển native Android, giữ thiết kế nền, thẻ, tiêu đề và công tắc xanh của app; cuộn trong cùng một danh sách.
- Thêm tùy chọn tách/không tách bàn phím khi xoay ngang; lựa chọn này được ưu tiên thay vì tự động bật chế độ nổi. Người dùng vẫn có thể chủ động chọn bàn phím nổi.
- Bảng tạm chính hiển thị danh sách văn bản và ảnh, hỗ trợ ghim và xóa từng mục. Dấu ba chấm mở bộ lọc; lưu tối đa 200 văn bản và 50 ảnh chưa ghim, giữ riêng các mục ghim.
- Rút gọn hai nút thành icon + Hoàn tác/Xóa, đo chiều rộng theo chữ; chặn hướng dẫn cũ về mic trên phím cách.
- Bộ lọc và thao tác từng mục nằm ngay trong bảng tạm, dùng chung nền, chữ và bo góc với bàn phím; không mở PopupMenu bên ngoài. Bộ lọc chỉ chọn một loại tại một thời điểm.
- Kiểm chứng: 88 kiểm thử đạt, Morphe --validate đạt, 23.546 thân hàm Hermes giữ nguyên và 166.962 phương thức không có nhánh điều kiện offset 0. Đã cài và chụp giao diện trên máy ảo BW; không cài hoặc xóa dữ liệu điện thoại thật.

SHA-256: `f5ee7842a2ed1765e18efcae9fb959eee0bd18ed50ed4098e49e2e8ded8eacb4`.

# Cập nhật 0.2.6 — 03/11/2026

- Đã chụp màn hình điện thoại HONOR thật và xác nhận hàng gợi ý bị cắt ở mép dưới, từ đầu tiên còn nền tròn.
- Sửa tầng vẽ native candidate_item_root: căn baseline theo chiều cao viewport thật thay vì tọa độ lồng của node chữ; bỏ toàn bộ nền đánh dấu từ, giữ khung cuộn/chạm chọn native. Không thu nhỏ font để che lỗi.
- Gán nội dung đầy đủ vào node chữ khi bind để bộ đo native tính chiều rộng theo từ gốc, không theo span/rút gọn của bộ gõ Trung.
- Kiểm chứng: 74 kiểm thử đạt, bao gồm raster các từ cách/nào/tưởng/được/quyền/ự ở cỡ chữ 100%, 130%, 160%; Morphe --validate đạt; 23.546 thân hàm Hermes giữ nguyên. Đã chụp bản sửa trên giả lập.
- Chỉ đọc/chụp điện thoại thật; không cài đè hoặc xóa dữ liệu. Cần áp dụng MPP mới để thay bản đang chạy trên máy thật.

SHA-256: `07af9b6604727172cf9c98e816b2f143b737efd5b071a60303bfc0b7f9a33f09`.

# Cập nhật 0.2.5 — 03/11/2026

- Giữ chiều cao thanh và vị trí/kích thước icon chức năng khi chuyển giữa công cụ và gợi ý. Căn giữa chữ gợi ý theo vị trí icon gốc; nút X có nền tròn và cùng trục với icon bên trái.
- Thêm công tắc “Vuốt xuống để ẩn bàn phím” trong Hỗ trợ nhập liệu, mặc định bật. Chỉ nhận vuốt bắt đầu trên thanh công cụ; không áp dụng cho ô dịch/danh sách ngôn ngữ, giữ vuốt ngang để xem gợi ý. Hủy lần chạm trước khi ẩn để tránh kích hoạt nút.
- Dịch khi nhập có ngôn ngữ nguồn bên trái, icon đổi chiều ở giữa, ngôn ngữ đích bên phải. Bấm để mở danh sách native ngay trong bàn phím; chọn lại cùng bên để thu gọn. Giữ 38 mã ngôn ngữ mà dịch vụ gốc định nghĩa. Khi đổi chiều từ Tự nhận diện, dùng tiếng Việt làm ngôn ngữ đích mặc định (tiếng Anh nếu đích cũ là tiếng Việt), không đưa mã tự nhận diện vào ngôn ngữ đích.
- Đã cài và chụp bản kiểm tra trên giả lập: trạng thái công cụ/gợi ý, bộ chọn dịch và vuốt ẩn phím. Không cài hoặc xóa dữ liệu điện thoại thật.
- Kiểm chứng: 73 kiểm thử đạt; Morphe --validate đạt; giữ nguyên 23.546 thân hàm Hermes. Không xác nhận mọi cặp dịch trực tuyến.

SHA-256: `4ef216de384387067fe3fc14539b0e99b1003b7692cbe869b8771fd5d179476e`.

# Cập nhật 0.2.4 — 03/11/2026

- Bao gồm bản sửa ô nhập trống không tự hiện từ đã học, Enter thu nhỏ nhẹ, emoji tăng chiều rộng và giữ dấu chấm để chọn dấu câu.
- Mở đủ 38 lựa chọn ngôn ngữ mà giao thức native định nghĩa, giữ nguyên mã ngôn ngữ của dịch vụ gốc. Chọn nguồn/đích ngay trong phần mở rộng native của bàn phím, không có popup; có tự nhận diện nguồn và lưu lựa chọn. Giữ dịch vụ dịch gốc; không tuyên bố hỗ trợ các ngôn ngữ ngoài giao thức hoặc đã kiểm chứng tất cả cặp dịch trực tuyến.
- Dùng công tắc tự viết hoa có sẵn cho đầu câu, bổ sung tùy chọn Viết hoa sau dấu chấm trong Hỗ trợ nhập liệu. Giữ lựa chọn Shift/Caps Lock thủ công. Đúp cách dùng dấu chấm ASCII và một khoảng trắng.
- Giữ icon chức năng bằng cỡ gốc khi có gợi ý, chữ căn giữa theo font metrics, giảm chiều cao thanh 4dp khi hiển thị gợi ý.
- Việt hóa cả hai popup Backspace (vuốt lên xóa tất cả/vuốt xuống hoàn tác), panel dịch và hộp hướng dẫn quyền SMS. Thay các nét chữ Trung đã tìm thấy trong 13 hoạt ảnh vector bằng ví dụ tiếng Việt, thay 6 ảnh hướng dẫn bảng tạm bằng hình minh họa Việt hóa.
- Bộ chọn dịch dùng danh sách/hiệu ứng mở rộng native gốc; các hộp thoại còn lại dùng theme DeviceDefault DayNight của hệ thống, không ép theme Material xám cũ.
- Kiểm chứng: Morphe --validate đạt; 63 kiểm thử đạt; 19 tài nguyên hình/hoạt ảnh đóng gói đúng; 23.546 thân hàm Hermes giữ nguyên.
- Đã chụp màn hình HONOR để rà giao diện. Chỉ cài APK kiểm tra trên giả lập; không cài hoặc xóa dữ liệu máy thật. Bản MPP cần được áp dụng/cài lại để thay giao diện hiện có trên điện thoại.

SHA-256: `75aea1fa6c77ad9dc52609e39aff75ae0e89e383b43c11a717e1787ab9b68de0`.

# Cập nhật 0.2.2 — 03/11/2026

- Mũi tên trên gợi ý bảng tạm mở nguyên văn nội dung có thể cuộn, giữ dấu câu/xuống dòng/khoảng trắng; bỏ hiển thị các ô chữ tách rời và tiêu đề tiếng Trung. Giữ điều hướng gốc của bàn phím.
- Chữ gợi ý và xem trước nội dung dùng 16sp, quy đổi theo cỡ chữ hệ thống Android; các nhãn TextView khác tiếp tục dùng sp.
- Icon chức năng bên trái khi có gợi ý đổi sang trắng, bỏ độ mờ của chính icon, giữ nguyên thao tác và hình học của nút.
- Kiểm tra Morphe --validate và 23.546 thân hàm Hermes đạt. Kiểm thử nội dung tiếng Việt giữ nguyên, quy đổi font và thao tác nút chức năng đạt; kiểm tra giao diện thực tế trên giả lập. Không cài hoặc xóa dữ liệu trên điện thoại HONOR.

SHA-256: `f571a276f460690eb8cb996a7d822791c6b315487dff7a79cf412ade4f0effef`.

# Cập nhật 0.2.1 — 03/11/2026

- Nền tròn 44dp chỉ bao quanh icon 30dp; chữ nằm riêng bên dưới vòng tròn. Bỏ nền bao cả ô. Giữ màu nền, icon và thao tác native; bỏ padding icon.
- Bao gồm các sửa lỗi của bản trước. Morphe --validate đạt; 23.546 thân hàm Hermes và bảng dữ liệu giữ nguyên.
- Đã xem ảnh thực tế trên giả lập. Không cài hoặc xóa dữ liệu trên điện thoại HONOR.

SHA-256: `a900513bfcaef47d7fb31bea5fe1a936793ce44b5af1cf2965d6f50ba40803ba`.

# Cập nhật 0.2.0 — 03/11/2026

- Đổi nền các ô chức năng sang hình tròn, giữ drawable/màu gốc và chữ không bị clip. Tăng icon trong ô chức năng từ 24dp lên 30dp, bỏ padding bên trong ImageView, hiển thị FIT_CENTER và giảm khoảng trống phía trên. Giữ nguyên drawable và thao tác gốc; nhãn tiếng Việt vẫn tối đa hai dòng.
- Bao gồm toàn bộ sửa lỗi 0.1.8, không có menu cài đặt riêng khi giữ phím emoji.
- Morphe --validate đạt; kiểm tra 23.546 thân hàm Hermes và bảng dữ liệu giữ nguyên. Không cài hoặc xóa dữ liệu trên điện thoại HONOR.

# Cập nhật 0.2.0 — 02/11/2026

- Bỏ menu cài đặt khi giữ phím emoji. Tùy chọn Dùng emoji hệ thống nằm trong trang Biểu cảm của cài đặt bàn phím; mặc định bật.
- Tách phím emoji khỏi vùng nhận chạm native, xóa trạng thái nhấn native; bộ nhận chạm riêng kiểm tra vị trí, đa điểm và chạm ngay sau gõ để tránh kích hoạt nhầm khi gõ nhanh.
- Nhãn phím đổi hoa/thường theo Shift/Caps Lock thực tế. Telex nhận dấu và biến đổi chữ theo thứ tự tự do hơn; đủ các biến thể dấu tiếng Việt khi giữ phím.
- Popup dùng màu nền gốc, bo góc và mũi trỏ về phím. Căn giữa các icon thao tác bảng tạm bằng drawable thống nhất.
- Dịch tiêu đề và gợi ý nhập trong màn hình thêm/sửa nội dung gửi nhanh. Di con trỏ bằng InputConnection có giới hạn biên, bỏ đường DPAD gây mất con trỏ.
- Ghi đè hai đường dẫn MPP cũ bằng nội dung 0.2.0.

Kiểm chứng: Morphe --validate đạt; 48 kiểm thử đạt; CoreTests 77 xác nhận đạt; 23.546 thân hàm Hermes và bảng literal/exception giữ nguyên. Một số giao diện đã kiểm tra trên giả lập trong quá trình sửa; chưa xem lại giao diện bản cuối sau khi bỏ menu do giả lập đã tắt. Không cài hoặc xóa dữ liệu trên điện thoại HONOR.

SHA-256: `9fc258dd5d3fc95678780c40c9d12e70dfbe693a844e7de860ebd8caf8758117`.

# Cập nhật 0.1.9 — 03/11/2026

- Tăng icon trong ô chức năng từ 24dp lên 30dp, bỏ padding bên trong ImageView, hiển thị FIT_CENTER và giảm khoảng trống phía trên. Giữ nguyên drawable, hình dạng ô và thao tác gốc; nhãn tiếng Việt vẫn tối đa hai dòng.
- Bao gồm toàn bộ sửa lỗi 0.1.8, không có menu cài đặt riêng khi giữ phím emoji.
- Morphe --validate đạt; kiểm tra 23.546 thân hàm Hermes và bảng dữ liệu giữ nguyên. Không cài hoặc xóa dữ liệu trên điện thoại HONOR.

# Cập nhật 0.1.9 — 02/11/2026

- Bỏ menu cài đặt khi giữ phím emoji. Tùy chọn Dùng emoji hệ thống nằm trong trang Biểu cảm của cài đặt bàn phím; mặc định bật.
- Tách phím emoji khỏi vùng nhận chạm native, xóa trạng thái nhấn native; bộ nhận chạm riêng kiểm tra vị trí, đa điểm và chạm ngay sau gõ để tránh kích hoạt nhầm khi gõ nhanh.
- Nhãn phím đổi hoa/thường theo Shift/Caps Lock thực tế. Telex nhận dấu và biến đổi chữ theo thứ tự tự do hơn; đủ các biến thể dấu tiếng Việt khi giữ phím.
- Popup dùng màu nền gốc, bo góc và mũi trỏ về phím. Căn giữa các icon thao tác bảng tạm bằng drawable thống nhất.
- Dịch tiêu đề và gợi ý nhập trong màn hình thêm/sửa nội dung gửi nhanh. Di con trỏ bằng InputConnection có giới hạn biên, bỏ đường DPAD gây mất con trỏ.
- Ghi đè hai đường dẫn MPP cũ bằng nội dung 0.1.9.

Kiểm chứng: Morphe --validate đạt; 48 kiểm thử đạt; CoreTests 77 xác nhận đạt; 23.546 thân hàm Hermes và bảng literal/exception giữ nguyên. Một số giao diện đã kiểm tra trên giả lập trong quá trình sửa; chưa xem lại giao diện bản cuối sau khi bỏ menu do giả lập đã tắt. Không cài hoặc xóa dữ liệu trên điện thoại HONOR.

SHA-256: `6a41bcd4b684c3345b5e396093a38cfe9b8fb236854fe5bd3782ef720d40694b`.

# Cập nhật 0.1.8 — 02/11/2026

- Bỏ menu cài đặt khi giữ phím emoji. Tùy chọn Dùng emoji hệ thống nằm trong trang Biểu cảm của cài đặt bàn phím; mặc định bật.
- Tách phím emoji khỏi vùng nhận chạm native, xóa trạng thái nhấn native; bộ nhận chạm riêng kiểm tra vị trí, đa điểm và chạm ngay sau gõ để tránh kích hoạt nhầm khi gõ nhanh.
- Nhãn phím đổi hoa/thường theo Shift/Caps Lock thực tế. Telex nhận dấu và biến đổi chữ theo thứ tự tự do hơn; đủ các biến thể dấu tiếng Việt khi giữ phím.
- Popup dùng màu nền gốc, bo góc và mũi trỏ về phím. Căn giữa các icon thao tác bảng tạm bằng drawable thống nhất.
- Dịch tiêu đề và gợi ý nhập trong màn hình thêm/sửa nội dung gửi nhanh. Di con trỏ bằng InputConnection có giới hạn biên, bỏ đường DPAD gây mất con trỏ.
- Ghi đè hai đường dẫn MPP cũ bằng nội dung 0.1.8.

Kiểm chứng: Morphe --validate đạt; 48 kiểm thử đạt; CoreTests 77 xác nhận đạt; 23.546 thân hàm Hermes và bảng literal/exception giữ nguyên. Một số giao diện đã kiểm tra trên giả lập trong quá trình sửa; chưa xem lại giao diện bản cuối sau khi bỏ menu do giả lập đã tắt. Không cài hoặc xóa dữ liệu trên điện thoại HONOR.

SHA-256: `ea38961ef10ad2d3390fcc265111073669becd6d73d14b5edc71a44b1c02faf2`.

# Cập nhật 0.1.7 — 02/11/2026

- Thay nguồn Pinyin/cloud bằng gợi ý tiếng Việt ngay trên hàng native gốc. Giữ nút chức năng gốc bên trái, căn giữa nội dung với hai nút đầu/cuối; trả bố cục gốc khi đóng gợi ý.
- Dùng một nguồn cập nhật, gộp refresh và bỏ cập nhật trùng để giảm chớp hàng gợi ý. Bật lại VI một lần cho dữ liệu cũ từng tắt VI nhưng đã bỏ nút Trung/Anh.
- Lưu tần suất từ đã gõ/chọn và liên kết từ kế tiếp vào tệp riêng trong ứng dụng; giữ qua khởi động lại. Không học ở ô mật khẩu/email/URL và ô yêu cầu không học cá nhân.
- Bỏ mic ở phím cách. Chạm để cách; giữ 450ms rồi kéo để di chuyển con trỏ. Giọng nói vẫn ở thanh công cụ.
- Dùng nền kính hiện có dưới phần điều hướng, bỏ bo hai góc dưới; thanh điều hướng trong suốt và bỏ lớp nền phủ của framework.
- Sửa cả model ô công cụ chính k/m và S10SettingItemView: giữ icon/click gốc, nhãn 11–12sp, tối đa hai dòng và khoảng trống đủ dưới chữ; rút ngắn nhãn dài, mô tả trợ năng giữ tên đầy đủ.
- MPP cũ buwin-keyboard-0.1.2.mpp và viettype-0.1.0.mpp được đè bằng nội dung 0.1.7.

Kiểm chứng: Morphe --validate đạt; 27 kiểm thử đạt; 36 bố cục/901 mảng font đọc đúng kiểu int[]; 23.546 thân hàm Hermes và bảng literal/exception giữ nguyên. Giả lập đã thử chọn từ, mở menu khi có gợi ý, giữ/kéo phím cách và nhập ở vị trí mới, từ đã học còn sau khi khởi động lại; đã xem ảnh trang công cụ có nhãn dài. Không cài APK hay xóa dữ liệu trên điện thoại HONOR. Blur thực tế phụ thuộc khả năng renderer của thiết bị; chưa kiểm tra bản này trên HONOR.

SHA-256: `44e2dbba41123d2e1f83f51c2384a97443bc76c9cccecbb51711d5702526d0ed`.

# Cập nhật 0.1.6 — 02/11/2026

- Cài mới tự chọn QWERTY (host ChineseQwerty=1, dùng lớp gõ tiếng Việt đã có), đánh dấu xong bước chọn bố cục và không mở danh sách Pinyin/T9/viết tay.
- Nếu đường dẫn cũ mở HldChooseKeyboardUI trực tiếp, tự áp QWERTY và chuyển sang cài đặt chính ngay sau Activity.onCreate của lớp cha.
- Không ép lại bố cục người dùng đã đổi trong cài đặt ở các lần mở sau.
- Đã đè hai MPP alias cũ buwin-keyboard-0.1.2.mpp và viettype-0.1.0.mpp, nội dung/manifest 0.1.6.

Kiểm tra: Morphe --validate đạt; toàn bộ 18 kiểm thử đạt, gồm cài mới mặc định QWERTY, truy cập màn cũ và giữ bố cục người dùng đổi về sau. Chưa chạy thử cài sạch trên điện thoại; không cài APK hay xóa dữ liệu điện thoại.

SHA-256: `695b66028c7c14cb27d5095e17fe1ea44f446e4563aba7bb809c6d251587d7d4`.

# Cập nhật 0.1.5 — 02/11/2026

Đã đè nội dung 0.1.5 lên hai đường dẫn MPP cũ đang dùng trong Morphe: `dist/buwin-keyboard-0.1.2.mpp` và `dist/viettype-0.1.0.mpp`.

- Hàng QWERTY: phím dấu chấm thay Trung/Anh; emoji bên trái phím cách. Giữ ID nội bộ enSwitch/chSwitch làm mốc tính hình học để phím cách không bị co về 1 ô. Đã xác nhận phím cách rộng và nhập được khoảng trắng, dấu chấm trên giả lập.
- Bảng tạm: nút thêm Gửi nhanh, chọn từ, xóa và ghim chỉ dùng icon, vùng chạm 44dp. Tab bo tròn cả nền và vùng đang chọn, đủ rộng để hiện hai nhãn tiếng Việt. Nhấn icon ghim hoặc nhấn giữ nội dung để ghim/bỏ ghim. Mục ghim được ưu tiên đầu danh sách và được bảo vệ khỏi dọn tự động.
- Nút ⋯ của bảng tạm có mục ảnh chụp, mục đã ghim và bật tự lưu ảnh. Tự lưu yêu cầu người dùng bật và cấp quyền ảnh; ảnh mới được sao chép cục bộ, chống trùng, giữ 50 ảnh chưa ghim. Nhấn giữ ảnh để ghim/xóa; chạm để dán qua commitContent nếu ứng dụng nhận ảnh, ngược lại đưa URI vào clipboard hệ thống. Kho ảnh nằm trong menu riêng, không trộn ảnh vào danh sách văn bản của host.
- Việt hóa phần thông báo bảng tạm trống và Gửi nhanh; rút gọn nhãn Giọng nói/Viết tay ở menu. Chữ trong hình/lottie minh họa của màn cài đặt vẫn còn tài nguyên gốc.
- Bỏ sửa chiều cao chung của view native để tránh phá bố cục cố định. Hộp Plus dùng nền kín, nội dung dọc và nút kích thước rõ ràng, không chồng lên menu. Các thẻ React Native vẫn đo theo Yoga như 0.1.4.

Kiểm tra: Morphe --validate đạt; 15 bài Robolectric đạt; 36 layout/901 mảng font đọc đúng int[]; 23.546 thân hàm HBC và bảng literal/exception giữ nguyên. Đã quan sát phím cách/dấu chấm, tab, icon ghim, trạng thái ghim qua khởi động lại và hộp Plus trên giả lập. Màn bật tự lưu/cấp quyền mở được. Bộ nhập ảnh, chống trùng và giữ ảnh ghim đã kiểm tra qua MediaStore và luồng PNG thật trong Robolectric; chưa xác nhận dán ảnh vào ứng dụng nhắn tin thực tế. Không cài/cập nhật APK trên điện thoại.

Giả lập 16KB cần `bionic.linker.16kb.app_compat.enabled=true` để tải thư viện ARM 8KB có sẵn trong APK gốc. Cờ này mất khi khởi động lại giả lập; không phải thay đổi cho điện thoại HONOR.

SHA-256 MPP: `7fd53bc1c84063cb3dc1991f7ec7f399e3af97274da5d6bf15ee254945f74e95`.

# Kiểm tra 0.1.4 — 02/11/2026

- Ảnh điện thoại xác nhận ImeMainSettingActivity chỉ còn nền đen. Log điện thoại còn có crash `:hld`: Gson yêu cầu int nhưng gặp `mainTextSize=26.85`; đã sửa bằng Math.round.
- Bật native compatibility của máy ảo PC để tái hiện được APK. Bản cũ lỗi JavaScript `Cannot read property getColorScheme of undefined`. Nâng lên 0.1.3 vẫn tải bundle cũ từ thư mục host cùng version. Bản 0.1.4 đổi cache key; đã cập nhật máy ảo giữ nguyên dữ liệu, thấy màn chính và mở được Bảng nhớ tạm.
- Kiểm chứng trực quan Bảng nhớ tạm: tiêu đề dài xuống hai dòng, công tắc không bị cắt, chiều cao thẻ tăng. Màn chính vẫn có thẻ và vùng cuộn hoạt động. Chưa xác nhận mọi màn cài đặt hay chữ trong tài nguyên ảnh/video/lottie.
- Morphe --validate trên APK gốc: đạt. Gson đọc int[] trên 36 layout, 889 mảng font: đạt. 9 bài kiểm tra Robolectric gồm node ảo và chỉ shrink cột trong row: đạt. 4 HBC giữ nguyên mã chạy của 23.546 hàm và literal/exception tables.
- Không cài hoặc xóa dữ liệu app trên điện thoại. Bản chẩn đoán chỉ chạy trên máy ảo PC; MPP phát hành không có phần bật log chẩn đoán.

SHA-256 MPP: `6e22259c07a1e7227d67a2efa389d115d943414f4f27a3001f13044349031fa1`.

## Lịch sử 0.1.3

# Kiểm tra bản sửa 0.1.3 — 02/11/2026

Morphe đã vá cả hai patch với `--validate` lên APK gốc 3.3.0 thành công. Bảy bài kiểm tra Robolectric mới bao gồm: thẻ React Native tự tăng chiều cao và giữ minimum; giữ bố cục không dịch; font không giảm lặp; nhãn native co chữ và tránh sửa EditText; tham số dịch VI/EN và loại trừ truy vấn khác; cấu hình `vi-VN`; hủy phiên giọng nói. Telex/từ điển: 77 kiểm tra đạt.

Parser Hermes độc lập đọc toàn bộ 4 HBC, so 23.546 thân hàm, literal tables và exception tables. `platform.hbc` bằng từng byte với APK gốc; `Appearance`, `Switch`, `On` được giữ nguyên. Kiểm chứng build và chữ ký APK đạt; không cài APK này lên điện thoại.

Giới hạn: kiểm thử giọng nói mới xác nhận cấu hình Intent và vòng đời phiên, chưa thu âm tiếng Việt thật. Chưa gọi dịch vụ dịch Tencent để xác nhận kết quả dịch. Chưa kiểm tra trực quan toàn bộ màn hình đã thay bố cục trên máy thật. Máy ảo Android đang có không chạy được APK do lỗi tương thích native/page-size nên không dùng làm bằng chứng app đã chạy thành công.

MPP được ghi đè đúng đường dẫn cũ trong dist, kèm bản canonical 0.1.3 và SHA-256. Mã nguồn, bảng dịch và script tạo gói đã cập nhật đồng bộ.

## Lịch sử kiểm tra 0.1.2

# BuWin Keyboard 0.1.2 — kiểm tra trên PC

Ngày: 31/10/2026. Không cài app kiểm thử hoặc cập nhật bàn phím trên điện thoại trong đợt sửa 0.1.2.

MPP: `buwin-keyboard-0.1.2.mpp`.

SHA-256: `433e43ea1d0f918ff65a3359487555b259cd72b2838fcf64f8aa3d14cc464afa`.

APK gốc vẫn có SHA-256 `f0271552c359cdf04bfac303d9d31580c80a08c03bebf6e7b5c5647de1b1647c`.

| Kiểm tra | Kết quả |
|---|---|
| Build MPP và vá đúng APK gốc bằng Morphe Desktop với `--validate` | Đạt, cả hai patch thành công |
| Telex và truy vấn từ điển trên JVM | 77 kiểm tra đạt |
| APK/MPP, hook và tài nguyên đã biên dịch | 118 kiểm tra đạt |
| JSON bàn phím và nhãn ứng dụng đã biên dịch | 333 kiểm tra đạt trên 36 bố cục |
| Đo View Android bằng Robolectric trên PC | 6 bài kiểm tra đạt |
| Phân tích độc lập bốn bundle Hermes bằng hermes-dec | Đạt, code của 23.546 hàm và bảng exception không đổi |

Năm bài kiểm tra View đo bố cục dọc, ngang, kích thước gọn, khung `wrap_content` trong giới hạn chiều cao màn hình, và kiểm tra mã native không thể bật lại phím ngôn ngữ bị bỏ. Chúng xác nhận View gốc không bị thay parent, không bị đổi layout parameters và hàng gợi ý không tăng chiều cao khung nhập.

Các kiểm tra asset xác nhận 31 định nghĩa Enter dùng icon và vẫn giữ function code 2; 16 định nghĩa phím chuyển ngôn ngữ bị ẩn/thu chiều rộng về 0; dấu cách không còn neo vào phím bị bỏ. Tất cả nhãn ứng dụng theo locale cùng nhãn launcher đã biên dịch thành BuWin Keyboard.

Bốn bundle được dịch trực tiếp 502 chuỗi, thay vì chỉ dựa vào renderer cũ. Bảng dịch tổng có 949 cặp nguồn–đích và giữ nguyên placeholder. Các đường TextTransform/Fabric, tiêu đề native và placeholder cũng được nối vào bảng dịch.

Đã kiểm tra cấu trúc và kích thước View trong mô phỏng JVM; chưa có kiểm chứng trực quan toàn bộ giao diện kính lỏng sau cài trên máy thật. Ảnh có chữ nằm bên trong và nội dung máy chủ chưa được bảo đảm Việt hóa. Không dùng các kết quả kiểm thử 0.1.0 để tuyên bố đã kiểm tra phần sửa 0.1.2 trên thiết bị.

MPP mới chỉ được chép vào thư mục Honor trên PC. APK được giữ ở đó là APK gốc, không phải APK đã vá.

## Lỗi ứng viên tiếng Trung chồng dưới hàng tiếng Việt

Ảnh chụp theo yêu cầu người dùng xác nhận chữ ứng viên gốc vẫn xuất hiện dưới nền alpha. Bản 0.1.2 thay dispatchDraw và dispatchTouchEvent của ImeCandidateView khi hàng BuWin đang sở hữu vùng gợi ý. Chỉ hàng tiếng Việt được vẽ và nhận chạm; nền kính của host vẫn được View.draw giữ lại.

Bài kiểm tra bổ sung cố tình bật lại View chứa “了 币”, xác nhận đường vẽ và nhận chạm gốc không được chạy, chạm nút VI chuyển sang EN thành công, và ứng viên gốc cũng không xuất hiện lại ở EN. Kiểm tra này chạy trên PC. Không cài hoặc kiểm thử APK mới trên điện thoại.

Đã ghi đè cùng nội dung 0.1.2 lên hai đường dẫn MPP có sẵn trong Honor, bao gồm `viettype-0.1.0.mpp`, để không cần chọn lại tệp.
