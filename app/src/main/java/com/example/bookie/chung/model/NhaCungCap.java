package com.example.bookie.chung.model;

// PHỤ TRÁCH: Linh · Issue #44 [Mới] Nhà cung cấp và phiếu nhập hàng
// Một dòng của bảng NhaCungCap: nhà bán buôn hoặc bán lẻ mà cửa hàng nhập sách về
public class NhaCungCap {
    public int id;
    public String ten = "";
    public String loai = "Bán buôn";   // "Bán buôn" hoặc "Bán lẻ" (HangSo.LOAI_NHA_CUNG_CAP)
    public String soDienThoai = "";
    public String diaChi = "";

    // Spinner (ArrayAdapter) gọi toString() để lấy chữ hiện trong danh sách chọn
    @Override
    public String toString() {
        return ten + " (" + loai + ")";
    }
}
