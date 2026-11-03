# Sửa toggle cài đặt — 03/11/2026

- Bỏ track/thumb tự vẽ và dùng trực tiếp MMSwitchBtn lấy từ component h0/setting_group_itemview của ứng dụng.
- Kích thước lấy từ SwitchBtnWidth và SwitchBtnHeight của app; giữ nguyên skin và animation gốc.
- Dùng theme gốc của ứng dụng và giữ màu xanh của app cho MMSwitchBtn trên Android mới.
- Các đường mở cài đặt cũ cùng chuyển về trang dùng component gốc. Kiểm tra callback lưu trạng thái, từ chối thay đổi và bind lại hàng.
- Kiểm chứng: 91 kiểm thử adapter đã đạt; bản cuối được Morphe --validate kiểm tra khi build và kiểm tra giao diện trực tiếp. Không chạy lại toàn bộ kiểm thử theo yêu cầu.

# Cập nhật 0.2.7 — 03/11/2026

- Các trang Hỗ trợ nhập liệu, Emoji và Bảng tạm dùng điều khiển native Android, giữ thiết kế nền, thẻ, tiêu đề và công tắc xanh của app; cuộn trong cùng một danh sách.
- Thêm tùy chọn tách/không tách bàn phím khi xoay ngang; lựa chọn này được ưu tiên thay vì tự động bật chế độ nổi. Người dùng vẫn có thể chủ động chọn bàn phím nổi.
- Bảng tạm chính hiển thị danh sách văn bản và ảnh, hỗ trợ ghim và xóa từng mục. Dấu ba chấm mở bộ lọc; lưu tối đa 200 văn bản và 50 ảnh chưa ghim, giữ riêng các mục ghim.
- Rút gọn hai nút thành icon + Hoàn tác/Xóa, đo chiều rộng theo chữ; chặn hướng dẫn cũ về mic trên phím cách.
- Bộ lọc và thao tác từng mục nằm ngay trong bảng tạm, dùng chung nền, chữ và bo góc với bàn phím; không mở PopupMenu bên ngoài. Bộ lọc chỉ chọn một loại tại một thời điểm.
- Kiểm chứng: 88 kiểm thử đạt, Morphe --validate đạt, 23.546 thân hàm Hermes giữ nguyên và 166.962 phương thức không có nhánh điều kiện offset 0. Đã cài và chụp giao diện trên máy ảo BW; không cài hoặc xóa dữ liệu điện thoại thật.

# Cập nhật 0.2.6 — 03/11/2026

- Đã chụp màn hình điện thoại HONOR thật và xác nhận hàng gợi ý bị cắt ở mép dưới, từ đầu tiên còn nền tròn.
- Sửa tầng vẽ native candidate_item_root: căn baseline theo chiều cao viewport thật thay vì tọa độ lồng của node chữ; bỏ toàn bộ nền đánh dấu từ, giữ khung cuộn/chạm chọn native. Không thu nhỏ font để che lỗi.
- Gán nội dung đầy đủ vào node chữ khi bind để bộ đo native tính chiều rộng theo từ gốc, không theo span/rút gọn của bộ gõ Trung.
- Kiểm chứng: 74 kiểm thử đạt, bao gồm raster các từ cách/nào/tưởng/được/quyền/ự ở cỡ chữ 100%, 130%, 160%; Morphe --validate đạt; 23.546 thân hàm Hermes giữ nguyên. Đã chụp bản sửa trên giả lập.
- Chỉ đọc/chụp điện thoại thật; không cài đè hoặc xóa dữ liệu. Cần áp dụng MPP mới để thay bản đang chạy trên máy thật.

# Cập nhật 0.2.5 — 03/11/2026

- Giữ chiều cao thanh và vị trí/kích thước icon chức năng khi chuyển giữa công cụ và gợi ý. Căn giữa chữ gợi ý theo vị trí icon gốc; nút X có nền tròn và cùng trục với icon bên trái.
- Thêm công tắc “Vuốt xuống để ẩn bàn phím” trong Hỗ trợ nhập liệu, mặc định bật. Chỉ nhận vuốt bắt đầu trên thanh công cụ; không áp dụng cho ô dịch/danh sách ngôn ngữ, giữ vuốt ngang để xem gợi ý. Hủy lần chạm trước khi ẩn để tránh kích hoạt nút.
- Dịch khi nhập có ngôn ngữ nguồn bên trái, icon đổi chiều ở giữa, ngôn ngữ đích bên phải. Bấm để mở danh sách native ngay trong bàn phím; chọn lại cùng bên để thu gọn. Giữ 38 mã ngôn ngữ mà dịch vụ gốc định nghĩa. Khi đổi chiều từ Tự nhận diện, dùng tiếng Việt làm ngôn ngữ đích mặc định (tiếng Anh nếu đích cũ là tiếng Việt), không đưa mã tự nhận diện vào ngôn ngữ đích.
- Đã cài và chụp bản kiểm tra trên giả lập: trạng thái công cụ/gợi ý, bộ chọn dịch và vuốt ẩn phím. Không cài hoặc xóa dữ liệu điện thoại thật.
- Kiểm chứng: 73 kiểm thử đạt; Morphe --validate đạt; giữ nguyên 23.546 thân hàm Hermes. Không xác nhận mọi cặp dịch trực tuyến.

# Cập nhật 0.2.4 — 03/11/2026

- Bao gồm bản sửa ô nhập trống không tự hiện từ đã học, Enter thu nhỏ nhẹ, emoji tăng chiều rộng và giữ dấu chấm để chọn dấu câu.
- Mở đủ 38 lựa chọn ngôn ngữ mà giao thức native định nghĩa, giữ nguyên mã ngôn ngữ của dịch vụ gốc. Chọn nguồn/đích ngay trong phần mở rộng native của bàn phím, không có popup; có tự nhận diện nguồn và lưu lựa chọn. Giữ dịch vụ dịch gốc; không tuyên bố hỗ trợ các ngôn ngữ ngoài giao thức hoặc đã kiểm chứng tất cả cặp dịch trực tuyến.
- Dùng công tắc tự viết hoa có sẵn cho đầu câu, bổ sung tùy chọn Viết hoa sau dấu chấm trong Hỗ trợ nhập liệu. Giữ lựa chọn Shift/Caps Lock thủ công. Đúp cách dùng dấu chấm ASCII và một khoảng trắng.
- Giữ icon chức năng bằng cỡ gốc khi có gợi ý, chữ căn giữa theo font metrics, giảm chiều cao thanh 4dp khi hiển thị gợi ý.
- Việt hóa cả hai popup Backspace (vuốt lên xóa tất cả/vuốt xuống hoàn tác), panel dịch và hộp hướng dẫn quyền SMS. Thay các nét chữ Trung đã tìm thấy trong 13 hoạt ảnh vector bằng ví dụ tiếng Việt, thay 6 ảnh hướng dẫn bảng tạm bằng hình minh họa Việt hóa.
- Bộ chọn dịch dùng danh sách/hiệu ứng mở rộng native gốc; các hộp thoại còn lại dùng theme DeviceDefault DayNight của hệ thống, không ép theme Material xám cũ.
- Kiểm chứng: Morphe --validate đạt; 63 kiểm thử đạt; 19 tài nguyên hình/hoạt ảnh đóng gói đúng; 23.546 thân hàm Hermes giữ nguyên.
- Đã chụp màn hình HONOR để rà giao diện. Chỉ cài APK kiểm tra trên giả lập; không cài hoặc xóa dữ liệu máy thật. Bản MPP cần được áp dụng/cài lại để thay giao diện hiện có trên điện thoại.

# Cập nhật 0.2.2 — 03/11/2026

- Mũi tên trên gợi ý bảng tạm mở nguyên văn nội dung có thể cuộn, giữ dấu câu/xuống dòng/khoảng trắng; bỏ hiển thị các ô chữ tách rời và tiêu đề tiếng Trung. Giữ điều hướng gốc của bàn phím.
- Chữ gợi ý và xem trước nội dung dùng 16sp, quy đổi theo cỡ chữ hệ thống Android; các nhãn TextView khác tiếp tục dùng sp.
- Icon chức năng bên trái khi có gợi ý đổi sang trắng, bỏ độ mờ của chính icon, giữ nguyên thao tác và hình học của nút.
- Kiểm tra Morphe --validate và 23.546 thân hàm Hermes đạt. Kiểm thử nội dung tiếng Việt giữ nguyên, quy đổi font và thao tác nút chức năng đạt; kiểm tra giao diện thực tế trên giả lập. Không cài hoặc xóa dữ liệu trên điện thoại HONOR.

# Cập nhật 0.2.1 — 03/11/2026

- Nền tròn 44dp chỉ bao quanh icon 30dp; chữ nằm riêng bên dưới vòng tròn. Bỏ nền bao cả ô. Giữ màu nền, icon và thao tác native; bỏ padding icon.
- Bao gồm các sửa lỗi của bản trước. Morphe --validate đạt; 23.546 thân hàm Hermes và bảng dữ liệu giữ nguyên.
- Đã xem ảnh thực tế trên giả lập. Không cài hoặc xóa dữ liệu trên điện thoại HONOR.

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

# Cập nhật 0.1.8 — 02/11/2026

- Bỏ menu cài đặt khi giữ phím emoji. Tùy chọn Dùng emoji hệ thống nằm trong trang Biểu cảm của cài đặt bàn phím; mặc định bật.
- Tách phím emoji khỏi vùng nhận chạm native, xóa trạng thái nhấn native; bộ nhận chạm riêng kiểm tra vị trí, đa điểm và chạm ngay sau gõ để tránh kích hoạt nhầm khi gõ nhanh.
- Nhãn phím đổi hoa/thường theo Shift/Caps Lock thực tế. Telex nhận dấu và biến đổi chữ theo thứ tự tự do hơn; đủ các biến thể dấu tiếng Việt khi giữ phím.
- Popup dùng màu nền gốc, bo góc và mũi trỏ về phím. Căn giữa các icon thao tác bảng tạm bằng drawable thống nhất.
- Dịch tiêu đề và gợi ý nhập trong màn hình thêm/sửa nội dung gửi nhanh. Di con trỏ bằng InputConnection có giới hạn biên, bỏ đường DPAD gây mất con trỏ.
- Ghi đè hai đường dẫn MPP cũ bằng nội dung 0.1.8.

Kiểm chứng: Morphe --validate đạt; 48 kiểm thử đạt; CoreTests 77 xác nhận đạt; 23.546 thân hàm Hermes và bảng literal/exception giữ nguyên. Một số giao diện đã kiểm tra trên giả lập trong quá trình sửa; chưa xem lại giao diện bản cuối sau khi bỏ menu do giả lập đã tắt. Không cài hoặc xóa dữ liệu trên điện thoại HONOR.

# Cập nhật 0.1.7 — 02/11/2026

- Thay nguồn Pinyin/cloud bằng gợi ý tiếng Việt ngay trên hàng native gốc. Giữ nút chức năng gốc bên trái, căn giữa nội dung với hai nút đầu/cuối; trả bố cục gốc khi đóng gợi ý.
- Dùng một nguồn cập nhật, gộp refresh và bỏ cập nhật trùng để giảm chớp hàng gợi ý. Bật lại VI một lần cho dữ liệu cũ từng tắt VI nhưng đã bỏ nút Trung/Anh.
- Lưu tần suất từ đã gõ/chọn và liên kết từ kế tiếp vào tệp riêng trong ứng dụng; giữ qua khởi động lại. Không học ở ô mật khẩu/email/URL và ô yêu cầu không học cá nhân.
- Bỏ mic ở phím cách. Chạm để cách; giữ 450ms rồi kéo để di chuyển con trỏ. Giọng nói vẫn ở thanh công cụ.
- Dùng nền kính hiện có dưới phần điều hướng, bỏ bo hai góc dưới; thanh điều hướng trong suốt và bỏ lớp nền phủ của framework.
- Sửa cả model ô công cụ chính k/m và S10SettingItemView: giữ icon/click gốc, nhãn 11–12sp, tối đa hai dòng và khoảng trống đủ dưới chữ; rút ngắn nhãn dài, mô tả trợ năng giữ tên đầy đủ.
- MPP cũ buwin-keyboard-0.1.2.mpp và viettype-0.1.0.mpp được đè bằng nội dung 0.1.7.

Kiểm chứng: Morphe --validate đạt; 27 kiểm thử đạt; 36 bố cục/901 mảng font đọc đúng kiểu int[]; 23.546 thân hàm Hermes và bảng literal/exception giữ nguyên. Giả lập đã thử chọn từ, mở menu khi có gợi ý, giữ/kéo phím cách và nhập ở vị trí mới, từ đã học còn sau khi khởi động lại; đã xem ảnh trang công cụ có nhãn dài. Không cài APK hay xóa dữ liệu trên điện thoại HONOR. Blur thực tế phụ thuộc khả năng renderer của thiết bị; chưa kiểm tra bản này trên HONOR.

# Cập nhật 0.1.6 — 02/11/2026

- Cài mới tự chọn QWERTY (host ChineseQwerty=1, dùng lớp gõ tiếng Việt đã có), đánh dấu xong bước chọn bố cục và không mở danh sách Pinyin/T9/viết tay.
- Nếu đường dẫn cũ mở HldChooseKeyboardUI trực tiếp, tự áp QWERTY và chuyển sang cài đặt chính ngay sau Activity.onCreate của lớp cha.
- Không ép lại bố cục người dùng đã đổi trong cài đặt ở các lần mở sau.
- Đã đè hai MPP alias cũ buwin-keyboard-0.1.2.mpp và viettype-0.1.0.mpp, nội dung/manifest 0.1.6.

Kiểm tra: Morphe --validate đạt; toàn bộ 18 kiểm thử đạt, gồm cài mới mặc định QWERTY, truy cập màn cũ và giữ bố cục người dùng đổi về sau. Chưa chạy thử cài sạch trên điện thoại; không cài APK hay xóa dữ liệu điện thoại.

# Cập nhật 0.1.5 — 02/11/2026

Đã đè nội dung 0.1.5 lên hai đường dẫn MPP cũ đang dùng trong Morphe: `dist/buwin-keyboard-0.1.2.mpp` và `dist/viettype-0.1.0.mpp`.

- Hàng QWERTY: phím dấu chấm thay Trung/Anh; emoji bên trái phím cách. Giữ ID nội bộ enSwitch/chSwitch làm mốc tính hình học để phím cách không bị co về 1 ô. Đã xác nhận phím cách rộng và nhập được khoảng trắng, dấu chấm trên giả lập.
- Bảng tạm: nút thêm Gửi nhanh, chọn từ, xóa và ghim chỉ dùng icon, vùng chạm 44dp. Tab bo tròn cả nền và vùng đang chọn, đủ rộng để hiện hai nhãn tiếng Việt. Nhấn icon ghim hoặc nhấn giữ nội dung để ghim/bỏ ghim. Mục ghim được ưu tiên đầu danh sách và được bảo vệ khỏi dọn tự động.
- Nút ⋯ của bảng tạm có mục ảnh chụp, mục đã ghim và bật tự lưu ảnh. Tự lưu yêu cầu người dùng bật và cấp quyền ảnh; ảnh mới được sao chép cục bộ, chống trùng, giữ 50 ảnh chưa ghim. Nhấn giữ ảnh để ghim/xóa; chạm để dán qua commitContent nếu ứng dụng nhận ảnh, ngược lại đưa URI vào clipboard hệ thống. Kho ảnh nằm trong menu riêng, không trộn ảnh vào danh sách văn bản của host.
- Việt hóa phần thông báo bảng tạm trống và Gửi nhanh; rút gọn nhãn Giọng nói/Viết tay ở menu. Chữ trong hình/lottie minh họa của màn cài đặt vẫn còn tài nguyên gốc.
- Bỏ sửa chiều cao chung của view native để tránh phá bố cục cố định. Hộp Plus dùng nền kín, nội dung dọc và nút kích thước rõ ràng, không chồng lên menu. Các thẻ React Native vẫn đo theo Yoga như 0.1.4.

Kiểm tra: Morphe --validate đạt; 15 bài Robolectric đạt; 36 layout/901 mảng font đọc đúng int[]; 23.546 thân hàm HBC và bảng literal/exception giữ nguyên. Đã quan sát phím cách/dấu chấm, tab, icon ghim, trạng thái ghim qua khởi động lại và hộp Plus trên giả lập. Màn bật tự lưu/cấp quyền mở được. Bộ nhập ảnh, chống trùng và giữ ảnh ghim đã kiểm tra qua MediaStore và luồng PNG thật trong Robolectric; chưa xác nhận dán ảnh vào ứng dụng nhắn tin thực tế. Không cài/cập nhật APK trên điện thoại.

Giả lập 16KB cần `bionic.linker.16kb.app_compat.enabled=true` để tải thư viện ARM 8KB có sẵn trong APK gốc. Cờ này mất khi khởi động lại giả lập; không phải thay đổi cho điện thoại HONOR.

# Cập nhật 0.1.4 — 02/11/2026

Đã đè lại `dist/buwin-keyboard-0.1.2.mpp` đang chọn trong Morphe và alias `dist/viettype-0.1.0.mpp`. Nội dung/manifest là 0.1.4.

- Sửa màn cài đặt đen do host giữ bundle hỏng trong `app_bundles/buildin_3.3.0.999999` khi cập nhật APK cùng phiên bản. Bundle generation mới dùng `buildin_buwin_3_3_0_014` để host tự thay cache giao diện; giữ dữ liệu bàn phím. Đã tái hiện lỗi `getColorScheme` trên máy ảo và xác nhận cập nhật có giữ dữ liệu cũ mở được cài đặt.
- Sửa số thập phân trong `mainTextSize` về số nguyên. Bản trước gây crash tiến trình `:hld` khi Gson đọc mảng int. Toàn bộ 36 layout/889 mảng font trong APK cuối đã qua Gson int[].
- Nhãn trong hàng ngang được co cột để chừa chỗ cho công tắc, cho phép xuống dòng ở cả Yoga và TextView. Không áp flexShrink lên cột cuộn dọc. Bỏ qua node chữ ảo không có YogaNode. Màn Bảng nhớ tạm đã được kiểm chứng trực quan: nhãn dài hai dòng, công tắc nằm trọn trong thẻ, thẻ cao theo nội dung.

Kiểm tra: Morphe --validate đạt; 9 kiểm thử Robolectric đạt; parser HBC xác nhận 23.546 thân hàm không đổi. Đã kiểm tra màn chính và Bảng nhớ tạm trên máy ảo. Chưa kiểm tra toàn bộ trang hay dịch/thu âm thực tế trên điện thoại. Chữ Hán nằm trong ảnh/video/lottie minh họa chưa được Việt hóa. Không cài/cập nhật APK trên điện thoại trong đợt này.

## Lịch sử 0.1.3

# Cập nhật 0.1.3 — 02/11/2026

Đã ghi đè `dist/buwin-keyboard-0.1.2.mpp` và `dist/viettype-0.1.0.mpp` bằng nội dung 0.1.3; Morphe đang chọn đường dẫn 0.1.2 nên không cần nhập lại file.

- Sửa Việt hóa nhầm tên module `Appearance`, `Switch` và token ASCII trong Hermes. Bundle platform được giữ nguyên như APK gốc.
- Thu font React Native còn 88%, giữ mức chữ nhỏ tối thiểu; nhãn tiếng Việt cho phép xuống dòng và thẻ nội dung dùng chiều cao tự động với chiều cao tối thiểu cũ. Nhãn native và phím có chữ dài cũng được điều chỉnh.
- Đưa tiếng Việt lên đầu danh sách dịch; trong chế độ VI, gửi mã nguồn tiếng Việt 6, mặc định dịch sang tiếng Anh. Chọn đích tiếng Việt giữ chế độ tự nhận dạng nguồn.
- Nút micro trong chế độ VI dùng Android SpeechRecognizer với `vi-VN`, hủy kết quả khi đổi phiên nhập. Phụ thuộc dịch vụ nhận dạng đã cài và hỗ trợ tiếng Việt; không thêm mô hình nhận dạng offline vào MPP.

Kiểm tra trên PC: Morphe `--validate` thành công, 7 bài kiểm tra Robolectric mới đạt, Telex/từ điển 77 kiểm tra đạt; 4 HBC được parser độc lập xác nhận 23.546 thân hàm không đổi. APK kiểm chứng ký thành công bằng đúng chứng thư của bản đang cài. Chưa kiểm chứng trực quan toàn bộ giao diện, dịch qua máy chủ hoặc thu âm trên điện thoại. Không cài/cập nhật APK trên điện thoại.

## Tài liệu và kết quả lịch sử 0.1.2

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
