package com.example.bookie;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "bookie_db.sqlite";
    private static final int DATABASE_VERSION = 1;
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sqlCreateSach = "CREATE TABLE Sach (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "ten_sach TEXT NOT NULL, " +
                "tac_gia TEXT NOT NULL, " +
                "sdt_tac_gia TEXT, " +
                "the_loai TEXT, " +
                "ngay_nhap TEXT NOT NULL, " +
                "gia_tien REAL, " +
                "trang_thai TEXT, " +
                "luot_quan_tam INTEGER DEFAULT 0, " +
                "avatar_path TEXT)";
        db.execSQL(sqlCreateSach);

        String sqlCreateLichSu = "CREATE TABLE LichSu (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "hanh_dong TEXT NOT NULL, " +
                "chi_tiet TEXT NOT NULL, " +
                "thoi_gian TEXT NOT NULL)";
        db.execSQL(sqlCreateLichSu);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS Sach");
        db.execSQL("DROP TABLE IF EXISTS LichSu");
        onCreate(db);
    }

    public void ghiLichSu(String hanhDong, String chiTiet) {
        SQLiteDatabase db = this.getWritableDatabase();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());
        String thoiGianHienTai = sdf.format(new Date());

        ContentValues values = new ContentValues();
        values.put("hanh_dong", hanhDong);
        values.put("chi_tiet", chiTiet);
        values.put("thoi_gian", thoiGianHienTai);

        db.insert("LichSu", null, values);
    }

    public long themSach(Sach sach) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("ten_sach", sach.getTenSach());
        values.put("tac_gia", sach.getTacGia());
        values.put("sdt_tac_gia", sach.getSdtTacGia());
        values.put("the_loai", sach.getTheLoai());
        values.put("ngay_nhap", sach.getNgayNhap());
        values.put("gia_tien", sach.getGiaTien());
        values.put("trang_thai", sach.getTrangThai());
        values.put("luot_quan_tam", sach.getLuotQuanTam());
        values.put("avatar_path", sach.getAvatarPath());

        long ketQua = db.insert("Sach", null, values);
        if (ketQua != -1) {
            ghiLichSu("THÊM SÁCH", "Thêm sách: " + sach.getTenSach() + " (Tác giả: " + sach.getTacGia() + ")");
        }
        return ketQua;
    }

    public int suaSach(Sach sach) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("ten_sach", sach.getTenSach());
        values.put("tac_gia", sach.getTacGia());
        values.put("sdt_tac_gia", sach.getSdtTacGia());
        values.put("the_loai", sach.getTheLoai());
        values.put("ngay_nhap", sach.getNgayNhap());
        values.put("gia_tien", sach.getGiaTien());
        values.put("trang_thai", sach.getTrangThai());
        values.put("luot_quan_tam", sach.getLuotQuanTam());
        values.put("avatar_path", sach.getAvatarPath());

        int soDongAnhHuong = db.update("Sach", values, "id = ?", new String[]{String.valueOf(sach.getId())});
        if (soDongAnhHuong > 0) {
            ghiLichSu("SỬA SÁCH", "Cập nhật sách ID=" + sach.getId() + ": " + sach.getTenSach());
        }
        return soDongAnhHuong;
    }

    public int xoaSach(Sach sach) {
        SQLiteDatabase db = this.getWritableDatabase();
        int soDongXoa = db.delete("Sach", "id = ?", new String[]{String.valueOf(sach.getId())});
        if (soDongXoa > 0) {
            ghiLichSu("XOÁ SÁCH", "Đã xoá sách: " + sach.getTenSach());
        }
        return soDongXoa;
    }

    public void tangLuotQuanTam(int idSach) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.execSQL("UPDATE Sach SET luot_quan_tam = luot_quan_tam + 1 WHERE id = " + idSach);
    }

    public ArrayList<Sach> layDanhSachTheoSQL(String cauLenhSQL) {
        ArrayList<Sach> danhSach = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(cauLenhSQL, null);

        if (cursor.moveToFirst()) {
            do {
                Sach s = new Sach();
                s.setId(cursor.getInt(0));
                s.setTenSach(cursor.getString(1));
                s.setTacGia(cursor.getString(2));
                s.setSdtTacGia(cursor.getString(3));
                s.setTheLoai(cursor.getString(4));
                s.setNgayNhap(cursor.getString(5));
                s.setGiaTien(cursor.getDouble(6));
                s.setTrangThai(cursor.getString(7));
                s.setLuotQuanTam(cursor.getInt(8));
                s.setAvatarPath(cursor.getString(9));
                danhSach.add(s);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return danhSach;
    }

    public ArrayList<Sach> layTatCaSach() {
        return layDanhSachTheoSQL("SELECT * FROM Sach ORDER BY id DESC");
    }

    public ArrayList<Sach> timKiemSach(String tuKhoa) {
        String sql = "SELECT * FROM Sach WHERE ten_sach LIKE '%" + tuKhoa + "%' OR tac_gia LIKE '%" + tuKhoa + "%' ORDER BY id DESC";
        return layDanhSachTheoSQL(sql);
    }

    public ArrayList<String> layTatCaLichSu() {
        ArrayList<String> listLog = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM LichSu ORDER BY id DESC", null);
        if (cursor.moveToFirst()) {
            do {
                String hanhDong = cursor.getString(1);
                String chiTiet = cursor.getString(2);
                String thoiGian = cursor.getString(3);
                listLog.add("[" + thoiGian + "] " + hanhDong + "\n" + chiTiet);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return listLog;
    }

    public int demSoLuongSach(String dieuKienWhere) {
        SQLiteDatabase db = this.getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM Sach";
        if (dieuKienWhere != null && !dieuKienWhere.isEmpty()) {
            sql += " WHERE " + dieuKienWhere;
        }
        Cursor cursor = db.rawQuery(sql, null);
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    public ArrayList<String> thongKeTheoTheLoai() {
        ArrayList<String> ketQua = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT the_loai, COUNT(*) FROM Sach GROUP BY the_loai", null);
        if (cursor.moveToFirst()) {
            do {
                String tenLoai = cursor.getString(0);
                int soLuong = cursor.getInt(1);
                ketQua.add("- Thể loại " + tenLoai + ": " + soLuong + " cuốn");
            } while (cursor.moveToNext());
        }
        cursor.close();
        return ketQua;
    }
}