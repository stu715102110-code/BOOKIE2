package com.example.bookie.khachhang;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.bookie.R;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.LuoiKhongCuon;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.HeThongDao;

import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Hiền · Issue #20 [FR-08] Trang chủ khách hàng và tìm kiếm
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Tab "Giảm giá" của khách, lấy theo bản anh trợ giảng (capNhatManHinhGiamGia).
//   Khác bản anh: phần trăm giảm của từng sách do chủ cửa hàng đặt ở màn hình Khuyến mãi (#18, Duyên), không cố định -15%.
//   Không chia nhóm theo thể loại như trang chủ chủ cửa hàng: sách giảm giá thường ít, chia nhóm thì mỗi nhóm
//   chỉ có 1 cuốn và lưới bị trống 2/3. Thay vào đó xếp chung 1 lưới 2 cột (giống tab Yêu thích), ghi thể loại trên từng ô.
//
// LUỒNG CHẠY
//   Mở từ: tab "Giảm giá" ở thanh dưới của khách (ThanhDuoi).
//   (1) onCreate: gắn thanh dưới, tạo lưới 2 cột (LuoiKhongCuon) + LuoiSachAdapter có bật hiện thể loại.
//   (2) onResume: HeThongDao.laySachDangGiam() (đã sắp giảm nhiều nhất lên trên) -> adapter.capNhat().
//       Trên mỗi bìa có nhãn "-20%", dưới bìa là tên, thể loại, tác giả, giá sau giảm và giá gốc gạch ngang.
//   (3) Chạm một sách -> ChiTietSachActivity.
// =====================================================================================================
public class GiamGiaActivity extends ManHinhCoBan {
    private LuoiSachAdapter adapter;
    private LuoiKhongCuon luoi;
    private TextView txtTrong;

    // ==================== 1. KHỞI TẠO ====================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.kh_giam_gia);
        ThanhDuoi.gan(this, ThanhDuoi.GIAM_GIA);

        LinearLayout lnNoiDung = findViewById(R.id.lnNoiDung);

        // Dòng chữ khi chưa có sách giảm giá (ẩn sẵn, chỉ hiện khi danh sách rỗng)
        txtTrong = (TextView) getLayoutInflater().inflate(R.layout.chu_trong, lnNoiDung, false);
        txtTrong.setText("Hiện chưa có cuốn sách nào đang giảm giá.");
        lnNoiDung.addView(txtTrong);

        // Lưới 2 cột không tự cuộn (ScrollView bên ngoài lo việc cuộn)
        adapter = new LuoiSachAdapter(this, new ArrayList<>());
        adapter.datHienTheLoai(true);
        luoi = LuoiKhongCuon.tao(this, 2);
        luoi.setAdapter(adapter);
        luoi.setOnItemClickListener((p, v, vt, id) -> moChiTiet(adapter.getItem(vt)));
        lnNoiDung.addView(luoi, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    // ==================== 2. NẠP SÁCH ĐANG GIẢM ====================
    @Override
    protected void onResume() {
        super.onResume();
        // (2) Mỗi lần quay lại đều đọc lại, vì chủ cửa hàng có thể vừa đổi khuyến mãi
        List<Sach> ds = new HeThongDao(this).laySachDangGiam();
        ((TextView) findViewById(R.id.txtDem)).setText(ds.size() + " cuốn đang được giảm giá");
        adapter.capNhat(ds);
        txtTrong.setVisibility(ds.isEmpty() ? View.VISIBLE : View.GONE);
        luoi.setVisibility(ds.isEmpty() ? View.GONE : View.VISIBLE);
    }

    // ==================== 3. MỞ CHI TIẾT SÁCH ====================
    private void moChiTiet(Sach s) {
        startActivity(new Intent(this, ChiTietSachActivity.class).putExtra(HangSo.EXTRA_SACH_ID, s.getId()));
    }
}
