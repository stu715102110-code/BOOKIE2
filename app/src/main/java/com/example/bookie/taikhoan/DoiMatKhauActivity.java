package com.example.bookie.taikhoan;

import android.os.Bundle;

import com.example.bookie.R;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.PhienDangNhap;
import com.example.bookie.hethong.HeThongDao;
import com.google.android.material.textfield.TextInputLayout;

// =====================================================================================================
// PHỤ TRÁCH: Ly · Issue #13 [FR-03] Quên và đổi mật khẩu qua email
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Đổi mật khẩu cho người đang đăng nhập (cả chủ và khách).
//
// LUỒNG CHẠY
//   Mở từ: menu "Đổi mật khẩu" ở BangDieuKhienActivity (chủ) hoặc dòng "Đổi mật khẩu" ở TaiKhoanActivity (khách).
//   (1) Bấm "Lưu" -> kiểm tra: mật khẩu cũ đúng (TaiKhoanDao.kiemTraMatKhau), mật khẩu mới từ 6 ký tự,
//       khác mật khẩu cũ, hai ô mới khớp nhau. Sai ô nào báo lỗi ô đó và dừng.
//   (2) Đúng hết -> TaiKhoanDao.datMatKhau() lưu bản băm mới -> ghi lịch sử -> finish() quay về màn hình trước.
// =====================================================================================================
public class DoiMatKhauActivity extends ManHinhCoBan {

    // ==================== 1. KHỞI TẠO: KIỂM TRA VÀ ĐỔI MẬT KHẨU ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tk_doi_mat_khau);
        datThanhTieuDe("Đổi mật khẩu", true);
        TextInputLayout oCu = findViewById(R.id.oMatKhauCu);
        TextInputLayout oMoi = findViewById(R.id.oMatKhauMoi);
        TextInputLayout oNhapLai = findViewById(R.id.oNhapLai);

        findViewById(R.id.btnLuu).setOnClickListener(v -> {
            oCu.setError(null);
            oMoi.setError(null);
            oNhapLai.setError(null);
            String cu = oCu.getEditText().getText().toString();
            String moi = oMoi.getEditText().getText().toString();
            String nhapLai = oNhapLai.getEditText().getText().toString();
            int id = PhienDangNhap.layId(this);
            TaiKhoanDao dao = new TaiKhoanDao(this);

            // (1) Kiểm tra lần lượt, sai ở đâu dừng ở đó
            if (!dao.kiemTraMatKhau(id, cu)) { oCu.setError("Mật khẩu hiện tại không đúng"); return; }
            if (moi.length() < 6) { oMoi.setError("Ít nhất 6 ký tự"); return; }
            if (moi.equals(cu)) { oMoi.setError("Mật khẩu mới phải khác mật khẩu cũ"); return; }
            if (!moi.equals(nhapLai)) { oNhapLai.setError("Hai mật khẩu chưa khớp"); return; }

            // (2) Lưu mật khẩu mới
            dao.datMatKhau(id, moi);
            new HeThongDao(this).ghiLichSu(HangSo.LS_TAI_KHOAN, "đã đổi mật khẩu");
            thongBao("Đã đổi mật khẩu");
            finish();
        });
    }
}
