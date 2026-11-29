package com.example.bookie;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;

public class ReportActivity extends AppCompatActivity {

    private TextView tvBaoCaoTongQuan, tvBaoCaoBanVaQuanTam, tvBaoCaoTheLoai;
    private Button btnQuayLaiReport;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        tvBaoCaoTongQuan = findViewById(R.id.tvBaoCaoTongQuan);
        tvBaoCaoBanVaQuanTam = findViewById(R.id.tvBaoCaoBanVaQuanTam);
        tvBaoCaoTheLoai = findViewById(R.id.tvBaoCaoTheLoai);
        btnQuayLaiReport = findViewById(R.id.btnQuayLaiReport);
        dbHelper = new DatabaseHelper(this);

        hienThiBaoCao();

        btnQuayLaiReport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void hienThiBaoCao() {
        int tongSach = dbHelper.demSoLuongSach(null);
        int sachTrongTuan = dbHelper.demSoLuongSach("ngay_nhap >= date('now', '-7 days')");
        int sachTrongThang = dbHelper.demSoLuongSach("strftime('%Y-%m', ngay_nhap) = strftime('%Y-%m', 'now')");

        String noiDung1 = "1. THỐNG KÊ TỔNG QUAN\n" +
                "- Tổng số sách trong hệ thống: " + tongSach + " cuốn\n" +
                "- Số sách đã thêm trong tuần (7 ngày qua): " + sachTrongTuan + " cuốn\n" +
                "- Số sách đã thêm trong tháng này: " + sachTrongThang + " cuốn";
        tvBaoCaoTongQuan.setText(noiDung1);

        ArrayList<Sach> dsDaBan = dbHelper.layDanhSachTheoSQL("SELECT * FROM Sach WHERE trang_thai = 'Đã bán'");
        ArrayList<Sach> dsQuanTam = dbHelper.layDanhSachTheoSQL("SELECT * FROM Sach WHERE luot_quan_tam > 0 ORDER BY luot_quan_tam DESC LIMIT 5");

        StringBuilder sb2 = new StringBuilder("2. SÁCH ĐÃ BÁN & ĐƯỢC QUAN TÂM NHẤT\n");
        sb2.append("* Danh sách sách đã bán (" + dsDaBan.size() + " cuốn):\n");
        for (Sach s : dsDaBan) {
            sb2.append("  + " + s.getTenSach() + " (Giá: " + (long) s.getGiaTien() + "đ)\n");
        }
        sb2.append("* Top sách được quan tâm nhất:\n");
        for (Sach s : dsQuanTam) {
            sb2.append("  + " + s.getTenSach() + " (" + s.getLuotQuanTam() + " lượt quan tâm)\n");
        }
        tvBaoCaoBanVaQuanTam.setText(sb2.toString());

        ArrayList<String> dsTheLoai = dbHelper.thongKeTheoTheLoai();
        StringBuilder sb3 = new StringBuilder("3. THỐNG KÊ SỐ LƯỢNG THEO THỂ LOẠI\n");
        for (String dong : dsTheLoai) {
            sb3.append(dong + "\n");
        }
        tvBaoCaoTheLoai.setText(sb3.toString());
    }
}