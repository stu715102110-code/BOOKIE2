package com.example.bookie.sach;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.example.bookie.chung.DatabaseHelper;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.HeThongDao;

import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Linh · Issue #14 [FR-04] Form Thêm/Sửa/Xóa sách theo Figma
// CHỨC NĂNG MỚI TRONG FILE: Lâm · Issue #49 (lưu giá nhập)
//
// FILE NÀY LÀM GÌ?
//   Thêm, sửa, xóa, tìm sách (#14), tồn kho (#17).
//   Mọi câu truy vấn dùng tham số "?" để gõ dấu nháy đơn không làm văng app (#15).
//
// Luồng chung của mọi Dao: Activity tạo Dao -> gọi hàm -> Dao đọc, ghi SQLite qua DatabaseHelper -> trả về model (Sach...)
// để Activity hiển thị. Activity không tự viết câu SQL.
// Ai gọi: FormSachActivity (them, sua, xoa, layTheoId, daCo), BangDieuKhienActivity (layTatCa, layXemNhieu, laySachSapHet, demTongSach, xoa),
// BanSachActivity và TrangChuActivity (layDangBan), ChiTietSachActivity (layTheoId, tangLuotQuanTam),
// KhuyenMaiActivity (layTatCa), BaoCaoActivity (laySachSapHet), CsvHelper (daCo, them khi nhập CSV).
// =====================================================================================================
public class SachDao {
    private final DatabaseHelper db;
    private final HeThongDao heThong;

    // ==================== 0. KHỞI TẠO ====================

    public SachDao(Context context) {
        db = DatabaseHelper.lay(context);
        heThong = new HeThongDao(context);
    }

    private ContentValues giaTri(Sach s) {
        ContentValues v = new ContentValues();
        v.put("ten_sach", s.getTenSach());
        v.put("tac_gia", s.getTacGia());
        v.put("sdt_tac_gia", s.getSdtTacGia());
        v.put("the_loai", s.getTheLoai());
        v.put("ngay_nhap", s.getNgayNhap());
        v.put("gia_tien", s.getGiaTien());
        v.put("gia_nhap", s.getGiaNhap());
        v.put("mo_ta", s.getMoTa());
        if (s.getNhaCungCapId() > 0) v.put("nha_cung_cap_id", s.getNhaCungCapId()); else v.putNull("nha_cung_cap_id");
        v.put("trang_thai", s.getTrangThai());
        v.put("avatar_path", s.getAvatarPath());
        v.put("so_luong_ton", s.getSoLuongTon());
        v.put("phan_tram_giam", s.getPhanTramGiam());   // form sách có ô Giảm giá (%) giống bản anh trợ giảng
        return v;
    }

    // ==================== 1. THÊM / SỬA / XÓA (#14) ====================

    public long them(Sach s) {
        long id = db.getWritableDatabase().insert("Sach", null, giaTri(s));
        if (id != -1) heThong.ghiLichSu(HangSo.LS_THEM, "đã thêm sách " + s.getTenSach());
        return id;
    }

    public int sua(Sach s) {
        int n = db.getWritableDatabase().update("Sach", giaTri(s), "id = ?", new String[]{String.valueOf(s.getId())});
        if (n > 0) heThong.ghiLichSu(HangSo.LS_SUA, "đã sửa sách " + s.getTenSach());
        return n;
    }

    public int xoa(Sach s) {
        int n = db.getWritableDatabase().delete("Sach", "id = ?", new String[]{String.valueOf(s.getId())});
        if (n > 0) heThong.ghiLichSu(HangSo.LS_XOA, "đã xóa sách " + s.getTenSach());
        return n;
    }

    // ==================== 2. LẤY DANH SÁCH SÁCH ====================

    public Sach layTheoId(int id) {
        List<Sach> ds = doc("SELECT * FROM Sach WHERE id = ?", new String[]{String.valueOf(id)});
        return ds.isEmpty() ? null : ds.get(0);
    }

    public List<Sach> layTatCa() {
        return doc("SELECT * FROM Sach ORDER BY id DESC", null);
    }

    // Sách khách được thấy: chỉ sách "Đang bán"
    public List<Sach> layDangBan() {
        return doc("SELECT * FROM Sach WHERE trang_thai = ? ORDER BY id DESC", new String[]{HangSo.DANG_BAN});
    }

    // Tab "Xem nhiều nhất" ở trang chủ chủ cửa hàng (lấy theo bản anh trợ giảng): nhiều lượt xem chi tiết nhất ở trên
    public List<Sach> layXemNhieu() {
        return doc("SELECT * FROM Sach ORDER BY luot_quan_tam DESC, id DESC", null);
    }

    // #17: tồn từ 3 cuốn trở xuống (kể cả hết hàng) - Lâm gọi ở Bảng điều khiển
    public List<Sach> laySachSapHet() {
        return doc("SELECT * FROM Sach WHERE so_luong_ton <= ? ORDER BY so_luong_ton ASC",
                new String[]{String.valueOf(HangSo.NGUONG_SAP_HET)});
    }

    // ==================== 3. ĐẾM, LƯỢT XEM, KIỂM TRA TRÙNG ====================

    public int demTongSach() {
        Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM Sach", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public void tangLuotQuanTam(int id) {
        db.getWritableDatabase().execSQL("UPDATE Sach SET luot_quan_tam = luot_quan_tam + 1 WHERE id = ?", new Object[]{id});
    }

    // Kiểm tra trùng tên + tác giả khi thêm sách (#14) và khi nhập CSV (#15)
    public boolean daCo(String ten, String tacGia) {
        Cursor c = db.getReadableDatabase().rawQuery("SELECT 1 FROM Sach WHERE ten_sach = ? AND tac_gia = ? LIMIT 1", new String[]{ten, tacGia});
        boolean co = c.moveToFirst();
        c.close();
        return co;
    }

    // ==================== HÀM PHỤ: ĐỌC DANH SÁCH SÁCH TỪ CÂU SQL ====================

    private List<Sach> doc(String sql, String[] thamSo) {
        List<Sach> ds = new ArrayList<>();
        Cursor c = db.getReadableDatabase().rawQuery(sql, thamSo);
        while (c.moveToNext()) ds.add(DatabaseHelper.docSach(c));
        c.close();
        return ds;
    }
}
