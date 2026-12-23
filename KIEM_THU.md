# Quy trình kiểm thử BOOKIE

Tài liệu này dùng cho issue **#28 Kiểm thử chấp nhận** (Hiền) và **#36 Gộp code, kiểm thử tổng** (Lâm).
Mỗi ca kiểm thử (test case) ghi rõ: làm gì, mong đợi thấy gì. Chạy xong thì điền cột **Kết quả**: ✅ Đạt, ❌ Lỗi, ⏭ Bỏ qua (ghi lý do).

## 1. Chuẩn bị

1. Cài app: kéo `apk/BOOKIE.apk` vào máy ảo, hoặc mở dự án trong Android Studio rồi bấm ▶ Run.
2. Tài khoản có sẵn trong dữ liệu mẫu (`chung/DuLieuMau.java`):

   | Vai trò | Tên đăng nhập | Mật khẩu | Ghi chú |
   |---|---|---|---|
   | Chủ cửa hàng | `admin` | `123456` | Tài khoản cấp sẵn cho mọi chủ cửa hàng, chủ không cần đăng ký |
   | Khách hàng | `khach1` | `123456` | Khách mẫu, có sẵn lượt thích và lượt xem |

3. Muốn chạy lại từ dữ liệu mẫu ban đầu: trên máy ảo vào **Settings → Apps → BOOKIE → Storage → Clear storage**. Mở lại app là dữ liệu mẫu được tạo lại, mật khẩu `admin` về lại `123456`.
4. Thứ tự chạy: phần **A (Tài khoản)** → **B (Chủ cửa hàng)** → **C (Khách hàng)**. Phần B tạo sách thử `Sach Kiem Thu` và xóa nó ở cuối, nên không làm hỏng dữ liệu mẫu.
5. Ca nào lỗi: chụp màn hình, ghi mã ca (ví dụ `B-05`) và mô tả vào mục **5. Lỗi tìm thấy**, rồi mở issue trên GitHub.
6. Ca B-10 cần sẵn 1 ảnh trong máy ảo: kéo một file ảnh bất kỳ vào cửa sổ máy ảo (ảnh vào thư mục Download), hoặc chụp màn hình máy ảo.

## 2. Phần A – Tài khoản (Ly: #11, #12, #13)

| Mã | Chức năng | Các bước | Kết quả mong đợi | Kết quả |
|---|---|---|---|---|
| A-01 | Đăng nhập để trống | Không gõ gì, bấm **Đăng nhập** | Báo lỗi ngay dưới ô, không chuyển màn hình | ✅ |
| A-02 | Đăng nhập sai mật khẩu | `admin` / `111111` → Đăng nhập | Báo sai tên đăng nhập hoặc mật khẩu, vẫn ở màn Đăng nhập | ✅ |
| A-03 | Đăng nhập chủ cửa hàng lần đầu | `admin` / `123456`, **không** tích Ghi nhớ → Đăng nhập | Hiện hộp thoại **Đổi mật khẩu mặc định**. Bấm **Để sau** thì vào Trang chủ chủ cửa hàng (banner đỏ, thanh dưới Trang chủ / Báo cáo / Lịch sử) | ✅ |
| A-04 | Không ghi nhớ đăng nhập | Tắt hẳn app rồi mở lại | Phải đăng nhập lại | ✅ |
| A-05 | Ghi nhớ tên đăng nhập | Đăng nhập `admin` có tích **Ghi nhớ tên đăng nhập**, tắt hẳn app rồi mở lại | (Đổi: an toàn thông tin) Vẫn phải nhập mật khẩu, chỉ điền sẵn tên | ⏳ |
| A-06 | Đăng xuất | Menu 3 chấm → **Đăng xuất** → đồng ý | Về màn Đăng nhập; bấm Back không quay lại Trang chủ | ✅ |
| A-07 | Đăng ký sai dữ liệu (BR-01) | **Đăng ký ngay**: email `abc`, mật khẩu `123`, nhập lại `124` → Đăng ký | Báo lỗi ở từng ô sai (email sai dạng, mật khẩu dưới 6 ký tự, nhập lại không khớp). Gõ lại ô nào thì dòng lỗi ô đó biến mất | ✅ |
| A-08 | Đăng ký trùng tên (BR-01) | Đăng ký tên đăng nhập `khach1` (các ô khác đúng) | Báo tên đăng nhập đã có | ✅ |
| A-09 | Đăng ký đúng | Họ tên `Kiem Thu`, email `kiemthu@bookie.example`, tên `kiemthu`, mật khẩu `123456` x2 | Vào Trang chủ khách (đăng ký chỉ tạo tài khoản khách), lời chào có tên **Kiem Thu** | ✅ |
| A-10 | Quên mật khẩu – không có tài khoản | **Quên mật khẩu?** → gõ `khongco` → **Gửi mã xác nhận** | Báo không tìm thấy tài khoản | ✅ |
| A-11 | Quên mật khẩu – đúng | Xem các ca mới D-07 đến D-11 (đổi sang cách gửi mã xác nhận, người dùng tự đặt mật khẩu mới) | Như D-07 | ⏳ |
| A-12 | Đổi mật khẩu | (khách `kiemthu`) Tài khoản → Đổi mật khẩu: mật khẩu cũ sai → Lưu; sau đó cũ đúng, mới `654321` x2 → Lưu | Lần 1 báo mật khẩu cũ sai; lần 2 báo thành công; đăng xuất rồi đăng nhập bằng `654321` được | ✅ |
| A-13 | Chủ đổi mật khẩu mặc định | `admin` / `123456` → hộp thoại nhắc → **Đổi ngay** → cũ `123456`, mới `654321` x2 → Lưu. Đăng xuất, đăng nhập `admin` / `654321` | Mở màn Đổi mật khẩu; lưu thành công; đăng nhập bằng mật khẩu mới được và **không** còn hộp thoại nhắc | ✅ (lần 2 mới chạy tới bước lưu thành công) |
| A-14 | Quên mật khẩu – bấm Hủy | Quên mật khẩu? → gõ `khach1` → **Gửi mã xác nhận** → **Hủy**. Đăng nhập `khach1` / `123456` | Không đổi gì, mật khẩu cũ vẫn đăng nhập được | ✅ |
| A-15 | Màn Đăng nhập | Xem màn hình | Có logo và tên **BOOKIE**; **không** còn khung "Tài khoản dùng thử" | ✅ |

## 3. Phần B – Chủ cửa hàng (Lâm: #9; Ly: #10; Linh: #14–#17; Duyên: #18, #24, #25, #26)

Đăng nhập `admin` / `123456` (bấm **Để sau** ở hộp thoại nhắc đổi mật khẩu).

| Mã | Chức năng | Các bước | Kết quả mong đợi | Kết quả |
|---|---|---|---|---|
| B-01 | Trang chủ | Xem màn hình đầu | Có tên cửa hàng, banner "Sách mới tháng …" có nút **Xem ›**, thẻ cảnh báo sắp hết (nếu có), 4 tab **Tất cả / Xem nhiều nhất / Đã bán / Sắp hết**, nút + | ✅ |
| B-02 | Tìm kiếm không dấu | Gõ `dac nhan` vào ô tìm | Ra **Đắc nhân tâm**; bấm ✕ thì ô tìm xóa và hiện lại các tab | ✅ |
| B-03 | Tab Sắp hết (BR-04) | Chạm thẻ cảnh báo hoặc tab **Sắp hết** | Chỉ có sách tồn ≤ 3 cuốn | ✅ |
| B-04 | Tab Xem nhiều nhất / Đã bán | Chạm lần lượt 2 tab | Xem nhiều: xếp lượt xem giảm dần. Đã bán: ghi "Đã bán N", xếp giảm dần | ✅ |
| B-05 | Thêm sách – kiểm tra dữ liệu (BR-03, BR-05) | Nút + → để trống tên; SĐT `123`; giá `0`; giảm `95` → **Lưu sách**. Sau đó gõ lại ô tên | Báo lỗi ở từng ô, không lưu. Gõ lại ô nào thì dòng lỗi ô đó biến mất ngay | ✅ |
| B-06 | Thêm sách đúng + giá bán thực tế | Tên `Sach Kiem Thu`, tác giả `Nhom 4`, SĐT `0912345678`, giá `95000`, tồn `5`, giảm `15` | Dòng đỏ hiện **Giá bán thực tế: 81.000đ (giảm 15%)**; Lưu xong quay về, sách mới có trong danh sách | ✅ |
| B-07 | Ô SĐT tối đa 10 số | Sửa `Sach Kiem Thu`, gõ thêm số vào cuối SĐT | Không gõ thêm được quá 10 chữ số | ✅ |
| B-08 | Thêm trùng (BR-03) | Thêm lại `Sach Kiem Thu` / `Nhom 4` | Báo sách đã có | ✅ |
| B-09 | Sửa sách + nút Lưu | Chi tiết `Sach Kiem Thu` → **Sửa** → chạm ô giá | Bàn phím hiện, nút **Lưu thay đổi** nằm ngay trên bàn phím; đổi tồn thành `2` → Lưu → Chi tiết ghi "Tồn 2" | ✅ |
| B-10 | Ảnh bìa từ thư viện (#16) | Sửa sách → **Chọn từ thư viện** → chọn 1 ảnh | Bìa đổi thành ảnh vừa chọn ở form và Chi tiết | ✅ |
| B-11 | Chụp ảnh bìa (#16) | Sửa sách → **Chụp ảnh** | Xin quyền camera lần đầu, mở máy ảnh; chụp xong bìa đổi | ⏭ Camera máy ảo nối webcam thật của laptop, để người trong nhóm tự chạy |
| B-12 | Bán quá tồn (BR-06) | Chi tiết `Sach Kiem Thu` (tồn 2) → **Bán sách**, gõ số lượng `3` | Báo lỗi **ngay dưới ô** "Chỉ còn 2 cuốn" khi đang gõ; bấm bán cũng không cho bán | ✅ |
| B-13 | Bán đúng (BR-06) | Số lượng `1` → **Xác nhận bán** | Báo bán thành công, tồn còn 1, đơn có trong "Đã bán hôm nay" | ✅ |
| B-14 | Nhấn giữ sách (Context Menu) | Ở tab Tất cả, nhấn giữ 1 sách | Hiện menu Xem / Sửa / Bán / Xóa | ✅ |
| B-15 | Đặt khuyến mãi (#18) | Menu 3 chấm → **Đặt khuyến mãi** → chọn 1 sách, đặt % | Sách đó hiện nhãn giảm giá mới ở Trang chủ và tab Giảm giá của khách | ✅ |
| B-16 | Báo cáo (#24) | Thanh dưới → **Báo cáo** | Tổng quan nhanh có doanh thu hôm nay (gồm đơn B-13), có biểu đồ và top bán chạy | ✅ |
| B-17 | Lịch sử (#25) | Thanh dưới → **Lịch sử**, đổi ô Lọc | Có dòng "đã thêm sách Sach Kiem Thu", "đã bán…" nằm trên các dòng mẫu; lọc theo loại chỉ hiện đúng loại | ✅ |
| B-18 | Thiết lập cửa hàng (#26) | Menu 3 chấm → **Thiết lập cửa hàng** → SĐT gõ quá 10 số; sửa địa chỉ → Lưu | SĐT dừng ở 10 số; lưu xong báo thành công | ✅ |
| B-19 | Xuất CSV (#9) | Menu 3 chấm → **Xuất danh sách ra file (CSV)** → chọn thư mục Download → Lưu | Lưu xong báo đã xuất N sách. Dòng tiêu đề file kết thúc bằng `PhanTramGiam`, mỗi dòng sách có số % giảm ở cuối | ✅ |
| B-20 | Nhập CSV không trùng (#15) | Menu 3 chấm → **Nhập sách từ file (CSV)** → chọn file vừa xuất | Hộp báo **Sách trong file đã có sẵn**: cả N sách đều đã có trong kho nên không thêm lại; danh sách không bị nhân đôi | ✅ |
| B-20b | Nhập CSV có sách mới, sách trùng và dòng lỗi | Nhập file gồm 1 sách mới, 2 sách đã có, 1 dòng giá ghi bằng chữ | Hộp báo **Đã thêm 1 sách mới**, ghi tên sách vừa thêm, 2 sách đã có không thêm lại, 1 dòng chưa đúng mẫu kèm số dòng (dòng 5) | ✅ |
| B-20c | Lấy file mẫu, xóa file đã nhập | Nhập sách từ file → **Lấy file mẫu** → SAVE; nhập xong bấm **Xóa file khỏi máy** | Tạo file mau_nhap_sach.csv (tiêu đề + 2 sách ví dụ), có nút Gửi sang máy tính; bấm xóa thì file biến mất khỏi thư mục Download. Tên file xuất có ngày giờ (danh_sach_sach_08-12-2026_1132.csv) | ✅ |
| B-21 | Gửi email khuyến mãi (#23) | Menu 3 chấm → **Gửi email khuyến mãi** | Có danh sách sách đang giảm; bấm gửi thì mở ứng dụng email | ✅ |
| B-22 | Giới thiệu | Menu 3 chấm → **Giới thiệu** | Hộp thoại ghi "BOOKIE", có tên, SĐT, địa chỉ, email cửa hàng | ✅ |
| B-23 | Xóa sách | Chi tiết `Sach Kiem Thu` → biểu tượng thùng rác → **Xóa** | Hỏi lại trước khi xóa; xóa xong sách biến mất khỏi danh sách | ✅ |
| B-24 | Banner sách mới tháng | Chạm banner **Sách mới tháng …** (hoặc nút Xem ›) | Không tab nào sáng; dòng đầu ghi "Sách mới tháng N: X đầu sách"; chỉ có sách nhập từ ngày 1 tháng này, chia theo thể loại. Chạm tab **Tất cả** thì hiện lại toàn bộ | ✅ (6 sách mới tháng 12; Tất cả 24 sách). Bấm xong, trang tự cuộn xuống hàng tab và dòng đếm sách tô đỏ đậm |

## 4. Phần C – Khách hàng (Hiền: #19–#21, #23; Duyên: #22)

Đăng nhập `khach1` / `123456`.

| Mã | Chức năng | Các bước | Kết quả mong đợi | Kết quả |
|---|---|---|---|---|
| C-01 | Trang chủ khách | Xem màn hình đầu | Lời chào tên khách; các mục Đang giảm giá, Bán chạy nhất, Bạn vừa xem; lưới tất cả sách; thanh dưới 4 tab | ✅ |
| C-02 | Tìm và lọc | Gõ `mat biec`; xóa ô tìm rồi chạm chip một thể loại | Ra **Mắt biếc**; chip chỉ hiện sách đúng thể loại | ✅ |
| C-03 | Phân quyền | Mở Chi tiết một sách | Chỉ có **Yêu thích** và **Gọi CSKH**; không có Sửa / Bán / thùng rác, không hiện SĐT tác giả | ✅ |
| C-04 | Gọi CSKH | Chi tiết → **Gọi CSKH** | Mở trình quay số, đúng SĐT cửa hàng (Thiết lập cửa hàng), chưa tự gọi | ✅ |
| C-05 | Yêu thích (#21) | Chi tiết một sách chưa thích → **Yêu thích**; sang tab **Yêu thích** | Nút đổi thành "Đã yêu thích"; sách có trong tab Đã thích; bỏ thích thì sách biến mất | ✅ |
| C-06 | Tab Giảm giá (#20) | Thanh dưới → **Giảm giá** | Lưới 2 cột, giảm nhiều nhất ở trên; giá mới = giá gốc × (100 − %) làm tròn 1.000đ (BR-05) | ✅ |
| C-07 | Lịch sử xem (#22) | Xem 2 sách, sang Yêu thích → **Lịch sử xem** | Sách vừa xem nằm trên cùng; **Xóa lịch sử** → hỏi lại → danh sách trống | ✅ (lần 1 lỗi L-01, đã sửa) |
| C-08 | Tài khoản | Thanh dưới → **Tài khoản** | Có họ tên, email, vai trò Khách hàng, thông tin cửa hàng; Đổi mật khẩu; Đăng xuất về màn Đăng nhập | ✅ |

## 4b. Phần D – 7 chức năng mới (nhánh `them-7-chuc-nang`, chờ trưởng nhóm duyệt)

Cột **Kết quả**: ✅ là Claude đã chạy thử trên máy ảo; ⏳ là chưa chạy, cần người trong nhóm thử.
Bản này nâng CSDL lên phiên bản 6, nên lần đầu cài đè lên bản cũ thì dữ liệu mẫu được tạo lại.

| Mã | Chức năng | Các bước | Kết quả mong đợi | Kết quả |
|---|---|---|---|---|
| D-01 | Hướng dẫn lần đầu | Clear storage → mở app | Hiện 6 trang Hướng dẫn trước màn Đăng nhập. Bấm **Tiếp** / **Quay lại** hoặc vuốt để đổi trang; trang cuối bấm **Bắt đầu** (hoặc **Bỏ qua**) thì về Đăng nhập. Mở lại app không hiện nữa | ⏳ |
| D-02 | Hướng dẫn (khách) | `khach1` → tab Tài khoản → **Hướng dẫn sử dụng** | Mở 6 trang hướng dẫn | ✅ |
| D-03 | Hướng dẫn (chủ) | `admin` → menu 3 chấm → **Hướng dẫn sử dụng** | Mở 6 trang hướng dẫn | ⏳ |
| D-04 | Ảnh đại diện – chọn ảnh | `khach1` → Tài khoản → chạm vòng tròn chữ cái → **Chọn ảnh có sẵn** → chọn 1 ảnh | Vòng tròn hiện ảnh vừa chọn; về Trang chủ, ô tròn góc trên cũng hiện ảnh | ✅ (đã thấy ở Tài khoản; Trang chủ ⏳) |
| D-05 | Ảnh đại diện – chụp ảnh | Như D-04 nhưng chọn **Chụp ảnh mới** (cho phép quyền máy ảnh) | Chụp xong thì vòng tròn hiện ảnh mới | ⏳ (Claude không chạy vì máy ảnh máy ảo có thể dùng webcam thật) |
| D-06 | Ảnh đại diện – xóa | Chạm ảnh → **Xóa ảnh đại diện** | Quay về chữ cái đầu của họ tên | ⏳ |
| D-07 | Quên mật khẩu – gửi mã | Đăng nhập → **Quên mật khẩu?** → gõ `khach1` → **Gửi mã xác nhận** → **Gửi email** | Mở ứng dụng email, thư có mã 6 số, **không** có mật khẩu. Màn app hiện **Bước 2** (ô mã, mật khẩu mới, nhập lại) | ⏳ |
| D-08 | Quên mật khẩu – mã sai | Ở Bước 2 gõ mã sai 5 lần (mật khẩu mới hợp lệ) | Lần 1–4 báo "Mã không đúng (còn N lần thử)"; lần 5 báo mã đã bị hủy, phải gửi mã mới | ⏳ |
| D-09 | Quên mật khẩu – mã đúng | Gửi mã mới, gõ đúng mã + mật khẩu mới `654321` x2 → **Đặt mật khẩu mới** | Báo đã đặt mật khẩu mới, về Đăng nhập; đăng nhập `khach1` / `654321` được, `123456` không được | ⏳ |
| D-10 | Quên mật khẩu – mã hết hạn | Gửi mã, đợi hơn 10 phút rồi nhập | Báo mã đã hết hạn | ⏳ |
| D-11 | Quên mật khẩu – không đổi khi chưa nhập mã | Gửi mã nhưng không nhập, quay lại đăng nhập bằng mật khẩu cũ | Mật khẩu cũ vẫn đăng nhập được | ⏳ |
| D-12 | Giá nhập trong form sách | `admin` → **+** Thêm sách: giá gốc `100000`, giá nhập `95000`, giảm `10` | Dòng đỏ: "Giá bán thực tế: 90.000đ (giảm 10%)" và "Lỗ mỗi cuốn: 5.000đ". Đổi giá nhập `60000` thì thành "Lãi mỗi cuốn: 30.000đ" | ✅ (phần lỗ) |
| D-13 | Nhập hàng | Menu 3 chấm → **Nhập hàng từ nhà cung cấp** → chọn sách, số lượng `10` → **Lưu phiếu nhập** → **Lưu** | Kho của sách tăng 10; phiếu mới đứng đầu "Phiếu nhập gần đây"; Lịch sử có dòng "đã nhập 10 cuốn ..." | ✅ (kho 9 → 19) |
| D-14 | Nhà cung cấp | Ở màn Nhập hàng: **+ Thêm** (bỏ trống tên → Lưu; rồi điền đủ → Lưu); chạm 1 nhà cung cấp → sửa; chạm lại → **Xóa** | Bỏ trống tên thì báo lỗi, hộp thoại không đóng; thêm / sửa / xóa đều cập nhật danh sách và ô chọn nhà cung cấp | ⏳ |
| D-15 | Giảm giá mua nhiều – 5 cuốn | Bán sách tại quầy: chọn sách giá 189.000đ, số lượng `5` | Thành tiền 900.000đ, dòng "Mua 5 cuốn: giảm thêm 5% (180.000đ/cuốn)"; hộp xác nhận có "Giảm thêm 5% vì mua nhiều" | ✅ |
| D-16 | Giảm giá mua nhiều – 10 cuốn và dưới 5 cuốn | Số lượng `10`, rồi `2` | 10 cuốn: giảm thêm 10%. 2 cuốn: gợi ý "Mua thêm 3 cuốn để được giảm 5%" | ⏳ |
| D-17 | Báo cáo lãi lỗ | Sau D-13 và D-15, mở **Báo cáo** (7 ngày) | Thẻ "Lãi lỗ, tiền vào và tiền ra" có Tiền vào, Tiền ra, Giá vốn, Lãi gộp (= tiền vào − giá vốn), Chênh lệch tiền. Tổng quan có "Lãi gộp tháng này"; Tình hình kho có "Giá trị kho (theo giá nhập)" | ✅ |
| D-18 | Biểu đồ Top thích | `khach1` → tab **Yêu thích** → **Top thích** | Biểu đồ thanh ngang, Mắt biếc đứng đầu với 2 lượt thích; chạm một dòng mở Chi tiết sách | ✅ (phần chạm dòng ⏳) |
| D-19 | Lọc lịch sử Nhập hàng | `admin` → **Lịch sử** → lọc **Nhập hàng** | Chỉ còn các dòng nhập hàng / nhà cung cấp | ⏳ |
| D-20 | Bắt buộc đăng nhập | Đăng nhập `admin` có tích **Ghi nhớ tên đăng nhập**, tắt hẳn app rồi mở lại | Hiện màn Đăng nhập, ô tên đã điền sẵn `admin`, phải gõ mật khẩu. Không vào thẳng trang chủ | ⏳ |
| D-22 | Giỏ hàng + đặt giữ sách | `khach1` → mở 2 sách → **Thêm vào giỏ** → tab **Giỏ hàng**: tích chọn, đổi số lượng → **Đặt giữ sách** → nhập SĐT, chọn 3 ngày → **Đặt đơn** | Giỏ hiện bìa, giá, tổng tiền (từ 5 cuốn giảm thêm). Đặt xong có nút Gọi cửa hàng / Gửi Gmail; đơn ở tab "Đơn đã đặt", trạng thái Đang giữ + hạn lấy. Lịch sử của chủ có dòng "đặt giữ đơn #..." | ✅ |
| D-23 | Chủ bán đơn giữ | `admin` → Trang chủ: nút **Giữ đơn (1)** → **Bán đơn** → Bán | Đơn chuyển sang tab Đã bán; "Hôm nay" tăng đúng tổng đơn, tổng tồn giảm đúng số cuốn | ✅ |
| D-24 | Đơn quá hạn tự hủy | `khach1` → Giỏ hàng → Đặt giữ sách, chọn **1 phút** → mở tab Đơn đã đặt, chờ hơn 1 phút | Đơn chuyển Đã hủy ("quá hạn lấy sách, tự hủy"); khách mở Trang chủ thấy hộp "Đơn đặt sách đã hủy" (chỉ 1 lần) | ✅ (1 phút) |
| D-25 | Thêm sách có nhà cung cấp | `admin` → Thêm sách: chọn nhà cung cấp, Số lượng nhập 5, giá nhập 60.000 → Lưu | Báo "nhập 5 cuốn"; Tổng tồn tăng 5; Nhập hàng có phiếu nhập 5 cuốn từ nhà cung cấp đã chọn | ✅ |
| D-26 | Sửa sách không đổi được tồn | `admin` → Sửa một sách | Ô "Tồn kho" bị khóa, ghi "Đổi qua Nhập hàng"; lưu thay đổi không làm đổi tồn kho | ✅ |
| D-27 | Lịch sử nhập của sách | `admin` → Sửa sách vừa thêm ở D-25 → kéo xuống cuối. Nhập thêm sách đó ở Nhập hàng từ nhà cung cấp khác rồi mở lại | Mục "Lịch sử nhập của sách này" liệt kê từng lần nhập (nhà cung cấp, số cuốn, giá nhập, ngày) và tổng đã nhập; lần nhập mới hiện ở trên cùng | ✅ (1 lần nhập) |
| D-28 | Mỗi sách 1 nhà cung cấp | `admin` → Nhập hàng: chọn "Số đỏ", rồi "Lập trình Java căn bản". Sửa sách: đổi nhà cung cấp rồi lưu, mở lại Nhập hàng | Ô nhà cung cấp tự chọn đúng (Văn học → Hồng Ân, CNTT → Phương Nam, Thiếu nhi → Kim Đồng) và bị khóa; đổi ở Sửa sách thì Nhập hàng theo nhà cung cấp mới | ✅ (phần Nhập hàng) |
| D-29 | Thêm sách cập nhật Báo cáo | `admin` → Báo cáo (ghi lại "Tiền nhập hàng tháng này") → Thêm sách có 5 cuốn, giá nhập 50.000đ → quay lại Báo cáo | Tiền nhập hàng tháng này và Tiền ra tăng 250.000đ; Sách thêm tuần này +1 đầu sách | ✅ |
| D-30 | Hướng dẫn đặt và lấy sách | `khach1` → Tài khoản → Hướng dẫn sử dụng → bấm Tiếp | Có trang "Đặt giữ sách" (4 bước) và "Lấy sách tại quầy" (đến trước hạn, trả tiền tại quầy, quá hạn tự hủy) | ✅ (trang Đặt giữ sách) |
| D-31 | Lịch sử chỉ hiện thao tác | `admin` → tab Lịch sử → Hôm nay / 7 ngày / 30 ngày, chip loại, gõ tên sách vào ô tìm, chạm 1 dòng | Không có dòng đăng nhập, đăng xuất, tạo tài khoản, quên mật khẩu; tối đa 30 ngày; chip loại kèm số lượng; chạm dòng ra hộp chi tiết ; Hôm nay / 7 ngày / 30 ngày ra số thao tác khác nhau (dữ liệu mẫu: 3 / 17 / 31), có dòng "Từ ... đến ..." và tiêu đề từng ngày | ✅ |
| D-23 | Sách mới tháng (khách) | `khach1` → Trang chủ, xem kệ đầu tiên | Kệ "Sách mới tháng 12 (N)" cuộn ngang, chỉ có sách đang bán nhập từ ngày 1 tháng này, N bằng số trên banner bên chủ (nếu không có sách ngừng bán); chạm sách mở Chi tiết | ⏳ |

## 5. Lỗi tìm thấy

| Mã | Mã ca | Mô tả lỗi | Mức độ | Đã sửa? |
|---|---|---|---|---|
| L-01 | C-07, B-17 | Dữ liệu mẫu ghi giờ cố định trong ngày hôm nay (lượt xem 08:10–08:30, lượt bán 09:15–14:15, lịch sử 09:05). Mở app lần đầu trước các giờ đó thì dòng mẫu thành "giờ tương lai" và đứng trên thao tác vừa làm. | Nhỏ | ✅ Đã sửa ở `ThoiGian.thoiDiem()`: giờ mẫu rơi vào tương lai thì được co lại vào khoảng 00:00 → bây giờ, vẫn giữ thứ tự. Lần chạy 2 lúc 11:3x nên lỗi không tự xuất hiện; đã kiểm tra bằng cách đọc code |
| L-02 | B-05, A-07 | Chữ báo lỗi đỏ dưới ô vẫn còn sau khi đã sửa đúng, chỉ mất khi bấm Lưu lần nữa. | Nhỏ (giao diện) | ✅ Đã sửa ở `ManHinhCoBan`: mọi ô `TextInputLayout` tự xóa lỗi khi người dùng gõ lại |
| L-03 | B-19 | File CSV xuất ra không có cột phần trăm giảm, nên nhập file đó vào máy khác thì mất khuyến mãi. | Nhỏ | ✅ Đã sửa ở `CsvHelper`: thêm cột thứ 9 `PhanTramGiam`; file cũ 8 cột vẫn nhập được |
| L-04 | B-12 | Ô số lượng bán cho gõ số lớn hơn tồn, đến khi bấm bán mới báo vượt tồn. | Góp ý | ✅ Đã sửa ở `BanSachActivity.tinhTien()`: báo "Chỉ còn N cuốn" ngay dưới ô khi gõ |

## 6. Kết quả các lần chạy

**Lần 1**

- **Ngày chạy:** 07/12/2026, khoảng 00:00–01:00
- **Người chạy:** Claude (trợ lý AI), trên máy ảo Medium Phone (Android API 37)
- **Tổng 43 ca:** ✅ Đạt 41 · ❌ Lỗi 1 (C-07, lỗi nhỏ L-01) · ⏭ Bỏ qua 1 (B-11). Tìm thấy 4 lỗi nhỏ L-01 đến L-04.
- Không có lỗi làm app bị dừng (crash) hay sai quy tắc nghiệp vụ BR-01 đến BR-06.

**Lần 2 (sau khi sửa lỗi và đổi sang bản BOOKIE chính)**

- **Ngày chạy:** 07/12/2026, khoảng 11:00–11:45
- **Người chạy:** Claude (trợ lý AI), cùng máy ảo, bản `apk/BOOKIE.apk`
- Chạy lại các ca bị ảnh hưởng bởi thay đổi: A-03, A-13, A-14, A-15, B-01, B-04 (tab Đã bán), B-12, B-19, B-24. Tất cả ✅ Đạt.
- Lỗi L-02 (thử ở màn Đổi mật khẩu), L-03, L-04 đã chạy lại và hết lỗi. L-01 đã sửa nhưng chỉ xảy ra khi mở app lần đầu trước 08:00, nên cần chạy lại vào sáng sớm để xác nhận.
- Các ca còn lại giữ kết quả lần 1 vì phần code đó không đổi chức năng (chỉ đổi chú thích và người phụ trách).

**Lần 3 (7 chức năng mới, nhánh `them-7-chuc-nang`)**

- **Ngày chạy:** 10/12/2026, khoảng 13:55–14:10
- **Người chạy:** Claude (trợ lý AI), cùng máy ảo
- Đã chạy: D-02, D-04 (phần Tài khoản), D-12 (phần lỗ), D-13, D-15, D-17, D-18, A-10 (màn mới). Tất cả ✅ Đạt, không có crash.
- Sửa ngay trong lúc chạy: vòng tròn ảnh đại diện ở Tài khoản, vòng tròn, nút **Tiếp** và chấm trang ở Hướng dẫn trùng màu nền nên không thấy (đã đổi sang màu đậm hơn / trắng); thanh biểu đồ Top thích hạng 2 trở đi quá nhạt (đã đổi màu đậm).
- Chưa chạy (⏳): các ca cần gửi email thật (D-07 đến D-11), máy ảnh (D-05) và các ca còn lại trong phần D.
