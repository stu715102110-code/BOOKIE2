package com.example.bookie.chung.model;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #3 Dựng khung chung (skeleton) để mọi người code chức năng không đụng nhau
//
// FILE NÀY LÀM GÌ?
//   Lớp mô hình (model) của 1 lượt bán, tương ứng 1 dòng bảng BanHang.
//   Chỉ chứa dữ liệu, không có xử lý. BanHangDao (Ly) đọc CSDL rồi điền vào các biến công khai bên dưới,
//   BanSachActivity đọc ra để vẽ bảng "Đơn hôm nay".
// =====================================================================================================
public class BanHang {
    public int id;
    public int sachId;
    public String tenSach = "";
    public int soLuong;
    public double donGia;
    public double thanhTien;
    public String ngayBan = "";
}
