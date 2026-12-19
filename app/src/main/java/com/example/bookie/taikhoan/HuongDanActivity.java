package com.example.bookie.taikhoan;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import com.example.bookie.R;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.ManHinhCoBan;

// =====================================================================================================
// PHỤ TRÁCH: Hiền · Issue #46 [Mới] Hướng dẫn sử dụng trong app: Hướng dẫn sử dụng trong app. Layout: res/layout/tk_huong_dan.xml
// CHỨC NĂNG MỚI TRONG FILE: Lâm · Issue #47 (2 trang hướng dẫn khách: Đặt giữ sách, Lấy sách tại quầy)
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Vài trang giới thiệu cách dùng BOOKIE. Tự hiện ở lần mở app đầu tiên (trước màn hình Đăng nhập),
//   sau đó xem lại được ở menu 3 chấm của chủ cửa hàng hoặc dòng "Hướng dẫn sử dụng" ở tab Tài khoản của khách.
//
// LUỒNG CHẠY
//   (1) DangNhapActivity gọi daXem(): chưa xem lần nào thì mở màn hình này.
//   (2) Nút Tiếp / Quay lại (hoặc vuốt trái / phải) -> hienTrang() đổi biểu tượng, tiêu đề, nội dung và chấm trang.
//   (3) Trang cuối bấm "Bắt đầu", hoặc bấm "Bỏ qua" -> ghiDaXem() vào SharedPreferences -> đóng màn hình.
//   Dùng file SharedPreferences RIÊNG (không phải file phiên đăng nhập), để đăng xuất không làm hướng dẫn hiện lại.
// =====================================================================================================
public class HuongDanActivity extends ManHinhCoBan {

    // Màn hình dùng được khi CHƯA đăng nhập (xem ManHinhCoBan.canDangNhap)
    @Override
    protected boolean canDangNhap() {
        return false;
    }

    // ==================== 1. NỘI DUNG CÁC TRANG ====================
    private static final int[] BIEU_TUONG = {R.drawable.ic_sach, R.drawable.ic_tim_kiem, R.drawable.ic_tim,
            R.drawable.ic_gio_hang, R.drawable.ic_cua_hang, R.drawable.ic_nguoi, R.drawable.ic_gio_hang, R.drawable.ic_bao_cao};
    private static final String[] TIEU_DE = {"Chào mừng đến BOOKIE", "Tìm sách thật nhanh", "Yêu thích và biểu đồ",
            "Đặt giữ sách", "Lấy sách tại quầy", "Tài khoản của bạn", "Bán hàng và nhập hàng", "Báo cáo lãi lỗ"};
    private static final String[] NOI_DUNG = {
            "Ứng dụng quản lý và bán sách cho nhà sách nhỏ.\nKhách hàng xem sách, thả tim sách mình thích.\n"
                    + "Chủ cửa hàng quản lý kho, bán hàng, nhập hàng và xem lãi lỗ.",
            "Gõ tên sách hoặc tác giả vào ô tìm kiếm, gõ không dấu cũng tìm được.\n"
                    + "Chạm thể loại để lọc, chạm một cuốn để xem chi tiết.",
            "Bấm Yêu thích ở trang chi tiết để lưu sách.\n"
                    + "Tab Yêu thích có mục \"Được thích nhất\": biểu đồ những cuốn được nhiều người thích nhất.",
            // Khách đặt giữ sách trong Giỏ hàng (Issue #47)
            "1. Chạm một cuốn sách, bấm \"Thêm vào giỏ\".\n"
                    + "2. Mở tab Giỏ, tích chọn sách, chỉnh số lượng rồi bấm \"Đặt giữ sách\".\n"
                    + "3. Nhập họ tên, số điện thoại (bắt buộc), email và chọn hẹn lấy trong 1, 3 hoặc 7 ngày.\n"
                    + "4. Bấm \"Đặt đơn\", rồi gọi hoặc gửi Gmail cho cửa hàng để xác nhận.",
            "Đến cửa hàng trước hạn, đọc số đơn (xem ở tab Giỏ → Đơn đã đặt) để nhân viên lấy sách.\n"
                    + "Thanh toán tại quầy, mua nhiều được giảm thêm như khi mua trực tiếp.\n"
                    + "Quá hạn chưa đến lấy, đơn tự hủy và app báo \"Đơn đặt sách đã hủy\". Muốn hủy sớm, bấm Hủy ở đơn.",
            "Chạm ảnh đại diện ở tab Tài khoản để chụp hoặc chọn ảnh.\n"
                    + "Quên mật khẩu? Nhận mã 6 số qua email (dùng trong 10 phút) rồi tự đặt mật khẩu mới.",
            "Chủ cửa hàng bán sách tại quầy: mua từ " + HangSo.MUA_NHIEU_MUC_1 + " cuốn giảm thêm " + HangSo.GIAM_MUC_1
                    + "%, từ " + HangSo.MUA_NHIEU_MUC_2 + " cuốn giảm thêm " + HangSo.GIAM_MUC_2 + "%.\n"
                    + "Nhập hàng từ nhà cung cấp bán buôn hoặc bán lẻ, kho tự cộng thêm.",
            "Báo cáo cho biết tiền vào (bán sách), tiền ra (nhập hàng), giá vốn và lãi theo 7 ngày, 30 ngày hoặc tháng.\n"
                    + "Xem lại hướng dẫn này ở menu 3 chấm (chủ cửa hàng) hoặc tab Tài khoản (khách hàng)."};

    private static final String PREFS = "bookie_cai_dat";
    private static final String KHOA_DA_XEM = "da_xem_huong_dan";
    private int trang = 0;

    // ==================== 2. ĐÃ XEM HƯỚNG DẪN CHƯA (SHAREDPREFERENCES) ====================
    public static boolean daXem(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KHOA_DA_XEM, false);
    }

    private void ghiDaXem() {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KHOA_DA_XEM, true).apply();
    }

    // ==================== 3. KHỞI TẠO: NÚT BẤM VÀ VUỐT ====================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tk_huong_dan);
        if (savedInstanceState != null) trang = savedInstanceState.getInt("trang", 0);
        ghiDaXem();   // đã mở là tính đã xem, lần sau không tự hiện nữa
        findViewById(R.id.btnBoQua).setOnClickListener(v -> finish());
        findViewById(R.id.btnTruoc).setOnClickListener(v -> doiTrang(-1));
        findViewById(R.id.btnTiep).setOnClickListener(v -> {
            if (trang == TIEU_DE.length - 1) finish(); else doiTrang(+1);
        });
        // Vuốt sang trái là trang sau, sang phải là trang trước (GestureDetector bắt cú "fling")
        GestureDetector vuot = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || Math.abs(e2.getX() - e1.getX()) < 120 || Math.abs(vx) < Math.abs(vy)) return false;
                doiTrang(e2.getX() < e1.getX() ? +1 : -1);
                return true;
            }
        });
        findViewById(R.id.lnTrang).setOnTouchListener((v, e) -> vuot.onTouchEvent(e));
        hienTrang();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("trang", trang);
    }

    // ==================== 4. HIỆN MỘT TRANG ====================
    private void doiTrang(int buoc) {
        int moi = trang + buoc;
        if (moi < 0 || moi >= TIEU_DE.length) return;
        trang = moi;
        hienTrang();
    }

    private void hienTrang() {
        ((ImageView) findViewById(R.id.imgBieuTuong)).setImageResource(BIEU_TUONG[trang]);
        ((TextView) findViewById(R.id.txtTieuDe)).setText(TIEU_DE[trang]);
        ((TextView) findViewById(R.id.txtNoiDung)).setText(NOI_DUNG[trang]);
        findViewById(R.id.btnTruoc).setVisibility(trang == 0 ? View.INVISIBLE : View.VISIBLE);
        ((MaterialButton) findViewById(R.id.btnTiep)).setText(trang == TIEU_DE.length - 1 ? "Bắt đầu" : "Tiếp");
        // Chấm trang: chấm của trang đang xem dài và sáng hơn
        LinearLayout cham = findViewById(R.id.lnCham);
        cham.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < TIEU_DE.length; i++) {
            View c = new View(this);
            c.setBackgroundResource(R.drawable.nen_thanh_bar);
            c.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this,
                    i == trang ? R.color.trang : R.color.mau_dam_hon)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.round((i == trang ? 22 : 8) * d), Math.round(8 * d));
            lp.setMargins(Math.round(4 * d), 0, Math.round(4 * d), 0);
            cham.addView(c, lp);
        }
    }
}
