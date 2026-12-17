package com.example.bookie.chung;

import android.graphics.Bitmap;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import android.util.TypedValue;

import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import com.example.bookie.R;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.sach.AnhHelper;
import com.google.android.material.card.MaterialCardView;

// =====================================================================================================
// PHỤ TRÁCH: Linh · Issue #16 [FR-05] Ảnh bìa: chụp ảnh và chọn từ thư viện
// (Trước đây của Lâm; chuyển sang Linh cùng phần ảnh bìa #16 để chia việc cân bằng hơn.)
//
// FILE NÀY LÀM GÌ?
//   Hiện bìa sách trong layout bia_sach.xml, dùng ở mọi danh sách và màn Chi tiết:
//     - Sách có ảnh (cột avatar_path) -> đọc ảnh bằng AnhHelper.docAnh() rồi hiện.
//     - Chưa có ảnh -> tô một trong 5 màu pastel (chọn theo id sách nên mỗi cuốn luôn giữ 1 màu) và ghi tên sách lên bìa.
//   Ai gọi: SachAdapter, FormSachActivity (Linh), LuoiSachAdapter, ChiTietSachActivity, TrangChuActivity (Hiền), BanSachActivity (Ly).
// =====================================================================================================
public final class BiaSach {
    private BiaSach() { }

    // ==================== 1. 5 CẶP MÀU BÌA (NỀN / CHỮ) ====================

    private static final int[] NEN = {R.color.bia_1, R.color.bia_2, R.color.bia_3, R.color.bia_4, R.color.bia_5};
    private static final int[] CHU = {R.color.bia_chu_1, R.color.bia_chu_2, R.color.bia_chu_3, R.color.bia_chu_4, R.color.bia_chu_5};

    // ==================== 2. HIỆN BÌA: CÓ ẢNH THÌ HIỆN ẢNH, CHƯA CÓ THÌ TÔ MÀU ====================

    public static void hien(View bia, Sach s) {
        MaterialCardView the = bia.findViewById(R.id.bia);
        TextView chu = bia.findViewById(R.id.chuBia);
        ImageView anh = bia.findViewById(R.id.anhBia);
        int i = Math.abs(s.getId()) % NEN.length;
        the.setCardBackgroundColor(ContextCompat.getColor(bia.getContext(), NEN[i]));
        chu.setTextColor(ContextCompat.getColor(bia.getContext(), CHU[i]));
        chu.setText(s.getTenSach());

        // Bìa nhỏ (trong danh sách) thì dùng chữ cỡ cố định 9sp để không bị ngắt giữa một từ;
        // bìa lớn thì để chữ tự co giãn theo khung.
        int rong = the.getLayoutParams() == null ? -1 : the.getLayoutParams().width;
        float mat = bia.getResources().getDisplayMetrics().density;
        if (rong > 0 && rong < 90 * mat) {
            TextViewCompat.setAutoSizeTextTypeWithDefaults(chu, TextViewCompat.AUTO_SIZE_TEXT_TYPE_NONE);
            chu.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
            chu.setPadding((int) (6 * mat), 0, (int) (4 * mat), (int) (6 * mat));
        }

        Bitmap bm = AnhHelper.docAnh(s.getAvatarPath(), 480);
        if (bm != null) {
            anh.setImageBitmap(bm);
            anh.setVisibility(View.VISIBLE);
        } else {
            anh.setImageDrawable(null);
            anh.setVisibility(View.GONE);
        }
    }
}
