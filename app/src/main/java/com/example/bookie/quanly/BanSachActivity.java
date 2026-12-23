package com.example.bookie.quanly;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import com.example.bookie.R;
import com.example.bookie.chung.BiaSach;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.model.BanHang;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.GiaHelper;
import com.example.bookie.sach.SachAdapter;
import com.example.bookie.sach.SachDao;

import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Ly · Issue #10 [FR-13] Bán sách tại quầy
// CHỨC NĂNG MỚI TRONG FILE: Linh · Issue #39 (giảm giá mua nhiều)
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
    private SachDao sachDao;
    private BanHangDao banHangDao;   // lưu đơn bán, đọc đơn hôm nay (BanHangDao, cũng của Ly)
    private List<Sach> ds = new ArrayList<>();
    private Sach dangChon;
    private Spinner spnSach;
    private EditText edtSoLuong;
    private TextView txtThanhTien;

    // ==================== 1. KHỞI TẠO MÀN HÌNH BÁN SÁCH ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ql_ban_sach);
        datThanhTieuDe("Bán sách", true);
        sachDao = new SachDao(this);
        banHangDao = new BanHangDao(this);
        spnSach = findViewById(R.id.spnSach);
        edtSoLuong = findViewById(R.id.edtSoLuong);
        txtThanhTien = findViewById(R.id.txtThanhTien);

        spnSach.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int vt, long id) {
                dangChon = ds.get(vt);
                hienSach();
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });
        findViewById(R.id.btnBot).setOnClickListener(v -> doiSoLuong(-1));
        findViewById(R.id.btnThem).setOnClickListener(v -> doiSoLuong(+1));
        edtSoLuong.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { tinhTien(); }
        });
        findViewById(R.id.btnBan).setOnClickListener(v -> xacNhanBan());

        // (1) Nạp sách đang bán; mở từ Chi tiết sách thì chọn sẵn cuốn đó
        taiDanhSach(getIntent().getIntExtra(HangSo.EXTRA_SACH_ID, -1));
        hienDonHomNay();
    }

    // ==================== 2. CHỌN SÁCH VÀ SỐ LƯỢNG, TÍNH TIỀN ====================

    private void taiDanhSach(int idChon) {
        ds = sachDao.layDangBan();
        if (ds.isEmpty()) {
            thongBao("Chưa có sách đang bán");
            finish();
            return;
        }
        List<String> ten = new ArrayList<>();
        int vtChon = 0;
        for (int i = 0; i < ds.size(); i++) {
            Sach s = ds.get(i);
            ten.add(s.getTenSach() + (s.hetHang() ? "  (hết hàng)" : "  (còn " + s.getSoLuongTon() + ")"));
            if (s.getId() == idChon) vtChon = i;
        }
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, ten);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnSach.setAdapter(a);
        spnSach.setSelection(vtChon);
        dangChon = ds.get(vtChon);
        hienSach();
    }

    // (2) Hiện thông tin cuốn đang chọn
    private void hienSach() {
        Sach s = dangChon;
        BiaSach.hien(findViewById(R.id.bia), s);
        ((TextView) findViewById(R.id.txtTen)).setText(s.getTenSach());
        ((TextView) findViewById(R.id.txtTacGia)).setText(s.getTacGia());
        GiaHelper.hienGia(findViewById(R.id.txtGiaMoi), findViewById(R.id.txtGiaGoc), s);
        SachAdapter.ganNhanTon(findViewById(R.id.txtTon), s);
        edtSoLuong.setText(s.hetHang() ? "0" : "1");
        findViewById(R.id.btnBan).setEnabled(!s.hetHang());
        tinhTien();
    }

    private int soLuong() {
        try { return Integer.parseInt(edtSoLuong.getText().toString().trim()); } catch (NumberFormatException e) { return 0; }
    }

    private void doiSoLuong(int buoc) {
        int sl = Math.max(1, Math.min(dangChon.getSoLuongTon(), soLuong() + buoc));
        if (dangChon.hetHang()) sl = 0;
        if (buoc > 0 && soLuong() >= dangChon.getSoLuongTon()) thongBao("Chỉ còn " + dangChon.getSoLuongTon() + " cuốn");
        edtSoLuong.setText(String.valueOf(sl));
    }

    private void tinhTien() {
        if (dangChon == null) return;
        int sl = soLuong();
        txtThanhTien.setText(GiaHelper.dinhDang(GiaHelper.donGiaKhiMua(dangChon, sl) * Math.max(0, sl)));
        // Giảm giá khi mua nhiều: đang được giảm thì báo mức giảm, chưa đủ thì gợi ý mua thêm bao nhiêu cuốn
        int giam = GiaHelper.phanTramMuaNhieu(sl);
        TextView txtGiam = findViewById(R.id.txtGiamThem);
        if (giam > 0) {
            txtGiam.setText("Mua " + sl + " cuốn: giảm thêm " + giam + "% (" + GiaHelper.dinhDang(GiaHelper.donGiaKhiMua(dangChon, sl)) + "/cuốn)");
        } else if (sl > 0 && dangChon.getSoLuongTon() >= HangSo.MUA_NHIEU_MUC_1) {
            txtGiam.setText("Mua thêm " + (HangSo.MUA_NHIEU_MUC_1 - sl) + " cuốn để được giảm " + HangSo.GIAM_MUC_1 + "%");
        } else {
            txtGiam.setText("");
        }
        // Báo lỗi ngay khi gõ quá số tồn (trước đây phải bấm Bán mới biết). setError(null) là xóa lỗi.
        edtSoLuong.setError(sl > dangChon.getSoLuongTon() ? "Chỉ còn " + dangChon.getSoLuongTon() + " cuốn" : null);
    }

    // ==================== 3. XÁC NHẬN BÁN (LƯU ĐƠN, TRỪ KHO) ====================
    // (3) Kiểm tra số lượng rồi hỏi xác nhận
    private void xacNhanBan() {
        int sl = soLuong();
        if (sl <= 0) { thongBao("Số lượng phải lớn hơn 0"); return; }
        if (sl > dangChon.getSoLuongTon()) { thongBao("Chỉ còn " + dangChon.getSoLuongTon() + " cuốn, không bán quá số tồn"); return; }
        double tong = GiaHelper.donGiaKhiMua(dangChon, sl) * sl;
        int giam = GiaHelper.phanTramMuaNhieu(sl);
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xác nhận bán")
                .setMessage(sl + " × " + dangChon.getTenSach() + (giam > 0 ? "\nGiảm thêm " + giam + "% vì mua nhiều" : "")
                        + "\nTổng tiền: " + GiaHelper.dinhDang(tong))
                .setPositiveButton("Bán", (d, w) -> {
                    // (4) Bán trong một giao dịch; có lỗi thì không lưu gì cả
                    String loi = banHangDao.banSach(dangChon.getId(), sl);
                    if (loi != null) { thongBao(loi); return; }
                    thongBao("Đã bán " + sl + " cuốn · " + GiaHelper.dinhDang(tong));
                    // (5) Cập nhật lại tồn kho và đơn hôm nay
                    taiDanhSach(dangChon.getId());
                    hienDonHomNay();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    // ==================== 4. ĐƠN ĐÃ BÁN HÔM NAY ====================

    private void hienDonHomNay() {
        LinearLayout ln = findViewById(R.id.lnDonHomNay);
        ln.removeAllViews();
        List<BanHang> don = banHangDao.layDonBanHomNay();
        double tong = 0;
        for (int i = 0; i < don.size(); i++) {
            BanHang b = don.get(i);
            tong += b.thanhTien;
            View dong = getLayoutInflater().inflate(R.layout.dong_hai_cot, ln, false);
            ((TextView) dong.findViewById(R.id.txtSo)).setText(String.valueOf(i + 1));
            ((TextView) dong.findViewById(R.id.txtTrai)).setText(b.tenSach);
            String gio = b.ngayBan.length() >= 16 ? b.ngayBan.substring(11, 16) : "";
            ((TextView) dong.findViewById(R.id.txtTraiPhu)).setText(b.soLuong + " × " + GiaHelper.dinhDang(b.donGia) + " · " + gio);
            ((TextView) dong.findViewById(R.id.txtPhai)).setText(GiaHelper.dinhDang(b.thanhTien));
            ln.addView(dong);
        }
        if (don.isEmpty()) {
            TextView trong = (TextView) getLayoutInflater().inflate(R.layout.chu_trong, ln, false);
            trong.setText("Hôm nay chưa bán cuốn nào");
            ln.addView(trong);
        }
        ((TextView) findViewById(R.id.txtTongHomNay)).setText(GiaHelper.dinhDang(tong));
    }
}
