package com.example.bookie.khachhang;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.bookie.chung.DatabaseHelper;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.PhienDangNhap;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.GiaHelper;
import com.example.bookie.hethong.HeThongDao;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #47 [Mới] Giỏ hàng và đơn giữ sách
//
// LÀM GÌ?
//   Phía khách:  Chi tiết sách -> "Thêm vào giỏ hàng" (themVaoGio) -> tab Giỏ hàng: tích chọn sách -> "Đặt giữ sách"
//                (datDon): nhập SĐT, hẹn lấy sau 1 phút / 1 / 3 / 7 ngày -> đơn DANG_GIU, ghi Lịch sử (GIU_SACH) cho chủ.
//   Phía chủ:    Trang chủ -> nút "Giữ đơn" -> danh sách đơn -> "Bán đơn" (banDon): lưu BanHang + trừ kho trong
//                MỘT giao dịch, doanh thu tự cập nhật ở Báo cáo. Hoặc "Hủy đơn".
//   Tự hủy:      huyQuaHan() chạy mỗi lần mở Trang chủ (chủ, khách), Giỏ hàng, Giữ đơn: đơn quá hạn lấy -> DA_HUY,
//                ghi Lịch sử; khách được báo 1 lần "đơn đặt sách đã hủy" (layDonMoiBiHuy + danhDauDaBao).
//   Đặt giữ KHÔNG trừ kho; kho chỉ trừ khi chủ bán đơn (lúc đó kiểm tra lại số tồn, BR-06).
// =====================================================================================================
public class GioHangDao {
    public static final String DANG_GIU = "DANG_GIU", DA_BAN = "DA_BAN", DA_HUY = "DA_HUY";
    private static final String DANG_DAY_DU = "yyyy-MM-dd HH:mm:ss";

    private final Context context;
    private final DatabaseHelper db;

    public GioHangDao(Context context) {
        this.context = context;
        this.db = DatabaseHelper.lay(context);
    }

    // Một dòng trong giỏ
    public static class MonHang {
        public Sach sach;
        public int soLuong;
    }

    // Một đơn giữ sách
    public static class DonGiu {
        public int id, soNgayHen, giamMuaNhieu;
        public String hoTen, sdt, email, ghiChu, ngayDat, hanLay, trangThai, lyDoHuy;
        public double tongTien;
        public final List<String[]> chiTiet = new ArrayList<>();   // {tên sách, số lượng, đơn giá}

        public int tongCuon() {
            int n = 0;
            for (String[] r : chiTiet) n += Integer.parseInt(r[1]);
            return n;
        }
    }

    // ==================== 1. GIỎ HÀNG ====================

    // Thêm 1 cuốn; đã có trong giỏ thì tăng số lượng (không vượt số tồn). Trả về câu thông báo.
    public String themVaoGio(Sach s) {
        if (s.hetHang()) return "Sách đã hết hàng";
        int id = PhienDangNhap.layId(context);
        SQLiteDatabase w = db.getWritableDatabase();
        int dangCo = soLuongTrongGio(s.getId());
        if (dangCo >= s.getSoLuongTon()) return "Giỏ đã có " + dangCo + " cuốn, bằng số còn trong kho";
        if (dangCo == 0) {
            ContentValues v = new ContentValues();
            v.put("nguoi_dung_id", id);
            v.put("sach_id", s.getId());
            v.put("so_luong", 1);
            w.insert("GioHang", null, v);
            return "Đã thêm vào giỏ hàng";
        }
        w.execSQL("UPDATE GioHang SET so_luong = so_luong + 1 WHERE nguoi_dung_id = ? AND sach_id = ?",
                new Object[]{id, s.getId()});
        return "Giỏ hàng: " + (dangCo + 1) + " cuốn \"" + s.getTenSach() + "\"";
    }

    public int soLuongTrongGio(int sachId) {
        Cursor c = db.getReadableDatabase().rawQuery("SELECT so_luong FROM GioHang WHERE nguoi_dung_id = ? AND sach_id = ?",
                new String[]{String.valueOf(PhienDangNhap.layId(context)), String.valueOf(sachId)});
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public int demTrongGio() {
        Cursor c = db.getReadableDatabase().rawQuery("SELECT IFNULL(SUM(so_luong), 0) FROM GioHang WHERE nguoi_dung_id = ?",
                new String[]{String.valueOf(PhienDangNhap.layId(context))});
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public List<MonHang> layGio() {
        List<MonHang> ds = new ArrayList<>();
        Cursor c = db.getReadableDatabase().rawQuery("SELECT s.*, g.so_luong AS sl_gio FROM GioHang g JOIN Sach s ON s.id = g.sach_id "
                + "WHERE g.nguoi_dung_id = ? ORDER BY s.ten_sach", new String[]{String.valueOf(PhienDangNhap.layId(context))});
        while (c.moveToNext()) {
            MonHang m = new MonHang();
            m.sach = DatabaseHelper.docSach(c);
            m.soLuong = c.getInt(c.getColumnIndexOrThrow("sl_gio"));
            ds.add(m);
        }
        c.close();
        return ds;
    }

    public void doiSoLuong(int sachId, int soLuong) {
        SQLiteDatabase w = db.getWritableDatabase();
        String[] k = {String.valueOf(PhienDangNhap.layId(context)), String.valueOf(sachId)};
        if (soLuong <= 0) w.delete("GioHang", "nguoi_dung_id = ? AND sach_id = ?", k);
        else w.execSQL("UPDATE GioHang SET so_luong = ? WHERE nguoi_dung_id = ? AND sach_id = ?", new Object[]{soLuong, k[0], k[1]});
    }

    // Đơn giá khi đặt: giá đang bán, mua từ 5 cuốn (tính cả đơn) thì giảm thêm theo GiaHelper.phanTramMuaNhieu
    public static double donGia(Sach s, int tongCuonCuaDon) {
        return GiaHelper.giaSauGiam(GiaHelper.giaBan(s), GiaHelper.phanTramMuaNhieu(tongCuonCuaDon));
    }

    // ==================== 2. ĐẶT ĐƠN GIỮ SÁCH ====================

    // Trả về id đơn mới. Các sách đã đặt được bỏ khỏi giỏ.
    public long datDon(List<MonHang> chon, String hoTen, String sdt, String email, String ghiChu, int soNgayHen) {
        int tongCuon = 0;
        for (MonHang m : chon) tongCuon += m.soLuong;
        int pct = GiaHelper.phanTramMuaNhieu(tongCuon);
        double tong = 0;
        for (MonHang m : chon) tong += donGia(m.sach, tongCuon) * m.soLuong;

        Calendar han = Calendar.getInstance();
        if (soNgayHen == 0) han.add(Calendar.MINUTE, 1);   // 0 = hẹn 1 phút (thử nhanh tự hủy)
        else han.add(Calendar.DAY_OF_MONTH, soNgayHen);
        SQLiteDatabase w = db.getWritableDatabase();
        w.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("nguoi_dung_id", PhienDangNhap.layId(context));
            v.put("ho_ten", hoTen);
            v.put("so_dien_thoai", sdt);
            v.put("email", email);
            v.put("ghi_chu", ghiChu);
            v.put("ngay_dat", dinhDang(Calendar.getInstance()));
            v.put("han_lay", dinhDang(han));
            v.put("so_ngay_hen", soNgayHen);
            v.put("tong_tien", tong);
            v.put("giam_mua_nhieu", pct);
            long donId = w.insertOrThrow("DonGiu", null, v);
            StringBuilder ten = new StringBuilder();
            for (MonHang m : chon) {
                ContentValues ct = new ContentValues();
                ct.put("don_id", donId);
                ct.put("sach_id", m.sach.getId());
                ct.put("ten_sach", m.sach.getTenSach());
                ct.put("so_luong", m.soLuong);
                ct.put("don_gia", donGia(m.sach, tongCuon));
                w.insertOrThrow("ChiTietDonGiu", null, ct);
                w.delete("GioHang", "nguoi_dung_id = ? AND sach_id = ?",
                        new String[]{String.valueOf(PhienDangNhap.layId(context)), String.valueOf(m.sach.getId())});
                if (ten.length() > 0) ten.append(", ");
                ten.append(m.soLuong).append(" ").append(m.sach.getTenSach());
            }
            new HeThongDao(context).ghiLichSu(HangSo.LS_GIU_SACH, hoTen + " (" + sdt + ") đặt giữ đơn #" + donId + ": " + ten
                    + " · " + GiaHelper.dinhDang(tong) + " · hẹn lấy trong " + chuHen(soNgayHen));
            w.setTransactionSuccessful();
            return donId;
        } finally {
            w.endTransaction();
        }
    }

    // ==================== 3. ĐỌC ĐƠN ====================

    public List<DonGiu> layDonCuaToi() {
        return layDon("nguoi_dung_id = ?", new String[]{String.valueOf(PhienDangNhap.layId(context))});
    }

    public List<DonGiu> layDonTheoTrangThai(String trangThai) {
        return layDon("trang_thai = ?", new String[]{trangThai});
    }

    public int demDangGiu() {
        Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM DonGiu WHERE trang_thai = 'DANG_GIU'", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    private List<DonGiu> layDon(String dieuKien, String[] thamSo) {
        List<DonGiu> ds = new ArrayList<>();
        SQLiteDatabase r = db.getReadableDatabase();
        Cursor c = r.rawQuery("SELECT * FROM DonGiu WHERE " + dieuKien + " ORDER BY id DESC", thamSo);
        while (c.moveToNext()) {
            DonGiu d = new DonGiu();
            d.id = c.getInt(c.getColumnIndexOrThrow("id"));
            d.hoTen = c.getString(c.getColumnIndexOrThrow("ho_ten"));
            d.sdt = c.getString(c.getColumnIndexOrThrow("so_dien_thoai"));
            d.email = c.getString(c.getColumnIndexOrThrow("email"));
            d.ghiChu = c.getString(c.getColumnIndexOrThrow("ghi_chu"));
            d.ngayDat = c.getString(c.getColumnIndexOrThrow("ngay_dat"));
            d.hanLay = c.getString(c.getColumnIndexOrThrow("han_lay"));
            d.soNgayHen = c.getInt(c.getColumnIndexOrThrow("so_ngay_hen"));
            d.tongTien = c.getDouble(c.getColumnIndexOrThrow("tong_tien"));
            d.giamMuaNhieu = c.getInt(c.getColumnIndexOrThrow("giam_mua_nhieu"));
            d.trangThai = c.getString(c.getColumnIndexOrThrow("trang_thai"));
            d.lyDoHuy = c.getString(c.getColumnIndexOrThrow("ly_do_huy"));
            Cursor ct = r.rawQuery("SELECT ten_sach, so_luong, don_gia FROM ChiTietDonGiu WHERE don_id = ?",
                    new String[]{String.valueOf(d.id)});
            while (ct.moveToNext()) d.chiTiet.add(new String[]{ct.getString(0), String.valueOf(ct.getInt(1)), String.valueOf(ct.getDouble(2))});
            ct.close();
            ds.add(d);
        }
        c.close();
        return ds;
    }

    // ==================== 4. HỦY ĐƠN, TỰ HỦY KHI QUÁ HẠN ====================

    public void huyDon(int donId, String lyDo) {
        db.getWritableDatabase().execSQL("UPDATE DonGiu SET trang_thai = 'DA_HUY', ly_do_huy = ? WHERE id = ? AND trang_thai = 'DANG_GIU'",
                new Object[]{lyDo, donId});
        new HeThongDao(context).ghiLichSu(HangSo.LS_GIU_SACH, "đơn giữ sách #" + donId + " đã hủy (" + lyDo + ")");
    }

    // Chuyển mọi đơn quá hạn lấy sang DA_HUY. Trả về số đơn vừa hủy.
    public int huyQuaHan() {
        String bayGio = dinhDang(Calendar.getInstance());
        Cursor c = db.getReadableDatabase().rawQuery("SELECT id FROM DonGiu WHERE trang_thai = 'DANG_GIU' AND han_lay < ?",
                new String[]{bayGio});
        List<Integer> ids = new ArrayList<>();
        while (c.moveToNext()) ids.add(c.getInt(0));
        c.close();
        for (int id : ids) huyDon(id, "quá hạn lấy sách, tự hủy");
        return ids.size();
    }

    // Đơn của khách đang đăng nhập đã bị hủy mà chưa báo
    public List<DonGiu> layDonMoiBiHuy() {
        return layDon("nguoi_dung_id = ? AND trang_thai = 'DA_HUY' AND da_bao_khach = 0",
                new String[]{String.valueOf(PhienDangNhap.layId(context))});
    }

    public void danhDauDaBao() {
        db.getWritableDatabase().execSQL("UPDATE DonGiu SET da_bao_khach = 1 WHERE nguoi_dung_id = ? AND trang_thai = 'DA_HUY'",
                new Object[]{PhienDangNhap.layId(context)});
    }

    // ==================== 5. CHỦ BÁN ĐƠN (MỘT GIAO DỊCH) ====================
    // Trả về null nếu thành công, hoặc câu báo lỗi (ví dụ kho không đủ).
    public String banDon(int donId) {
        SQLiteDatabase w = db.getWritableDatabase();
        w.beginTransaction();
        try {
            Cursor d = w.rawQuery("SELECT trang_thai, giam_mua_nhieu, ho_ten FROM DonGiu WHERE id = ?", new String[]{String.valueOf(donId)});
            if (!d.moveToFirst()) { d.close(); return "Không tìm thấy đơn"; }
            if (!DANG_GIU.equals(d.getString(0))) { d.close(); return "Đơn này không còn ở trạng thái đang giữ"; }
            int pct = d.getInt(1);
            String khach = d.getString(2);
            d.close();

            Cursor ct = w.rawQuery("SELECT c.sach_id, c.ten_sach, c.so_luong, c.don_gia, s.so_luong_ton, s.gia_nhap "
                    + "FROM ChiTietDonGiu c LEFT JOIN Sach s ON s.id = c.sach_id WHERE c.don_id = ?", new String[]{String.valueOf(donId)});
            String bayGio = dinhDang(Calendar.getInstance());
            int tongCuon = 0;
            double tongTien = 0;
            while (ct.moveToNext()) {
                if (ct.isNull(0) || ct.isNull(4)) { ct.close(); return "Sách \"" + ct.getString(1) + "\" đã bị xóa khỏi kho"; }
                int sachId = ct.getInt(0), sl = ct.getInt(2), ton = ct.getInt(4);
                if (sl > ton) { ct.close(); return "\"" + ct.getString(1) + "\" chỉ còn " + ton + " cuốn, không đủ bán đơn"; }
                ContentValues v = new ContentValues();
                v.put("sach_id", sachId);
                v.put("ten_sach", ct.getString(1));
                v.put("nguoi_dung_id", PhienDangNhap.layId(context));
                v.put("so_luong", sl);
                v.put("don_gia", ct.getDouble(3));
                v.put("thanh_tien", ct.getDouble(3) * sl);
                v.put("gia_von", ct.getDouble(5));
                v.put("giam_mua_nhieu", pct);
                v.put("ngay_ban", bayGio);
                w.insertOrThrow("BanHang", null, v);
                w.execSQL("UPDATE Sach SET so_luong_ton = so_luong_ton - ? WHERE id = ?", new Object[]{sl, sachId});
                tongCuon += sl;
                tongTien += ct.getDouble(3) * sl;
            }
            ct.close();
            w.execSQL("UPDATE DonGiu SET trang_thai = 'DA_BAN' WHERE id = ?", new Object[]{donId});
            new HeThongDao(context).ghiLichSu(HangSo.LS_BAN, "đã bán đơn giữ #" + donId + " cho " + khach + ": "
                    + tongCuon + " cuốn · " + GiaHelper.dinhDang(tongTien));
            w.setTransactionSuccessful();
            return null;
        } finally {
            w.endTransaction();
        }
    }

    // ==================== 6. HÀM PHỤ ====================

    private static String dinhDang(Calendar c) {
        return new SimpleDateFormat(DANG_DAY_DU, Locale.US).format(c.getTime());
    }

    // "2026-12-16 14:05:00" -> "14:05 16/12/2026"
    // "1 phút" (so_ngay_hen = 0) hoặc "N ngày"
    public static String chuHen(int soNgayHen) {
        return soNgayHen == 0 ? "1 phút" : soNgayHen + " ngày";
    }

    public static String hienHan(String han) {
        if (han == null || han.length() < 16) return "";
        return han.substring(11, 16) + " " + han.substring(8, 10) + "/" + han.substring(5, 7) + "/" + han.substring(0, 4);
    }

    public static String chuTrangThai(DonGiu d) {
        if (DA_BAN.equals(d.trangThai)) return "Đã lấy sách";
        if (DA_HUY.equals(d.trangThai)) return "Đã hủy" + (d.lyDoHuy == null ? "" : " · " + d.lyDoHuy);
        return "Đang giữ · hạn lấy " + hienHan(d.hanLay);
    }
}
