package com.example.bookie.khachhang;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.bookie.R;
import com.example.bookie.taikhoan.TaiKhoanActivity;

// =====================================================================================================
// PHỤ TRÁCH: Hiền · Issue #20 [FR-08] Trang chủ khách hàng và tìm kiếm
//
// FILE NÀY LÀM GÌ?
//   Thanh điều hướng dưới của khách (kh_thanh_duoi.xml): Trang chủ / Giảm giá / Yêu thích / Tài khoản.
//   Tab "Giảm giá" lấy theo bản anh trợ giảng. Bản của chủ cửa hàng nằm ở quanly/ThanhDuoiChu (Duyên), cách làm giống hệt.
//
// Ai gọi: TrangChuActivity, GiamGiaActivity, YeuThichActivity, TaiKhoanActivity gọi ThanhDuoi.gan(this, TAB_HIEN_TAI) trong onCreate().
//
// LUỒNG CHẠY
//   (1) Tô màu tab đang mở (đỏ đô, chữ đậm), các tab còn lại màu xám.
//   (2) Chạm tab khác -> mở màn hình của tab đó, không có hiệu ứng chuyển cảnh.
//       Trang chủ luôn nằm dưới cùng; đang ở tab khác thì đóng tab hiện tại để không chồng nhiều màn hình.
// =====================================================================================================
public final class ThanhDuoi {
    private ThanhDuoi() { }

    public static final int TRANG_CHU = 0;
    public static final int GIAM_GIA = 1;
    public static final int GIO_HANG = 2;    // tab mới: giỏ hàng, đặt giữ sách
    public static final int YEU_THICH = 3;
    public static final int TAI_KHOAN = 4;

    // ==================== 1. BẢNG ID CỦA 4 TAB (cùng thứ tự với hằng số ở trên) ====================
    private static final int[] TAB = {R.id.tabTrangChu, R.id.tabGiamGia, R.id.tabGioHang, R.id.tabYeuThich, R.id.tabTaiKhoan};
    private static final int[] ICON = {R.id.icTrangChu, R.id.icGiamGia, R.id.icGioHang, R.id.icYeuThich, R.id.icTaiKhoan};
    private static final int[] CHU = {R.id.chuTrangChu, R.id.chuGiamGia, R.id.chuGioHang, R.id.chuYeuThich, R.id.chuTaiKhoan};
    private static final Class<?>[] MAN = {TrangChuActivity.class, GiamGiaActivity.class, GioHangActivity.class, YeuThichActivity.class, TaiKhoanActivity.class};

    // ==================== 2. GẮN THANH DƯỚI VÀO MÀN HÌNH ====================
    public static void gan(Activity a, int hienTai) {
        for (int i = 0; i < TAB.length; i++) {
            // (1) Tô màu tab đang chọn
            boolean chon = i == hienTai;
            int mau = ContextCompat.getColor(a, chon ? R.color.mau_chinh : R.color.chu_phu);
            ImageView ic = a.findViewById(ICON[i]);
            TextView chu = a.findViewById(CHU[i]);
            ic.setImageTintList(ColorStateList.valueOf(mau));
            if (i == YEU_THICH && chon) ic.setImageResource(R.drawable.ic_tim);   // đang ở Yêu thích thì tim tô đặc
            chu.setTextColor(mau);
            chu.setTypeface(null, chon ? Typeface.BOLD : Typeface.NORMAL);
            if (i == GIO_HANG) {   // hiện số cuốn đang có trong giỏ
                int n = new GioHangDao(a).demTrongGio();
                chu.setText(n > 0 ? "Giỏ (" + n + ")" : "Giỏ hàng");
            }

            // (2) Chạm tab khác thì chuyển màn hình
            final int dich = i;
            a.findViewById(TAB[i]).setOnClickListener(v -> {
                if (dich == hienTai) return;
                Intent it = new Intent(a, MAN[dich]);
                it.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
                if (dich == TRANG_CHU) it.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                a.startActivity(it);
                if (hienTai != TRANG_CHU) a.finish();
                a.overridePendingTransition(0, 0);
            });
        }
    }
}
