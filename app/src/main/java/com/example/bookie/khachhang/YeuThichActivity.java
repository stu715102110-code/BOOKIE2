package com.example.bookie.khachhang;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.bookie.R;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.HeThongDao;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Hiền · Issue #21 [FR-10] Yêu thích sách
// CHỨC NĂNG MỚI TRONG FILE: Ly · Issue #40 (tab Top thích)
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Tab Yêu thích của khách, có 2 tab con giống bản anh trợ giảng: "Đã thích" và "Lịch sử xem".
//   Dữ liệu vẫn lưu trong SQLite như cũ: bảng YeuThich (KhachHangDao, #21) và bảng LichSuXem (HeThongDao, #22 của Duyên).
//
// LUỒNG CHẠY
//   Mở từ: tab "Yêu thích" ở thanh dưới (ThanhDuoi) hoặc dòng "Yêu thích" ở TaiKhoanActivity.
//   (1) onCreate: gắn thanh dưới, GridView + LuoiSachAdapter, 2 tab con, nút "Xóa lịch sử".
//   (2) onResume -> taiLai(): tab "Đã thích" -> KhachHangDao.laySachYeuThich();
//       tab "Lịch sử xem" -> HeThongDao.laySachVuaXem(50). Bỏ tim ở Chi tiết sách rồi quay lại thì tự cập nhật.
//   (3) Chạm tab con -> đổi tabCon -> taiLai(). Chạm một sách -> ChiTietSachActivity.
//   (4) "Xóa lịch sử" (chỉ hiện ở tab Lịch sử xem) -> hỏi lại -> HeThongDao.xoaLichSuXem() -> taiLai().
// =====================================================================================================
public class YeuThichActivity extends ManHinhCoBan {
    private static final int DA_THICH = 0, DA_XEM = 1, TOP_THICH = 2;

    private LuoiSachAdapter adapter;
    private int tabCon = DA_THICH;
    private TextView tabDaThich, tabDaXem, tabTopThich;

    // ==================== 1. KHỞI TẠO ====================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.kh_yeu_thich);
        ThanhDuoi.gan(this, ThanhDuoi.YEU_THICH);

        GridView gv = findViewById(R.id.gvSach);
        adapter = new LuoiSachAdapter(this, new ArrayList<>());
        gv.setAdapter(adapter);
        gv.setOnItemClickListener((p, v, vt, id) -> startActivity(new Intent(this, ChiTietSachActivity.class)
                .putExtra(HangSo.EXTRA_SACH_ID, adapter.getItem(vt).getId())));

        // (3) Hai tab con
        tabDaThich = findViewById(R.id.tabDaThich);
        tabDaXem = findViewById(R.id.tabDaXem);
        tabDaThich.setOnClickListener(v -> { tabCon = DA_THICH; taiLai(); });
        tabDaXem.setOnClickListener(v -> { tabCon = DA_XEM; taiLai(); });
        tabTopThich = findViewById(R.id.tabTopThich);
        tabTopThich.setOnClickListener(v -> { tabCon = TOP_THICH; taiLai(); });

        // (4) Xóa lịch sử xem
        findViewById(R.id.btnXoaDaXem).setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle("Xóa lịch sử xem?")
                .setPositiveButton("Xóa", (d, w) -> { new HeThongDao(this).xoaLichSuXem(); taiLai(); })
                .setNegativeButton("Hủy", null).show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        taiLai();
    }

    // ==================== 2. NẠP DỮ LIỆU THEO TAB CON ====================
    private void taiLai() {
        // Tô màu tab con đang chọn (đỏ đô, in đậm)
        datMauTab(tabDaThich, tabCon == DA_THICH);
        datMauTab(tabDaXem, tabCon == DA_XEM);
        datMauTab(tabTopThich, tabCon == TOP_THICH);
        boolean laTop = tabCon == TOP_THICH;
        findViewById(R.id.svTopThich).setVisibility(laTop ? View.VISIBLE : View.GONE);
        findViewById(R.id.gvSach).setVisibility(laTop ? View.GONE : View.VISIBLE);
        if (laTop) { veTopThich(); return; }

        List<Sach> ds;
        TextView trong = findViewById(R.id.txtTrong);
        if (tabCon == DA_THICH) {
            ds = new KhachHangDao(this).laySachYeuThich();
            ((TextView) findViewById(R.id.txtDem)).setText(ds.size() + " cuốn sách bạn đã thả tim");
            trong.setText("Chưa có sách yêu thích.\nMở một cuốn sách và bấm Yêu thích nhé!");
        } else {
            ds = new HeThongDao(this).laySachVuaXem(50);
            ((TextView) findViewById(R.id.txtDem)).setText(ds.size() + " cuốn bạn đã xem gần đây");
            trong.setText("Bạn chưa xem cuốn sách nào gần đây.");
        }
        adapter.capNhat(ds);
        trong.setVisibility(ds.isEmpty() ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnXoaDaXem).setVisibility(tabCon == DA_XEM && !ds.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ==================== 3. BIỂU ĐỒ "TOP THÍCH" (CHỨC NĂNG MỚI) ====================
    // Thanh ngang tỉ lệ: phần màu có weight = số lượt thích, phần trống = (nhiều nhất - số lượt). Chạm một dòng để xem sách.
    private void veTopThich() {
        LinearLayout ln = findViewById(R.id.lnTopThich);
        ln.removeAllViews();
        findViewById(R.id.btnXoaDaXem).setVisibility(View.GONE);
        List<String[]> ds = new KhachHangDao(this).topYeuThich(10);
        ((TextView) findViewById(R.id.txtDem)).setText("Những cuốn được nhiều bạn đọc thả tim nhất");
        TextView trong = findViewById(R.id.txtTrong);
        trong.setText("Chưa có ai thả tim cuốn sách nào.");
        trong.setVisibility(ds.isEmpty() ? View.VISIBLE : View.GONE);
        int max = 1;
        for (String[] d : ds) max = Math.max(max, Integer.parseInt(d[2]));
        float dp = getResources().getDisplayMetrics().density;
        for (int i = 0; i < ds.size(); i++) {
            String[] d = ds.get(i);
            int luot = Integer.parseInt(d[2]);
            LinearLayout dong = new LinearLayout(this);
            dong.setOrientation(LinearLayout.VERTICAL);
            dong.setPadding(0, Math.round(10 * dp), 0, Math.round(4 * dp));
            dong.setBackgroundResource(android.R.drawable.list_selector_background);
            TextView nhan = new TextView(this);
            nhan.setText((i + 1) + ". " + d[1] + "  ·  " + luot + " lượt thích");
            nhan.setTextColor(ContextCompat.getColor(this, R.color.chu));
            nhan.setPadding(0, 0, 0, Math.round(4 * dp));
            dong.addView(nhan);
            LinearLayout ray = new LinearLayout(this);
            ray.setBackgroundResource(R.drawable.nen_thanh_bar);
            ray.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.nen_nhat)));
            ray.setWeightSum(max);
            View phan = new View(this);
            phan.setBackgroundResource(R.drawable.nen_thanh_bar);
            phan.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.mau_chinh)));
            ray.addView(phan, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, luot));
            dong.addView(ray, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Math.round(12 * dp)));
            int sachId = Integer.parseInt(d[0]);
            dong.setOnClickListener(v -> startActivity(new Intent(this, ChiTietSachActivity.class).putExtra(HangSo.EXTRA_SACH_ID, sachId)));
            ln.addView(dong);
        }
    }

    private void datMauTab(TextView t, boolean chon) {
        t.setTextColor(ContextCompat.getColor(this, chon ? R.color.mau_chinh : R.color.chu_phu));
        t.setTypeface(null, chon ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
    }
}
