package com.example.bookie.taikhoan;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

// =====================================================================================================
// PHỤ TRÁCH: Ly · Issue #11 [FR-01] Đăng nhập: băm mật khẩu có muối và ghi nhớ phiên
// CHỨC NĂNG MỚI TRONG FILE: Ly · Issue #37 (mã xác nhận)
//
// FILE NÀY LÀM GÌ?
//   Băm mật khẩu SHA-256 kèm "muối" (salt) ngẫu nhiên riêng cho từng tài khoản.
//   CSDL chỉ lưu bản băm + muối, không bao giờ lưu mật khẩu gốc.
//
// Ai gọi: TaiKhoanDao (băm khi đăng ký, đăng nhập, đổi mật khẩu), QuenMatKhauActivity (taoMaXacNhan),
// DuLieuMau của Linh (băm mật khẩu tài khoản mẫu admin, khach1, khach2).
// =====================================================================================================
public final class MatKhauHelper {
    private MatKhauHelper() { }

    // ==================== 1. BĂM MẬT KHẨU SHA-256 CÓ MUỐI ====================

    public static String taoMuoi() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        return sangHex(b);
    }

    public static String bam(String matKhau, String muoi) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] kq = md.digest((muoi + matKhau).getBytes(StandardCharsets.UTF_8));
            return sangHex(kq);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // ==================== 2. MÃ XÁC NHẬN VÀ HÀM PHỤ ====================
    // Mã xác nhận 6 chữ số cho chức năng Quên mật khẩu. SecureRandom: số ngẫu nhiên khó đoán (an toàn hơn Random).
    public static String taoMaXacNhan() {
        return String.valueOf(100000 + new SecureRandom().nextInt(900000));
    }

    private static String sangHex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
