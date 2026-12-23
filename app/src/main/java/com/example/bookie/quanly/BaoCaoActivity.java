package com.example.bookie.quanly;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.bookie.R;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.ThoiGian;
import com.example.bookie.hethong.GiaHelper;
import com.example.bookie.sach.SachDao;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

// =====================================================================================================
// PHỤ TRÁCH: Duyên · Issue #24 [FR-14] Báo cáo thống kê và doanh thu
// CHỨC NĂNG MỚI TRONG FILE: Duyên · Issue #41 (thẻ lãi lỗ), Issue #42 (sửa lỗi cập nhật số)
// (Trước đây của Lâm; chuyển sang Duyên để chia việc cân bằng hơn. Các câu SQL nằm ở BaoCaoDao, cũng của Duyên.)
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Báo cáo thống kê theo khoảng ngày. Biểu đồ cột vẽ bằng View + layout_weight, không cần thư viện.
//
// LUỒNG CHẠY
//   Mở từ: tab "Báo cáo" ở thanh dưới của chủ cửa hàng (ThanhDuoiChu).
//   (1) onCreate: gắn sự kiện cho RadioGroup và 2 nút ngày, rồi check sẵn "7 ngày" -> listener tự chạy datKhoang().
//   (2) Chọn Hôm nay / 7 ngày / 30 ngày -> datKhoang(tuNgay): đặt khoảng từ ngày đó đến hôm nay -> taiLai().
//   (3) Bấm nút ngày -> chonNgay(): DatePickerDialog; chọn xong thì bỏ chọn RadioGroup (clearCheck) -> taiLai().
//   (4) taiLai(): hỏi BaoCaoDao doanh thu, số cuốn, top bán chạy, thể loại, lượt quan tâm, kho
//       -> vẽ lại từng khối (veBieuDoNgay, themDong, themThanhNgang).
//   (5) onResume -> taiTongQuan(): khối "Tổng quan nhanh" ở đầu (doanh thu hôm nay / tháng / tích lũy, sách thêm tuần / tháng).
// =====================================================================================================
public class BaoCaoActivity extends ManHinhCoBan {
    private static final SimpleDateFormat NGAY = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    private BaoCaoDao dao;   // các câu SQL thống kê (BaoCaoDao, cũng của Duyên)
    private String tu, den;
    private RadioGroup rgKhoang;

    // ==================== 1. KHỞI TẠO: CHỌN KHOẢNG NGÀY ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ql_bao_cao);
        datThanhTieuDe("Báo cáo", false);
        datBieuTuong(R.drawable.ic_bao_cao, true);
        ThanhDuoiChu.gan(this, ThanhDuoiChu.BAO_CAO);
        dao = new BaoCaoDao(this);
        // Chọn nhanh khoảng thời gian bằng RadioGroup (slide Tuần 2)
        rgKhoang = findViewById(R.id.rgKhoang);
        rgKhoang.setOnCheckedChangeListener((nhom, idDuocChon) -> {
            // Giống màn Lịch sử: Hôm nay / 7 ngày / 30 ngày
            if (idDuocChon == R.id.rbHomNay) datKhoang(ThoiGian.homNay());
            else if (idDuocChon == R.id.rb7Ngay) datKhoang(ThoiGian.congNgay(-6));
            else if (idDuocChon == R.id.rb30Ngay) datKhoang(ThoiGian.congNgay(-29));
            // idDuocChon = -1: người dùng tự chọn ngày, bỏ chọn cả 3 nút
        });
        findViewById(R.id.btnTuNgay).setOnClickListener(v -> chonNgay(true));
        findViewById(R.id.btnDenNgay).setOnClickListener(v -> chonNgay(false));
        rgKhoang.check(R.id.rb7Ngay);   // (1) mở màn hình là xem 7 ngày gần nhất
    }

    @Override
    protected void onResume() {
        super.onResume();
        taiTongQuan();     // (5) quay lại từ màn hình khác (ví dụ vừa bán sách) là số liệu mới
        // Vẽ lại cả phần theo khoảng ngày: vừa Thêm sách / Nhập hàng / Bán sách xong thì "Tiền ra", "Tiền vào" cập nhật ngay
        if (tu != null) taiLai();
    }

    // ==================== 2. TỔNG QUAN NHANH (LẤY THEO BẢN ANH TRỢ GIẢNG) ====================

    // (5) Doanh thu hôm nay, tháng này, tích lũy và số sách nhập tuần này, tháng này
    private void taiTongQuan() {
        LinearLayout tq = findViewById(R.id.lnTongQuan);
        tq.removeAllViews();
        String homNay = ThoiGian.homNay();
        themDong(tq, "₫", "Doanh thu hôm nay", null, GiaHelper.dinhDang(dao.doanhThuHomNay()));
        themDong(tq, "₫", "Doanh thu tháng này", null, GiaHelper.dinhDang(dao.doanhThuTrongKhoang(ThoiGian.dauThang(), homNay)));
        themDong(tq, "Σ", "Tổng doanh thu tích lũy", null, GiaHelper.dinhDang(dao.doanhThuTrongKhoang("0000-01-01", "9999-12-31")));
        themDong(tq, "₫", "Lãi gộp tháng này", "doanh thu trừ giá vốn", GiaHelper.dinhDang(dao.laiTrongKhoang(ThoiGian.dauThang(), homNay)));
        themDong(tq, "−", "Tiền nhập hàng tháng này", "thêm sách có số lượng + nhập hàng", GiaHelper.dinhDang(dao.tienNhapTrongKhoang(ThoiGian.dauThang(), homNay)));
        themDong(tq, "+", "Sách thêm tuần này", null, dao.demSachNhapTu(ThoiGian.dauTuan()) + " đầu sách");
        themDong(tq, "+", "Sách thêm tháng này", null, dao.demSachNhapTu(ThoiGian.dauThang()) + " đầu sách");
    }

    // ==================== 3. BÁO CÁO THEO KHOẢNG NGÀY ====================

    // (2) Khoảng chọn nhanh: từ tuNgay đến hôm nay
    private void datKhoang(String tuNgay) {
        tu = tuNgay;
        den = ThoiGian.homNay();
        taiLai();
    }

    // (3) Tự chọn ngày bằng DatePickerDialog
    private void chonNgay(boolean laTu) {
        String[] p = (laTu ? tu : den).split("-");
        DatePickerDialog d = new DatePickerDialog(this, (picker, y, m, dd) -> {
            String ngay = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, dd);
            if (laTu) tu = ngay; else den = ngay;
            if (tu.compareTo(den) > 0) {       // từ ngày sau đến ngày thì đổi chỗ
                String t = tu; tu = den; den = t;
            }
            rgKhoang.clearCheck();
            taiLai();
        }, Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
        d.getDatePicker().setMaxDate(System.currentTimeMillis());
        d.show();
    }

    // (4) Đọc số liệu của khoảng tu..den và vẽ lại toàn bộ báo cáo
    private void taiLai() {
        ((MaterialButton) findViewById(R.id.btnTuNgay)).setText(ThoiGian.hienNgay(tu));
        ((MaterialButton) findViewById(R.id.btnDenNgay)).setText(ThoiGian.hienNgay(den));
        ((TextView) findViewById(R.id.txtDoanhThu)).setText(GiaHelper.dinhDang(dao.doanhThuTrongKhoang(tu, den)));
        ((TextView) findViewById(R.id.txtSoCuon)).setText(dao.soCuonBanTrongKhoang(tu, den) + " cuốn");
        // Lãi lỗ, tiền vào, tiền ra trong khoảng đã chọn
        LinearLayout laiLo = findViewById(R.id.lnLaiLo);
        laiLo.removeAllViews();
        double tienVao = dao.doanhThuTrongKhoang(tu, den);
        double giaVon = dao.giaVonTrongKhoang(tu, den);
        double tienRa = dao.tienNhapTrongKhoang(tu, den);
        double lai = tienVao - giaVon;
        themDong(laiLo, "+", "Tiền vào", "tiền bán sách", GiaHelper.dinhDang(tienVao));
        themDong(laiLo, "−", "Tiền ra", "tiền nhập hàng từ nhà cung cấp", GiaHelper.dinhDang(tienRa));
        themDong(laiLo, "₫", "Giá vốn hàng đã bán", "giá nhập x số cuốn đã bán", GiaHelper.dinhDang(giaVon));
        themDong(laiLo, lai >= 0 ? "▲" : "▼", lai >= 0 ? "Lãi gộp" : "Lỗ", "doanh thu − giá vốn", GiaHelper.dinhDang(Math.abs(lai)));
        double chenh = tienVao - tienRa;
        themDong(laiLo, "=", "Chênh lệch tiền", chenh >= 0 ? "thu nhiều hơn chi" : "chi nhiều hơn thu",
                (chenh < 0 ? "−" : "") + GiaHelper.dinhDang(Math.abs(chenh)));
        veBieuDoNgay();

        LinearLayout top = findViewById(R.id.lnTopBan);
        top.removeAllViews();
        List<String[]> ds = dao.topBanChay(tu, den, 5);
        for (int i = 0; i < ds.size(); i++) themDong(top, String.valueOf(i + 1), ds.get(i)[0], ds.get(i)[1] + " cuốn", GiaHelper.dinhDang(Double.parseDouble(ds.get(i)[2])));
        if (ds.isEmpty()) themChuTrong(top, "Chưa bán cuốn nào trong khoảng này");

        LinearLayout tl = findViewById(R.id.lnTheLoai);
        tl.removeAllViews();
        List<String[]> theLoai = dao.demTheoTheLoai();
        int max = 1;
        for (String[] d : theLoai) max = Math.max(max, Integer.parseInt(d[1]));
        for (String[] d : theLoai) themThanhNgang(tl, d[0], Integer.parseInt(d[1]), max);

        LinearLayout qt = findViewById(R.id.lnQuanTam);
        qt.removeAllViews();
        List<String[]> quanTam = dao.topQuanTam(5);
        for (int i = 0; i < quanTam.size(); i++) themDong(qt, String.valueOf(i + 1), quanTam.get(i)[0], null, quanTam.get(i)[1] + " lượt");

        LinearLayout kho = findViewById(R.id.lnKho);
        kho.removeAllViews();
        themDong(kho, "Σ", "Tổng số cuốn trong kho", null, dao.tongSoCuonTon() + " cuốn");
        themDong(kho, "₫", "Giá trị kho (theo giá nhập)", null, GiaHelper.dinhDang(dao.giaTriKhoTheoGiaNhap()));
        themDong(kho, "!", "Sách sắp hết (≤ 3 cuốn)", null, new SachDao(this).laySachSapHet().size() + " đầu sách");
        themDong(kho, "0", "Sách đã hết hàng", null, dao.demHetHang() + " đầu sách");
        themDong(kho, "+", "Sách nhập từ " + ThoiGian.hienNgay(tu), null, dao.demSachNhapTu(tu) + " đầu sách");
    }

    // ==================== 4. HÀM VẼ: BIỂU ĐỒ CỘT, THANH NGANG, DÒNG HAI CỘT ====================

    // Biểu đồ cột doanh thu từng ngày (tối đa 10 ngày cuối của khoảng đã chọn)
    private void veBieuDoNgay() {
        LinearLayout khung = findViewById(R.id.lnBieuDo);
        khung.removeAllViews();
        List<String> ngay = new ArrayList<>();
        try {
            Calendar c = Calendar.getInstance();
            c.setTime(NGAY.parse(den));
            Calendar dau = Calendar.getInstance();
            dau.setTime(NGAY.parse(tu));
            while (!c.before(dau) && ngay.size() < 10) {
                ngay.add(0, NGAY.format(c.getTime()));
                c.add(Calendar.DAY_OF_MONTH, -1);
            }
        } catch (Exception e) {
            return;
        }
        double[] tien = new double[ngay.size()];
        double max = 1;
        for (int i = 0; i < ngay.size(); i++) {
            tien[i] = dao.doanhThuTrongKhoang(ngay.get(i), ngay.get(i));
            max = Math.max(max, tien[i]);
        }

        LinearLayout hang = new LinearLayout(this);
        hang.setOrientation(LinearLayout.HORIZONTAL);
        hang.setGravity(Gravity.BOTTOM);
        khung.addView(hang, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(170)));
        for (int i = 0; i < ngay.size(); i++) {
            LinearLayout cot = new LinearLayout(this);
            cot.setOrientation(LinearLayout.VERTICAL);
            cot.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);

            TextView so = new TextView(this);
            so.setText(tien[i] == 0 ? "" : Math.round(tien[i] / 1000) + "k");
            so.setTextSize(10);
            so.setTextColor(ContextCompat.getColor(this, R.color.chu_phu));
            cot.addView(so);

            View thanh = new View(this);
            thanh.setBackgroundResource(R.drawable.nen_thanh_bar);
            boolean homNay = ngay.get(i).equals(ThoiGian.homNay());
            thanh.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(this, homNay ? R.color.mau_chinh : R.color.mau_chinh_nhat)));
            LinearLayout.LayoutParams lpThanh = new LinearLayout.LayoutParams(dp(18), Math.max(dp(3), (int) (dp(120) * tien[i] / max)));
            lpThanh.topMargin = dp(2);
            cot.addView(thanh, lpThanh);

            TextView nhan = new TextView(this);
            nhan.setText(ThoiGian.hienNgay(ngay.get(i)).substring(0, 5));
            nhan.setTextSize(10);
            nhan.setTextColor(ContextCompat.getColor(this, R.color.chu_phu));
            nhan.setPadding(0, dp(4), 0, 0);
            cot.addView(nhan);

            hang.addView(cot, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1));
        }
    }

    // Thanh ngang tỉ lệ: phần màu có weight = giá trị, phần trống có weight = max - giá trị
    private void themThanhNgang(LinearLayout cha, String ten, int giaTri, int max) {
        TextView nhan = new TextView(this);
        nhan.setText(ten + "  ·  " + giaTri);
        nhan.setTextColor(ContextCompat.getColor(this, R.color.chu));
        nhan.setPadding(0, dp(8), 0, dp(4));
        cha.addView(nhan);

        LinearLayout ray = new LinearLayout(this);
        ray.setBackgroundResource(R.drawable.nen_thanh_bar);
        ray.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ContextCompat.getColor(this, R.color.nen_nhat)));
        ray.setWeightSum(max);
        View phan = new View(this);
        phan.setBackgroundResource(R.drawable.nen_thanh_bar);
        ray.addView(phan, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, giaTri));
        cha.addView(ray, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(10)));
    }

    private void themDong(LinearLayout cha, String so, String trai, String traiPhu, String phai) {
        View d = getLayoutInflater().inflate(R.layout.dong_hai_cot, cha, false);
        ((TextView) d.findViewById(R.id.txtSo)).setText(so);
        ((TextView) d.findViewById(R.id.txtTrai)).setText(trai);
        TextView phu = d.findViewById(R.id.txtTraiPhu);
        if (traiPhu == null) phu.setVisibility(View.GONE); else phu.setText(traiPhu);
        ((TextView) d.findViewById(R.id.txtPhai)).setText(phai);
        cha.addView(d);
    }

    private void themChuTrong(LinearLayout cha, String chu) {
        TextView t = (TextView) getLayoutInflater().inflate(R.layout.chu_trong, cha, false);
        t.setText(chu);
        cha.addView(t);
    }

    private int dp(int x) {
        return Math.round(x * getResources().getDisplayMetrics().density);
    }
}
