package com.example.bookie.chung;

import android.app.Activity;
import android.util.TypedValue;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.bookie.R;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.khachhang.LuoiSachAdapter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #9 [FR-12] Bảng điều khiển chủ cửa hàng và Options Menu
//
// FILE NÀY LÀM GÌ?
//   Vẽ sách chia theo thể loại, lấy theo trang chủ bản anh trợ giảng (hàm veNhomTheLoai):
//   mỗi thể loại là một dòng tiêu đề "▎ Văn học (2)" và một lưới 3 cột bìa sách bên dưới.
//
// Ai gọi: BangDieuKhienActivity (tab "Tất cả" và mục "Sách mới tháng này" của chủ cửa hàng).
//
// LUỒNG CHẠY
//   (1) Gom sách vào từng thể loại: 5 thể loại có sẵn (HangSo.THE_LOAI) đứng trước, thể loại lạ (ví dụ nhập từ CSV) xếp sau.
//   (2) Thể loại nào có sách thì thêm tiêu đề + LuoiKhongCuon 3 cột dùng LuoiSachAdapter (adapter của Hiền).
//   (3) Chạm một ô -> gọi khiCham.chon(sach) để màn hình gọi tự mở Chi tiết sách.
// =====================================================================================================
public final class NhomTheLoai {
    private NhomTheLoai() { }

    // Màn hình gọi truyền vào việc cần làm khi chạm một cuốn sách
    public interface KhiChamSach {
        void chon(Sach s);
    }

    // Trả về các lưới đã tạo để màn hình của chủ cửa hàng gắn Context Menu (nhấn giữ) cho từng lưới
    public static List<GridView> ve(Activity a, LinearLayout dich, List<Sach> ds, KhiChamSach khiCham) {
        // ==================== (1) GOM SÁCH THEO THỂ LOẠI ====================
        Map<String, List<Sach>> nhom = new LinkedHashMap<>();
        for (String tl : HangSo.THE_LOAI) nhom.put(tl, new ArrayList<>());
        for (Sach s : ds) {
            String tl = s.getTheLoai() == null || s.getTheLoai().trim().isEmpty() ? "Khác" : s.getTheLoai().trim();
            if (!nhom.containsKey(tl)) nhom.put(tl, new ArrayList<>());
            nhom.get(tl).add(s);
        }

        // ==================== (2) MỖI THỂ LOẠI: TIÊU ĐỀ + LƯỚI 3 CỘT ====================
        List<GridView> cacLuoi = new ArrayList<>();
        float mat = a.getResources().getDisplayMetrics().density;
        for (Map.Entry<String, List<Sach>> e : nhom.entrySet()) {
            if (e.getValue().isEmpty()) continue;     // thể loại chưa có sách thì bỏ qua

            TextView tieuDe = new TextView(a);
            tieuDe.setText("▎ " + e.getKey() + "  (" + e.getValue().size() + ")");
            tieuDe.setTextColor(ContextCompat.getColor(a, R.color.chu));
            tieuDe.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
            tieuDe.setTypeface(null, android.graphics.Typeface.BOLD);
            tieuDe.setPadding(0, Math.round(14 * mat), 0, Math.round(8 * mat));
            dich.addView(tieuDe);

            LuoiKhongCuon luoi = LuoiKhongCuon.tao(a, 3);
            LuoiSachAdapter adapter = new LuoiSachAdapter(a, e.getValue());
            luoi.setAdapter(adapter);
            // (3) Chạm một ô sách -> báo cho màn hình gọi
            luoi.setOnItemClickListener((p, v, vt, id) -> khiCham.chon(adapter.getItem(vt)));
            dich.addView(luoi, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            cacLuoi.add(luoi);
        }
        return cacLuoi;
    }
}
