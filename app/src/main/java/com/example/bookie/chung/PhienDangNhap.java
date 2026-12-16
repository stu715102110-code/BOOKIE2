package com.example.bookie.chung;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.bookie.chung.model.NguoiDung;

// =====================================================================================================
// PHỤ TRÁCH: Ly · Issue #11 [FR-01] Đăng nhập: băm mật khẩu có muối và ghi nhớ phiên
// CHỨC NĂNG MỚI TRONG FILE: Ly · Issue #38 (ghi nhớ tên đăng nhập)
// (Lâm dựng khung ở #3, Ly viết phần thật ở #11.)
//
// FILE NÀY LÀM GÌ?
//   Lưu "ai đang đăng nhập" vào SharedPreferences (một file nhỏ dạng khóa - giá trị trong bộ nhớ riêng của app).
//   Nếu có tích CheckBox "Ghi nhớ đăng nhập" thì lần sau mở app vào thẳng trang chính; không tích thì phải đăng nhập lại.
//   Luồng: DangNhapActivity / DangKyActivity gọi luu() -> các màn hình khác đọc layId(), layHoTen(), laChuCuaHang()
//   -> DangNhapActivity.dangXuat() gọi dangXuat() để xóa phiên.
// =====================================================================================================
public final class PhienDangNhap {
    private PhienDangNhap() { }

    // ==================== 1. LƯU VÀ XÓA PHIÊN ĐĂNG NHẬP (SHAREDPREFERENCES) ====================

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(HangSo.PREFS_PHIEN, Context.MODE_PRIVATE);
    }

    public static void luu(Context c, NguoiDung nd, boolean ghiNho) {
        prefs(c).edit()
                .putBoolean("ghi_nho", ghiNho)
                .putInt("id", nd.getId())
                .putString("ho_ten", nd.getHoTen())
                .putString("ten_dang_nhap", nd.getTenDangNhap())
                .putString("email", nd.getEmail())
                .putString("vai_tro", nd.getVaiTro())
                .apply();
    }

    public static void dangXuat(Context c) {
        prefs(c).edit().clear().apply();
    }

    // ==================== 2. ĐỌC THÔNG TIN NGƯỜI ĐANG ĐĂNG NHẬP ====================

    public static boolean daDangNhap(Context c) {
        return prefs(c).getInt("id", -1) != -1;
    }

    // Ghi nhớ tên đăng nhập: lưu ở file SharedPreferences riêng (bookie_cai_dat), vì đăng xuất sẽ xóa sạch file phiên.
    // Chỉ nhớ tên, KHÔNG nhớ mật khẩu: mở app lần sau vẫn phải gõ mật khẩu.
    public static void ghiNhoTen(Context c, String ten) {
        c.getSharedPreferences("bookie_cai_dat", Context.MODE_PRIVATE).edit().putString("ten_ghi_nho", ten).apply();
    }

    public static String layTenGhiNho(Context c) {
        return c.getSharedPreferences("bookie_cai_dat", Context.MODE_PRIVATE).getString("ten_ghi_nho", "");
    }

    public static boolean duocGhiNho(Context c) {
        return prefs(c).getBoolean("ghi_nho", false);
    }

    public static int layId(Context c) {
        return prefs(c).getInt("id", -1);
    }

    public static String layHoTen(Context c) {
        return prefs(c).getString("ho_ten", "");
    }

    public static String layEmail(Context c) {
        return prefs(c).getString("email", "");
    }

    public static String layTenDangNhap(Context c) {
        return prefs(c).getString("ten_dang_nhap", "");
    }

    public static boolean laChuCuaHang(Context c) {
        return HangSo.VAI_TRO_CHU.equals(prefs(c).getString("vai_tro", ""));
    }
}
