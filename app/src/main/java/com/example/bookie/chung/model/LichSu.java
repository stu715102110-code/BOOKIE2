package com.example.bookie.chung.model;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #3 Dựng khung chung (skeleton) để mọi người code chức năng không đụng nhau
//
// FILE NÀY LÀM GÌ?
//   Lớp mô hình 1 dòng lịch sử hệ thống (bảng LichSu), đã ghép sẵn tên người thực hiện từ bảng NguoiDung.
//   HeThongDao.layLichSu() (Duyên) tạo danh sách này cho màn Lịch sử.
// =====================================================================================================
public class LichSu {
    public int id;
    public String tenNguoi = "";
    public String hanhDong = "";
    public String chiTiet = "";
    public String thoiGian = "";
}
