package com.example.bookie.taikhoan;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import com.example.bookie.R;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.LienHe;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.model.CuaHang;
import com.example.bookie.chung.model.NguoiDung;
import com.example.bookie.hethong.HeThongDao;

// =====================================================================================================
// PHỤ TRÁCH: Ly · Issue #13 [FR-03] Quên và đổi mật khẩu qua email. Layout: res/layout/tk_quen_mat_khau.xml
// CHỨC NĂNG MỚI TRONG FILE: Ly · Issue #37 (quên mật khẩu bằng mã 6 số)
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Người dùng quên mật khẩu thì nhận MÃ XÁC NHẬN 6 số qua email, rồi TỰ ĐẶT mật khẩu mới ngay trong app.
//   Trước đây app gửi luôn mật khẩu tạm trong email: ai đọc được email là đăng nhập được, và thư hay bị coi là thư rác.
//   Cách mới an toàn hơn:
//     - Email chỉ có mã, không có mật khẩu. Mã hết hạn sau 10 phút và chỉ dùng được 1 lần.
//     - CSDL chỉ lưu BẢN BĂM của mã (SHA-256 kèm muối, giống mật khẩu), không lưu mã thật.
//     - Nhập sai 5 lần thì mã bị hủy, phải gửi mã mới (chống đoán mò).
//     - Mật khẩu cũ vẫn dùng được cho tới khi đặt xong mật khẩu mới (người khác bấm "Quên mật khẩu" cũng không khóa được tài khoản).
//
// LUỒNG CHẠY
//   Mở từ: chữ "Quên mật khẩu?" ở DangNhapActivity.
//   (1) Nhập tên đăng nhập hoặc email, bấm "Gửi mã xác nhận" -> TaiKhoanDao.layTheoTenHoacEmail(). Không có thì báo lỗi dưới ô.
//   (2) Hộp thoại hỏi lại -> "Gửi email": MatKhauHelper.taoMaXacNhan() tạo mã -> TaiKhoanDao.luuMaKhoiPhuc() lưu bản băm
//       + hạn dùng -> LienHe.guiEmail() mở ứng dụng email đã điền sẵn (Intent ACTION_SENDTO) -> hiện Bước 2.
//   (3) Bước 2: nhập mã + mật khẩu mới + nhập lại -> TaiKhoanDao.kiemTraMaKhoiPhuc():
//       đúng -> datMatKhau() (đồng thời xóa mã) -> ghi lịch sử -> đóng màn hình, quay về Đăng nhập.
//       sai / hết hạn -> báo lỗi dưới ô mã; sai 5 lần -> xoaMaKhoiPhuc().
// =====================================================================================================
public class QuenMatKhauActivity extends ManHinhCoBan {

    // Màn hình dùng được khi CHƯA đăng nhập (xem ManHinhCoBan.canDangNhap)
    @Override
    protected boolean canDangNhap() {
        return false;
    }

    private TaiKhoanDao dao;
    private int idTaiKhoan = -1;      // tài khoản đang khôi phục, -1 là chưa gửi mã
    private String emailDaGui = "";
    private int soLanSai = 0;
    private TextInputLayout oTen, oMa, oMoi, oNhapLai;

    // ==================== 1. KHỞI TẠO ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tk_quen_mat_khau);
        datThanhTieuDe("Quên mật khẩu", true);
        dao = new TaiKhoanDao(this);
        oTen = findViewById(R.id.oTenDangNhap);
        oMa = findViewById(R.id.oMa);
        oMoi = findViewById(R.id.oMatKhauMoi);
        oNhapLai = findViewById(R.id.oNhapLai);
        findViewById(R.id.btnGui).setOnClickListener(v -> guiMa());
        findViewById(R.id.btnDatLai).setOnClickListener(v -> datLai());
        // Xoay màn hình thì Android tạo lại Activity: lấy lại tài khoản đang khôi phục để không mất Bước 2
        if (savedInstanceState != null && savedInstanceState.getInt("id", -1) != -1) {
            idTaiKhoan = savedInstanceState.getInt("id");
            emailDaGui = savedInstanceState.getString("email", "");
            soLanSai = savedInstanceState.getInt("sai", 0);
            hienBuoc2();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("id", idTaiKhoan);
        outState.putString("email", emailDaGui);
        outState.putInt("sai", soLanSai);
    }

    // ==================== 2. BƯỚC 1: TẠO MÃ, LƯU BẢN BĂM, SOẠN EMAIL ====================

    private void guiMa() {
        oTen.setError(null);
        String ten = oTen.getEditText().getText().toString().trim();
        if (ten.isEmpty()) { oTen.setError("Nhập tên đăng nhập hoặc email"); return; }
        // (1) Tìm tài khoản theo tên đăng nhập hoặc email
        NguoiDung nd = dao.layTheoTenHoacEmail(ten);
        if (nd == null) {
            oTen.setError("Không tìm thấy tài khoản có tên đăng nhập hoặc email này");
            return;
        }
        // (2) Hỏi lại trước khi soạn email
        new MaterialAlertDialogBuilder(this)
                .setTitle("Gửi mã xác nhận?")
                .setMessage("BOOKIE sẽ soạn sẵn email chứa mã xác nhận gửi tới " + nd.getEmail()
                        + ". Mã dùng được trong " + HangSo.PHUT_HET_HAN_MA + " phút. Mật khẩu hiện tại vẫn giữ nguyên.")
                .setPositiveButton("Gửi email", (d, w) -> {
                    String ma = MatKhauHelper.taoMaXacNhan();
                    dao.luuMaKhoiPhuc(nd.getId(), ma, System.currentTimeMillis() + HangSo.PHUT_HET_HAN_MA * 60_000);
                    new HeThongDao(this).ghiLichSu(HangSo.LS_TAI_KHOAN, "đã gửi mã xác nhận quên mật khẩu cho " + nd.getTenDangNhap());
                    LienHe.guiEmail(this, new String[]{nd.getEmail()}, null,
                            "BOOKIE - Mã xác nhận đặt lại mật khẩu cho tài khoản " + nd.getTenDangNhap(), noiDungEmail(nd, ma));
                    idTaiKhoan = nd.getId();
                    emailDaGui = nd.getEmail();
                    soLanSai = 0;
                    hienBuoc2();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    // Nội dung email viết rõ ràng, có tên người nhận, lý do gửi, thông tin cửa hàng và KHÔNG chứa mật khẩu.
    // Thư như vậy ít bị Gmail coi là thư rác hơn thư chỉ có một dãy số.
    private String noiDungEmail(NguoiDung nd, String ma) {
        CuaHang ch = new HeThongDao(this).layThongTinCuaHang();
        return "Chào " + nd.getHoTen() + ",\n\n"
                + "Bạn vừa yêu cầu đặt lại mật khẩu cho tài khoản \"" + nd.getTenDangNhap() + "\" trên ứng dụng BOOKIE.\n\n"
                + "Mã xác nhận của bạn là: " + ma + "\n"
                + "Mã dùng được trong " + HangSo.PHUT_HET_HAN_MA + " phút và chỉ dùng một lần.\n\n"
                + "Cách dùng: mở BOOKIE, ở màn hình Quên mật khẩu nhập mã này rồi tự đặt mật khẩu mới.\n"
                + "BOOKIE không bao giờ hỏi mật khẩu của bạn qua email.\n"
                + "Nếu bạn không yêu cầu, hãy bỏ qua thư này. Mật khẩu hiện tại của bạn vẫn giữ nguyên.\n\n"
                + "Trân trọng,\n" + ch.ten + "\nHotline: " + ch.soDienThoai + " · Email: " + ch.email;
    }

    private void hienBuoc2() {
        findViewById(R.id.lnBuoc2).setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.txtDaGui)).setText("Đã soạn email gửi mã tới " + emailDaGui
                + ". Mở hộp thư, lấy mã 6 số rồi nhập vào ô dưới đây.");
        oMa.requestFocus();
    }

    // ==================== 3. BƯỚC 2: KIỂM TRA MÃ, ĐẶT MẬT KHẨU MỚI ====================

    private void datLai() {
        oMa.setError(null);
        oMoi.setError(null);
        oNhapLai.setError(null);
        String ma = oMa.getEditText().getText().toString().trim();
        String moi = oMoi.getEditText().getText().toString();
        String nhapLai = oNhapLai.getEditText().getText().toString();
        // (1) Kiểm tra ô nhập trước, sai ở đâu dừng ở đó
        if (!ma.matches("\\d{6}")) { oMa.setError("Mã gồm 6 chữ số"); return; }
        if (moi.length() < 6) { oMoi.setError("Ít nhất 6 ký tự"); return; }
        if (!moi.equals(nhapLai)) { oNhapLai.setError("Hai mật khẩu chưa khớp"); return; }
        // (2) Kiểm tra mã với bản băm trong CSDL
        int kq = dao.kiemTraMaKhoiPhuc(idTaiKhoan, ma);
        if (kq == TaiKhoanDao.MA_KHONG_CO) { oMa.setError("Mã đã bị hủy. Bấm Gửi mã xác nhận để nhận mã mới"); return; }
        if (kq == TaiKhoanDao.MA_HET_HAN) { oMa.setError("Mã đã hết hạn. Bấm Gửi mã xác nhận để nhận mã mới"); return; }
        if (kq == TaiKhoanDao.MA_SAI) {
            soLanSai++;
            if (soLanSai >= HangSo.SO_LAN_NHAP_SAI_TOI_DA) {
                dao.xoaMaKhoiPhuc(idTaiKhoan);
                oMa.setError("Nhập sai " + soLanSai + " lần, mã đã bị hủy. Bấm Gửi mã xác nhận để nhận mã mới");
            } else {
                oMa.setError("Mã không đúng (còn " + (HangSo.SO_LAN_NHAP_SAI_TOI_DA - soLanSai) + " lần thử)");
            }
            return;
        }
        // (3) Mã đúng: lưu mật khẩu mới (datMatKhau xóa luôn mã) rồi quay về Đăng nhập
        dao.datMatKhau(idTaiKhoan, moi);
        new HeThongDao(this).ghiLichSu(HangSo.LS_TAI_KHOAN, "đã đặt lại mật khẩu bằng mã xác nhận");
        thongBao("Đã đặt mật khẩu mới. Hãy đăng nhập lại");
        finish();
    }
}
