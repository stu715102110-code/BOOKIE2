package com.example.bookie.hethong;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.bookie.chung.DatabaseHelper;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.PhienDangNhap;
import com.example.bookie.chung.ThoiGian;
import com.example.bookie.chung.model.CuaHang;
import com.example.bookie.chung.model.LichSu;
import com.example.bookie.chung.model.Sach;

import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Duyên · Issue #25 [FR-15] Lịch sử hệ thống ghi tên người thực hiện
//
// FILE NÀY LÀM GÌ?
//   Lịch sử hệ thống (#25), thiết lập cửa hàng (#26), khuyến mãi (#18), bạn vừa xem (#22).
//
// Ai gọi: ghiLichSu() được mọi gói gọi sau mỗi thao tác; layThongTinCuaHang() ở Bảng điều khiển, Tài khoản, Email KM,
// Cửa hàng; laySachDangGiam() ở Trang chủ và Email KM; ghiDaXem() ở Chi tiết sách; laySachVuaXem() ở Trang chủ và Đã xem.
// =====================================================================================================
public class HeThongDao {
    private final Context context;
    private final DatabaseHelper db;

    // ==================== 0. KHỞI TẠO ====================

    public HeThongDao(Context context) {
        this.context = context;
        this.db = DatabaseHelper.lay(context);
    }

    // ==================== 1. LỊCH SỬ HỆ THỐNG (#25) ====================

    // Cả nhóm gọi hàm này sau mỗi thao tác. Tự lấy người đang đăng nhập từ PhienDangNhap.
    // chiTiet viết dạng câu bắt đầu bằng động từ, ví dụ "đã thêm sách Mắt biếc".
    public void ghiLichSu(String hanhDong, String chiTiet) {
        ContentValues v = new ContentValues();
        int id = PhienDangNhap.layId(context);
        if (id > 0) v.put("nguoi_dung_id", id);
        v.put("hanh_dong", hanhDong);
        v.put("chi_tiet", chiTiet);
        v.put("thoi_gian", ThoiGian.bayGio());
        db.getWritableDatabase().insert("LichSu", null, v);
    }

    // Lịch sử từ ngày "tuNgay" (yyyy-MM-dd) đến nay, mới nhất trước. Màn Lịch sử chỉ cho xem tối đa 30 ngày.
    // Chỉ hiện các thao tác: KHÔNG hiện đăng nhập / đăng xuất và thao tác tài khoản (tạo tài khoản, quên / đổi mật khẩu).
    public List<LichSu> layLichSu(String tuNgay) {
        List<LichSu> ds = new ArrayList<>();
        String sql = "SELECT l.id, l.hanh_dong, l.chi_tiet, l.thoi_gian, IFNULL(n.ho_ten, 'Hệ thống') " +
                "FROM LichSu l LEFT JOIN NguoiDung n ON n.id = l.nguoi_dung_id " +
                "WHERE l.hanh_dong NOT IN (?, ?) AND substr(l.thoi_gian, 1, 10) >= ? " +
                "ORDER BY l.thoi_gian DESC, l.id DESC";
        Cursor c = db.getReadableDatabase().rawQuery(sql, new String[]{HangSo.LS_DANG_NHAP, HangSo.LS_TAI_KHOAN, tuNgay});
        while (c.moveToNext()) {
            LichSu ls = new LichSu();
            ls.id = c.getInt(0);
            ls.hanhDong = c.getString(1);
            ls.chiTiet = c.getString(2);
            ls.thoiGian = c.getString(3);
            ls.tenNguoi = c.getString(4);
            ds.add(ls);
        }
        c.close();
        return ds;
    }

    // ==================== 2. THÔNG TIN CỬA HÀNG (#26) ====================

    public CuaHang layThongTinCuaHang() {
        CuaHang ch = new CuaHang();
        Cursor c = db.getReadableDatabase().rawQuery("SELECT ten, dia_chi, so_dien_thoai, email FROM CuaHang WHERE id = 1", null);
        if (c.moveToFirst()) {
            ch.ten = c.getString(0);
            ch.diaChi = c.getString(1);
            ch.soDienThoai = c.getString(2);
            ch.email = c.getString(3);
        }
        c.close();
        return ch;
    }

    public void luuThongTinCuaHang(CuaHang ch) {
        ContentValues v = new ContentValues();
        v.put("id", 1);
        v.put("ten", ch.ten);
        v.put("dia_chi", ch.diaChi);
        v.put("so_dien_thoai", ch.soDienThoai);
        v.put("email", ch.email);
        db.getWritableDatabase().insertWithOnConflict("CuaHang", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        ghiLichSu(HangSo.LS_CUA_HANG, "đã cập nhật thông tin cửa hàng");
    }

    // ==================== 3. KHUYẾN MÃI (#18) ====================

    public void datKhuyenMai(int sachId, int phanTram, String tenSach) {
        ContentValues v = new ContentValues();
        v.put("phan_tram_giam", phanTram);
        db.getWritableDatabase().update("Sach", v, "id = ?", new String[]{String.valueOf(sachId)});
        ghiLichSu(HangSo.LS_KHUYEN_MAI, phanTram == 0
                ? "đã bỏ giảm giá cho " + tenSach
                : "đã đặt giảm " + phanTram + "% cho " + tenSach);
    }

    // Hiền gọi ở Trang chủ (mục Đang giảm giá) và Email khuyến mãi
    public List<Sach> laySachDangGiam() {
        return docDanhSach("SELECT * FROM Sach WHERE phan_tram_giam > 0 AND trang_thai = ? ORDER BY phan_tram_giam DESC",
                new String[]{HangSo.DANG_BAN});
    }

    // ==================== 4. BẠN VỪA XEM (#22) ====================

    // Hiền gọi khi khách mở Chi tiết sách. Xem lại thì cập nhật thời gian (INSERT OR REPLACE).
    public void ghiDaXem(int sachId) {
        int nguoi = PhienDangNhap.layId(context);
        if (nguoi <= 0) return;
        ContentValues v = new ContentValues();
        v.put("nguoi_dung_id", nguoi);
        v.put("sach_id", sachId);
        v.put("thoi_gian", ThoiGian.bayGio());
        db.getWritableDatabase().insertWithOnConflict("LichSuXem", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<Sach> laySachVuaXem(int gioiHan) {
        return docDanhSach("SELECT s.* FROM Sach s JOIN LichSuXem x ON x.sach_id = s.id " +
                        "WHERE x.nguoi_dung_id = ? ORDER BY x.thoi_gian DESC LIMIT " + gioiHan,
                new String[]{String.valueOf(PhienDangNhap.layId(context))});
    }

    public void xoaLichSuXem() {
        db.getWritableDatabase().delete("LichSuXem", "nguoi_dung_id = ?",
                new String[]{String.valueOf(PhienDangNhap.layId(context))});
    }

    // ==================== 5. HÀM PHỤ: ĐỌC DANH SÁCH SÁCH TỪ CÂU SQL ====================

    private List<Sach> docDanhSach(String sql, String[] thamSo) {
        List<Sach> ds = new ArrayList<>();
        Cursor c = db.getReadableDatabase().rawQuery(sql, thamSo);
        while (c.moveToNext()) ds.add(DatabaseHelper.docSach(c));
        c.close();
        return ds;
    }
}
