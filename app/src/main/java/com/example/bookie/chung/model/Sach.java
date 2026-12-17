package com.example.bookie.chung.model;

import com.example.bookie.chung.HangSo;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #3 Dựng khung chung (skeleton) để mọi người code chức năng không đụng nhau
// CHỨC NĂNG MỚI TRONG FILE: Lâm · Issue #49 (giá nhập)
//
// FILE NÀY LÀM GÌ?
//   Lớp mô hình 1 cuốn sách, tương ứng 1 dòng bảng Sach. Gồm các biến private và hàm get/set cho từng cột.
//   DatabaseHelper.docSach() đọc 1 dòng Cursor thành đối tượng Sach; mọi màn hình truyền Sach cho nhau qua id (EXTRA_SACH_ID).
//   Hàm tiện ích: dangGiam() = có % giảm, hetHang() = tồn bằng 0, sapHet() = tồn từ 1 đến 3 cuốn (BR-04).
// =====================================================================================================
public class Sach {
    // ==================== 1. THUỘC TÍNH (MỖI THUỘC TÍNH LÀ 1 CỘT CỦA BẢNG SACH) ====================

    private int id;
    private String tenSach = "";
    private String tacGia = "";
    private String sdtTacGia = "";
    private String theLoai = HangSo.THE_LOAI[0];
    private String ngayNhap = "";
    private double giaTien;          // giá gốc
    private double giaNhap;          // giá nhập (giá vốn) mỗi cuốn, dùng tính lãi lỗ
    private String moTa = "";        // giới thiệu sách
    private int nhaCungCapId;        // nhà cung cấp duy nhất của sách (0 = chưa gắn)
    private String trangThai = HangSo.DANG_BAN;
    private int luotQuanTam;
    private String avatarPath = "";  // đường dẫn ảnh bìa trong bộ nhớ riêng của app
    private int soLuongTon;
    private int phanTramGiam;        // 0 đến 90

    // ==================== 2. GETTER / SETTER ====================

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTenSach() { return tenSach; }
    public void setTenSach(String tenSach) { this.tenSach = tenSach; }
    public String getTacGia() { return tacGia; }
    public void setTacGia(String tacGia) { this.tacGia = tacGia; }
    public String getSdtTacGia() { return sdtTacGia; }
    public void setSdtTacGia(String sdtTacGia) { this.sdtTacGia = sdtTacGia; }
    public String getTheLoai() { return theLoai; }
    public void setTheLoai(String theLoai) { this.theLoai = theLoai; }
    public String getNgayNhap() { return ngayNhap; }
    public void setNgayNhap(String ngayNhap) { this.ngayNhap = ngayNhap; }
    public double getGiaTien() { return giaTien; }
    public void setGiaTien(double giaTien) { this.giaTien = giaTien; }
    public double getGiaNhap() { return giaNhap; }
    public void setGiaNhap(double giaNhap) { this.giaNhap = giaNhap; }
    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }
    public int getLuotQuanTam() { return luotQuanTam; }
    public void setLuotQuanTam(int luotQuanTam) { this.luotQuanTam = luotQuanTam; }
    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
    public int getSoLuongTon() { return soLuongTon; }
    public void setSoLuongTon(int soLuongTon) { this.soLuongTon = soLuongTon; }
    public int getPhanTramGiam() { return phanTramGiam; }
    public void setPhanTramGiam(int phanTramGiam) { this.phanTramGiam = phanTramGiam; }

    // ==================== 3. HÀM TIỆN ÍCH: ĐANG GIẢM, HẾT HÀNG, SẮP HẾT ====================

    public boolean dangGiam() { return phanTramGiam > 0; }
    public boolean hetHang() { return soLuongTon <= 0; }
    public boolean sapHet() { return soLuongTon > 0 && soLuongTon <= HangSo.NGUONG_SAP_HET; }

    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa == null ? "" : moTa; }
    public int getNhaCungCapId() { return nhaCungCapId; }
    public void setNhaCungCapId(int id) { this.nhaCungCapId = id; }
}
