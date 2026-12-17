package com.example.bookie.chung;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #3 Dựng khung chung (skeleton) để mọi người code chức năng không đụng nhau
// CHỨC NĂNG MỚI TRONG FILE: Lâm · Issue #49 (hằng số cho chức năng mới)
//
// FILE NÀY LÀM GÌ?
//   Nơi để các hằng số cả nhóm dùng chung, để không ai phải gõ tay cùng một chuỗi ở nhiều nơi (dễ gõ sai):
//     Mục 1: khóa gửi kèm Intent (EXTRA_...), tên file SharedPreferences, mã requestCode (REQ_...).
//     Mục 2: vai trò CHU / KHACH, danh sách thể loại và trạng thái cho Spinner, ngưỡng sắp hết (BR-04).
//     Mục 3: mã hành động ghi vào bảng LichSu (LS_THEM, LS_BAN...), màn Lịch sử lọc theo các mã này.
//   Ai cần thêm hằng số mới thì bình luận vào issue #3 để Lâm thêm, tránh 2 người cùng sửa file này.
// =====================================================================================================
public final class HangSo {
    private HangSo() { }

    // ==================== 1. KHÓA INTENT, SHAREDPREFERENCES, MÃ REQUESTCODE ====================
    // Khóa truyền id sách giữa các màn hình bằng Intent
    public static final String EXTRA_SACH_ID = "sach_id";
    // Đăng nhập chủ cửa hàng bằng mật khẩu mặc định 123456 -> Bảng điều khiển hiện lời nhắc đổi mật khẩu
    public static final String EXTRA_NHAC_DOI_MAT_KHAU = "nhac_doi_mat_khau";

    // Tên file SharedPreferences lưu phiên đăng nhập
    public static final String PREFS_PHIEN = "bookie_phien";

    // Mã requestCode cho startActivityForResult và xin quyền
    public static final int REQ_CHON_ANH = 101;
    public static final int REQ_QUYEN_CAMERA = 102;
    public static final int REQ_XUAT_CSV = 103;   // chọn nơi lưu file CSV (lấy theo bản anh trợ giảng)
    public static final int REQ_NHAP_CSV = 104;   // chọn file CSV cần nhập
    public static final int REQ_TAO_MAU_CSV = 105; // chọn nơi lưu file mẫu để nhập sách
    public static final int REQ_ANH_DAI_DIEN = 106; // chọn ảnh đại diện từ thư viện
    public static final int REQ_QUYEN_CAMERA_DAI_DIEN = 107;

    // ==================== 2. VAI TRÒ, THỂ LOẠI, TRẠNG THÁI, NGƯỠNG SẮP HẾT ====================
    // Vai trò người dùng
    public static final String VAI_TRO_CHU = "CHU";
    public static final String VAI_TRO_KHACH = "KHACH";

    // Dữ liệu cho Spinner (combobox)
    public static final String[] THE_LOAI = {"Công nghệ thông tin", "Văn học", "Kinh tế", "Kỹ năng sống", "Thiếu nhi"};
    public static final String[] TRANG_THAI = {"Đang bán", "Ngừng bán"};
    public static final String DANG_BAN = "Đang bán";

    // BR-04: tồn từ 3 cuốn trở xuống là sắp hết
    public static final int NGUONG_SAP_HET = 3;
    // Giảm giá khi mua nhiều (tính ở GiaHelper.phanTramMuaNhieu): từ 5 cuốn giảm thêm 5%, từ 10 cuốn giảm thêm 10%
    public static final int MUA_NHIEU_MUC_1 = 5, GIAM_MUC_1 = 5;
    public static final int MUA_NHIEU_MUC_2 = 10, GIAM_MUC_2 = 10;
    // Quên mật khẩu: mã xác nhận hết hạn sau 10 phút, nhập sai 5 lần thì mã bị hủy
    public static final long PHUT_HET_HAN_MA = 10;
    public static final int SO_LAN_NHAP_SAI_TOI_DA = 5;
    // Loại nhà cung cấp
    public static final String[] LOAI_NHA_CUNG_CAP = {"Bán buôn", "Bán lẻ"};

    // ==================== 3. MÃ HÀNH ĐỘNG GHI VÀO BẢNG LICHSU ====================
    // Mã hành động ghi vào bảng LichSu
    public static final String LS_THEM = "THEM";
    public static final String LS_SUA = "SUA";
    public static final String LS_XOA = "XOA";
    public static final String LS_BAN = "BAN";
    public static final String LS_DANG_NHAP = "DANG_NHAP";
    public static final String LS_EMAIL = "EMAIL";
    public static final String LS_KHUYEN_MAI = "KHUYEN_MAI";
    public static final String LS_CSV = "CSV";
    public static final String LS_CUA_HANG = "CUA_HANG";
    public static final String LS_TAI_KHOAN = "TAI_KHOAN";
    public static final String LS_NHAP_HANG = "NHAP_HANG";
    public static final String LS_GIU_SACH = "GIU_SACH";
}
