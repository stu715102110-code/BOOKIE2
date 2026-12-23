package com.example.bookie.quanly;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.bookie.R;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.hethong.GiaHelper;
import com.example.bookie.khachhang.GioHangActivity;
import com.example.bookie.khachhang.GioHangDao;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #47 [Mới] Giỏ hàng và đơn giữ sách (màn hình của chủ)
//
// LÀM GÌ?
//   Mở từ nút "Giữ đơn" ở Trang chủ của chủ. 3 tab: Đang giữ | Đã bán | Đã hủy.
//   Đơn đang giữ: gọi / gửi Gmail cho khách, "Bán đơn" khi khách đến lấy (GioHangDao.banDon: lưu BanHang,
//   trừ kho, doanh thu Báo cáo tự cập nhật), hoặc hủy. Đơn quá hạn lấy được tự hủy mỗi lần mở màn hình.
//   Đơn mới khách đặt cũng hiện ở Lịch sử (mã GIU_SACH).
// =====================================================================================================
public class GiuDonActivity extends ManHinhCoBan {
    private GioHangDao dao;
    private String loc = GioHangDao.DANG_GIU;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ql_giu_don);
        datThanhTieuDe("Giữ đơn", true);
        dao = new GioHangDao(this);
        findViewById(R.id.tabDangGiu).setOnClickListener(v -> { loc = GioHangDao.DANG_GIU; taiLai(); });
        findViewById(R.id.tabDaBan).setOnClickListener(v -> { loc = GioHangDao.DA_BAN; taiLai(); });
        findViewById(R.id.tabDaHuy).setOnClickListener(v -> { loc = GioHangDao.DA_HUY; taiLai(); });
    }

    @Override
    protected void onResume() {
        super.onResume();
        int huy = dao.huyQuaHan();
        if (huy > 0) thongBao("Đã tự hủy " + huy + " đơn quá hạn lấy");
        taiLai();
        dongHo.postDelayed(kiemTraHan, 10000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        dongHo.removeCallbacks(kiemTraHan);
    }

    // Đang mở màn Giữ đơn: cứ 10 giây tự hủy đơn quá hạn và vẽ lại danh sách
    private final android.os.Handler dongHo = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable kiemTraHan = new Runnable() {
        @Override public void run() {
            int huy = dao.huyQuaHan();
            if (huy > 0) { thongBao("Đã tự hủy " + huy + " đơn quá hạn lấy"); taiLai(); }
            dongHo.postDelayed(this, 10000);
        }
    };

    private void taiLai() {
        tab(R.id.tabDangGiu, "Đang giữ", GioHangDao.DANG_GIU);
        tab(R.id.tabDaBan, "Đã bán", GioHangDao.DA_BAN);
        tab(R.id.tabDaHuy, "Đã hủy", GioHangDao.DA_HUY);
        List<GioHangDao.DonGiu> ds = dao.layDonTheoTrangThai(loc);
        LinearLayout ln = findViewById(R.id.lnDanhSach);
        ln.removeAllViews();
        TextView trong = findViewById(R.id.txtTrong);
        trong.setText(GioHangDao.DANG_GIU.equals(loc) ? "Chưa có khách nào đặt giữ sách." : "Chưa có đơn nào.");
        trong.setVisibility(ds.isEmpty() ? View.VISIBLE : View.GONE);
        for (GioHangDao.DonGiu d : ds) {
            ln.addView(GioHangActivity.theDon(this, d, true,
                    () -> new MaterialAlertDialogBuilder(this).setMessage("Hủy đơn giữ sách #" + d.id + " của " + d.hoTen + "?")
                            .setPositiveButton("Hủy đơn", (x, w) -> { dao.huyDon(d.id, "cửa hàng hủy"); taiLai(); })
                            .setNegativeButton("Không", null).show(),
                    () -> new MaterialAlertDialogBuilder(this).setTitle("Bán đơn #" + d.id)
                            .setMessage(d.hoTen + " đã đến lấy " + d.tongCuon() + " cuốn và trả " + GiaHelper.dinhDang(d.tongTien) + "?")
                            .setPositiveButton("Bán", (x, w) -> {
                                String loi = dao.banDon(d.id);
                                thongBao(loi == null ? "Đã bán đơn #" + d.id + ", doanh thu đã cập nhật" : loi);
                                taiLai();
                            })
                            .setNegativeButton("Không", null).show()));
        }
    }

    private void tab(int id, String chu, String trangThai) {
        TextView t = findViewById(id);
        boolean chon = trangThai.equals(loc);
        t.setText(chu + " (" + dao.layDonTheoTrangThai(trangThai).size() + ")");
        t.setTextColor(ContextCompat.getColor(this, chon ? R.color.mau_chinh : R.color.chu_phu));
        t.setTypeface(null, chon ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
    }
}
