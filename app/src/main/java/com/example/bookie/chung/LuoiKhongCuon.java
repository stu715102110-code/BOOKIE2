package com.example.bookie.chung;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.AttributeSet;
import android.widget.GridView;

// =====================================================================================================
// PHỤ TRÁCH: Hiền · Issue #20 [FR-08] Trang chủ khách hàng và tìm kiếm
// (Trước đây của Lâm; chuyển sang Hiền vì chủ yếu dùng cho lưới sách phía khách #20.)
//
// FILE NÀY LÀM GÌ?
//   GridView tự cao theo số ô, để đặt được bên trong ScrollView.
//   Vì sao cần? GridView thường tự cuộn riêng, nên khi nằm trong ScrollView nó chỉ hiện được 1 hàng.
//   Lớp này đo lại chiều cao (onMeasure) cho đủ chứa mọi ô, việc cuộn để ScrollView bên ngoài lo.
//   Cách dùng: LuoiKhongCuon luoi = LuoiKhongCuon.tao(this, soCot); luoi.setAdapter(...); rồi addView vào layout.
//   Ai gọi: kh_trang_chu.xml (lưới tất cả sách), GiamGiaActivity (Hiền), NhomTheLoai và BangDieuKhienActivity (Lâm).
// =====================================================================================================
public class LuoiKhongCuon extends GridView {
    public LuoiKhongCuon(Context context) { super(context); }
    public LuoiKhongCuon(Context context, AttributeSet attrs) { super(context, attrs); }
    public LuoiKhongCuon(Context context, AttributeSet attrs, int defStyle) { super(context, attrs, defStyle); }

    // ==================== 1. ĐO CHIỀU CAO: BUNG HẾT CÁC HÀNG ====================
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int caoToiDa = MeasureSpec.makeMeasureSpec(Integer.MAX_VALUE >> 2, MeasureSpec.AT_MOST);
        super.onMeasure(widthMeasureSpec, caoToiDa);
    }

    // ==================== 2. TẠO NHANH BẰNG CODE ====================
    // soCot = 1: danh sách dọc như ListView; soCot = 3: lưới bìa sách như trang chủ bản anh trợ giảng
    public static LuoiKhongCuon tao(Context c, int soCot) {
        int cach = Math.round(8 * c.getResources().getDisplayMetrics().density);
        LuoiKhongCuon l = new LuoiKhongCuon(c);
        l.setNumColumns(soCot);
        l.setStretchMode(STRETCH_COLUMN_WIDTH);
        l.setHorizontalSpacing(cach);
        l.setVerticalSpacing(soCot == 1 ? 0 : cach);
        l.setSelector(new ColorDrawable(Color.TRANSPARENT));   // bỏ màu nền khi chạm, thẻ sách đã có hiệu ứng riêng
        return l;
    }
}
