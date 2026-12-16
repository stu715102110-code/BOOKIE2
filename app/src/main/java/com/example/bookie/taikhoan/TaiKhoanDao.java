package com.example.bookie.taikhoan;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.example.bookie.chung.DatabaseHelper;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.ThoiGian;
import com.example.bookie.chung.model.NguoiDung;

// =====================================================================================================
// PHỤ TRÁCH: Ly · Issue #11 [FR-01] Đăng nhập: băm mật khẩu có muối và ghi nhớ phiên
// CHỨC NĂNG MỚI TRONG FILE: Ly · Issue #37 (mã khôi phục), Issue #45 (ảnh đại diện)
//
// FILE NÀY LÀM GÌ?
//   Đăng nhập (#11), đăng ký (#12), quên và đổi mật khẩu (#13).
//
// Ai gọi: DangNhapActivity (dangNhap), DangKyActivity (tonTai, dangKy, layTheoTenDangNhap),
// QuenMatKhauActivity (layTheoTenHoacEmail, luuMaKhoiPhuc, kiemTraMaKhoiPhuc, xoaMaKhoiPhuc, datMatKhau),
// DoiMatKhauActivity (kiemTraMatKhau, datMatKhau), TaiKhoanActivity + TrangChuActivity (layAnhDaiDien, datAnhDaiDien).
// =====================================================================================================
public class TaiKhoanDao {
    private final DatabaseHelper db;

    // ==================== 0. KHỞI TẠO ====================

    public TaiKhoanDao(Context context) {
        db = DatabaseHelper.lay(context);
    }

    // ==================== 1. ĐĂNG NHẬP VÀ TÌM TÀI KHOẢN ====================
    // Sai tên hoặc sai mật khẩu đều trả null, để màn hình chỉ báo chung một câu
    public NguoiDung dangNhap(String tenDangNhap, String matKhau) {
        Cursor c = db.getReadableDatabase().rawQuery(
                "SELECT id, ho_ten, email, ten_dang_nhap, vai_tro, mat_khau_bam, muoi FROM NguoiDung WHERE ten_dang_nhap = ?",
                new String[]{tenDangNhap});
        NguoiDung kq = null;
        if (c.moveToFirst()) {
            String bam = MatKhauHelper.bam(matKhau, c.getString(6));
            if (bam.equals(c.getString(5))) {
                kq = new NguoiDung(c.getInt(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4));
            }
        }
        c.close();
        return kq;
    }

    public boolean tonTai(String tenDangNhap) {
        return layTheoTenDangNhap(tenDangNhap) != null;
    }

    public NguoiDung layTheoTenDangNhap(String tenDangNhap) {
        Cursor c = db.getReadableDatabase().rawQuery("SELECT id, ho_ten, email, ten_dang_nhap, vai_tro FROM NguoiDung WHERE ten_dang_nhap = ?",
                new String[]{tenDangNhap});
        NguoiDung kq = c.moveToFirst() ? new NguoiDung(c.getInt(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4)) : null;
        c.close();
        return kq;
    }

    // Quên mật khẩu (#13): gõ tên đăng nhập HOẶC email đều tìm được (lấy theo bản anh trợ giảng). Email không phân biệt hoa thường.
    public NguoiDung layTheoTenHoacEmail(String tenHoacEmail) {
        Cursor c = db.getReadableDatabase().rawQuery("SELECT id, ho_ten, email, ten_dang_nhap, vai_tro FROM NguoiDung " +
                "WHERE ten_dang_nhap = ? OR LOWER(email) = LOWER(?) LIMIT 1", new String[]{tenHoacEmail, tenHoacEmail});
        NguoiDung kq = c.moveToFirst() ? new NguoiDung(c.getInt(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4)) : null;
        c.close();
        return kq;
    }

    // ==================== 2. ĐĂNG KÝ ====================
    // Tài khoản tự đăng ký luôn là Khách hàng (BR-02). Trả về id mới, -1 nếu lỗi.
    public long dangKy(String hoTen, String email, String tenDangNhap, String matKhau) {
        String muoi = MatKhauHelper.taoMuoi();
        ContentValues v = new ContentValues();
        v.put("ho_ten", hoTen);
        v.put("email", email);
        v.put("ten_dang_nhap", tenDangNhap);
        v.put("muoi", muoi);
        v.put("mat_khau_bam", MatKhauHelper.bam(matKhau, muoi));
        v.put("vai_tro", HangSo.VAI_TRO_KHACH);
        v.put("ngay_tao", ThoiGian.bayGio());
        return db.getWritableDatabase().insert("NguoiDung", null, v);
    }

    // ==================== 3. KIỂM TRA VÀ ĐỔI MẬT KHẨU ====================

    public boolean kiemTraMatKhau(int id, String matKhau) {
        Cursor c = db.getReadableDatabase().rawQuery("SELECT mat_khau_bam, muoi FROM NguoiDung WHERE id = ?", new String[]{String.valueOf(id)});
        boolean dung = c.moveToFirst() && MatKhauHelper.bam(matKhau, c.getString(1)).equals(c.getString(0));
        c.close();
        return dung;
    }

    // Đặt mật khẩu mới với muối mới
    public void datMatKhau(int id, String matKhauMoi) {
        String muoi = MatKhauHelper.taoMuoi();
        ContentValues v = new ContentValues();
        v.put("muoi", muoi);
        v.put("mat_khau_bam", MatKhauHelper.bam(matKhauMoi, muoi));
        v.putNull("ma_khoi_phuc_bam");     // đổi mật khẩu xong thì mã quên mật khẩu (nếu có) cũng hết dùng được
        v.putNull("ma_khoi_phuc_muoi");
        v.putNull("ma_het_han");
        db.getWritableDatabase().update("NguoiDung", v, "id = ?", new String[]{String.valueOf(id)});
    }

    // ==================== 4. MÃ XÁC NHẬN QUÊN MẬT KHẨU ====================
    // Kết quả khi kiểm tra mã
    public static final int MA_DUNG = 0, MA_SAI = 1, MA_HET_HAN = 2, MA_KHONG_CO = 3;

    // Lưu BẢN BĂM của mã (giống mật khẩu: băm SHA-256 kèm muối) và thời điểm hết hạn. Mã thật chỉ nằm trong email.
    // Mật khẩu cũ vẫn dùng được cho tới khi người dùng nhập đúng mã và đặt mật khẩu mới.
    public void luuMaKhoiPhuc(int id, String ma, long hetHanLuc) {
        String muoi = MatKhauHelper.taoMuoi();
        ContentValues v = new ContentValues();
        v.put("ma_khoi_phuc_muoi", muoi);
        v.put("ma_khoi_phuc_bam", MatKhauHelper.bam(ma, muoi));
        v.put("ma_het_han", hetHanLuc);
        db.getWritableDatabase().update("NguoiDung", v, "id = ?", new String[]{String.valueOf(id)});
    }

    public int kiemTraMaKhoiPhuc(int id, String ma) {
        Cursor c = db.getReadableDatabase().rawQuery(
                "SELECT ma_khoi_phuc_bam, ma_khoi_phuc_muoi, ma_het_han FROM NguoiDung WHERE id = ?", new String[]{String.valueOf(id)});
        int kq;
        if (!c.moveToFirst() || c.isNull(0)) kq = MA_KHONG_CO;
        else if (System.currentTimeMillis() > c.getLong(2)) kq = MA_HET_HAN;
        else kq = MatKhauHelper.bam(ma, c.getString(1)).equals(c.getString(0)) ? MA_DUNG : MA_SAI;
        c.close();
        return kq;
    }

    // Hủy mã (nhập sai quá nhiều lần hoặc đã dùng xong)
    public void xoaMaKhoiPhuc(int id) {
        ContentValues v = new ContentValues();
        v.putNull("ma_khoi_phuc_bam");
        v.putNull("ma_khoi_phuc_muoi");
        v.putNull("ma_het_han");
        db.getWritableDatabase().update("NguoiDung", v, "id = ?", new String[]{String.valueOf(id)});
    }

    // ==================== 5. ẢNH ĐẠI DIỆN ====================
    // Trả về đường dẫn ảnh, chưa có thì trả "" (màn hình hiện chữ cái đầu của tên thay cho ảnh)
    public String layAnhDaiDien(int id) {
        Cursor c = db.getReadableDatabase().rawQuery("SELECT anh_dai_dien FROM NguoiDung WHERE id = ?", new String[]{String.valueOf(id)});
        String kq = c.moveToFirst() && !c.isNull(0) ? c.getString(0) : "";
        c.close();
        return kq;
    }

    // duongDan = null là xóa ảnh, quay về hiện chữ cái đầu
    public void datAnhDaiDien(int id, String duongDan) {
        ContentValues v = new ContentValues();
        if (duongDan == null) v.putNull("anh_dai_dien"); else v.put("anh_dai_dien", duongDan);
        db.getWritableDatabase().update("NguoiDung", v, "id = ?", new String[]{String.valueOf(id)});
    }
}
