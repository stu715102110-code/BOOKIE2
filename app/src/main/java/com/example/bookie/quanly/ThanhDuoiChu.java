package com.example.bookie.quanly;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.bookie.R;
import com.example.bookie.hethong.LichSuActivity;

// =====================================================================================================
// PHỤ TRÁCH: Duyên · Issue #25 [FR-15] Lịch sử hệ thống ghi tên người thực hiện
// (Trước đây của Lâm; chuyển sang Duyên vì đi cùng màn Lịch sử #25 và Báo cáo #24 của Duyên.)
//
// FILE NÀY LÀM GÌ?
//   Thanh điều hướng dưới của chủ cửa hàng (ql_thanh_duoi.xml): Trang chủ | Báo cáo | Lịch sử,
//   lấy theo bản anh trợ giảng. Cách làm giống ThanhDuoi của khách (Hiền).
//
// Ai gọi: BangDieuKhienActivity, BaoCaoActivity, LichSuActivity gọi ThanhDuoiChu.gan(this, TAB_HIEN_TAI) trong onCreate().
//
// LUỒNG CHẠY
//   (1) Tô màu tab đang mở (đỏ đô, chữ đậm), các tab còn lại màu xám.
//   (2) Chạm tab khác -> mở màn hình của tab đó. Trang chủ (Bảng điều khiển) luôn nằm dưới cùng,
//       nên đang ở Báo cáo mà bấm Lịch sử thì đóng Báo cáo rồi mở Lịch sử; bấm nút Back là về Trang chủ.
// =====================================================================================================
public final class ThanhDuoiChu {
    private ThanhDuoiChu() { }

    public static final int TRANG_CHU = 0;
    public static final int BAO_CAO = 1;
    public static final int LICH_SU = 2;

    // ==================== 1. BẢNG ID CỦA 3 TAB ====================
    private static final int[] TAB = {R.id.tabChuTrangChu, R.id.tabChuBaoCao, R.id.tabChuLichSu};
    private static final int[] ICON = {R.id.icChuTrangChu, R.id.icChuBaoCao, R.id.icChuLichSu};
    private static final int[] CHU = {R.id.chuChuTrangChu, R.id.chuChuBaoCao, R.id.chuChuLichSu};
    private static final Class<?>[] MAN = {BangDieuKhienActivity.class, BaoCaoActivity.class, LichSuActivity.class};

    // ==================== 2. GẮN THANH DƯỚI VÀO MÀN HÌNH ====================
    public static void gan(Activity a, int hienTai) {
        for (int i = 0; i < TAB.length; i++) {
            // (1) Tô màu tab đang chọn
            boolean chon = i == hienTai;
            int mau = ContextCompat.getColor(a, chon ? R.color.mau_chinh : R.color.chu_phu);
            ((ImageView) a.findViewById(ICON[i])).setImageTintList(ColorStateList.valueOf(mau));
            TextView chu = a.findViewById(CHU[i]);
            chu.setTextColor(mau);
            chu.setTypeface(null, chon ? Typeface.BOLD : Typeface.NORMAL);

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
