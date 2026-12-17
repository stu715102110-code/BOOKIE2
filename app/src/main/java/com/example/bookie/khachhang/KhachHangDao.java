package com.example.bookie.khachhang;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.example.bookie.chung.DatabaseHelper;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.PhienDangNhap;
import com.example.bookie.chung.ThoiGian;
import com.example.bookie.chung.model.Sach;

import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Hiền · Issue #21 [FR-10] Yêu thích sách
// CHỨC NĂNG MỚI TRONG FILE: Ly · Issue #40 (top thích)
//
// FILE NÀY LÀM GÌ?
//   Yêu thích (#21), sách bán chạy cho trang chủ (#20), email khách hàng (#23).
//
// Ai gọi: ChiTietSachActivity (daYeuThich, doiYeuThich), YeuThichActivity (laySachYeuThich),
// TrangChuActivity (layBanChay), EmailKhuyenMaiActivity (layEmailKhachHang).
// =====================================================================================================
public class KhachHangDao {
    private final Context context;
    private final DatabaseHelper db;

    // ==================== 0. KHỞI TẠO ====================

    public KhachHangDao(Context context) {
        this.context = context;
        this.db = DatabaseHelper.lay(context);
    }

    private String nguoi() {
        return String.valueOf(PhienDangNhap.layId(context));
    }

    // ==================== 1. YÊU THÍCH (#21) ====================

    public boolean daYeuThich(int sachId) {
        Cursor c = db.getReadableDatabase().rawQuery("SELECT 1 FROM YeuThich WHERE nguoi_dung_id = ? AND sach_id = ?",
                new String[]{nguoi(), String.valueOf(sachId)});
        boolean co = c.moveToFirst();
        c.close();
        return co;
    }

    // Bấm tim: chưa thích thì thêm, đã thích thì bỏ. Trả về trạng thái mới.
    public boolean doiYeuThich(int sachId) {
        if (daYeuThich(sachId)) {
            db.getWritableDatabase().delete("YeuThich", "nguoi_dung_id = ? AND sach_id = ?", new String[]{nguoi(), String.valueOf(sachId)});
            return false;
        }
        ContentValues v = new ContentValues();
        v.put("nguoi_dung_id", PhienDangNhap.layId(context));
        v.put("sach_id", sachId);
        v.put("ngay_them", ThoiGian.bayGio());
        db.getWritableDatabase().insert("YeuThich", null, v);
        return true;
    }

    public List<Sach> laySachYeuThich() {
        return doc("SELECT s.* FROM Sach s JOIN YeuThich y ON y.sach_id = s.id WHERE y.nguoi_dung_id = ? ORDER BY y.ngay_them DESC",
                new String[]{nguoi()});
    }

    // Biểu đồ "Top thích" (chức năng mới): những sách được nhiều khách thả tim nhất, của MỌI khách (không chỉ người đang đăng nhập).
    // Mỗi phần tử {id sách, tên sách, số lượt thích}. COUNT + GROUP BY: gom các dòng YeuThich cùng một sách rồi đếm.
    public List<String[]> topYeuThich(int gioiHan) {
        List<String[]> ds = new ArrayList<>();
        Cursor c = db.getReadableDatabase().rawQuery("SELECT s.id, s.ten_sach, COUNT(*) AS luot FROM YeuThich y JOIN Sach s ON s.id = y.sach_id " +
                "WHERE s.trang_thai = ? GROUP BY s.id ORDER BY luot DESC, s.ten_sach LIMIT " + gioiHan, new String[]{HangSo.DANG_BAN});
        while (c.moveToNext()) ds.add(new String[]{c.getString(0), c.getString(1), c.getString(2)});
        c.close();
        return ds;
    }

    // ==================== 2. SÁCH BÁN CHẠY CHO TRANG CHỦ (#20) ====================

    public List<Sach> layBanChay(int gioiHan) {
        return doc("SELECT s.* FROM Sach s JOIN BanHang b ON b.sach_id = s.id WHERE s.trang_thai = ? " +
                "GROUP BY s.id ORDER BY SUM(b.so_luong) DESC LIMIT " + gioiHan, new String[]{HangSo.DANG_BAN});
    }

    // ==================== 3. EMAIL KHÁCH HÀNG (#23) ====================

    public List<String> layEmailKhachHang() {
        List<String> ds = new ArrayList<>();
        Cursor c = db.getReadableDatabase().rawQuery("SELECT email FROM NguoiDung WHERE vai_tro = ?", new String[]{HangSo.VAI_TRO_KHACH});
        while (c.moveToNext()) ds.add(c.getString(0));
        c.close();
        return ds;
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
