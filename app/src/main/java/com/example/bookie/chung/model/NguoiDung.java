package com.example.bookie.chung.model;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #3 Dựng khung chung (skeleton) để mọi người code chức năng không đụng nhau
//
// FILE NÀY LÀM GÌ?
//   Lớp mô hình 1 tài khoản (bảng NguoiDung): id, họ tên, email, tên đăng nhập, vai trò CHU hoặc KHACH.
//   Cố ý KHÔNG có mật khẩu: bản băm và muối chỉ nằm trong CSDL, không đưa ra ngoài TaiKhoanDao.
// =====================================================================================================
public class NguoiDung {
    private int id;
    private String hoTen;
    private String email;
    private String tenDangNhap;
    private String vaiTro;

    public NguoiDung(int id, String hoTen, String email, String tenDangNhap, String vaiTro) {
        this.id = id;
        this.hoTen = hoTen;
        this.email = email;
        this.tenDangNhap = tenDangNhap;
        this.vaiTro = vaiTro;
    }

    public int getId() { return id; }
    public String getHoTen() { return hoTen; }
    public String getEmail() { return email; }
    public String getTenDangNhap() { return tenDangNhap; }
    public String getVaiTro() { return vaiTro; }
}
