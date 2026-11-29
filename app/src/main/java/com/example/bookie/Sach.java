
package com.example.bookie;

public class Sach {
    private int id;
    private String tenSach;
    private String tacGia;
    private String sdtTacGia;
    private String theLoai;
    private String ngayNhap;
    private double giaTien;
    private String trangThai;
    private int luotQuanTam;
    private String avatarPath;
    public Sach() {
    }

    public Sach(int id, String tenSach, String tacGia, String sdtTacGia, String theLoai,
                String ngayNhap, double giaTien, String trangThai, int luotQuanTam, String avatarPath) {
        this.id = id;
        this.tenSach = tenSach;
        this.tacGia = tacGia;
        this.sdtTacGia = sdtTacGia;
        this.theLoai = theLoai;
        this.ngayNhap = ngayNhap;
        this.giaTien = giaTien;
        this.trangThai = trangThai;
        this.luotQuanTam = luotQuanTam;
        this.avatarPath = avatarPath;
    }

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

    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }

    public int getLuotQuanTam() { return luotQuanTam; }
    public void setLuotQuanTam(int luotQuanTam) { this.luotQuanTam = luotQuanTam; }

    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
}