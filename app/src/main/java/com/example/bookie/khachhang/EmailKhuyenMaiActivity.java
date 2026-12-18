package com.example.bookie.khachhang;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.TextView;

import com.example.bookie.R;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.LienHe;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.model.CuaHang;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.GiaHelper;
import com.example.bookie.hethong.HeThongDao;

import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Hiền · Issue #23 [FR-17] Gửi email thông báo khuyến mãi cho khách
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Chủ cửa hàng gửi email khuyến mãi cho mọi khách (BCC để khách không thấy email của nhau).
//
// LUỒNG CHẠY
//   Mở từ: menu 3 chấm > "Gửi email khuyến mãi" ở BangDieuKhienActivity (Lâm).
//   (1) onCreate: lấy thông tin cửa hàng, email mọi khách (KhachHangDao) và sách đang giảm (HeThongDao).
//   (2) Tự soạn sẵn tiêu đề và nội dung từ danh sách sách đang giảm; chủ cửa hàng sửa lại được trước khi gửi.
//   (3) Bấm "Gửi" -> LienHe.guiEmail(): mở ứng dụng email, người nhận là email cửa hàng, khách để ở BCC.
//       Mở được ứng dụng email thì ghi lịch sử. Người gửi là tài khoản Gmail đang đăng nhập trên máy.
//   App không tự gửi email ngầm: muốn vậy phải dùng SMTP với mật khẩu ứng dụng, không được đưa mật khẩu lên GitHub.
// =====================================================================================================
public class EmailKhuyenMaiActivity extends ManHinhCoBan {

    // ==================== 1. KHỞI TẠO: SOẠN NỘI DUNG VÀ GỬI EMAIL ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.kh_email_khuyen_mai);
        datThanhTieuDe("Email khuyến mãi", true);
        HeThongDao heThong = new HeThongDao(this);
        CuaHang ch = heThong.layThongTinCuaHang();
        List<String> email = new KhachHangDao(this).layEmailKhachHang();
        List<Sach> giam = heThong.laySachDangGiam();

        ((TextView) findViewById(R.id.txtSoNguoiNhan)).setText("Gửi tới " + email.size() + " khách hàng (BCC)");
        ((TextView) findViewById(R.id.txtNguoiNhan)).setText(TextUtils.join(", ", email));

        // (2) Soạn sẵn tiêu đề và nội dung
        EditText edtTieuDe = findViewById(R.id.edtTieuDe);
        EditText edtNoiDung = findViewById(R.id.edtNoiDung);
        edtTieuDe.setText("[" + ch.ten + "] Sách đang giảm giá tuần này");
        StringBuilder sb = new StringBuilder("Chào bạn,\n\n");
        if (giam.isEmpty()) {
            sb.append("(Hiện chưa có sách nào giảm giá. Vào Khuyến mãi để đặt % giảm trước khi gửi.)\n");
        } else {
            sb.append(ch.ten).append(" đang có ưu đãi:\n");
            for (Sach s : giam) {
                sb.append("• ").append(s.getTenSach()).append(" – ").append(s.getTacGia()).append(": ")
                        .append(GiaHelper.dinhDang(GiaHelper.giaBan(s))).append(" (giảm ").append(s.getPhanTramGiam())
                        .append("%, giá gốc ").append(GiaHelper.dinhDang(s.getGiaTien())).append(")\n");
            }
        }
        sb.append("\nGhé cửa hàng tại ").append(ch.diaChi).append(" hoặc gọi ").append(ch.soDienThoai).append(".\n\nThân mến,\n").append(ch.ten);
        edtNoiDung.setText(sb.toString());

        // (3) Mở Gmail: người nhận là email cửa hàng, khách ở BCC. Người gửi là tài khoản Gmail đang đăng nhập trên máy.
        findViewById(R.id.btnGui).setOnClickListener(v -> {
            if (email.isEmpty()) { thongBao("Chưa có khách hàng nào"); return; }
            String[] den = TextUtils.isEmpty(ch.email) ? null : new String[]{ch.email};
            boolean moDuoc = LienHe.guiEmail(this, den, email.toArray(new String[0]),
                    edtTieuDe.getText().toString(), edtNoiDung.getText().toString());
            if (moDuoc) heThong.ghiLichSu(HangSo.LS_EMAIL, "đã soạn email khuyến mãi gửi " + email.size() + " khách");
        });
    }
}
