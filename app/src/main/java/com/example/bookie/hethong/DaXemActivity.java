package com.example.bookie.hethong;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import com.example.bookie.R;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.khachhang.ChiTietSachActivity;
import com.example.bookie.sach.SachAdapter;

import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Duyên · Issue #22 [FR-11] Lịch sử xem "Bạn vừa xem"
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Sách bạn vừa xem, mới nhất ở trên.
//
// LUỒNG CHẠY
//   Mở từ: mục "Bạn vừa xem" ở TrangChuActivity hoặc dòng "Sách đã xem" ở TaiKhoanActivity.
//   (1) onResume -> taiLai(): HeThongDao.laySachVuaXem(50), mới nhất ở trên. Dữ liệu này do ChiTietSachActivity ghi.
//   (2) Chạm một sách -> ChiTietSachActivity. "Xóa hết" -> hỏi lại -> HeThongDao.xoaLichSuXem() -> taiLai().
// =====================================================================================================
public class DaXemActivity extends ManHinhCoBan {
    private SachAdapter adapter;
    private HeThongDao heThong;

    // ==================== 1. KHỞI TẠO DANH SÁCH VÀ NÚT XÓA HẾT ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ht_da_xem);
        datThanhTieuDe("Sách bạn vừa xem", true);
        heThong = new HeThongDao(this);
        ListView lv = findViewById(R.id.lvDanhSach);
        adapter = new SachAdapter(this, new ArrayList<>(), SachAdapter.DON_GIAN);
        lv.setAdapter(adapter);
        lv.setOnItemClickListener((p, v, vt, id) -> startActivity(new Intent(this, ChiTietSachActivity.class)
                .putExtra(HangSo.EXTRA_SACH_ID, adapter.getItem(vt).getId())));
        findViewById(R.id.btnXoaHet).setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle("Xóa lịch sử xem?")
                .setPositiveButton("Xóa", (d, w) -> { heThong.xoaLichSuXem(); taiLai(); })
                .setNegativeButton("Hủy", null).show());
    }

    // ==================== 2. NẠP LẠI SÁCH VỪA XEM ====================

    @Override
    protected void onResume() {
        super.onResume();
        taiLai();
    }

    private void taiLai() {
        List<Sach> ds = heThong.laySachVuaXem(50);
        adapter.capNhat(ds);
        ((TextView) findViewById(R.id.txtDem)).setText(ds.size() + " cuốn");
        findViewById(R.id.btnXoaHet).setEnabled(!ds.isEmpty());
        TextView trong = findViewById(R.id.txtTrong);
        trong.setText("Bạn chưa xem cuốn sách nào");
        trong.setVisibility(ds.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
