package com.example.bookie.hethong;

import android.graphics.Paint;
import android.view.View;
import android.widget.TextView;

import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.model.Sach;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

// =====================================================================================================
// PHỤ TRÁCH: Duyên · Issue #18 [FR-07] Khuyến mãi: chọn sách và phần trăm giảm
// CHỨC NĂNG MỚI TRONG FILE: Lâm · Issue #49 (giảm giá mua nhiều)
//
// FILE NÀY LÀM GÌ?
//   Mọi thứ về giá tiền, để cả app tính và hiện giá giống hệt nhau:
//     dinhDang(): 81000 -> "81.000đ".   giaSauGiam() / giaBan(): giá gốc x (100 - % giảm), làm tròn 1.000đ (BR-05).
//     hienGia(): hiện giá mới màu đỏ và giá gốc gạch ngang (chỉ hiện giá gốc khi sách đang giảm).
//     docSoTien(): đọc chuỗi người dùng gõ ("95.000") thành số.
//   Ai gọi: SachAdapter, FormSachActivity (Linh), LuoiSachAdapter, ChiTietSachActivity (Hiền), BanHangDao, BanSachActivity (Ly),
//   EmailKhuyenMaiActivity, BaoCaoActivity...
// =====================================================================================================
public final class GiaHelper {
    private GiaHelper() { }

    // ==================== 1. ĐỊNH DẠNG TIỀN ====================
    // 79000 -> "79.000đ"
    public static String dinhDang(double tien) {
        DecimalFormatSymbols ky = new DecimalFormatSymbols(Locale.US);
        ky.setGroupingSeparator('.');
        return new DecimalFormat("#,##0", ky).format(tien) + "đ";
    }

    // ==================== 2. TÍNH GIÁ SAU GIẢM (BR-05) ====================
    // BR-05: giá sau giảm làm tròn tới 1.000đ
    public static double giaSauGiam(double giaGoc, int phanTram) {
        return Math.round(giaGoc * (100 - phanTram) / 100.0 / 1000.0) * 1000.0;
    }

    public static double giaBan(Sach s) {
        return giaSauGiam(s.getGiaTien(), s.getPhanTramGiam());
    }

    // Giảm giá khi mua nhiều: từ 5 cuốn giảm thêm 5%, từ 10 cuốn giảm thêm 10% (mốc đặt ở HangSo)
    public static int phanTramMuaNhieu(int soLuong) {
        if (soLuong >= HangSo.MUA_NHIEU_MUC_2) return HangSo.GIAM_MUC_2;
        if (soLuong >= HangSo.MUA_NHIEU_MUC_1) return HangSo.GIAM_MUC_1;
        return 0;
    }

    // Đơn giá 1 cuốn khi mua "soLuong" cuốn: lấy giá bán (đã trừ khuyến mãi), trừ tiếp % mua nhiều, làm tròn 1.000đ
    public static double donGiaKhiMua(Sach s, int soLuong) {
        return giaSauGiam(giaBan(s), phanTramMuaNhieu(soLuong));
    }

    // ==================== 3. HIỆN GIÁ LÊN MÀN HÌNH ====================
    // Hiện giá mới; nếu đang giảm thì hiện thêm giá gốc gạch ngang
    public static void hienGia(TextView giaMoi, TextView giaGoc, Sach s) {
        giaMoi.setText(dinhDang(giaBan(s)));
        if (giaGoc == null) return;
        if (s.dangGiam()) {
            giaGoc.setText(dinhDang(s.getGiaTien()));
            giaGoc.setPaintFlags(giaGoc.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            giaGoc.setVisibility(View.VISIBLE);
        } else {
            giaGoc.setVisibility(View.GONE);
        }
    }

    // ==================== 4. ĐỌC SỐ TIỀN NGƯỜI DÙNG GÕ ====================
    // Đọc số tiền người dùng gõ, chấp nhận "86.000", "86,000", "86000"; sai thì trả -1
    public static double docSoTien(String chu) {
        if (chu == null) return -1;
        String s = chu.replace(".", "").replace(",", "").replace("đ", "").trim();
        if (s.isEmpty()) return -1;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
