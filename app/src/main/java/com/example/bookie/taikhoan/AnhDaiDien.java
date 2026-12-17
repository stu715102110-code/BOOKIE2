package com.example.bookie.taikhoan;

import android.app.Activity;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.bookie.chung.ChuoiHelper;
import com.example.bookie.chung.PhienDangNhap;
import com.example.bookie.sach.AnhHelper;

// =====================================================================================================
// PHỤ TRÁCH: Hiền · Issue #45 [Mới] Ảnh đại diện người dùng: ảnh đại diện người dùng
//
// FILE NÀY LÀM GÌ?
//   Hiện ảnh đại diện của người đang đăng nhập vào một ô tròn. Chưa có ảnh thì hiện chữ cái đầu của họ tên như cũ.
//   Ô tròn gồm 2 view chồng lên nhau trong FrameLayout: TextView (chữ cái đầu) và ImageView (ảnh). Có ảnh thì ẩn chữ.
//
// Ai gọi: TaiKhoanActivity (sau khi chụp/chọn/xóa ảnh), TrangChuActivity (onResume, để đổi ảnh xong quay lại là thấy ngay).
// =====================================================================================================
public final class AnhDaiDien {
    private AnhDaiDien() { }

    public static void hien(Activity a, TextView chu, ImageView anh) {
        String duongDan = new TaiKhoanDao(a).layAnhDaiDien(PhienDangNhap.layId(a));
        Bitmap bm = AnhHelper.docAnh(duongDan, 300);   // đọc ảnh đã thu nhỏ (có bộ nhớ đệm)
        if (bm != null) {
            anh.setImageBitmap(bm);
            anh.setVisibility(View.VISIBLE);
            chu.setVisibility(View.INVISIBLE);
        } else {
            anh.setVisibility(View.GONE);
            chu.setVisibility(View.VISIBLE);
            chu.setText(ChuoiHelper.chuDau(PhienDangNhap.layHoTen(a)));
        }
    }
}
