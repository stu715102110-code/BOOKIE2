package com.example.bookie.hethong;

import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import com.example.bookie.R;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.sach.SachAdapter;
import com.example.bookie.sach.SachDao;

import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Duyên · Issue #18 [FR-07] Khuyến mãi: chọn sách và phần trăm giảm
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Khuyến mãi: chạm một sách, kéo SeekBar để chọn % giảm (0 - 90%, bước 5%).
//
// LUỒNG CHẠY
//   Mở từ: menu 3 chấm > "Đặt khuyến mãi" ở BangDieuKhienActivity (Lâm).
//   (1) onCreate -> taiLai(): mọi sách vào ListView (SachAdapter chế độ KHUYEN_MAI hiện nhãn % giảm).
//   (2) Chạm một sách -> hopThoai(): SeekBar mỗi nấc 5%, kéo tới đâu tính lại giá sau giảm tới đó (GiaHelper).
//   (3) "Lưu" hoặc "Bỏ giảm" -> HeThongDao.datKhuyenMai() (tự ghi lịch sử) -> taiLai().
//   Sách đang giảm hiện ở kệ "Đang giảm giá" của TrangChuActivity và trong EmailKhuyenMaiActivity.
// =====================================================================================================
public class KhuyenMaiActivity extends ManHinhCoBan {
    private SachAdapter adapter;
    private HeThongDao heThong;

    // ==================== 1. KHỞI TẠO DANH SÁCH SÁCH ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ht_khuyen_mai);
        datThanhTieuDe("Khuyến mãi", true);
        heThong = new HeThongDao(this);
        ListView lv = findViewById(R.id.lvDanhSach);
        adapter = new SachAdapter(this, new ArrayList<>(), SachAdapter.KHUYEN_MAI);
        lv.setAdapter(adapter);
        lv.setOnItemClickListener((p, v, vt, id) -> hopThoai(adapter.getItem(vt)));
        findViewById(R.id.txtTrong).setVisibility(View.GONE);
        taiLai();
    }

    // ==================== 2. NẠP DANH SÁCH VÀ HỘP THOẠI ĐẶT % GIẢM ====================

    private void taiLai() {
        List<Sach> ds = new SachDao(this).layTatCa();
        adapter.capNhat(ds);
        int dem = 0;
        for (Sach s : ds) if (s.dangGiam()) dem++;
        ((TextView) findViewById(R.id.txtGioiThieu)).setText("Đang giảm giá " + dem + " sách. Chạm vào một sách để đổi % giảm (0% là bỏ giảm). Giá sau giảm làm tròn tới 1.000đ.");
    }

    // (2) Hộp thoại chọn % giảm cho một sách
    private void hopThoai(Sach s) {
        View v = getLayoutInflater().inflate(R.layout.ht_hop_khuyen_mai, null);
        TextView txtPt = v.findViewById(R.id.txtPhanTram);
        TextView txtGia = v.findViewById(R.id.txtGiaSauGiam);
        SeekBar sb = v.findViewById(R.id.sbPhanTram);
        SeekBar.OnSeekBarChangeListener nghe = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int buoc, boolean tuNguoiDung) {
                int pt = buoc * 5;
                txtPt.setText(pt == 0 ? "Không giảm" : "-" + pt + "%");
                txtGia.setText(GiaHelper.dinhDang(s.getGiaTien()) + "  →  " + GiaHelper.dinhDang(GiaHelper.giaSauGiam(s.getGiaTien(), pt)));
            }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { }
        };
        sb.setOnSeekBarChangeListener(nghe);
        sb.setProgress(s.getPhanTramGiam() / 5);
        nghe.onProgressChanged(sb, sb.getProgress(), false);

        new MaterialAlertDialogBuilder(this)
                .setTitle(s.getTenSach())
                .setView(v)
                .setPositiveButton("Lưu", (d, w) -> {
                    // (3) Lưu % giảm vào CSDL rồi tải lại danh sách
                    heThong.datKhuyenMai(s.getId(), sb.getProgress() * 5, s.getTenSach());
                    thongBao("Đã cập nhật khuyến mãi");
                    taiLai();
                })
                .setNeutralButton("Bỏ giảm", (d, w) -> {
                    heThong.datKhuyenMai(s.getId(), 0, s.getTenSach());
                    taiLai();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}
