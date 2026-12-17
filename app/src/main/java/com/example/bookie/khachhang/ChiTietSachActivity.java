package com.example.bookie.khachhang;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.view.MenuItemCompat;

import com.example.bookie.R;
import com.example.bookie.chung.BiaSach;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.LienHe;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.PhienDangNhap;
import com.example.bookie.chung.ThoiGian;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.GiaHelper;
import com.example.bookie.hethong.HeThongDao;
import com.example.bookie.quanly.BanSachActivity;
import com.example.bookie.sach.FormSachActivity;
import com.example.bookie.sach.SachAdapter;
import com.example.bookie.sach.SachDao;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

// =====================================================================================================
// PHỤ TRÁCH: Hiền · Issue #19 [FR-09] Màn hình Chi tiết sách
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Chi tiết sách. Mỗi lần mở: +1 lượt quan tâm; khách thì ghi vào "Bạn vừa xem" (#22).
//   Khách: nút Yêu thích (#21) và Thêm vào giỏ (#47). Chủ: nút Sửa (#14), Bán (#10) và nút Xóa trên thanh tiêu đề
//   (lấy theo bản anh trợ giảng, chi tiết sách có Sửa / Xóa).
//   Gọi tác giả (#19, đề 14 bắt buộc): dòng "SĐT tác giả" có nút Gọi, chỉ chủ cửa hàng thấy (khách thì ẩn).
//   Khách mua sách: gọi CSKH nhờ giữ sách, đến quầy lấy; chủ ghi bằng Bán sách tại quầy (app không giao hàng).
//
// LUỒNG CHẠY
//   Mở từ: chạm một sách ở BangDieuKhien, TrangChu, YeuThich, DaXem (luôn kèm EXTRA_SACH_ID).
//   (1) onCreate: đọc id sách, xem người đang đăng nhập có phải chủ không. Chỉ lần mở đầu (savedInstanceState == null):
//       +1 lượt quan tâm; khách thì ghi vào bảng LichSuXem (HeThongDao.ghiDaXem).
//   (2) onResume: đọc lại sách từ CSDL (có thể vừa sửa ở FormSach) -> hien(). Sách đã bị xóa thì đóng màn hình.
//   (3) hien(): đổ dữ liệu; 2 nút dưới đổi theo vai trò:
//       Chủ: "Sửa" -> FormSachActivity, "Bán sách" -> BanSachActivity.
//       Khách: "Yêu thích" -> KhachHangDao.doiYeuThich() rồi đổi icon tim; "Gọi CSKH" -> LienHe.goi (ACTION_DIAL) số cửa hàng.
//       Dòng SĐT tác giả (chỉ chủ): chạm -> LienHe.goi số tác giả.
//   (4) Chủ cửa hàng: biểu tượng thùng rác trên thanh tiêu đề -> hỏi lại -> SachDao.xoa() -> đóng màn hình.
// =====================================================================================================
public class ChiTietSachActivity extends ManHinhCoBan {
    private int id;
    private boolean laChu;
    private Sach s;
    private SachDao sachDao;
    private KhachHangDao khachHangDao;

    // ==================== 1. KHỞI TẠO VÀ ĐẾM LƯỢT XEM ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.kh_chi_tiet_sach);
        datThanhTieuDe("Chi tiết sách", true);
        id = getIntent().getIntExtra(HangSo.EXTRA_SACH_ID, -1);
        laChu = PhienDangNhap.laChuCuaHang(this);
        sachDao = new SachDao(this);
        khachHangDao = new KhachHangDao(this);
        // (1) Chỉ đếm lượt xem khi mở mới, không đếm khi xoay màn hình
        if (savedInstanceState == null) {
            sachDao.tangLuotQuanTam(id);
            if (!laChu) new HeThongDao(this).ghiDaXem(id);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // (2) Đọc lại sách mỗi lần quay về màn hình này
        s = sachDao.layTheoId(id);
        if (s == null) {          // sách vừa bị xóa
            finish();
            return;
        }
        hien();
    }

    // ==================== 2. HIỂN THỊ SÁCH VÀ 2 NÚT THEO VAI TRÒ ====================

    private void hien() {
        BiaSach.hien(findViewById(R.id.bia), s);
        ((TextView) findViewById(R.id.txtTen)).setText(s.getTenSach());
        ((TextView) findViewById(R.id.txtTacGia)).setText(s.getTacGia());
        GiaHelper.hienGia(findViewById(R.id.txtGiaMoi), findViewById(R.id.txtGiaGoc), s);
        TextView nhanGiam = findViewById(R.id.txtNhanGiam);
        nhanGiam.setText("-" + s.getPhanTramGiam() + "%");
        nhanGiam.setVisibility(s.dangGiam() ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.txtTheLoai)).setText(s.getTheLoai());
        SachAdapter.ganNhanTon(findViewById(R.id.txtTon), s);
        ((TextView) findViewById(R.id.txtNgayNhap)).setText(ThoiGian.hienNgay(s.getNgayNhap()));
        ((TextView) findViewById(R.id.txtTrangThai)).setText(s.getTrangThai());
        ((TextView) findViewById(R.id.txtLuotQuanTam)).setText(String.valueOf(s.getLuotQuanTam()));
        ((TextView) findViewById(R.id.txtSdt)).setText(s.getSdtTacGia());
        // Giới thiệu sách (giao diện mới): chưa có thì nhắc chủ bổ sung ở Form sách
        ((TextView) findViewById(R.id.txtMoTa)).setText(s.getMoTa().isEmpty()
                ? (laChu ? "Chưa có lời giới thiệu. Bấm \"Sửa\" để bổ sung." : "Chưa có lời giới thiệu cho cuốn sách này.")
                : s.getMoTa());
        // Gọi tác giả (đề 14): chỉ chủ cửa hàng thấy dòng SĐT tác giả và chạm để gọi (hỏi nhập thêm, tái bản)
        View hangSdt = findViewById(R.id.hangSdt);
        hangSdt.setVisibility(laChu ? View.VISIBLE : View.GONE);
        hangSdt.setOnClickListener(v -> LienHe.goi(this, s.getSdtTacGia()));

        MaterialButton phu = findViewById(R.id.btnPhu);
        MaterialButton chinh = findViewById(R.id.btnChinh);
        // (3) Nút dưới cùng khác nhau cho Chủ và Khách
        if (laChu) {
            phu.setText("Sửa");
            phu.setIconResource(R.drawable.ic_sua);
            phu.setOnClickListener(v -> startActivity(new Intent(this, FormSachActivity.class).putExtra(HangSo.EXTRA_SACH_ID, id)));
            chinh.setText("Bán sách");
            chinh.setIconResource(R.drawable.ic_gio_hang);
            chinh.setEnabled(!s.hetHang() && HangSo.DANG_BAN.equals(s.getTrangThai()));
            chinh.setOnClickListener(v -> startActivity(new Intent(this, BanSachActivity.class).putExtra(HangSo.EXTRA_SACH_ID, id)));
        } else {
            nutTim(phu);
            phu.setOnClickListener(v -> {
                boolean moi = khachHangDao.doiYeuThich(id);
                thongBao(moi ? "Đã thêm vào Yêu thích" : "Đã bỏ khỏi Yêu thích");
                nutTim(phu);
            });
            // Thêm vào giỏ hàng (thay cho Gọi CSKH): vào tab Giỏ hàng tích chọn rồi đặt giữ sách
            chinh.setText(s.hetHang() ? "Hết hàng" : "Thêm vào giỏ");
            chinh.setIconResource(R.drawable.ic_gio_hang);
            chinh.setEnabled(!s.hetHang() && HangSo.DANG_BAN.equals(s.getTrangThai()));
            chinh.setOnClickListener(v -> {
                String kq = new GioHangDao(this).themVaoGio(s);
                com.google.android.material.snackbar.Snackbar.make(v, kq, com.google.android.material.snackbar.Snackbar.LENGTH_LONG)
                        .setAction("Xem giỏ", x -> startActivity(new Intent(this, GioHangActivity.class))).show();
            });
        }
    }

    // ==================== 3. NÚT XÓA TRÊN THANH TIÊU ĐỀ (CHỈ CHỦ CỬA HÀNG) ====================

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (laChu) {
            MenuItem xoa = menu.add(Menu.NONE, R.id.mnXoaSach, Menu.NONE, "Xóa sách");
            xoa.setIcon(R.drawable.ic_xoa);
            xoa.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            // Biểu tượng gốc màu đen, tô trắng cho nổi trên thanh tiêu đề đỏ
            MenuItemCompat.setIconTintList(xoa, ColorStateList.valueOf(ContextCompat.getColor(this, R.color.trang)));
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() != R.id.mnXoaSach) return super.onOptionsItemSelected(item);
        // (4) Hỏi lại trước khi xóa, giống form sách
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xóa sách?")
                .setMessage("Xóa \"" + s.getTenSach() + "\" khỏi kho. Không thể hoàn tác.")
                .setPositiveButton("Xóa", (d, w) -> {
                    sachDao.xoa(s);
                    thongBao("Đã xóa sách");
                    finish();
                })
                .setNegativeButton("Hủy", null)
                .show();
        return true;
    }

    // ==================== 4. HÀM PHỤ ====================

    private void nutTim(MaterialButton b) {
        boolean thich = khachHangDao.daYeuThich(id);
        b.setText(thich ? "Đã yêu thích" : "Yêu thích");
        b.setIconResource(thich ? R.drawable.ic_tim : R.drawable.ic_tim_vien);
    }
}
