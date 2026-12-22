package com.example.bookie.quanly;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.bookie.chung.DatabaseHelper;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.PhienDangNhap;
import com.example.bookie.chung.ThoiGian;
import com.example.bookie.chung.model.NhaCungCap;
import com.example.bookie.hethong.GiaHelper;
import com.example.bookie.hethong.HeThongDao;

import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Linh · Issue #44 [Mới] Nhà cung cấp và phiếu nhập hàng: nhà cung cấp và phiếu nhập hàng
//
// FILE NÀY LÀM GÌ?
//   Đọc/ghi 2 bảng NhaCungCap và PhieuNhap. Nhập hàng chạy trong MỘT GIAO DỊCH (giống Bán sách):
//   lưu phiếu nhập + cộng kho + cập nhật giá nhập + ghi lịch sử, lỗi ở bước nào thì hủy hết.
//
// Ai gọi: NhapHangActivity. BaoCaoDao đọc bảng PhieuNhap để tính "tiền ra".
// =====================================================================================================
public class NhapHangDao {
    private final Context context;
    private final DatabaseHelper db;

    public NhapHangDao(Context context) {
        this.context = context;
        this.db = DatabaseHelper.lay(context);
    }

    // ==================== 1. NHÀ CUNG CẤP: LẤY, THÊM, SỬA, XÓA ====================

    public List<NhaCungCap> layNhaCungCap() {
        List<NhaCungCap> ds = new ArrayList<>();
        Cursor c = db.getReadableDatabase().rawQuery("SELECT id, ten, loai, so_dien_thoai, dia_chi FROM NhaCungCap ORDER BY ten", null);
        while (c.moveToNext()) {
            NhaCungCap n = new NhaCungCap();
            n.id = c.getInt(0);
            n.ten = c.getString(1);
            n.loai = c.getString(2);
            n.soDienThoai = c.isNull(3) ? "" : c.getString(3);
            n.diaChi = c.isNull(4) ? "" : c.getString(4);
            ds.add(n);
        }
        c.close();
        return ds;
    }

    private ContentValues giaTri(NhaCungCap n) {
        ContentValues v = new ContentValues();
        v.put("ten", n.ten);
        v.put("loai", n.loai);
        v.put("so_dien_thoai", n.soDienThoai);
        v.put("dia_chi", n.diaChi);
        return v;
    }

    public long themNhaCungCap(NhaCungCap n) {
        long id = db.getWritableDatabase().insert("NhaCungCap", null, giaTri(n));
        if (id != -1) new HeThongDao(context).ghiLichSu(HangSo.LS_NHAP_HANG, "đã thêm nhà cung cấp " + n.ten);
        return id;
    }

    public void suaNhaCungCap(NhaCungCap n) {
        db.getWritableDatabase().update("NhaCungCap", giaTri(n), "id = ?", new String[]{String.valueOf(n.id)});
        new HeThongDao(context).ghiLichSu(HangSo.LS_NHAP_HANG, "đã sửa nhà cung cấp " + n.ten);
    }

    // Xóa nhà cung cấp: các phiếu nhập cũ vẫn còn (khóa ngoại ON DELETE SET NULL, tên đã lưu sẵn trong phiếu)
    public void xoaNhaCungCap(NhaCungCap n) {
        db.getWritableDatabase().delete("NhaCungCap", "id = ?", new String[]{String.valueOf(n.id)});
        new HeThongDao(context).ghiLichSu(HangSo.LS_NHAP_HANG, "đã xóa nhà cung cấp " + n.ten);
    }

    // ==================== 2. NHẬP HÀNG (MỘT GIAO DỊCH) ====================
    // Trả về null nếu thành công, hoặc câu báo lỗi để màn hình hiện ra.
    public String nhapHang(NhaCungCap ncc, int sachId, int soLuong, double giaNhap) {
        if (soLuong <= 0) return "Số lượng phải lớn hơn 0";
        if (giaNhap < 0) return "Giá nhập không hợp lệ";
        SQLiteDatabase w = db.getWritableDatabase();
        w.beginTransaction();
        try {
            // Bước 1: đọc tên sách ngay trong giao dịch
            Cursor c = w.rawQuery("SELECT ten_sach FROM Sach WHERE id = ?", new String[]{String.valueOf(sachId)});
            if (!c.moveToFirst()) { c.close(); return "Không tìm thấy sách"; }
            String tenSach = c.getString(0);
            c.close();
            // Bước 2: lưu phiếu nhập (lưu cả tên sách, tên nhà cung cấp để sau này bị xóa vẫn còn lịch sử)
            ContentValues v = new ContentValues();
            v.put("nha_cung_cap_id", ncc.id);
            v.put("ten_nha_cung_cap", ncc.ten);
            v.put("sach_id", sachId);
            v.put("ten_sach", tenSach);
            v.put("nguoi_dung_id", PhienDangNhap.layId(context));
            v.put("so_luong", soLuong);
            v.put("gia_nhap", giaNhap);
            v.put("thanh_tien", giaNhap * soLuong);
            v.put("ngay_nhap", ThoiGian.bayGio());
            w.insertOrThrow("PhieuNhap", null, v);
            // Bước 3: cộng kho và cập nhật giá nhập mới nhất (lần bán sau sẽ tính giá vốn theo giá này)
            // Gắn luôn nhà cung cấp cho sách (mỗi sách 1 nhà cung cấp; màn Nhập hàng đã khóa đúng nhà cung cấp của sách)
            w.execSQL("UPDATE Sach SET so_luong_ton = so_luong_ton + ?, gia_nhap = ?, nha_cung_cap_id = ? WHERE id = ?",
                    new Object[]{soLuong, giaNhap, ncc.id, sachId});
            new HeThongDao(context).ghiLichSu(HangSo.LS_NHAP_HANG, "đã nhập " + soLuong + " cuốn " + tenSach + " từ " + ncc.ten
                    + " (" + GiaHelper.dinhDang(giaNhap * soLuong) + ")");
            w.setTransactionSuccessful();
            return null;
        } finally {
            w.endTransaction();
        }
    }

    // ==================== 3. PHIẾU NHẬP GẦN ĐÂY ====================
    // Mỗi phần tử: {tên sách, tên nhà cung cấp, số lượng, giá nhập, thành tiền, ngày nhập}
    public List<String[]> layPhieuGanDay(int gioiHan) {
        List<String[]> ds = new ArrayList<>();
        Cursor c = db.getReadableDatabase().rawQuery("SELECT ten_sach, ten_nha_cung_cap, so_luong, gia_nhap, thanh_tien, ngay_nhap " +
                "FROM PhieuNhap ORDER BY ngay_nhap DESC, id DESC LIMIT " + gioiHan, null);
        while (c.moveToNext()) {
            String[] d = new String[6];
            for (int i = 0; i < 6; i++) d[i] = c.getString(i);
            ds.add(d);
        }
        c.close();
        return ds;
    }

    // ==================== 4. LỊCH SỬ NHẬP CỦA MỘT CUỐN (màn Sửa sách) ====================
    // Mỗi phần tử: {tên nhà cung cấp, số lượng, giá nhập, ngày nhập}, mới nhất ở trên
    public List<String[]> layPhieuTheoSach(int sachId) {
        List<String[]> ds = new ArrayList<>();
        Cursor c = db.getReadableDatabase().rawQuery("SELECT ten_nha_cung_cap, so_luong, gia_nhap, ngay_nhap FROM PhieuNhap " +
                "WHERE sach_id = ? ORDER BY ngay_nhap DESC, id DESC", new String[]{String.valueOf(sachId)});
        while (c.moveToNext()) {
            String[] d = new String[4];
            for (int i = 0; i < 4; i++) d[i] = c.getString(i);
            ds.add(d);
        }
        c.close();
        return ds;
    }
}
