package com.example.bookie.taikhoan;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;

import com.example.bookie.R;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.PhienDangNhap;
import com.example.bookie.hethong.HeThongDao;
import com.example.bookie.khachhang.TrangChuActivity;
import com.google.android.material.textfield.TextInputLayout;

// =====================================================================================================
// PHỤ TRÁCH: Ly · Issue #12 [FR-02] Đăng ký, phân quyền và đăng xuất
// CHỨC NĂNG MỚI TRONG FILE: Ly · Issue #38
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Đăng ký tài khoản khách hàng. Đăng ký xong thì đăng nhập luôn.
//
// LUỒNG CHẠY
//   Mở từ: chữ "Đăng ký" ở DangNhapActivity.
//   (1) onCreate: hiện tk_dang_ky, có nút quay lại trên thanh tiêu đề.
//   (2) Bấm "Đăng ký" -> dangKy(): kiểm tra từng ô (BR-01: tên không trùng, mật khẩu từ 6 ký tự, email đúng dạng).
//       Ô nào sai thì báo lỗi ngay dưới ô đó và dừng.
//   (3) Hợp lệ -> TaiKhoanDao.dangKy() lưu tài khoản vai trò Khách (mật khẩu băm kèm muối).
//   (4) PhienDangNhap.luu(..., true) -> ghi lịch sử -> mở TrangChuActivity và đóng hết màn hình cũ (CLEAR_TASK)
//       để bấm Back không quay lại form đăng ký.
// =====================================================================================================
public class DangKyActivity extends ManHinhCoBan {

    // Màn hình dùng được khi CHƯA đăng nhập (xem ManHinhCoBan.canDangNhap)
    @Override
    protected boolean canDangNhap() {
        return false;
    }
    private TextInputLayout oHoTen, oEmail, oTen, oMatKhau, oNhapLai;

    // ==================== 1. KHỞI TẠO ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tk_dang_ky);
        datThanhTieuDe("Đăng ký", true);
        oHoTen = findViewById(R.id.oHoTen);
        oEmail = findViewById(R.id.oEmail);
        oTen = findViewById(R.id.oTenDangNhap);
        oMatKhau = findViewById(R.id.oMatKhau);
        oNhapLai = findViewById(R.id.oNhapLai);
        findViewById(R.id.btnDangKy).setOnClickListener(v -> dangKy());
    }

    private static String chu(TextInputLayout o) {
        return o.getEditText() == null ? "" : o.getEditText().getText().toString().trim();
    }

    // ==================== 2. KIỂM TRA VÀ TẠO TÀI KHOẢN ====================

    private void dangKy() {
        for (TextInputLayout o : new TextInputLayout[]{oHoTen, oEmail, oTen, oMatKhau, oNhapLai}) o.setError(null);
        String hoTen = chu(oHoTen), email = chu(oEmail), ten = chu(oTen), mk = chu(oMatKhau), nhapLai = chu(oNhapLai);
        TaiKhoanDao dao = new TaiKhoanDao(this);

        // (2) Kiểm tra dữ liệu từng ô
        boolean ok = true;
        if (hoTen.isEmpty()) { oHoTen.setError("Nhập họ tên"); ok = false; }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { oEmail.setError("Email không hợp lệ"); ok = false; }
        if (!ten.matches("[a-zA-Z0-9_]{4,20}")) { oTen.setError("4 - 20 ký tự, chỉ gồm chữ không dấu, số, dấu _"); ok = false; }
        else if (dao.tonTai(ten)) { oTen.setError("Tên đăng nhập đã có người dùng"); ok = false; }
        if (mk.length() < 6) { oMatKhau.setError("Ít nhất 6 ký tự"); ok = false; }
        if (!nhapLai.equals(mk)) { oNhapLai.setError("Hai mật khẩu chưa khớp"); ok = false; }
        if (!ok) return;

        // (3) Lưu tài khoản mới vào bảng NguoiDung
        if (dao.dangKy(hoTen, email, ten, mk) <= 0) {
            thongBao("Không tạo được tài khoản, thử lại sau");
            return;
        }
        // (4) Đăng nhập luôn rồi vào Trang chủ khách
        PhienDangNhap.luu(this, dao.layTheoTenDangNhap(ten), true); // đăng ký xong thì ghi nhớ luôn
        new HeThongDao(this).ghiLichSu(HangSo.LS_TAI_KHOAN, "đã tạo tài khoản mới");
        thongBao("Chào mừng " + hoTen + "!");
        Intent it = new Intent(this, TrangChuActivity.class);
        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(it);
    }
}
