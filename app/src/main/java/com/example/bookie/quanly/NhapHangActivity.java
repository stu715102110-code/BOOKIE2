package com.example.bookie.quanly;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import com.example.bookie.R;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.ThoiGian;
import com.example.bookie.chung.model.NhaCungCap;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.GiaHelper;
import com.example.bookie.sach.SachDao;

import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Linh · Issue #44 [Mới] Nhà cung cấp và phiếu nhập hàng: nhập hàng từ nhà cung cấp. Layout: res/layout/ql_nhap_hang.xml
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Chủ cửa hàng lập PHIẾU NHẬP: chọn nhà cung cấp (bán buôn / bán lẻ), chọn sách, gõ số lượng và giá nhập.
//   Lưu phiếu thì kho tự cộng thêm, giá nhập của sách được cập nhật, tiền nhập tính vào "tiền ra" ở Báo cáo.
//   Bên dưới là danh sách nhà cung cấp (thêm / sửa / xóa) và các phiếu nhập gần đây.
//   Nhà cung cấp không có tài khoản đăng nhập riêng: chủ cửa hàng nhập hộ, cho đơn giản phần phân quyền.
//
// LUỒNG CHẠY
//   Mở từ: menu 3 chấm ở Bảng điều khiển -> "Nhập hàng từ nhà cung cấp".
//   (1) onCreate: nạp nhà cung cấp và sách vào 2 Spinner; chọn sách thì điền sẵn giá nhập cũ của sách đó.
//   (2) Gõ số lượng / giá nhập -> tinhTien() hiện tiền nhập.
//   (3) "Lưu phiếu nhập" -> kiểm tra -> hỏi lại -> NhapHangDao.nhapHang() (một giao dịch) -> nạp lại màn hình.
//   (4) "+ Thêm" hoặc chạm một nhà cung cấp -> hộp thoại thêm / sửa / xóa.
// =====================================================================================================
public class NhapHangActivity extends ManHinhCoBan {

    private NhapHangDao dao;
    private List<NhaCungCap> dsNcc = new ArrayList<>();
    private List<Sach> dsSach = new ArrayList<>();
    private Spinner spnNcc, spnSach;
    private EditText edtSoLuong, edtGiaNhap;
    private TextInputLayout oSoLuong, oGiaNhap;

    // ==================== 1. KHỞI TẠO ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ql_nhap_hang);
        datThanhTieuDe("Nhập hàng", true);
        dao = new NhapHangDao(this);
        spnNcc = findViewById(R.id.spnNcc);
        spnSach = findViewById(R.id.spnSach);
        edtSoLuong = findViewById(R.id.edtSoLuongNhap);
        edtGiaNhap = findViewById(R.id.edtGiaNhap);
        oSoLuong = findViewById(R.id.oSoLuongNhap);
        oGiaNhap = findViewById(R.id.oGiaNhap);
        spnSach.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int vt, long id) { chonSach(dsSach.get(vt)); }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });
        TextWatcher tinh = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { tinhTien(); }
        };
        edtSoLuong.addTextChangedListener(tinh);
        edtGiaNhap.addTextChangedListener(tinh);
        findViewById(R.id.btnNhap).setOnClickListener(v -> luuPhieu());
        findViewById(R.id.btnThemNcc).setOnClickListener(v -> hopNhaCungCap(null));
        // Nhập hàng cho cả sách "Ngừng bán" (có thể nhập về rồi mới mở bán lại), nên lấy tất cả sách
        dsSach = new SachDao(this).layTatCa();
        List<String> ten = new ArrayList<>();
        for (Sach s : dsSach) ten.add(s.getTenSach());
        spnSach.setAdapter(taoAdapter(ten));
        taiNhaCungCap();
        taiPhieu();
    }

    private <T> ArrayAdapter<T> taoAdapter(List<T> ds) {
        ArrayAdapter<T> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, ds);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return a;
    }

    // ==================== 2. CHỌN SÁCH, TÍNH TIỀN NHẬP ====================

    private void chonSach(Sach s) {
        ((TextView) findViewById(R.id.txtThongTinSach)).setText("Đang có " + s.getSoLuongTon() + " cuốn · Giá bán "
                + GiaHelper.dinhDang(GiaHelper.giaBan(s)) + " · Giá nhập lần trước " + GiaHelper.dinhDang(s.getGiaNhap()));
        khoaNhaCungCap(s);
        edtGiaNhap.setText(s.getGiaNhap() > 0 ? String.valueOf((long) s.getGiaNhap()) : "");
        if (edtSoLuong.getText().toString().isEmpty()) edtSoLuong.setText("10");
        tinhTien();
    }

    // Mỗi sách chỉ gắn 1 nhà cung cấp: chọn sách là tự chọn đúng nhà cung cấp đó và khóa lại.
    // Sách chưa gắn (hoặc nhà cung cấp cũ đã bị xóa) thì được chọn, lần nhập này sẽ gắn luôn cho sách.
    private void khoaNhaCungCap(Sach s) {
        int vt = -1;
        for (int i = 0; i < dsNcc.size(); i++) if (dsNcc.get(i).id == s.getNhaCungCapId()) vt = i;
        if (vt >= 0) spnNcc.setSelection(vt);
        spnNcc.setEnabled(vt < 0);
        TextView ghiChu = findViewById(R.id.txtThongTinSach);
        if (vt < 0) ghiChu.append("\nSách chưa có nhà cung cấp: chọn 1 nhà cung cấp, lần nhập này sẽ gắn cho sách.");
        else ghiChu.append("\nNhà cung cấp của sách: " + dsNcc.get(vt).ten + " (đổi ở Sửa sách)");
    }

    private int soLuong() {
        try { return Integer.parseInt(edtSoLuong.getText().toString().trim()); } catch (NumberFormatException e) { return 0; }
    }

    private void tinhTien() {
        double gia = GiaHelper.docSoTien(edtGiaNhap.getText().toString());
        ((TextView) findViewById(R.id.txtTienNhap)).setText(GiaHelper.dinhDang(Math.max(0, gia) * Math.max(0, soLuong())));
    }

    // ==================== 3. LƯU PHIẾU NHẬP ====================

    private void luuPhieu() {
        oSoLuong.setError(null);
        oGiaNhap.setError(null);
        if (dsNcc.isEmpty()) { thongBao("Hãy thêm nhà cung cấp trước"); hopNhaCungCap(null); return; }
        if (dsSach.isEmpty()) { thongBao("Chưa có sách nào trong kho"); return; }
        int sl = soLuong();
        double gia = GiaHelper.docSoTien(edtGiaNhap.getText().toString());
        if (sl <= 0) { oSoLuong.setError("Lớn hơn 0"); return; }
        if (gia <= 0) { oGiaNhap.setError("Nhập giá nhập"); return; }
        NhaCungCap ncc = dsNcc.get(spnNcc.getSelectedItemPosition());
        Sach s = dsSach.get(spnSach.getSelectedItemPosition());
        String canhBao = gia >= GiaHelper.giaBan(s) ? "\n\nLưu ý: giá nhập không thấp hơn giá bán hiện tại, bán ra sẽ lỗ." : "";
        new MaterialAlertDialogBuilder(this)
                .setTitle("Lưu phiếu nhập?")
                .setMessage(sl + " × " + s.getTenSach() + "\nTừ: " + ncc.ten + "\nTiền nhập: " + GiaHelper.dinhDang(gia * sl) + canhBao)
                .setPositiveButton("Lưu", (d, w) -> {
                    String loi = dao.nhapHang(ncc, s.getId(), sl, gia);
                    if (loi != null) { thongBao(loi); return; }
                    thongBao("Đã nhập " + sl + " cuốn, kho còn " + (s.getSoLuongTon() + sl) + " cuốn");
                    // Cập nhật lại sách trong danh sách (số tồn, giá nhập mới) và danh sách phiếu
                    int vt = spnSach.getSelectedItemPosition();
                    dsSach.set(vt, new SachDao(this).layTheoId(s.getId()));
                    chonSach(dsSach.get(vt));
                    taiPhieu();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    // ==================== 4. NHÀ CUNG CẤP: DANH SÁCH VÀ HỘP THOẠI THÊM / SỬA / XÓA ====================

    private void taiNhaCungCap() {
        dsNcc = dao.layNhaCungCap();
        spnNcc.setAdapter(taoAdapter(dsNcc));
        if (!dsSach.isEmpty() && spnSach.getSelectedItemPosition() >= 0) chonSach(dsSach.get(spnSach.getSelectedItemPosition()));
        LinearLayout ln = findViewById(R.id.lnNcc);
        ln.removeAllViews();
        for (int i = 0; i < dsNcc.size(); i++) {
            NhaCungCap n = dsNcc.get(i);
            View dong = themDong(ln, String.valueOf(i + 1), n.ten, n.soDienThoai + (n.diaChi.isEmpty() ? "" : " · " + n.diaChi), n.loai);
            dong.setOnClickListener(v -> hopNhaCungCap(n));
        }
        if (dsNcc.isEmpty()) themChuTrong(ln, "Chưa có nhà cung cấp. Bấm + Thêm");
    }

    // n = null là thêm mới
    private void hopNhaCungCap(NhaCungCap n) {
        View hop = getLayoutInflater().inflate(R.layout.ql_hop_nha_cung_cap, null);
        TextInputLayout oTen = hop.findViewById(R.id.oTenNcc);
        TextInputLayout oSdt = hop.findViewById(R.id.oSdtNcc);
        TextInputLayout oDiaChi = hop.findViewById(R.id.oDiaChiNcc);
        RadioGroup rg = hop.findViewById(R.id.rgLoaiNcc);
        if (n != null) {
            oTen.getEditText().setText(n.ten);
            oSdt.getEditText().setText(n.soDienThoai);
            oDiaChi.getEditText().setText(n.diaChi);
            rg.check(HangSo.LOAI_NHA_CUNG_CAP[1].equals(n.loai) ? R.id.rbBanLe : R.id.rbBanBuon);
        }
        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(this)
                .setTitle(n == null ? "Thêm nhà cung cấp" : "Sửa nhà cung cấp")
                .setView(hop)
                .setPositiveButton("Lưu", null)       // gắn sự kiện sau khi show(), để nhập sai thì hộp thoại không tự đóng
                .setNegativeButton("Hủy", null);
        if (n != null) b.setNeutralButton("Xóa", (d, w) -> new MaterialAlertDialogBuilder(this)
                .setTitle("Xóa nhà cung cấp?")
                .setMessage("Xóa \"" + n.ten + "\". Các phiếu nhập cũ vẫn được giữ lại.")
                .setPositiveButton("Xóa", (d2, w2) -> { dao.xoaNhaCungCap(n); taiNhaCungCap(); })
                .setNegativeButton("Hủy", null)
                .show());
        AlertDialog hopThoai = b.show();
        hopThoai.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            oTen.setError(null);
            oSdt.setError(null);
            String ten = oTen.getEditText().getText().toString().trim();
            String sdt = oSdt.getEditText().getText().toString().trim();
            if (ten.isEmpty()) { oTen.setError("Nhập tên nhà cung cấp"); return; }
            if (!sdt.isEmpty() && !sdt.matches("0\\d{9,10}")) { oSdt.setError("Số điện thoại 10-11 số, bắt đầu bằng 0"); return; }
            NhaCungCap m = n != null ? n : new NhaCungCap();
            m.ten = ten;
            m.soDienThoai = sdt;
            m.diaChi = oDiaChi.getEditText().getText().toString().trim();
            m.loai = HangSo.LOAI_NHA_CUNG_CAP[rg.getCheckedRadioButtonId() == R.id.rbBanLe ? 1 : 0];
            if (n == null) dao.themNhaCungCap(m); else dao.suaNhaCungCap(m);
            thongBao(n == null ? "Đã thêm nhà cung cấp" : "Đã lưu nhà cung cấp");
            hopThoai.dismiss();
            taiNhaCungCap();
        });
    }

    // ==================== 5. PHIẾU NHẬP GẦN ĐÂY ====================

    private void taiPhieu() {
        LinearLayout ln = findViewById(R.id.lnPhieu);
        ln.removeAllViews();
        List<String[]> ds = dao.layPhieuGanDay(20);
        for (int i = 0; i < ds.size(); i++) {
            String[] p = ds.get(i);
            themDong(ln, String.valueOf(i + 1), p[0], p[2] + " × " + GiaHelper.dinhDang(Double.parseDouble(p[3])) + " · " + p[1]
                    + " · " + ThoiGian.hienThoiDiem(p[5]), GiaHelper.dinhDang(Double.parseDouble(p[4])));
        }
        if (ds.isEmpty()) themChuTrong(ln, "Chưa có phiếu nhập nào");
    }

    // ==================== HÀM PHỤ: DÒNG HAI CỘT, CHỮ TRỐNG ====================

    private View themDong(LinearLayout cha, String so, String trai, String traiPhu, String phai) {
        View d = getLayoutInflater().inflate(R.layout.dong_hai_cot, cha, false);
        ((TextView) d.findViewById(R.id.txtSo)).setText(so);
        ((TextView) d.findViewById(R.id.txtTrai)).setText(trai);
        TextView phu = d.findViewById(R.id.txtTraiPhu);
        if (traiPhu == null || traiPhu.isEmpty()) phu.setVisibility(View.GONE); else phu.setText(traiPhu);
        ((TextView) d.findViewById(R.id.txtPhai)).setText(phai);
        cha.addView(d);
        return d;
    }

    private void themChuTrong(LinearLayout cha, String chu) {
        TextView t = (TextView) getLayoutInflater().inflate(R.layout.chu_trong, cha, false);
        t.setText(chu);
        cha.addView(t);
    }
}
