package com.example.bookie.hethong;

import android.os.Bundle;
import android.util.Patterns;

import com.example.bookie.R;
import com.example.bookie.chung.LienHe;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.model.CuaHang;
import com.google.android.material.textfield.TextInputLayout;

// =====================================================================================================
// PHỤ TRÁCH: Duyên · Issue #26 [FR-16] Thiết lập thông tin cửa hàng
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Thiết lập thông tin cửa hàng.
//
// LUỒNG CHẠY
//   Mở từ: menu 3 chấm > "Thiết lập cửa hàng" ở BangDieuKhienActivity (Lâm).
//   (1) onCreate: HeThongDao.layThongTinCuaHang() đổ vào 4 ô.
//   (2) Nút Gọi / Email để thử số điện thoại và email vừa nhập (LienHe).
//   (3) Bấm "Lưu" -> kiểm tra 4 ô -> HeThongDao.luuThongTinCuaHang() -> finish().
//   Tên cửa hàng hiện ở Bảng điều khiển, tab Tài khoản của khách và Email khuyến mãi.
// =====================================================================================================
public class CuaHangActivity extends ManHinhCoBan {
    private TextInputLayout oTen, oDiaChi, oSdt, oEmail;

    // ==================== 1. KHỞI TẠO: ĐỔ THÔNG TIN CỬA HÀNG VÀ GẮN NÚT LƯU ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ht_cua_hang);
        datThanhTieuDe("Thông tin cửa hàng", true);
        oTen = findViewById(R.id.oTen);
        oDiaChi = findViewById(R.id.oDiaChi);
        oSdt = findViewById(R.id.oSoDienThoai);
        oEmail = findViewById(R.id.oEmail);

        // (1) Đổ thông tin đang lưu vào form
        HeThongDao dao = new HeThongDao(this);
        CuaHang ch = dao.layThongTinCuaHang();
        oTen.getEditText().setText(ch.ten);
        oDiaChi.getEditText().setText(ch.diaChi);
        oSdt.getEditText().setText(ch.soDienThoai);
        oEmail.getEditText().setText(ch.email);

        findViewById(R.id.btnGoi).setOnClickListener(v -> LienHe.goi(this, chu(oSdt)));
        findViewById(R.id.btnEmail).setOnClickListener(v -> LienHe.guiEmail(this, new String[]{chu(oEmail)}, null, "Thử email cửa hàng", ""));
        // (3) Kiểm tra rồi lưu
        findViewById(R.id.btnLuu).setOnClickListener(v -> {
            for (TextInputLayout o : new TextInputLayout[]{oTen, oDiaChi, oSdt, oEmail}) o.setError(null);
            boolean ok = true;
            if (chu(oTen).isEmpty()) { oTen.setError("Nhập tên cửa hàng"); ok = false; }
            if (chu(oDiaChi).isEmpty()) { oDiaChi.setError("Nhập địa chỉ"); ok = false; }
            if (!chu(oSdt).matches("0\\d{9}")) { oSdt.setError("Gồm 10 số, bắt đầu bằng 0"); ok = false; }
            if (!Patterns.EMAIL_ADDRESS.matcher(chu(oEmail)).matches()) { oEmail.setError("Email không hợp lệ"); ok = false; }
            if (!ok) return;
            CuaHang moi = new CuaHang();
            moi.ten = chu(oTen);
            moi.diaChi = chu(oDiaChi);
            moi.soDienThoai = chu(oSdt);
            moi.email = chu(oEmail);
            dao.luuThongTinCuaHang(moi);
            thongBao("Đã lưu thông tin cửa hàng");
            finish();
        });
    }

    // ==================== 2. HÀM PHỤ ====================

    private static String chu(TextInputLayout o) {
        return o.getEditText() == null ? "" : o.getEditText().getText().toString().trim();
    }
}
