package com.example.bookie.chung;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #3 Dựng khung chung (skeleton) để mọi người code chức năng không đụng nhau
//
// FILE NÀY LÀM GÌ?
//   Mở ứng dụng Gọi điện và ứng dụng Email của máy bằng Intent ngầm định (slide "Giao tiếp giữa các ứng dụng"):
//     goi(): ACTION_DIAL mở trình quay số đã điền sẵn số, người dùng tự bấm gọi (không cần xin quyền CALL_PHONE).
//     guiEmail(): ACTION_SENDTO "mailto:" chỉ hiện các app email, điền sẵn người nhận, BCC, tiêu đề, nội dung.
//   Ai gọi: ChiTietSachActivity (gọi tác giả), TaiKhoanActivity và CuaHangActivity (gọi, email cửa hàng),
//   QuenMatKhauActivity và EmailKhuyenMaiActivity (gửi email).
// =====================================================================================================
public final class LienHe {
    private LienHe() { }

    // ==================== 1. GỌI ĐIỆN (ACTION_DIAL) ====================
    // ACTION_DIAL chỉ mở bàn phím gọi với số điền sẵn, không cần quyền CALL_PHONE
    public static void goi(Context c, String soDienThoai) {
        if (soDienThoai == null || soDienThoai.trim().isEmpty()) {
            Toast.makeText(c, "Chưa có số điện thoại", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            c.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + soDienThoai.trim())));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(c, "Máy không có ứng dụng gọi điện", Toast.LENGTH_SHORT).show();
        }
    }

    // ==================== 2. GỬI EMAIL (ACTION_SENDTO) ====================
    // ACTION_SENDTO + "mailto:" để chỉ ứng dụng Email nhận. den / bcc có thể null.
    public static boolean guiEmail(Context c, String[] den, String[] bcc, String tieuDe, String noiDung) {
        Intent it = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"));
        if (den != null) it.putExtra(Intent.EXTRA_EMAIL, den);
        if (bcc != null) it.putExtra(Intent.EXTRA_BCC, bcc);
        it.putExtra(Intent.EXTRA_SUBJECT, tieuDe);
        it.putExtra(Intent.EXTRA_TEXT, noiDung);
        try {
            c.startActivity(it);
            return true;
        } catch (ActivityNotFoundException e) {
            Toast.makeText(c, "Máy chưa có ứng dụng Email", Toast.LENGTH_LONG).show();
            return false;
        }
    }
}
