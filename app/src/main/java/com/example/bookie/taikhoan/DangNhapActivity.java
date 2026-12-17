package com.example.bookie.taikhoan;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.EditText;

import com.example.bookie.R;
import com.example.bookie.chung.DuLieuMau;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.PhienDangNhap;
import com.example.bookie.chung.model.NguoiDung;
import com.example.bookie.hethong.HeThongDao;
import com.example.bookie.khachhang.TrangChuActivity;
import com.example.bookie.quanly.BangDieuKhienActivity;

// =====================================================================================================
// PHỤ TRÁCH: Ly · Issue #11 [FR-01] Đăng nhập. Layout: res/layout/tk_dang_nhap.xml
// CHỨC NĂNG MỚI TRONG FILE: Ly · Issue #38 (bắt buộc đăng nhập)
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Màn hình mở đầu của app. Để an toàn thông tin, MỖI LẦN mở app đều phải đăng nhập (kể cả chủ cửa hàng).
//   CheckBox "Ghi nhớ tên đăng nhập" chỉ điền sẵn tên đăng nhập lần sau, không bao giờ nhớ mật khẩu.
//   Hai loại tài khoản:
//     - Chủ cửa hàng: KHÔNG đăng ký. Mỗi cửa hàng được cấp sẵn tài khoản admin / 123456 (tạo ở DuLieuMau).
//       Đăng nhập bằng mật khẩu mặc định thì Bảng điều khiển nhắc vào menu > Đổi mật khẩu để đặt mật khẩu riêng.
//     - Khách hàng: tự tạo tài khoản ở màn hình Đăng ký (DangKyActivity luôn tạo vai trò KHACH).
//
// LUỒNG CHẠY
//   Mở app -> Android mở màn hình này trước tiên (AndroidManifest khai báo LAUNCHER) -> onCreate():
//   (1) Xóa phiên cũ (nếu còn) -> luôn hiện màn hình đăng nhập; có tên đã ghi nhớ thì điền sẵn.
//   (2) Hiện layout tk_dang_nhap và gắn sự kiện cho các nút, chữ bấm được.
//   (3) Bấm "Đăng nhập" (hoặc phím Xong trên bàn phím) -> dangNhap(): kiểm tra ô trống
//       -> TaiKhoanDao.dangNhap() so mật khẩu đã băm (MatKhauHelper).
//   (4) Đúng -> PhienDangNhap.luu() + ghiNhoTen() (nếu tích) -> ghi lịch sử -> moTrangChinh(nhắc đổi mật khẩu?).
//   (5) moTrangChinh(): Chủ cửa hàng -> BangDieuKhienActivity, Khách -> TrangChuActivity. Gọi finish() để
//       bấm Back ở trang chính không quay lại màn hình đăng nhập.
//   Chữ "Quên mật khẩu?" -> QuenMatKhauActivity. Chữ "Đăng ký" -> DangKyActivity.
//   Đăng xuất: các màn hình khác gọi DangNhapActivity.dangXuat(this) ở cuối file này.
// =====================================================================================================
public class DangNhapActivity extends ManHinhCoBan {

    // Màn hình dùng được khi CHƯA đăng nhập (xem ManHinhCoBan.canDangNhap)
    @Override
    protected boolean canDangNhap() {
        return false;
    }
    private EditText edtTen, edtMatKhau;
    private CheckBox chkGhiNho;

    // ==================== 1. KHỞI TẠO: GHI NHỚ ĐĂNG NHẬP, GẮN SỰ KIỆN ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // (1) An toàn thông tin: mỗi lần mở app đều phải đăng nhập lại, kể cả chủ cửa hàng.
        // Phiên cũ (nếu còn) bị xóa; "Ghi nhớ" chỉ nhớ TÊN đăng nhập để điền sẵn, không bao giờ nhớ mật khẩu.
        PhienDangNhap.dangXuat(this);
        // (2) Hiện giao diện đăng nhập
        setContentView(R.layout.tk_dang_nhap);
        edtTen = findViewById(R.id.edtTenDangNhap);
        edtMatKhau = findViewById(R.id.edtMatKhau);
        chkGhiNho = findViewById(R.id.chkGhiNho);
        String tenDaNho = PhienDangNhap.layTenGhiNho(this);
        chkGhiNho.setChecked(!tenDaNho.isEmpty());
        if (!tenDaNho.isEmpty()) {
            edtTen.setText(tenDaNho);
            edtMatKhau.requestFocus();
        }

        findViewById(R.id.btnDangNhap).setOnClickListener(v -> dangNhap());
        edtMatKhau.setOnEditorActionListener((v, hanhDong, e) -> {
            if (hanhDong == EditorInfo.IME_ACTION_DONE) { dangNhap(); return true; }
            return false;
        });
        findViewById(R.id.txtQuenMatKhau).setOnClickListener(v -> startActivity(new Intent(this, QuenMatKhauActivity.class)));
        findViewById(R.id.txtDangKy).setOnClickListener(v -> startActivity(new Intent(this, DangKyActivity.class)));
        // Lần đầu mở app: hiện Hướng dẫn sử dụng trước (đóng hướng dẫn là quay về đây)
        if (!HuongDanActivity.daXem(this)) startActivity(new Intent(this, HuongDanActivity.class));
    }

    // ==================== 2. ĐĂNG NHẬP VÀ CHUYỂN MÀN HÌNH THEO VAI TRÒ ====================

    private void dangNhap() {
        String ten = edtTen.getText().toString().trim();
        String mk = edtMatKhau.getText().toString();
        if (ten.isEmpty()) { edtTen.setError("Nhập tên đăng nhập"); return; }
        if (mk.isEmpty()) { edtMatKhau.setError("Nhập mật khẩu"); return; }

        // (3) Hỏi CSDL: đúng tên và mật khẩu thì trả về người dùng, sai thì trả về null
        NguoiDung nd = new TaiKhoanDao(this).dangNhap(ten, mk);
        if (nd == null) {
            thongBao("Sai tên đăng nhập hoặc mật khẩu");
            return;
        }
        // (4) Lưu phiên (kèm lựa chọn Ghi nhớ) rồi vào trang chính
        PhienDangNhap.luu(this, nd, chkGhiNho.isChecked());
        PhienDangNhap.ghiNhoTen(this, chkGhiNho.isChecked() ? ten : "");
        // Chủ cửa hàng vẫn dùng mật khẩu được cấp sẵn (123456) -> nhắc đổi mật khẩu ở Bảng điều khiển
        moTrangChinh(PhienDangNhap.laChuCuaHang(this) && DuLieuMau.MAT_KHAU_MAC_DINH.equals(mk));
    }

    // (5) Chọn trang chính theo vai trò. nhacDoiMatKhau = true thì Bảng điều khiển hiện hộp thoại nhắc đổi mật khẩu.
    private void moTrangChinh() { moTrangChinh(false); }

    private void moTrangChinh(boolean nhacDoiMatKhau) {
        Class<?> man = PhienDangNhap.laChuCuaHang(this) ? BangDieuKhienActivity.class : TrangChuActivity.class;
        startActivity(new Intent(this, man).putExtra(HangSo.EXTRA_NHAC_DOI_MAT_KHAU, nhacDoiMatKhau));
        finish();
    }

    // ==================== 3. ĐĂNG XUẤT (CÁC MÀN HÌNH KHÁC GỌI) ====================
    // Dùng ở Bảng điều khiển (chủ) và Tài khoản (khách): xóa phiên, đóng hết màn hình, về Đăng nhập
    public static void dangXuat(Activity a) {
        PhienDangNhap.dangXuat(a);
        Intent it = new Intent(a, DangNhapActivity.class);
        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(it);
    }
}
