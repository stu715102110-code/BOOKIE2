package com.example.bookie.khachhang;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.bookie.R;
import com.example.bookie.chung.BiaSach;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.LienHe;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.PhienDangNhap;
import com.example.bookie.chung.model.CuaHang;
import com.example.bookie.hethong.GiaHelper;
import com.example.bookie.hethong.HeThongDao;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #47 [Mới] Giỏ hàng và đơn giữ sách (màn hình của khách)
//
// LÀM GÌ?
//   Tab "Trong giỏ":   danh sách sách đã bấm "Thêm vào giỏ" ở Chi tiết sách. Tích chọn, đổi số lượng (- / +),
//                      xem tổng tiền (từ 5 cuốn giảm thêm theo GiaHelper) -> "Đặt giữ sách".
//   Hộp đặt giữ:       họ tên, SĐT (bắt buộc), email, ghi chú, hẹn lấy trong 1 phút / 1 / 3 / 7 ngày -> GioHangDao.datDon().
//                      Đặt xong: liên hệ cửa hàng qua điện thoại hoặc Gmail để xác nhận.
//   Tab "Đơn đã đặt":  trạng thái từng đơn (đang giữ / đã lấy / đã hủy), gọi, gửi email hoặc hủy đơn đang giữ.
//   Quá hạn lấy:       GioHangDao.huyQuaHan() tự hủy, Trang chủ báo khách "Đơn đặt sách đã hủy".
// =====================================================================================================
public class GioHangActivity extends ManHinhCoBan {
    private static final int TRONG_GIO = 0, DON_DA_DAT = 1;

    private GioHangDao dao;
    private int tabCon = TRONG_GIO;
    private final Set<Integer> daChon = new HashSet<>();   // id sách đang tích chọn
    private boolean lanDau = true;                          // lần đầu mở giỏ: tích sẵn tất cả

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.kh_gio_hang);
        ThanhDuoi.gan(this, ThanhDuoi.GIO_HANG);
        dao = new GioHangDao(this);
        findViewById(R.id.tabTrongGio).setOnClickListener(v -> { tabCon = TRONG_GIO; taiLai(); });
        findViewById(R.id.tabDonDaDat).setOnClickListener(v -> { tabCon = DON_DA_DAT; taiLai(); });
        findViewById(R.id.btnDatGiu).setOnClickListener(v -> hopDatGiu());
    }

    @Override
    protected void onResume() {
        super.onResume();
        dao.huyQuaHan();
        taiLai();
        dongHo.postDelayed(kiemTraHan, 10000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        dongHo.removeCallbacks(kiemTraHan);
    }

    // Đang mở giỏ hàng: cứ 10 giây xem có đơn nào quá hạn lấy không, có thì tự hủy và báo ngay
    private final android.os.Handler dongHo = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable kiemTraHan = new Runnable() {
        @Override public void run() {
            if (dao.huyQuaHan() > 0) { thongBao("Đơn đặt sách đã hủy vì quá hạn lấy"); taiLai(); }
            dongHo.postDelayed(this, 10000);
        }
    };

    private void taiLai() {
        datMauTab(findViewById(R.id.tabTrongGio), tabCon == TRONG_GIO);
        datMauTab(findViewById(R.id.tabDonDaDat), tabCon == DON_DA_DAT);
        ThanhDuoi.gan(this, ThanhDuoi.GIO_HANG);   // cập nhật số cuốn trên tab
        if (tabCon == TRONG_GIO) hienGio(); else hienDon();
    }

    private void datMauTab(TextView t, boolean chon) {
        t.setTextColor(ContextCompat.getColor(this, chon ? R.color.mau_chinh : R.color.chu_phu));
        t.setTypeface(null, chon ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
    }

    // ==================== 1. TAB TRONG GIỎ ====================

    private void hienGio() {
        List<GioHangDao.MonHang> gio = dao.layGio();
        if (lanDau) { for (GioHangDao.MonHang m : gio) daChon.add(m.sach.getId()); lanDau = false; }
        LinearLayout ln = findViewById(R.id.lnDanhSach);
        ln.removeAllViews();
        TextView trong = findViewById(R.id.txtTrong);
        trong.setText("Giỏ hàng đang trống.\nVào một cuốn sách và bấm \"Thêm vào giỏ\".");
        trong.setVisibility(gio.isEmpty() ? View.VISIBLE : View.GONE);
        findViewById(R.id.khungDat).setVisibility(gio.isEmpty() ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.txtDem)).setText(gio.isEmpty() ? "Chưa có sách nào" : "Tích chọn sách rồi bấm Đặt giữ sách");

        LayoutInflater inf = LayoutInflater.from(this);
        for (GioHangDao.MonHang m : gio) {
            View dong = inf.inflate(R.layout.kh_item_gio, ln, false);
            BiaSach.hien(dong, m.sach);
            ((TextView) dong.findViewById(R.id.txtTen)).setText(m.sach.getTenSach());
            ((TextView) dong.findViewById(R.id.txtGia)).setText(GiaHelper.dinhDang(GiaHelper.giaBan(m.sach)));
            ((TextView) dong.findViewById(R.id.txtSoLuong)).setText(String.valueOf(m.soLuong));
            ((TextView) dong.findViewById(R.id.txtTon)).setText(m.sach.hetHang() ? "Hết hàng" : "Còn " + m.sach.getSoLuongTon());
            CheckBox chk = dong.findViewById(R.id.chkChon);
            chk.setEnabled(!m.sach.hetHang());
            chk.setChecked(daChon.contains(m.sach.getId()) && !m.sach.hetHang());
            chk.setOnCheckedChangeListener((b, c) -> {
                if (c) daChon.add(m.sach.getId()); else daChon.remove(m.sach.getId());
                capNhatTong(gio);
            });
            dong.findViewById(R.id.btnTru).setOnClickListener(v -> {
                if (m.soLuong <= 1) {
                    new MaterialAlertDialogBuilder(this).setMessage("Bỏ \"" + m.sach.getTenSach() + "\" khỏi giỏ hàng?")
                            .setPositiveButton("Bỏ", (d, w) -> { dao.doiSoLuong(m.sach.getId(), 0); daChon.remove(m.sach.getId()); taiLai(); })
                            .setNegativeButton("Không", null).show();
                } else { dao.doiSoLuong(m.sach.getId(), m.soLuong - 1); taiLai(); }
            });
            dong.findViewById(R.id.btnCong).setOnClickListener(v -> {
                if (m.soLuong >= m.sach.getSoLuongTon()) { thongBao("Kho chỉ còn " + m.sach.getSoLuongTon() + " cuốn"); return; }
                dao.doiSoLuong(m.sach.getId(), m.soLuong + 1);
                taiLai();
            });
            dong.findViewById(R.id.txtTen).setOnClickListener(v -> startActivity(new Intent(this, ChiTietSachActivity.class)
                    .putExtra(HangSo.EXTRA_SACH_ID, m.sach.getId())));
            ln.addView(dong);
        }
        capNhatTong(gio);
    }

    private List<GioHangDao.MonHang> layChon(List<GioHangDao.MonHang> gio) {
        List<GioHangDao.MonHang> ds = new ArrayList<>();
        for (GioHangDao.MonHang m : gio) if (daChon.contains(m.sach.getId()) && !m.sach.hetHang()) ds.add(m);
        return ds;
    }

    private void capNhatTong(List<GioHangDao.MonHang> gio) {
        List<GioHangDao.MonHang> chon = layChon(gio);
        int cuon = 0;
        for (GioHangDao.MonHang m : chon) cuon += m.soLuong;
        double tong = 0;
        for (GioHangDao.MonHang m : chon) tong += GioHangDao.donGia(m.sach, cuon) * m.soLuong;
        int pct = GiaHelper.phanTramMuaNhieu(cuon);
        ((TextView) findViewById(R.id.txtDaChon)).setText("Đã chọn " + cuon + " cuốn" + (pct > 0 ? " · giảm thêm " + pct + "%" : ""));
        ((TextView) findViewById(R.id.txtTongTien)).setText(GiaHelper.dinhDang(tong));
        findViewById(R.id.btnDatGiu).setEnabled(cuon > 0);
    }

    // ==================== 2. HỘP ĐẶT GIỮ SÁCH ====================

    private void hopDatGiu() {
        List<GioHangDao.MonHang> chon = layChon(dao.layGio());
        if (chon.isEmpty()) { thongBao("Hãy tích chọn ít nhất 1 cuốn"); return; }
        int cuon = 0;
        for (GioHangDao.MonHang m : chon) cuon += m.soLuong;
        double tong = 0;
        StringBuilder tt = new StringBuilder();
        for (GioHangDao.MonHang m : chon) {
            tong += GioHangDao.donGia(m.sach, cuon) * m.soLuong;
            tt.append("• ").append(m.soLuong).append(" × ").append(m.sach.getTenSach()).append("\n");
        }
        tt.append("Tổng: ").append(GiaHelper.dinhDang(tong)).append(" (trả tiền khi đến lấy)");

        View v = getLayoutInflater().inflate(R.layout.kh_hop_dat_giu, null);
        ((TextView) v.findViewById(R.id.txtTomTat)).setText(tt.toString());
        TextInputEditText hoTen = v.findViewById(R.id.edtHoTen), sdt = v.findViewById(R.id.edtSdt),
                email = v.findViewById(R.id.edtEmail), ghiChu = v.findViewById(R.id.edtGhiChu);
        hoTen.setText(PhienDangNhap.layHoTen(this));
        email.setText(PhienDangNhap.layEmail(this));
        MaterialButtonToggleGroup nhom = v.findViewById(R.id.nhomNgay);
        TextView han = v.findViewById(R.id.txtHan);
        Runnable hienHan = () -> han.setText("Quá " + GioHangDao.chuHen(soNgay(nhom)) + " chưa đến lấy, đơn sẽ tự hủy và sách được trả lại kệ.");
        nhom.addOnButtonCheckedListener((g, id, c) -> hienHan.run());
        hienHan.run();

        androidx.appcompat.app.AlertDialog hop = new MaterialAlertDialogBuilder(this)
                .setTitle("Đặt giữ sách")
                .setView(v)
                .setPositiveButton("Đặt đơn", null)
                .setNegativeButton("Hủy", null)
                .show();
        // Tự xử lý nút "Đặt đơn" để nhập thiếu thì hộp không bị đóng
        hop.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            String ten = chu(hoTen), so = chu(sdt), mail = chu(email);
            if (ten.isEmpty()) { hoTen.setError("Nhập họ tên"); return; }
            if (!so.matches("0\\d{9,10}")) { sdt.setError("Số điện thoại gồm 10–11 số, bắt đầu bằng 0"); return; }
            if (!mail.isEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(mail).matches()) { email.setError("Email chưa đúng"); return; }
            long donId = dao.datDon(chon, ten, so, mail, chu(ghiChu), soNgay(nhom));
            for (GioHangDao.MonHang m : chon) daChon.remove(m.sach.getId());
            hop.dismiss();
            daDat(donId);
        });
    }

    private static int soNgay(MaterialButtonToggleGroup nhom) {
        int id = nhom.getCheckedButtonId();
        return id == R.id.nut1Phut ? 0 : id == R.id.nut1Ngay ? 1 : id == R.id.nut7Ngay ? 7 : 3;
    }

    private static String chu(TextInputEditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }

    // Đặt xong: báo thành công, cho liên hệ cửa hàng qua điện thoại hoặc Gmail
    private void daDat(long donId) {
        GioHangDao.DonGiu d = timDon((int) donId);
        tabCon = DON_DA_DAT;
        taiLai();
        if (d == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Đã đặt giữ đơn #" + d.id)
                .setMessage("Cửa hàng sẽ giữ " + d.tongCuon() + " cuốn cho bạn đến " + GioHangDao.hienHan(d.hanLay)
                        + ".\n\nLiên hệ cửa hàng để xác nhận:")
                .setPositiveButton("Gọi cửa hàng", (x, w) -> goiCuaHang())
                .setNeutralButton("Gửi Gmail", (x, w) -> guiEmail(d))
                .setNegativeButton("Để sau", null)
                .show();
    }

    private GioHangDao.DonGiu timDon(int id) {
        for (GioHangDao.DonGiu d : dao.layDonCuaToi()) if (d.id == id) return d;
        return null;
    }

    private void goiCuaHang() {
        LienHe.goi(this, new HeThongDao(this).layThongTinCuaHang().soDienThoai);
    }

    private void guiEmail(GioHangDao.DonGiu d) {
        CuaHang ch = new HeThongDao(this).layThongTinCuaHang();
        StringBuilder nd = new StringBuilder("Chào " + ch.ten + ",\n\nTôi đã đặt giữ đơn #" + d.id + " trên app BOOKIE:\n");
        for (String[] r : d.chiTiet) nd.append("- ").append(r[1]).append(" x ").append(r[0]).append("\n");
        nd.append("Tổng: ").append(GiaHelper.dinhDang(d.tongTien)).append("\nHẹn đến lấy trước: ").append(GioHangDao.hienHan(d.hanLay))
                .append("\nNgười lấy: ").append(d.hoTen).append(" - ").append(d.sdt).append("\n\nCảm ơn cửa hàng!");
        LienHe.guiEmail(this, ch.email == null || ch.email.isEmpty() ? null : new String[]{ch.email}, null,
                "Đặt giữ sách - đơn #" + d.id, nd.toString());
    }

    // ==================== 3. TAB ĐƠN ĐÃ ĐẶT ====================

    private void hienDon() {
        List<GioHangDao.DonGiu> ds = dao.layDonCuaToi();
        findViewById(R.id.khungDat).setVisibility(View.GONE);
        LinearLayout ln = findViewById(R.id.lnDanhSach);
        ln.removeAllViews();
        TextView trong = findViewById(R.id.txtTrong);
        trong.setText("Bạn chưa đặt giữ đơn nào.");
        trong.setVisibility(ds.isEmpty() ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.txtDem)).setText(ds.size() + " đơn đã đặt");
        for (GioHangDao.DonGiu d : ds) ln.addView(theDon(this, d, false, () -> {
            new MaterialAlertDialogBuilder(this).setMessage("Hủy đơn giữ sách #" + d.id + "?")
                    .setPositiveButton("Hủy đơn", (x, w) -> { dao.huyDon(d.id, "khách hủy"); taiLai(); })
                    .setNegativeButton("Không", null).show();
        }, null));
    }

    // Thẻ một đơn, dùng chung cho khách (GioHangActivity) và chủ (quanly.GiuDonActivity).
    // laChu = true: nút gọi / email gửi tới KHÁCH; false: tới cửa hàng.
    public static View theDon(ManHinhCoBan a, GioHangDao.DonGiu d, boolean laChu, Runnable huy, Runnable ban) {
        float dp = a.getResources().getDisplayMetrics().density;
        com.google.android.material.card.MaterialCardView the = new com.google.android.material.card.MaterialCardView(a);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Math.round(10 * dp);
        the.setLayoutParams(lp);
        the.setRadius(16 * dp);
        the.setCardElevation(0);
        the.setStrokeWidth(Math.round(dp));
        the.setStrokeColor(ContextCompat.getColor(a, R.color.vien));
        the.setCardBackgroundColor(ContextCompat.getColor(a, R.color.trang));
        LinearLayout ln = new LinearLayout(a);
        ln.setOrientation(LinearLayout.VERTICAL);
        int p = Math.round(14 * dp);
        ln.setPadding(p, p, p, p);
        the.addView(ln);

        TextView tieuDe = new TextView(a);
        tieuDe.setText("Đơn #" + d.id + (laChu ? " · " + d.hoTen + " · " + d.sdt : "") + "\n" + GioHangDao.chuTrangThai(d));
        tieuDe.setTextColor(ContextCompat.getColor(a, GioHangDao.DANG_GIU.equals(d.trangThai) ? R.color.mau_chinh
                : GioHangDao.DA_BAN.equals(d.trangThai) ? R.color.xanh : R.color.chu_phu));
        tieuDe.setTypeface(null, android.graphics.Typeface.BOLD);
        ln.addView(tieuDe);

        StringBuilder sb = new StringBuilder();
        for (String[] r : d.chiTiet) sb.append("• ").append(r[1]).append(" × ").append(r[0]).append("\n");
        sb.append("Tổng ").append(GiaHelper.dinhDang(d.tongTien));
        if (d.giamMuaNhieu > 0) sb.append(" (đã giảm thêm ").append(d.giamMuaNhieu).append("%)");
        sb.append("\nĐặt lúc ").append(GioHangDao.hienHan(d.ngayDat)).append(" · hẹn ").append(GioHangDao.chuHen(d.soNgayHen));
        if (laChu && d.email != null && !d.email.isEmpty()) sb.append("\nEmail: ").append(d.email);
        if (d.ghiChu != null && !d.ghiChu.isEmpty()) sb.append("\nGhi chú: ").append(d.ghiChu);
        TextView nd = new TextView(a);
        nd.setText(sb.toString());
        nd.setTextColor(ContextCompat.getColor(a, R.color.chu));
        nd.setLineSpacing(0, 1.2f);
        nd.setPadding(0, Math.round(6 * dp), 0, 0);
        ln.addView(nd);

        if (GioHangDao.DANG_GIU.equals(d.trangThai)) {
            LinearLayout nut = new LinearLayout(a);
            nut.setOrientation(LinearLayout.HORIZONTAL);
            nut.setPadding(0, Math.round(8 * dp), 0, 0);
            CuaHang ch = new HeThongDao(a).layThongTinCuaHang();
            nut.addView(nutNho(a, "Gọi", R.drawable.ic_dien_thoai, v -> LienHe.goi(a, laChu ? d.sdt : ch.soDienThoai)));
            String den = laChu ? d.email : ch.email;
            nut.addView(nutNho(a, "Gmail", R.drawable.ic_email, v -> LienHe.guiEmail(a,
                    den == null || den.isEmpty() ? null : new String[]{den}, null, "BOOKIE - đơn giữ sách #" + d.id,
                    laChu ? "Chào " + d.hoTen + ",\n\nCửa hàng đang giữ đơn #" + d.id + " cho bạn đến "
                            + GioHangDao.hienHan(d.hanLay) + ". Hẹn gặp bạn tại cửa hàng!\n\n" + ch.ten
                          : "Chào cửa hàng,\n\nTôi hỏi về đơn giữ sách #" + d.id + ".\n\n" + d.hoTen)));
            nut.addView(nutNho(a, "Hủy", R.drawable.ic_xoa, v -> huy.run()));
            ln.addView(nut);
            if (ban != null) {
                MaterialButton b = new MaterialButton(a);
                b.setText("Bán đơn (khách đã đến lấy)");
                b.setIconResource(R.drawable.ic_gio_hang);
                b.setOnClickListener(v -> ban.run());
                ln.addView(b, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }
        }
        return the;
    }

    private static MaterialButton nutNho(ManHinhCoBan a, String chu, int icon, View.OnClickListener nghe) {
        MaterialButton b = new MaterialButton(a, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setText(chu);
        b.setIconResource(icon);
        float dp = a.getResources().getDisplayMetrics().density;
        b.setMaxLines(1);                                   // chữ không bị xuống dòng
        b.setIconPadding(Math.round(4 * dp));
        b.setPadding(Math.round(8 * dp), b.getPaddingTop(), Math.round(8 * dp), b.getPaddingBottom());
        b.setOnClickListener(nghe);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        lp.setMarginEnd(Math.round(6 * a.getResources().getDisplayMetrics().density));
        b.setLayoutParams(lp);
        return b;
    }
}
