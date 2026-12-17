package com.example.bookie.chung;

import java.text.Normalizer;
import java.util.Locale;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #3 Dựng khung chung (skeleton) để mọi người code chức năng không đụng nhau
//
// FILE NÀY LÀM GÌ?
//   Xử lý chuỗi tiếng Việt cho chức năng tìm kiếm:
//     boDau(): bỏ dấu và đổi về chữ thường, "Nhà Giả Kim" -> "nha gia kim".
//     chua(): kiểm tra một chuỗi có chứa từ khóa không, cả hai đều được bỏ dấu trước khi so.
//     chuDau(): lấy chữ cái đầu của tên để vẽ ảnh đại diện tròn ("Minh An" -> "M").
//   Nhờ vậy gõ "nha gia kim" hay "NHÀ GIẢ KIM" đều tìm ra "Nhà giả kim".
//   Ai gọi: SachAdapter.getFilter() (Linh), LuoiSachAdapter.getFilter() (Hiền), TaiKhoanActivity, TrangChuActivity.
// =====================================================================================================
public final class ChuoiHelper {
    private ChuoiHelper() { }

    // ==================== 1. BỎ DẤU TIẾNG VIỆT ĐỂ TÌM KIẾM ====================

    public static String boDau(String s) {
        if (s == null) return "";
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        t = t.replace('đ', 'd').replace('Đ', 'D');
        return t.toLowerCase(Locale.ROOT).trim();
    }

    public static boolean chua(String goc, String tuKhoa) {
        return boDau(goc).contains(boDau(tuKhoa));
    }

    // ==================== 2. CHỮ CÁI ĐẦU CHO ẢNH ĐẠI DIỆN ====================
    // Chữ cái đầu để làm ảnh đại diện tròn, ví dụ "Khánh Ly" -> "K"
    public static String chuDau(String ten) {
        if (ten == null || ten.trim().isEmpty()) return "?";
        return ten.trim().substring(0, 1).toUpperCase(Locale.ROOT);
    }
}
