package com.example.bookie.quanly;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.bookie.chung.DatabaseHelper;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.PhienDangNhap;
import com.example.bookie.chung.ThoiGian;
import com.example.bookie.chung.model.BanHang;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.GiaHelper;
import com.example.bookie.hethong.HeThongDao;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// =====================================================================================================
// PHỤ TRÁCH: Ly · Issue #10 [FR-13] Bán sách tại quầy
// CHỨC NĂNG MỚI TRONG FILE: Linh · Issue #39 (giảm giá mua nhiều)
// (Trước đây nằm chung trong QuanLyDao của Lâm; đã tách ra để chia việc cân bằng hơn.)
//
// FILE NÀY LÀM GÌ?
//   Mọi câu SQL liên quan đến bảng BanHang (các lượt bán sách):
//     - banSach():               bán 1 cuốn sách, kiểm tra BR-06 (không bán quá số tồn).
//     - layDonBanHomNay():       danh sách đơn đã bán trong hôm nay (bảng "Đơn hôm nay" ở màn Bán sách).
//     - soCuonDaBanTheoSach():   mỗi sách đã bán bao nhiêu cuốn (tab "Đã bán" ở trang chủ chủ cửa hàng).
//
// AI GỌI FILE NÀY?
//   - BanSachActivity (Ly):          banSach(), layDonBanHomNay()
//   - BangDieuKhienActivity (Lâm):   soCuonDaBanTheoSach()
//
// GHI NHỚ: "GIAO DỊCH" (transaction) LÀ GÌ?
//   Bán sách phải làm 3 việc: lưu 1 dòng BanHang, trừ số tồn của sách, ghi lịch sử.
//   Nếu đang làm dở mà lỗi (ví dụ app bị tắt), thì có thể đã lưu đơn mà chưa trừ kho -> sai số liệu.
//   Bọc cả 3 việc trong beginTransaction() ... setTransactionSuccessful() ... endTransaction():
//   hoặc cả 3 cùng được lưu, hoặc không việc nào được lưu.
// =====================================================================================================
public class BanHangDao {
    private final Context context;
    private final DatabaseHelper db;

    public BanHangDao(Context context) {
        this.context = context;
        this.db = DatabaseHelper.lay(context);   // dùng chung 1 kết nối CSDL cho cả app
    }

    // ==================== 1. BÁN SÁCH (MỘT GIAO DỊCH) ====================
    // Trả về null nếu bán thành công, hoặc một câu thông báo lỗi để màn hình hiện ra cho người dùng.
    public String banSach(int sachId, int soLuong) {
        SQLiteDatabase w = db.getWritableDatabase();
        w.beginTransaction();                     // bắt đầu giao dịch
        try {
            // Bước 1: đọc lại sách ngay trong giao dịch để có số tồn mới nhất
            Cursor c = w.rawQuery("SELECT * FROM Sach WHERE id = ?", new String[]{String.valueOf(sachId)});
            if (!c.moveToFirst()) { c.close(); return "Không tìm thấy sách"; }
            Sach s = DatabaseHelper.docSach(c);
            c.close();

            // Bước 2: kiểm tra quy tắc nghiệp vụ BR-06
            if (soLuong <= 0) return "Số lượng phải lớn hơn 0";
            if (soLuong > s.getSoLuongTon()) return "Chỉ còn " + s.getSoLuongTon() + " cuốn, không bán quá số tồn";

            // Bước 3: lưu đơn. Đơn giá là giá SAU giảm (GiaHelper của Duyên, BR-05 làm tròn 1.000đ).
            // Lưu cả tên sách, để sau này sách bị xóa thì báo cáo vẫn còn tên.
            // Mua nhiều thì giảm thêm (GiaHelper.donGiaKhiMua). Lưu cả giá vốn lúc bán để Báo cáo tính lãi.
            double donGia = GiaHelper.donGiaKhiMua(s, soLuong);
            ContentValues v = new ContentValues();
            v.put("sach_id", s.getId());
            v.put("ten_sach", s.getTenSach());
            v.put("nguoi_dung_id", PhienDangNhap.layId(context));   // ai bán
            v.put("so_luong", soLuong);
            v.put("don_gia", donGia);
            v.put("thanh_tien", donGia * soLuong);
            v.put("gia_von", s.getGiaNhap());
            v.put("giam_mua_nhieu", GiaHelper.phanTramMuaNhieu(soLuong));
            v.put("ngay_ban", ThoiGian.bayGio());
            w.insertOrThrow("BanHang", null, v);

            // Bước 4: trừ kho và ghi lịch sử hệ thống (#25)
            w.execSQL("UPDATE Sach SET so_luong_ton = so_luong_ton - ? WHERE id = ?", new Object[]{soLuong, s.getId()});
            new HeThongDao(context).ghiLichSu(HangSo.LS_BAN, "đã bán " + soLuong + " cuốn " + s.getTenSach());

            w.setTransactionSuccessful();         // đánh dấu "mọi bước đều ổn, lưu thật"
            return null;
        } finally {
            w.endTransaction();                   // kết thúc: chưa đánh dấu thành công thì Android tự hủy hết
        }
    }

    // ==================== 2. ĐƠN ĐÃ BÁN HÔM NAY ====================
    // Mới bán nhất ở trên. ngay_ban lưu dạng "yyyy-MM-dd HH:mm:ss", nên substr(..., 1, 10) là phần ngày.
    public List<BanHang> layDonBanHomNay() {
        List<BanHang> ds = new ArrayList<>();
        Cursor c = db.getReadableDatabase().rawQuery(
                "SELECT id, sach_id, ten_sach, so_luong, don_gia, thanh_tien, ngay_ban FROM BanHang " +
                "WHERE substr(ngay_ban, 1, 10) = ? ORDER BY ngay_ban DESC", new String[]{ThoiGian.homNay()});
        while (c.moveToNext()) {
            BanHang b = new BanHang();
            b.id = c.getInt(0);
            b.sachId = c.getInt(1);
            b.tenSach = c.getString(2);
            b.soLuong = c.getInt(3);
            b.donGia = c.getDouble(4);
            b.thanhTien = c.getDouble(5);
            b.ngayBan = c.getString(6);
            ds.add(b);
        }
        c.close();
        return ds;
    }

    // ==================== 3. SỐ CUỐN ĐÃ BÁN CỦA TỪNG SÁCH ====================
    // Trả về Map: khóa = id sách, giá trị = tổng số cuốn đã bán. Sách chưa bán cuốn nào thì không có trong Map.
    public Map<Integer, Integer> soCuonDaBanTheoSach() {
        Map<Integer, Integer> kq = new HashMap<>();
        Cursor c = db.getReadableDatabase().rawQuery(
                "SELECT sach_id, SUM(so_luong) FROM BanHang WHERE sach_id IS NOT NULL GROUP BY sach_id", null);
        while (c.moveToNext()) kq.put(c.getInt(0), c.getInt(1));
        c.close();
        return kq;
    }
}
