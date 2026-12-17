package com.example.bookie.hethong;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.Html;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.example.bookie.R;
import com.example.bookie.chung.ChuoiHelper;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.ThoiGian;
import com.example.bookie.chung.model.LichSu;
import com.example.bookie.quanly.ThanhDuoiChu;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Duyên · Issue #25 [FR-15] Lịch sử hệ thống ghi tên người thực hiện
// CHỨC NĂNG MỚI TRONG FILE: Linh · Issue #44 (lọc Nhập hàng, Giữ sách)
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Lịch sử hệ thống: ai đã làm gì, lúc nào. Chỉ hiện các thao tác (không hiện đăng nhập / đăng xuất, tài khoản),
//   tối đa 30 ngày gần nhất.
//
// LUỒNG CHẠY
//   Mở từ: tab "Lịch sử" ở thanh dưới của chủ cửa hàng (quanly/ThanhDuoiChu, cũng của Duyên).
//   (1) onCreate: tạo ArrayAdapter tự vẽ từng dòng (icon và màu theo loại), ô tìm, 3 chip thời gian.
//   (2) onResume / chọn chip thời gian -> napDuLieu(): HeThongDao.layLichSu(từ ngày) lấy các thao tác trong khoảng.
//   (3) locVaHien(): lọc theo ô tìm (tên sách, người thực hiện, gõ không dấu cũng được), đếm số thao tác
//       mỗi loại để vẽ chip loại "Bán sách (3)", rồi lọc theo loại đang chọn và đổ vào ListView.
//   (4) Chạm 1 dòng -> hộp thoại chi tiết (người thực hiện, loại thao tác, nội dung, thời gian).
//   Dữ liệu bảng LichSu do mọi gói ghi vào qua HeThongDao.ghiLichSu() sau mỗi thao tác.
// =====================================================================================================
public class LichSuActivity extends ManHinhCoBan {
    // ==================== 1. CÁC MỤC LỌC ====================

    // Thời gian: tối đa 30 ngày
    private static final String[] TEN_THOI_GIAN = {"Hôm nay", "7 ngày", "30 ngày"};
    private static final int[] SO_NGAY = {0, 6, 29};
    // Loại thao tác (không có Đăng nhập / Tài khoản vì đã ẩn)
    private static final String[] TEN_LOAI = {"Thêm sách", "Sửa sách", "Xóa sách", "Bán sách", "Giữ sách", "Nhập hàng",
            "Khuyến mãi", "Email", "CSV", "Cửa hàng"};
    private static final String[] MA_LOAI = {HangSo.LS_THEM, HangSo.LS_SUA, HangSo.LS_XOA, HangSo.LS_BAN, HangSo.LS_GIU_SACH,
            HangSo.LS_NHAP_HANG, HangSo.LS_KHUYEN_MAI, HangSo.LS_EMAIL, HangSo.LS_CSV, HangSo.LS_CUA_HANG};

    private HeThongDao heThong;
    private ArrayAdapter<LichSu> adapter;
    private List<LichSu> tatCa = new ArrayList<>();   // các thao tác trong khoảng thời gian đang chọn
    private int thoiGian = 2;                          // mặc định 30 ngày
    private String loai = "";                          // "" = tất cả loại
    private final List<TextView> chipThoiGian = new ArrayList<>();

    // ==================== 2. KHỞI TẠO ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ht_lich_su);
        datThanhTieuDe("Lịch sử", false);
        datBieuTuong(R.drawable.ic_lich_su, true);
        ThanhDuoiChu.gan(this, ThanhDuoiChu.LICH_SU);
        heThong = new HeThongDao(this);

        // ListView + ArrayAdapter (slide Tuần 3), tự vẽ từng dòng bằng getView
        // Danh sách có 2 kiểu dòng: tiêu đề ngày ("Hôm nay", "Hôm qua", "Thứ Tư, 10/12") và dòng thao tác
        adapter = new ArrayAdapter<LichSu>(this, R.layout.ht_item_lich_su, new ArrayList<>()) {
            @Override public int getViewTypeCount() { return 2; }
            @Override public int getItemViewType(int i) { return laTieuDe(getItem(i)) ? 1 : 0; }
            @Override public boolean isEnabled(int i) { return !laTieuDe(getItem(i)); }
            @Override public View getView(int i, View v, ViewGroup cha) {
                LichSu ls = getItem(i);
                if (laTieuDe(ls)) return dongTieuDe(v, ls.chiTiet);
                if (v == null) v = getLayoutInflater().inflate(R.layout.ht_item_lich_su, cha, false);
                int[] kieu = kieu(ls.hanhDong);
                ((ImageView) v.findViewById(R.id.imgIcon)).setImageResource(kieu[0]);
                v.findViewById(R.id.nenIcon).setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(LichSuActivity.this, kieu[1])));
                ((TextView) v.findViewById(R.id.txtNoiDung)).setText(Html.fromHtml("<b>" + TextUtils.htmlEncode(ls.tenNguoi) + "</b> "
                        + TextUtils.htmlEncode(ls.chiTiet), Html.FROM_HTML_MODE_LEGACY));
                ((TextView) v.findViewById(R.id.txtThoiGian)).setText(ThoiGian.hienThoiDiem(ls.thoiGian));
                return v;
            }
        };
        ListView lv = findViewById(R.id.lvDanhSach);
        lv.setAdapter(adapter);
        lv.setOnItemClickListener((p, v, vt, id) -> hienChiTiet(adapter.getItem(vt)));   // (4)

        // Chip thời gian: Hôm nay / 7 ngày / 30 ngày
        LinearLayout ln = findViewById(R.id.lnThoiGian);
        for (int i = 0; i < TEN_THOI_GIAN.length; i++) {
            final int vt = i;
            TextView c = taoChip(TEN_THOI_GIAN[i], v -> { thoiGian = vt; napDuLieu(); });
            ln.addView(c, thamSoChip());
            chipThoiGian.add(c);
        }

        // Ô tìm: gõ đến đâu lọc đến đó
        ((EditText) findViewById(R.id.edtTim)).addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { locVaHien(); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        napDuLieu();   // quay lại từ màn khác (vừa bán, nhập hàng...) là thấy thao tác mới
    }

    // ==================== 3. NẠP VÀ LỌC ====================

    // (2) Lấy các thao tác trong khoảng thời gian đang chọn
    private void napDuLieu() {
        for (int i = 0; i < chipThoiGian.size(); i++) chipThoiGian.get(i).setSelected(i == thoiGian);
        tatCa = heThong.layLichSu(ThoiGian.congNgay(-SO_NGAY[thoiGian]));
        locVaHien();
    }

    // (3) Lọc theo ô tìm, vẽ chip loại kèm số lượng, rồi lọc theo loại đang chọn
    private void locVaHien() {
        String tuKhoa = ((EditText) findViewById(R.id.edtTim)).getText().toString().trim();
        List<LichSu> theoTim = new ArrayList<>();
        for (LichSu ls : tatCa)
            if (tuKhoa.isEmpty() || ChuoiHelper.chua(ls.chiTiet, tuKhoa) || ChuoiHelper.chua(ls.tenNguoi, tuKhoa)) theoTim.add(ls);

        // Đếm mỗi loại; loại đang chọn mà không còn thao tác nào thì quay về Tất cả
        int[] dem = new int[MA_LOAI.length];
        for (LichSu ls : theoTim) for (int i = 0; i < MA_LOAI.length; i++) if (MA_LOAI[i].equals(ls.hanhDong)) dem[i]++;
        int viTriLoai = java.util.Arrays.asList(MA_LOAI).indexOf(loai);
        if (viTriLoai >= 0 && dem[viTriLoai] == 0) loai = "";

        LinearLayout ln = findViewById(R.id.lnLoai);
        ln.removeAllViews();
        TextView tatCaChip = taoChip("Tất cả (" + theoTim.size() + ")", v -> { loai = ""; locVaHien(); });
        tatCaChip.setSelected(loai.isEmpty());
        ln.addView(tatCaChip, thamSoChip());
        for (int i = 0; i < MA_LOAI.length; i++) {
            if (dem[i] == 0) continue;   // chỉ hiện loại đang có
            final String ma = MA_LOAI[i];
            TextView c = taoChip(TEN_LOAI[i] + " (" + dem[i] + ")", v -> { loai = ma; locVaHien(); });
            c.setSelected(ma.equals(loai));
            ln.addView(c, thamSoChip());
        }

        List<LichSu> ds = new ArrayList<>();
        for (LichSu ls : theoTim) if (loai.isEmpty() || loai.equals(ls.hanhDong)) ds.add(ls);
        // Ghi rõ khoảng ngày đang xem để thấy khác nhau giữa Hôm nay / 7 ngày / 30 ngày
        String tu = ThoiGian.congNgay(-SO_NGAY[thoiGian]);
        String khoang = SO_NGAY[thoiGian] == 0 ? "Hôm nay " + ngayNgan(tu) : "Từ " + ngayNgan(tu) + " đến " + ngayNgan(ThoiGian.homNay());
        ((TextView) findViewById(R.id.txtDem)).setText(khoang + " · " + ds.size() + " thao tác · chạm dòng xem chi tiết");
        adapter.clear();
        adapter.addAll(chenTieuDeNgay(ds));
        TextView trong = findViewById(R.id.txtTrong);
        trong.setText(tuKhoa.isEmpty() ? "Chưa có thao tác nào trong khoảng này" : "Không tìm thấy thao tác phù hợp");
        trong.setVisibility(ds.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ==================== TIÊU ĐỀ NGÀY TRONG DANH SÁCH ====================
    // Dòng tiêu đề là 1 LichSu đặc biệt: hanhDong = TIEU_DE, chiTiet = chữ hiện ra
    private static final String TIEU_DE = "__NGAY__";

    private static boolean laTieuDe(LichSu ls) {
        return TIEU_DE.equals(ls.hanhDong);
    }

    // Chèn "Hôm nay", "Hôm qua", "Thứ Tư, 10/12" trước nhóm thao tác của mỗi ngày
    private List<LichSu> chenTieuDeNgay(List<LichSu> ds) {
        List<LichSu> kq = new ArrayList<>();
        String ngayTruoc = "";
        for (LichSu ls : ds) {
            String ngay = ls.thoiGian.length() >= 10 ? ls.thoiGian.substring(0, 10) : "";
            if (!ngay.equals(ngayTruoc)) {
                int dem = 0;
                for (LichSu x : ds) if (x.thoiGian.startsWith(ngay)) dem++;
                LichSu td = new LichSu();
                td.hanhDong = TIEU_DE;
                td.chiTiet = tenNgay(ngay) + " · " + dem + " thao tác";
                kq.add(td);
                ngayTruoc = ngay;
            }
            kq.add(ls);
        }
        return kq;
    }

    private static String tenNgay(String ngay) {
        if (ngay.equals(ThoiGian.homNay())) return "Hôm nay, " + ngayNgan(ngay);
        if (ngay.equals(ThoiGian.congNgay(-1))) return "Hôm qua, " + ngayNgan(ngay);
        try {
            java.util.Calendar c = java.util.Calendar.getInstance();
            c.setTime(new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(ngay));
            String[] thu = {"Chủ nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy"};
            return thu[c.get(java.util.Calendar.DAY_OF_WEEK) - 1] + ", " + ngayNgan(ngay);
        } catch (java.text.ParseException e) {
            return ngayNgan(ngay);
        }
    }

    // "2026-12-10" -> "10/12"
    private static String ngayNgan(String ngay) {
        return ngay.length() >= 10 ? ngay.substring(8, 10) + "/" + ngay.substring(5, 7) : ngay;
    }

    private View dongTieuDe(View v, String chu) {
        TextView t = v instanceof TextView ? (TextView) v : new TextView(this);
        t.setText(chu);
        t.setTextColor(ContextCompat.getColor(this, R.color.mau_chinh));
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setPadding(dp(16), dp(14), dp(16), dp(4));
        return t;
    }

    // (4) Hộp thoại chi tiết 1 thao tác
    private void hienChiTiet(LichSu ls) {
        int vt = java.util.Arrays.asList(MA_LOAI).indexOf(ls.hanhDong);
        new MaterialAlertDialogBuilder(this)
                .setTitle(vt >= 0 ? TEN_LOAI[vt] : "Thao tác")
                .setMessage("Người thực hiện: " + ls.tenNguoi + "\nThời gian: " + ThoiGian.hienThoiDiem(ls.thoiGian)
                        + "\n\nNội dung: " + ls.chiTiet)
                .setPositiveButton("Đóng", null)
                .show();
    }

    // Chip bo tròn dùng chung kiểu với chip thể loại ở Trang chủ (nen_chip: chọn thì tô màu)
    private TextView taoChip(String chu, View.OnClickListener bam) {
        TextView c = new TextView(this);
        c.setText(chu);
        c.setBackgroundResource(R.drawable.nen_chip);
        c.setTextColor(ContextCompat.getColorStateList(this, R.color.chu_chip));
        c.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        c.setTypeface(null, android.graphics.Typeface.BOLD);
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(16), 0, dp(16), 0);
        c.setOnClickListener(bam);
        return c;
    }

    private LinearLayout.LayoutParams thamSoChip() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36));
        lp.setMarginEnd(dp(8));
        return lp;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    // ==================== 4. ICON VÀ MÀU THEO LOẠI THAO TÁC ====================
    // {icon, màu nền} theo loại thao tác
    private static int[] kieu(String ma) {
        if (HangSo.LS_THEM.equals(ma)) return new int[]{R.drawable.ic_them, R.color.o_xanh_la};
        if (HangSo.LS_SUA.equals(ma)) return new int[]{R.drawable.ic_sua, R.color.o_xanh_duong};
        if (HangSo.LS_XOA.equals(ma)) return new int[]{R.drawable.ic_xoa, R.color.do_nhat};
        if (HangSo.LS_BAN.equals(ma)) return new int[]{R.drawable.ic_gio_hang, R.color.o_hong};
        if (HangSo.LS_KHUYEN_MAI.equals(ma)) return new int[]{R.drawable.ic_khuyen_mai, R.color.o_cam};
        if (HangSo.LS_EMAIL.equals(ma)) return new int[]{R.drawable.ic_email, R.color.o_ngoc};
        if (HangSo.LS_CSV.equals(ma)) return new int[]{R.drawable.ic_xuat, R.color.o_xanh_duong};
        if (HangSo.LS_CUA_HANG.equals(ma)) return new int[]{R.drawable.ic_cua_hang, R.color.o_tim};
        if (HangSo.LS_TAI_KHOAN.equals(ma)) return new int[]{R.drawable.ic_khoa, R.color.o_tim};
        if (HangSo.LS_NHAP_HANG.equals(ma)) return new int[]{R.drawable.ic_nhap, R.color.o_ngoc};
        if (HangSo.LS_GIU_SACH.equals(ma)) return new int[]{R.drawable.ic_gio_hang, R.color.o_ngoc};
        return new int[]{R.drawable.ic_nguoi, R.color.nen_nhat};
    }
}
