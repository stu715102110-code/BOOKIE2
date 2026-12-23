# BOOKIE

BOOKIE là app Android quản lý nhà sách nhỏ, viết bằng Java + XML + SQLite. Đây là bản chính của nhóm 5 người.

- Code chia 6 gói theo 36 issue, mỗi người phụ trách một phần, khối lượng code mỗi người gần bằng nhau (bảng ở mục "Ai làm phần nào").
- Giao diện màu đỏ đô theo bản của anh trợ giảng: trang chủ có banner và tab, sách chia theo thể loại, thanh dưới, tab Giảm giá, Yêu thích có 2 tab con.
- Mỗi file Java mở đầu bằng một khung chú thích ghi **người phụ trách, issue, file làm gì, ai gọi, luồng chạy**. Bên trong chia thành từng mục `// ==================== 1. TÊN MỤC ====================`.

> `applicationId = com.example.bookie`. Nếu máy ảo đã cài một app khác cùng tên gói thì bản này sẽ cài đè lên.

## Cài nhanh không cần build

Tải file [`apk/BOOKIE.apk`](apk/BOOKIE.apk), rồi kéo thả vào cửa sổ máy ảo. Cũng có thể gửi file sang điện thoại Android và cài.

## Chạy thử từ mã nguồn

1. Mở thư mục này bằng **Android Studio** (File > Open), rồi đợi Gradle tải xong.
2. Chọn máy ảo, bấm **Run ▶**.
3. Đăng nhập:
   - **Chủ cửa hàng**: mọi cửa hàng được cấp sẵn tài khoản `admin`, mật khẩu `123456`. Chủ cửa hàng **không cần đăng ký**. Lần đầu đăng nhập, app hiện hộp thoại nhắc đổi mật khẩu ("Đổi ngay" hoặc "Để sau"). Đổi sau cũng được, ở menu 3 chấm > Đổi mật khẩu.
   - **Khách hàng**: bấm "Đăng ký ngay" để tạo tài khoản. Dữ liệu mẫu có sẵn 2 khách `khach1`, `khach2` (mật khẩu `123456`) để thử nhanh phần Yêu thích, Lịch sử xem.

Dữ liệu mẫu có 24 cuốn sách có ảnh bìa thật (6 cuốn nhập trong tháng này, 6 cuốn đang giảm giá, 5 cuốn sắp hết hoặc hết hàng) và 11 đơn bán trong 7 ngày gần nhất.

Muốn về lại dữ liệu ban đầu (mật khẩu admin về lại `123456`): gỡ app rồi cài lại, hoặc vào *Settings → Apps → BOOKIE → Storage → Clear storage*.

## Chức năng chính

| Phần | Có gì | File |
|---|---|---|
| Đăng nhập | Logo BOOKIE, mỗi lần mở app đều phải đăng nhập, "Ghi nhớ tên đăng nhập" (chỉ nhớ tên, không nhớ mật khẩu), nhắc đổi mật khẩu mặc định của admin | `taikhoan/DangNhapActivity` |
| Quên mật khẩu | Tìm theo tên đăng nhập hoặc email, gửi **mã xác nhận 6 số** qua email (hết hạn sau 10 phút, sai 5 lần thì hủy, CSDL chỉ lưu bản băm). Người dùng nhập mã rồi tự đặt mật khẩu mới | `taikhoan/QuenMatKhauActivity` |
| Trang chủ chủ cửa hàng | Ô tìm kiếm; banner **"Sách mới tháng N"** chạm vào để xem sách nhập trong tháng; tab **Tất cả / Xem nhiều nhất / Đã bán / Sắp hết**; thẻ cảnh báo sắp hết; nút + | `quanly/BangDieuKhienActivity` + `chung/NhomTheLoai` |
| Thanh dưới chủ cửa hàng | Trang chủ \| Báo cáo \| Lịch sử | `quanly/ThanhDuoiChu` |
| Menu 3 chấm | Bán sách tại quầy, **Nhập hàng từ nhà cung cấp**, Đặt khuyến mãi, Gửi email KM, Thiết lập cửa hàng, Nhập / Xuất CSV, Đổi mật khẩu, **Hướng dẫn sử dụng**, Giới thiệu, Đăng xuất | `menu_bang_dieu_khien.xml` |
| Bán sách | Chọn sách, gõ số lượng, thấy ngay thành tiền; gõ quá số tồn thì báo lỗi ngay dưới ô; **mua từ 5 cuốn giảm thêm 5%, từ 10 cuốn giảm thêm 10%** | `quanly/BanSachActivity` + `quanly/BanHangDao` |
| Báo cáo | Tổng quan nhanh (doanh thu hôm nay / tháng / tích lũy), chọn khoảng ngày, biểu đồ cột, top bán chạy; **lãi lỗ: tiền vào, tiền ra, giá vốn, lãi gộp** | `quanly/BaoCaoActivity` + `quanly/BaoCaoDao` |
| Form sách | Giá gốc + **Giá nhập** + Giảm giá (%) + dòng "Giá bán thực tế" tính ngay; ảnh bìa từ thư viện hoặc máy ảnh | `sach/FormSachActivity` |
| CSV | Chọn nơi lưu / chọn file bằng trình chọn file Android; file có 9 cột, có cả cột `PhanTramGiam` | `sach/CsvHelper` |
| Khách: Trang chủ, Giảm giá, Yêu thích | Kệ **Sách mới tháng N** (giống banner bên chủ), lưới sách, chip thể loại; tab Giảm giá lấy đúng % chủ đặt; Yêu thích có 3 tab con Đã thích / Lịch sử xem / **Top thích** (biểu đồ sách được thích nhiều nhất) | gói `khachhang` |
| Giỏ hàng + đơn giữ sách | Khách: Chi tiết sách → Thêm vào giỏ → tab Giỏ hàng tích chọn → Đặt giữ (SĐT, hẹn lấy 1/3/7 ngày) → liên hệ qua điện thoại / Gmail. Chủ: Trang chủ → Giữ đơn → Bán đơn (cập nhật doanh thu, trừ kho) hoặc hủy. Quá hạn lấy thì tự hủy và báo khách | `khachhang/GioHangDao`, `GioHangActivity`, `quanly/GiuDonActivity` |
| Nhập hàng | Nhà cung cấp bán buôn / bán lẻ (thêm, sửa, xóa); phiếu nhập cộng kho và cập nhật giá nhập trong một giao dịch | `quanly/NhapHangActivity` + `quanly/NhapHangDao` |
| Tài khoản | **Ảnh đại diện** (chụp hoặc chọn ảnh), **Hướng dẫn sử dụng** (tự hiện lần đầu mở app) | `taikhoan/TaiKhoanActivity`, `AnhDaiDien`, `HuongDanActivity` |

Điểm kỹ thuật:

- Mật khẩu băm SHA-256 **có muối**.
- Ngày lưu dạng `yyyy-MM-dd` để so sánh và sắp xếp được.
- Yêu thích và lịch sử xem lưu trong SQLite theo từng tài khoản.
- Bán sách dùng transaction: lưu đơn và trừ kho cùng lúc.
- Ô nhập báo lỗi xong, gõ lại là dòng lỗi tự biến mất (`ManHinhCoBan` tự gắn cho mọi màn hình).

## Ai làm phần nào

Số issue lấy theo file phân công (`BOOKIE2_issues/issues.json`). Khung chú thích đầu mỗi file ghi `PHỤ TRÁCH: <tên> · Issue #<số>`.

Lâm là trưởng nhóm, dựng khung chung (#3) và gộp code, nên phần code chức năng của Lâm ít hơn. Phần Bán sách, Báo cáo, dữ liệu mẫu và một số file vẽ giao diện trước đây dồn cho Lâm nay đã chia lại cho các bạn khác.

| Người | Issue | File phụ trách | Số dòng code* |
|---|---|---|---|
| Lâm | #1, #3, #7, #9, #30, #36 | Khung chung: `DatabaseHelper`, `HangSo`, `LienHe`, `ManHinhCoBan`, `ChuoiHelper`, `ThoiGian`, `NhomTheLoai`, các model. Trang chủ chủ cửa hàng `BangDieuKhienActivity` (#9) | ~760 |
| Ly | #4–#6, #10–#13, #31 | Gói `taikhoan` (Đăng nhập, Đăng ký, Quên / Đổi mật khẩu, `PhienDangNhap`); **Bán sách** `BanSachActivity` + `BanHangDao` (#10) | ~620 |
| Linh | #2, #14–#17, #27, #29, #33 | Gói `sach` (Form sách, Chi tiết, `SachAdapter`, `CsvHelper`, `SachDao`); `BiaSach` (#16); **dữ liệu mẫu** `DuLieuMau` (#27) | ~780 |
| Hiền | #8, #19–#21, #23, #28, #34 | Gói `khachhang` (Trang chủ khách, Giảm giá, Yêu thích, Email KM, `ThanhDuoi`); `LuoiKhongCuon` (#20) | ~660 |
| Duyên | #18, #22, #24–#26, #32, #35 | Gói `hethong` (Khuyến mãi, Đã xem, Lịch sử, Cửa hàng, `GiaHelper`, `HeThongDao`); **Báo cáo** `BaoCaoActivity` + `BaoCaoDao` (#24); `ThanhDuoiChu` (#25) | ~690 |

\* Số dòng Java, không tính dòng chú thích và dòng trống.

### 6 gói code

| Gói | Nội dung |
|---|---|
| `chung` | Khung dùng chung (Lâm, #3) + `DuLieuMau` (Linh), `BiaSach` (Linh), `LuoiKhongCuon` (Hiền) |
| `taikhoan` | Tài khoản (Ly) |
| `sach` | Sách (Linh) |
| `quanly` | Trang chủ chủ cửa hàng (Lâm), Bán sách + `BanHangDao` (Ly), Báo cáo + `BaoCaoDao` + `ThanhDuoiChu` (Duyên) |
| `khachhang` | Phía khách hàng (Hiền) |
| `hethong` | Khuyến mãi, Lịch sử, Cửa hàng (Duyên) |

### 7 quy tắc khung

1. Chỉ sửa file mình phụ trách. Cần đổi file chung (gói `chung`, `AndroidManifest.xml`, `colors.xml`, `themes.xml`) thì nhắn Lâm qua bình luận ở issue #3.
2. Không đổi tên hàm, tham số trong lớp Dao đã có trong khung. Cần thêm thì viết hàm mới.
3. Mỗi buổi bắt đầu: Pull, rồi Merge `origin/master` vào nhánh mình.
4. Trước khi tạo Pull Request: Build (Ctrl+F9) không lỗi. Chạy app, bấm qua màn hình của mình và một màn hình của người khác.
5. Pull Request nhỏ, mỗi cái một issue, mô tả ghi `Closes #số-issue`.
6. Lâm gộp từng Pull Request rồi chạy thử ngay. Lỗi thì trả lại người viết.
7. Không commit thư mục `.idea`, `build` và file `local.properties` (khung có sẵn `.gitignore`).

Layout đặt tên theo gói: `tk_*` (tài khoản), `sach_*`, `ql_*` (quản lý), `kh_*` (khách hàng), `ht_*` (hệ thống).

## Cách đọc chú thích trong code

Ví dụ rút gọn từ `quanly/BanSachActivity.java`:

```java
// =====================================================================================================
// PHỤ TRÁCH: Ly · Issue #10 [FR-13] Bán sách tại quầy
// (Trước đây của Lâm; chuyển sang Ly để chia việc cân bằng hơn.) Layout: res/layout/ql_ban_sach.xml
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Chủ cửa hàng chọn 1 cuốn sách, nhập số lượng, bấm Bán. App lưu đơn, trừ kho và hiện bảng "Đơn hôm nay".
//   Quy tắc BR-06: không được bán quá số cuốn đang tồn.
//
// LUỒNG CHẠY
//   Mở từ: menu 3 chấm "Bán sách" ở BangDieuKhienActivity (chưa chọn sách); nút "Bán sách" ở ChiTietSachActivity
//   và Context Menu "Bán" (hai chỗ này gửi kèm EXTRA_SACH_ID để chọn sẵn cuốn đó).
//   (1) onCreate -> taiDanhSach(idChon): Spinner chỉ chứa sách đang bán; chưa có sách nào thì báo và đóng màn hình.
//   (2) Chọn sách trong Spinner -> hienSach(): bìa, giá sau giảm, nhãn tồn.
//       Bấm nút - / + hoặc gõ số lượng -> tinhTien(): tính thành tiền, gõ quá số tồn thì báo lỗi ngay dưới ô.
//   (3) Bấm "Bán" -> xacNhanBan(): chặn số lượng <= 0 hoặc quá số tồn -> hộp thoại xác nhận.
//   (4) Đồng ý -> BanHangDao.banSach(): lưu BanHang, trừ kho, ghi lịch sử trong cùng một giao dịch.
//   (5) Bán xong -> tải lại Spinner (tồn mới) và bảng "Đơn hôm nay" (hienDonHomNay).
// =====================================================================================================
public class BanSachActivity extends ManHinhCoBan {

    // ==================== 1. KHỞI TẠO MÀN HÌNH BÁN SÁCH ====================
    ...
    // ==================== 2. CHỌN SÁCH VÀ SỐ LƯỢNG, TÍNH TIỀN ====================
    ...
    // ==================== 3. XÁC NHẬN BÁN (LƯU ĐƠN, TRỪ KHO) ====================
    ...
}
```

Các phần chú thích:

- **PHỤ TRÁCH**: ai làm file này, theo issue nào. File đã đổi người thì có thêm một dòng ghi "Trước đây của …".
- **FILE NÀY LÀM GÌ? / MÀN HÌNH NÀY LÀM GÌ?**: giải thích bằng lời thường, đọc xong là biết file dùng để làm gì.
- **Ai gọi** (ở Dao và Helper): hàm nào được màn hình nào dùng. Khi sửa hàm thì biết phải báo ai.
- **LUỒNG CHẠY**: màn hình mở từ đâu và các bước (1), (2), (3)… Trong code, dòng `// (1)`, `// (2)`… đánh dấu đúng chỗ bước đó chạy.
- **`// ==================== N. MỤC ====================`**: chia file thành từng mục, đọc lướt là biết hàm nào nằm ở đâu.

## Luồng chạy của app

```
Mở app
  └─ DangNhapActivity (taikhoan)
       ├─ đã đăng nhập + có tích "Ghi nhớ" → vào thẳng trang chính
       ├─ "Đăng ký ngay" (chỉ dành cho khách) → DangKyActivity → vào TrangChuActivity
       ├─ "Quên mật khẩu?" → QuenMatKhauActivity → gửi mã xác nhận qua email → nhập mã + mật khẩu mới
       └─ đăng nhập đúng → PhienDangNhap.luu(...) → theo vai trò:

CHỦ CỬA HÀNG  (admin / 123456, thanh dưới: Trang chủ | Báo cáo | Lịch sử)
BangDieuKhienActivity (quanly) - Trang chủ
  ├─ còn dùng mật khẩu 123456 → hộp thoại nhắc đổi → DoiMatKhauActivity
  ├─ ô tìm kiếm             → danh sách kết quả (SachAdapter.getFilter)
  ├─ banner "Sách mới tháng N" → sách nhập từ đầu tháng, chia theo thể loại
  ├─ tab Tất cả             → toàn bộ sách chia theo thể loại (NhomTheLoai, lưới 3 cột)
  ├─ tab Xem nhiều nhất / Đã bán / Sắp hết → danh sách xếp hạng
  ├─ nút +                  → FormSachActivity (giá gốc + % giảm → giá bán thực tế)
  ├─ chạm sách              → ChiTietSachActivity (Sửa / Bán / thùng rác Xóa / Gọi tác giả ở dòng SĐT tác giả)
  ├─ nhấn giữ sách          → Xem / Sửa / Bán / Xóa (Context Menu)
  └─ menu 3 chấm            → Bán sách tại quầy, Đặt khuyến mãi, Gửi email KM, Thiết lập cửa hàng,
                              Nhập / Xuất CSV (trình chọn file), Đổi mật khẩu, Giới thiệu, Đăng xuất
BaoCaoActivity (quanly) - tab Báo cáo: Tổng quan nhanh + báo cáo theo khoảng ngày
LichSuActivity (hethong) - tab Lịch sử: lọc theo loại thao tác

KHÁCH HÀNG  (thanh dưới: Trang chủ | Giảm giá | Yêu thích | Tài khoản)
TrangChuActivity (khachhang)
  ├─ ô tìm, chip thể loại → lọc lưới (getFilter, gõ không dấu được)
  ├─ chạm sách → ChiTietSachActivity → Yêu thích / Thêm vào giỏ → tab Giỏ hàng → Đặt giữ sách
  └─ "Bạn vừa xem" → DaXemActivity
GiamGiaActivity (khachhang) - tab Giảm giá: lưới 2 cột, giảm nhiều nhất ở trên
YeuThichActivity (khachhang) - tab Yêu thích: 2 tab con Đã thích / Lịch sử xem
TaiKhoanActivity (taikhoan) - tab Tài khoản: Đổi mật khẩu, Đăng xuất
```

Ba điều giúp đọc code nhanh:

1. **Activity → Dao → SQLite.** Activity không viết câu SQL. Muốn đọc hay ghi dữ liệu thì tạo Dao (`SachDao`, `BanHangDao`, `BaoCaoDao`…) và gọi hàm. Dao lấy CSDL qua `DatabaseHelper.lay(context)` rồi trả về model (`Sach`, `NguoiDung`…).
2. **`onCreate` chạy 1 lần, `onResume` chạy mỗi lần quay lại.** Màn hình có danh sách nạp dữ liệu trong `onResume`, nên thêm, sửa, bán sách xong bấm Back là danh sách tự cập nhật.
3. **Truyền dữ liệu giữa màn hình bằng Intent.** Mở Chi tiết, Sửa, Bán một sách luôn gửi kèm `HangSo.EXTRA_SACH_ID`. Thao tác thêm, sửa, xóa, bán, đăng nhập, CSV đều ghi vào bảng `LichSu` qua `HeThongDao.ghiLichSu(...)`.

## Cơ sở dữ liệu (SQLite, 9 bảng, phiên bản 6)

`NguoiDung` · `CuaHang` · `Sach` · `YeuThich` · `LichSuXem` · `BanHang` · `LichSu` · `NhaCungCap` · `PhieuNhap`. Phiên bản 6 thêm: ảnh đại diện và mã khôi phục (bản băm + hạn dùng) ở `NguoiDung`, `gia_nhap` ở `Sach`, `gia_von` và `giam_mua_nhieu` ở `BanHang`, cùng 2 bảng mới. Bảng tạo ở `chung/DatabaseHelper.java`, dữ liệu mẫu ở `chung/DuLieuMau.java`.

Quy tắc nghiệp vụ đã cài trong code:

- BR-03: tên, tác giả bắt buộc; SĐT 10 số bắt đầu bằng 0; giá > 0; tồn ≥ 0; không trùng (tên + tác giả).
- BR-04: tồn ≤ 3 cuốn là "sắp hết".
- BR-05: giảm 0–90%, giá sau giảm làm tròn tới 1.000đ.
- BR-06: không bán quá số tồn; lưu đơn và trừ kho trong cùng một transaction.
- Mới: mua từ 5 cuốn giảm thêm 5%, từ 10 cuốn giảm thêm 10% (tính vào đơn giá). Nhập hàng: lưu phiếu, cộng kho, cập nhật giá nhập trong cùng một transaction. Lãi gộp = doanh thu − giá vốn.

## Bám theo slide lý thuyết của thầy Long

| Slide | Dùng ở đâu trong app |
|---|---|
| Tuần 2 – Layout: LinearLayout, RelativeLayout, ConstraintLayout | Hầu hết màn hình dùng LinearLayout. Hàng "Ghi nhớ / Quên mật khẩu" ở Đăng nhập dùng RelativeLayout. Dòng Lịch sử dùng ConstraintLayout |
| Tuần 2 – View: TextView, EditText, Button, Toast, CheckBox, RadioButton, ImageView, combobox (Spinner) | CheckBox "Ghi nhớ tên đăng nhập"; Spinner (combobox) chọn sách ở Bán sách, chọn thể loại ở Form sách, chọn nhà cung cấp ở Nhập hàng, lọc ở Lịch sử; RadioGroup 7 ngày / 30 ngày / Tháng này ở Báo cáo; ImageView logo và ảnh bìa |
| Tuần 3 – AlertDialog | Hỏi trước khi xóa sách, đăng xuất, đặt khuyến mãi; nhắc đổi mật khẩu mặc định; hộp thoại Giới thiệu |
| Tuần 3 – ListView nâng cao: ArrayAdapter + Filterable | `SachAdapter`, `LuoiSachAdapter`; tìm kiếm ở trang chủ của chủ và của khách |
| Tuần 4 – Intent tường minh, startActivityForResult / onActivityResult | Mở màn hình kèm `putExtra`; chọn ảnh; chọn file CSV |
| Tuần 4 – Intent ngầm định: gọi điện, gửi email | `ACTION_DIAL` chủ gọi tác giả, khách gọi CSKH (cửa hàng); `ACTION_SENDTO` gửi email quên mật khẩu, khuyến mãi |
| Tuần 6 – SQLite | `DatabaseHelper` + các lớp Dao |
| Chương 5 – Chụp ảnh: FileProvider, quyền CAMERA, takePictureLauncher | `res/xml/file_paths.xml`, `<provider>` trong Manifest, `FormSachActivity.moCamera()` |
| Chương 7 – Gửi email bằng SMTP | Chưa dùng: app mở ứng dụng Gmail (Tuần 4). Nếu thầy yêu cầu SMTP thì thêm sau, **không** đưa App password lên GitHub |

## Kiểm thử

Quy trình và kết quả kiểm thử ở [`KIEM_THU.md`](KIEM_THU.md).

## Ảnh màn hình

Ảnh nằm trong thư mục [`anh_man_hinh/`](anh_man_hinh).

| Đăng nhập | Nhắc đổi mật khẩu | Trang chủ chủ cửa hàng | Chạm banner: sách mới tháng này |
|---|---|---|---|
| ![](anh_man_hinh/01_dang_nhap.png) | ![](anh_man_hinh/09_nhac_doi_mat_khau.png) | ![](anh_man_hinh/02_trang_chu_chu.png) | ![](anh_man_hinh/10_sach_moi_thang.png) |

| Tab Đã bán | Báo cáo | Lịch sử | Menu 3 chấm |
|---|---|---|---|
| ![](anh_man_hinh/03_tab_da_ban.png) | ![](anh_man_hinh/04_bao_cao.png) | ![](anh_man_hinh/06_lich_su.png) | ![](anh_man_hinh/05_menu.png) |

| Thêm sách có giảm giá | Chi tiết (chủ, có nút xóa) | Trang chủ khách | Tab Giảm giá | Yêu thích / Lịch sử xem |
|---|---|---|---|---|
| ![](anh_man_hinh/07_form_giam_gia.png) | ![](anh_man_hinh/08_chi_tiet_chu.png) | ![](anh_man_hinh/20_trang_chu_khach.png) | ![](anh_man_hinh/21_giam_gia.png) | ![](anh_man_hinh/22_yeu_thich.png) |
