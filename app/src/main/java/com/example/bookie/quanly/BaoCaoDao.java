package com.example.bookie.quanly;

import android.content.Context;
import android.database.Cursor;

import com.example.bookie.chung.DatabaseHelper;
import com.example.bookie.chung.ThoiGian;

import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Duyên · Issue #24 [FR-14] Báo cáo thống kê và doanh thu
// CHỨC NĂNG MỚI TRONG FILE: Duyên · Issue #41 (lãi lỗ)
// (Trước đây nằm chung trong QuanLyDao của Lâm; đã tách ra để chia việc cân bằng hơn.)
//
// FILE NÀY LÀM GÌ?
//   Các câu SQL "đếm, cộng, xếp hạng" để làm báo cáo. File này chỉ ĐỌC dữ liệu, không thêm, sửa, xóa gì.
//     Mục 1: doanh thu và số cuốn bán trong một khoảng ngày, top bán chạy.
//     Mục 2: thống kê kho: số đầu sách theo thể loại, top lượt quan tâm, sách nhập mới, tổng tồn, số sách hết hàng.
//
// AI GỌI FILE NÀY?
//   - BaoCaoActivity (Duyên):        gần như mọi hàm.
//   - BangDieuKhienActivity (Lâm):   demSachNhapTu(), tongSoCuonTon(), demHetHang() cho banner và thẻ cảnh báo.
//
// QUY ƯỚC NGÀY THÁNG
//   Mọi tham số "tu", "den" đều dạng yyyy-MM-dd và tính cả hai đầu (BETWEEN). Cột ngay_ban lưu "yyyy-MM-dd HH:mm:ss",
//   nên substr(ngay_ban, 1, 10) cắt lấy 10 ký tự đầu là phần ngày để so sánh.
// =====================================================================================================
public class BaoCaoDao {
    private final DatabaseHelper db;

    public BaoCaoDao(Context context) {
        this.db = DatabaseHelper.lay(context);
    }

    // ==================== 1. DOANH THU VÀ BÁN CHẠY ====================

    public double doanhThuHomNay() {
        return doanhThuTrongKhoang(ThoiGian.homNay(), ThoiGian.homNay());
    }

    // Tổng tiền đã bán từ ngày "tu" đến ngày "den". IFNULL(..., 0): chưa bán gì thì trả 0 thay vì null.
    public double doanhThuTrongKhoang(String tu, String den) {
        return so("SELECT IFNULL(SUM(thanh_tien), 0) FROM BanHang WHERE substr(ngay_ban, 1, 10) BETWEEN ? AND ?", tu, den);
    }

    public int soCuonBanTrongKhoang(String tu, String den) {
        return (int) so("SELECT IFNULL(SUM(so_luong), 0) FROM BanHang WHERE substr(ngay_ban, 1, 10) BETWEEN ? AND ?", tu, den);
    }

    // Top bán chạy trong khoảng ngày. Mỗi phần tử là mảng 3 chuỗi: {tên sách, số cuốn, doanh thu}.
    // Nhóm theo ten_sach (không theo id) để sách đã bị xóa vẫn hiện trong báo cáo.
    public List<String[]> topBanChay(String tu, String den, int gioiHan) {
        return bang("SELECT ten_sach, SUM(so_luong) AS sl, SUM(thanh_tien) FROM BanHang " +
                "WHERE substr(ngay_ban, 1, 10) BETWEEN ? AND ? GROUP BY ten_sach ORDER BY sl DESC LIMIT " + gioiHan, tu, den);
    }

    // ==================== 1b. LÃI LỖ, TIỀN RA, TIỀN VÀO ====================
    // Giá vốn hàng đã bán = tổng (giá nhập lúc bán x số lượng). Lãi gộp = doanh thu - giá vốn.
    public double giaVonTrongKhoang(String tu, String den) {
        return so("SELECT IFNULL(SUM(gia_von * so_luong), 0) FROM BanHang WHERE substr(ngay_ban, 1, 10) BETWEEN ? AND ?", tu, den);
    }

    public double laiTrongKhoang(String tu, String den) {
        return doanhThuTrongKhoang(tu, den) - giaVonTrongKhoang(tu, den);
    }

    // Tiền ra = tổng tiền các phiếu nhập hàng trong khoảng ngày
    public double tienNhapTrongKhoang(String tu, String den) {
        return so("SELECT IFNULL(SUM(thanh_tien), 0) FROM PhieuNhap WHERE substr(ngay_nhap, 1, 10) BETWEEN ? AND ?", tu, den);
    }

    // Giá trị hàng còn trong kho, tính theo giá nhập
    public double giaTriKhoTheoGiaNhap() {
        return so("SELECT IFNULL(SUM(gia_nhap * so_luong_ton), 0) FROM Sach");
    }

    // ==================== 2. THỐNG KÊ KHO SÁCH ====================

    // Mỗi phần tử {thể loại, số đầu sách}, thể loại nhiều sách nhất ở trên.
    public List<String[]> demTheoTheLoai() {
        return bang("SELECT the_loai, COUNT(*) FROM Sach GROUP BY the_loai ORDER BY COUNT(*) DESC");
    }

    // Mỗi phần tử {tên sách, lượt quan tâm}. Lượt quan tâm tăng 1 mỗi lần khách mở Chi tiết sách.
    public List<String[]> topQuanTam(int gioiHan) {
        return bang("SELECT ten_sach, luot_quan_tam FROM Sach ORDER BY luot_quan_tam DESC LIMIT " + gioiHan);
    }

    // Số đầu sách có ngày nhập từ "tuNgay" trở đi (banner "Sách mới tháng ..." và báo cáo "Sách thêm tuần này").
    public int demSachNhapTu(String tuNgay) {
        return (int) so("SELECT COUNT(*) FROM Sach WHERE ngay_nhap >= ?", tuNgay);
    }

    // Tổng số cuốn đang có trong kho (cộng số tồn của mọi sách).
    public int tongSoCuonTon() {
        return (int) so("SELECT IFNULL(SUM(so_luong_ton), 0) FROM Sach");
    }

    public int demHetHang() {
        return (int) so("SELECT COUNT(*) FROM Sach WHERE so_luong_ton = 0");
    }

    // ==================== 3. HÀM PHỤ: CHẠY CÂU SQL ====================

    // Câu SQL trả về đúng 1 ô (ví dụ SUM, COUNT) -> đọc ô đó thành số.
    private double so(String sql, String... thamSo) {
        Cursor c = db.getReadableDatabase().rawQuery(sql, thamSo.length == 0 ? null : thamSo);
        double kq = c.moveToFirst() ? c.getDouble(0) : 0;
        c.close();
        return kq;
    }

    // Câu SQL trả về nhiều dòng -> mỗi dòng thành một mảng chuỗi, theo đúng thứ tự cột trong câu SELECT.
    private List<String[]> bang(String sql, String... thamSo) {
        List<String[]> ds = new ArrayList<>();
        Cursor c = db.getReadableDatabase().rawQuery(sql, thamSo.length == 0 ? null : thamSo);
        while (c.moveToNext()) {
            String[] dong = new String[c.getColumnCount()];
            for (int i = 0; i < dong.length; i++) dong[i] = c.getString(i);
            ds.add(dong);
        }
        c.close();
        return ds;
    }
}
