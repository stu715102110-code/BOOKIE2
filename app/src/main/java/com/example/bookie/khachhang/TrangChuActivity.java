package com.example.bookie.khachhang;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.bookie.R;
import com.example.bookie.chung.BiaSach;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.ThoiGian;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.PhienDangNhap;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.DaXemActivity;
import com.example.bookie.hethong.GiaHelper;
import com.example.bookie.hethong.HeThongDao;
import com.example.bookie.sach.SachDao;
import com.example.bookie.taikhoan.TaiKhoanActivity;
import com.example.bookie.taikhoan.AnhDaiDien;

import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Hiền · Issue #20 [FR-08] Trang chủ khách hàng và tìm kiếm
// CHỨC NĂNG MỚI TRONG FILE: Lâm · Issue #48 (kệ Sách mới tháng, nút Giữ sách)
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Trang chủ khách hàng và tìm kiếm không dấu; kệ Đang giảm giá (dữ liệu từ #18) / Bán chạy / Bạn vừa xem (#22),
//   lọc theo thể loại và lưới tất cả sách.
//
// LUỒNG CHẠY
//   Mở từ: DangNhapActivity / DangKyActivity khi là Khách hàng, hoặc tab "Trang chủ" ở thanh dưới.
//   (1) onCreate (chạy 1 lần): gắn thanh dưới, lời chào, GridView + LuoiSachAdapter, ô tìm kiếm, tạo chip thể loại.
//   (2) onResume (mỗi lần quay lại): taiCacKe() nạp 3 kệ ngang (Đang giảm giá, Bán chạy, Bạn vừa xem) + locLuoi().
//   (3) Gõ ô tìm (TextWatcher) hoặc chạm chip thể loại -> locLuoi(): lọc thể loại -> adapter.capNhat()
//       -> adapter.getFilter().filter(tuKhoa) tìm không dấu -> callback cập nhật tiêu đề và chữ "Không tìm thấy".
//       Đang tìm thì ẩn 3 kệ, chỉ hiện lưới kết quả.
//   (4) Chạm một sách (ở kệ hoặc ở lưới) -> moChiTiet() -> ChiTietSachActivity.
//   (5) Chạm avatar -> TaiKhoanActivity; mục "Bạn vừa xem" -> DaXemActivity.
// =====================================================================================================
public class TrangChuActivity extends ManHinhCoBan {
    private SachDao sachDao;
    private HeThongDao heThongDao;
    private KhachHangDao khachHangDao;
    private LuoiSachAdapter adapter;
    private EditText edtTim;
    private String tuKhoa = "";
    private String theLoai = null;          // null = tất cả
    private final List<TextView> chipTheLoai = new ArrayList<>();

    // ==================== 1. KHỞI TẠO MÀN HÌNH ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.kh_trang_chu);
        // (1) Dựng giao diện một lần
        ThanhDuoi.gan(this, ThanhDuoi.TRANG_CHU);
        sachDao = new SachDao(this);
        heThongDao = new HeThongDao(this);
        khachHangDao = new KhachHangDao(this);

        String hoTen = PhienDangNhap.layHoTen(this);
        ((TextView) findViewById(R.id.txtChao)).setText("Chào " + hoTen + ",");
        // Ảnh đại diện (hoặc chữ cái đầu) được nạp ở onResume, để đổi ảnh bên Tài khoản xong quay lại là thấy ngay
        findViewById(R.id.khungAvatar).setOnClickListener(v -> startActivity(new Intent(this, TaiKhoanActivity.class)));

        GridView gv = findViewById(R.id.gvSach);
        adapter = new LuoiSachAdapter(this, new ArrayList<>());
        gv.setAdapter(adapter);
        gv.setOnItemClickListener((p, v, vt, id) -> moChiTiet(adapter.getItem(vt)));

        edtTim = findViewById(R.id.edtTimKiem);
        View xoaTim = findViewById(R.id.btnXoaTim);
        edtTim.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                tuKhoa = s.toString().trim();
                xoaTim.setVisibility(tuKhoa.isEmpty() ? View.GONE : View.VISIBLE);
                locLuoi();
            }
        });
        xoaTim.setOnClickListener(v -> edtTim.setText(""));
        findViewById(R.id.xemVuaXem).setOnClickListener(v -> startActivity(new Intent(this, DaXemActivity.class)));

        taoChipTheLoai();
    }

    @Override
    protected void onResume() {
        super.onResume();
        AnhDaiDien.hien(this, findViewById(R.id.txtAvatar), findViewById(R.id.imgAvatar));
        baoDonBiHuy();
        // (2) Mỗi lần quay lại: nạp lại các kệ (ví dụ vừa xem thêm một sách) và lưới sách
        taiCacKe();
        locLuoi();
    }

    // Đơn giữ sách quá hạn lấy thì tự hủy; khách được báo 1 lần "đơn đặt sách đã hủy"
    private void baoDonBiHuy() {
        GioHangDao dao = new GioHangDao(this);
        dao.huyQuaHan();
        java.util.List<GioHangDao.DonGiu> huy = dao.layDonMoiBiHuy();
        if (huy.isEmpty()) return;
        StringBuilder sb = new StringBuilder();
        for (GioHangDao.DonGiu d : huy) sb.append("• Đơn #").append(d.id).append(" (").append(d.tongCuon()).append(" cuốn): ")
                .append(d.lyDoHuy == null ? "đã hủy" : d.lyDoHuy).append("\n");
        dao.danhDauDaBao();
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Đơn đặt sách đã hủy")
                .setMessage(sb.toString().trim() + "\n\nBạn có thể đặt giữ lại trong Giỏ hàng.")
                .setPositiveButton("Đã hiểu", null)
                .setNeutralButton("Mở giỏ hàng", (d, w) -> startActivity(new Intent(this, GioHangActivity.class)))
                .show();
    }

    // ==================== 2. CHIP LỌC THỂ LOẠI ====================

    private void taoChipTheLoai() {
        LinearLayout ln = findViewById(R.id.lnTheLoai);
        String[] ds = new String[HangSo.THE_LOAI.length + 1];
        ds[0] = "Tất cả";
        System.arraycopy(HangSo.THE_LOAI, 0, ds, 1, HangSo.THE_LOAI.length);
        for (int i = 0; i < ds.length; i++) {
            TextView c = new TextView(this);
            c.setText(ds[i]);
            c.setBackgroundResource(R.drawable.nen_chip);
            c.setTextColor(ContextCompat.getColorStateList(this, R.color.chu_chip));
            c.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            c.setTypeface(null, android.graphics.Typeface.BOLD);
            c.setGravity(Gravity.CENTER);
            c.setPadding(dp(16), 0, dp(16), 0);
            final String chon = i == 0 ? null : ds[i];
            c.setOnClickListener(v -> {
                theLoai = chon;
                locLuoi();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36));
            lp.setMarginEnd(dp(8));
            ln.addView(c, lp);
            chipTheLoai.add(c);
        }
    }

    // ==================== 3. CÁC KỆ CUỘN NGANG: SÁCH MỚI THÁNG NÀY, ĐANG GIẢM GIÁ, BÁN CHẠY, BẠN VỪA XEM ====================

    private void taiCacKe() {
        // Sách mới tháng N: giống banner bên chủ, lấy sách đang bán có ngày nhập từ ngày 1 tháng này
        String dauThang = ThoiGian.dauThang();
        List<Sach> moi = new ArrayList<>();
        for (Sach s : new com.example.bookie.sach.SachDao(this).layTatCa())
            if (HangSo.DANG_BAN.equals(s.getTrangThai()) && s.getNgayNhap() != null && s.getNgayNhap().compareTo(dauThang) >= 0) moi.add(s);
        ((TextView) findViewById(R.id.txtTieuDeSachMoi)).setText("Sách mới tháng " + (java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1) + " (" + moi.size() + ")");
        doKe(R.id.mucSachMoi, R.id.lnSachMoi, moi);
        doKe(R.id.mucGiamGia, R.id.lnGiamGia, heThongDao.laySachDangGiam());
        doKe(R.id.mucBanChay, R.id.lnBanChay, khachHangDao.layBanChay(8));
        doKe(R.id.mucVuaXem, R.id.lnVuaXem, heThongDao.laySachVuaXem(10));
    }

    // Đổ sách vào một kệ cuộn ngang; kệ trống thì ẩn cả mục
    private void doKe(int idMuc, int idKe, List<Sach> ds) {
        findViewById(idMuc).setVisibility(ds.isEmpty() ? View.GONE : View.VISIBLE);
        LinearLayout ke = findViewById(idKe);
        ke.removeAllViews();
        for (Sach s : ds) {
            View v = getLayoutInflater().inflate(R.layout.kh_item_ngang, ke, false);
            BiaSach.hien(v, s);
            ((TextView) v.findViewById(R.id.txtTen)).setText(s.getTenSach());
            ((TextView) v.findViewById(R.id.txtGiaMoi)).setText(GiaHelper.dinhDang(GiaHelper.giaBan(s)));
            TextView nhan = v.findViewById(R.id.txtNhanGiam);
            if (s.dangGiam()) {
                nhan.setText("-" + s.getPhanTramGiam() + "%");
                nhan.setVisibility(View.VISIBLE);
            }
            v.setOnClickListener(x -> moChiTiet(s));
            ke.addView(v);
        }
    }

    // ==================== 4. LƯỚI TẤT CẢ SÁCH VÀ TÌM KIẾM ====================
    // (3) Lọc lưới sách theo thể loại và từ khóa
    private void locLuoi() {
        for (int i = 0; i < chipTheLoai.size(); i++) {
            String ten = i == 0 ? null : HangSo.THE_LOAI[i - 1];
            chipTheLoai.get(i).setSelected(theLoai == null ? ten == null : theLoai.equals(ten));
        }
        // Lọc theo thể loại trước, rồi tìm theo từ khóa bằng getFilter() của Adapter (slide Tuần 3)
        List<Sach> goc = sachDao.layDangBan();
        List<Sach> kq = new ArrayList<>();
        for (Sach s : goc) if (theLoai == null || theLoai.equals(s.getTheLoai())) kq.add(s);
        adapter.capNhat(kq);
        findViewById(R.id.lnCacMuc).setVisibility(tuKhoa.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.getFilter().filter(tuKhoa, soKetQua -> {
            ((TextView) findViewById(R.id.txtTieuDeLuoi)).setText(tuKhoa.isEmpty()
                    ? "Tất cả sách" : "Kết quả cho \"" + tuKhoa + "\" (" + soKetQua + ")");
            TextView trong = findViewById(R.id.txtTrong);
            trong.setText("Không tìm thấy sách phù hợp.\nThử gõ không dấu, ví dụ \"dac nhan tam\".");
            trong.setVisibility(soKetQua == 0 ? View.VISIBLE : View.GONE);
        });
    }

    // ==================== 5. MỞ CHI TIẾT SÁCH VÀ HÀM PHỤ ====================
    // (4) Mở Chi tiết sách, gửi id sách qua Intent
    private void moChiTiet(Sach s) {
        startActivity(new Intent(this, ChiTietSachActivity.class).putExtra(HangSo.EXTRA_SACH_ID, s.getId()));
    }

    private int dp(int x) {
        return Math.round(x * getResources().getDisplayMetrics().density);
    }
}
