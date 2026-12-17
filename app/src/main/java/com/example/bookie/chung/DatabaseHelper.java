package com.example.bookie.chung;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.bookie.chung.model.Sach;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #3 Khung chung. Thiết kế bảng: Linh (#2, vẽ trên SQLite Studio).
// CHỨC NĂNG MỚI TRONG FILE: Lâm · Issue #49 (CSDL phiên bản 6, 7)
// Chỉ Lâm sửa file này. Ai cần thêm bảng hoặc cột thì bình luận vào issue #3 để Lâm thêm.
//
// FILE NÀY LÀM GÌ?
//   Tạo và mở CSDL SQLite của app (file bookie_db.sqlite trong bộ nhớ riêng của app).
//     Mục 1: tên, phiên bản CSDL và cách lấy CSDL dùng chung.
//     Mục 2: câu lệnh CREATE TABLE cho 7 bảng: NguoiDung, CuaHang, Sach, YeuThich, LichSuXem, BanHang, LichSu.
//     Mục 3: nâng phiên bản CSDL.
//     Mục 4: docSach() đọc một dòng bảng Sach thành đối tượng Sach (mọi Dao dùng chung).
//   Dữ liệu mẫu (tài khoản admin, 24 cuốn sách, lượt bán...) nằm ở file DuLieuMau.java của Linh.
//
// LUỒNG CHẠY
//   Dao nào cũng lấy CSDL bằng DatabaseHelper.lay(context).
//   Lần đầu cài app: Android thấy chưa có CSDL -> gọi onCreate() -> tạo 7 bảng -> DuLieuMau.tao(db).
//   Khi tăng PHIEN_BAN (ví dụ thêm cột): Android gọi onUpgrade() ở máy đã cài bản cũ.
// =====================================================================================================
public class DatabaseHelper extends SQLiteOpenHelper {
    // ==================== 1. TÊN, PHIÊN BẢN CSDL VÀ ĐỐI TƯỢNG DÙNG CHUNG ====================

    private static final String TEN_CSDL = "bookie_db.sqlite";
    // Phiên bản 3: đổi tài khoản chủ cửa hàng mặc định thành admin (máy đã cài bản 2 sẽ tự tạo lại dữ liệu)
    // Phiên bản 4: sách mẫu có ảnh bìa thật (máy đã cài bản 3 sẽ tự tạo lại dữ liệu)
    // Phiên bản 5: thêm 12 sách mẫu (tổng 24 cuốn, máy đã cài bản 4 sẽ tự tạo lại dữ liệu)
    // Phiên bản 6: thêm ảnh đại diện + mã khôi phục mật khẩu (NguoiDung), giá nhập (Sach), giá vốn và % giảm mua nhiều (BanHang),
    //             2 bảng mới NhaCungCap và PhieuNhap (máy đã cài bản 5 sẽ tự tạo lại dữ liệu)
    // Phiên bản 7: thêm cột mo_ta (giới thiệu sách) ở Sach, dùng cho Chi tiết sách (máy đã cài bản 6 sẽ tự tạo lại dữ liệu)
    // Phiên bản 8: thêm 3 bảng GioHang, DonGiu, ChiTietDonGiu (giỏ hàng và đơn giữ sách của khách)
    // Phiên bản 9: mỗi sách gắn với đúng 1 nhà cung cấp (cột Sach.nha_cung_cap_id)
    // Phiên bản 10: dữ liệu mẫu bán hàng, nhập hàng, lịch sử rải trong 30 ngày (máy cũ tự tạo lại dữ liệu)
    private static final int PHIEN_BAN = 10;

    // Dùng chung một đối tượng cho cả app để mọi Dao chạy trên cùng một kết nối
    // (cần cho giao dịch Bán sách: lưu BanHang, trừ kho và ghi lịch sử cùng lúc).
    private static DatabaseHelper banDuyNhat;

    public static synchronized DatabaseHelper lay(Context context) {
        if (banDuyNhat == null) banDuyNhat = new DatabaseHelper(context.getApplicationContext());
        return banDuyNhat;
    }

    // Giữ context để DuLieuMau chép ảnh bìa mẫu (thư mục assets) vào bộ nhớ riêng của app
    private final Context context;

    private DatabaseHelper(Context context) {
        super(context, TEN_CSDL, null, PHIEN_BAN);
        this.context = context;
    }

    // ==================== 2. TẠO BẢNG (CHẠY 1 LẦN KHI CÀI APP) ====================

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true); // bật khóa ngoại
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE NguoiDung (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "ho_ten TEXT NOT NULL, " +
                "email TEXT NOT NULL, " +
                "ten_dang_nhap TEXT NOT NULL UNIQUE, " +
                "mat_khau_bam TEXT NOT NULL, " +
                "muoi TEXT NOT NULL, " +
                "vai_tro TEXT NOT NULL CHECK (vai_tro IN ('CHU','KHACH')), " +
                "ngay_tao TEXT NOT NULL, " +
                "anh_dai_dien TEXT, " +                 // đường dẫn ảnh đại diện trong bộ nhớ riêng của app
                "ma_khoi_phuc_bam TEXT, " +             // quên mật khẩu: chỉ lưu BẢN BĂM của mã 6 số, không lưu mã thật
                "ma_khoi_phuc_muoi TEXT, " +
                "ma_het_han INTEGER)");                 // thời điểm mã hết hạn (mili giây)

        db.execSQL("CREATE TABLE CuaHang (" +
                "id INTEGER PRIMARY KEY, " +
                "ten TEXT NOT NULL, " +
                "dia_chi TEXT, " +
                "so_dien_thoai TEXT, " +
                "email TEXT)");

        db.execSQL("CREATE TABLE Sach (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "ten_sach TEXT NOT NULL, " +
                "tac_gia TEXT NOT NULL, " +
                "sdt_tac_gia TEXT, " +
                "the_loai TEXT, " +
                "ngay_nhap TEXT NOT NULL, " +
                "gia_tien REAL NOT NULL DEFAULT 0 CHECK (gia_tien >= 0), " +
                "gia_nhap REAL NOT NULL DEFAULT 0 CHECK (gia_nhap >= 0), " +   // giá vốn mỗi cuốn, để tính lãi lỗ
                "mo_ta TEXT DEFAULT '', " +   // giới thiệu sách (giao diện mới), hiện ở Chi tiết sách
                "nha_cung_cap_id INTEGER REFERENCES NhaCungCap(id) ON DELETE SET NULL, " +   // 1 sách = 1 nhà cung cấp
                "trang_thai TEXT, " +
                "luot_quan_tam INTEGER NOT NULL DEFAULT 0, " +
                "avatar_path TEXT, " +
                "so_luong_ton INTEGER NOT NULL DEFAULT 0 CHECK (so_luong_ton >= 0), " +
                "phan_tram_giam INTEGER NOT NULL DEFAULT 0 CHECK (phan_tram_giam BETWEEN 0 AND 90))");

        db.execSQL("CREATE TABLE YeuThich (" +
                "nguoi_dung_id INTEGER NOT NULL REFERENCES NguoiDung(id) ON DELETE CASCADE, " +
                "sach_id INTEGER NOT NULL REFERENCES Sach(id) ON DELETE CASCADE, " +
                "ngay_them TEXT NOT NULL, " +
                "PRIMARY KEY (nguoi_dung_id, sach_id))");

        db.execSQL("CREATE TABLE LichSuXem (" +
                "nguoi_dung_id INTEGER NOT NULL REFERENCES NguoiDung(id) ON DELETE CASCADE, " +
                "sach_id INTEGER NOT NULL REFERENCES Sach(id) ON DELETE CASCADE, " +
                "thoi_gian TEXT NOT NULL, " +
                "PRIMARY KEY (nguoi_dung_id, sach_id))");

        // Lưu luôn tên sách lúc bán để báo cáo vẫn đúng khi sách bị xóa
        db.execSQL("CREATE TABLE BanHang (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "sach_id INTEGER REFERENCES Sach(id) ON DELETE SET NULL, " +
                "ten_sach TEXT NOT NULL, " +
                "nguoi_dung_id INTEGER REFERENCES NguoiDung(id) ON DELETE SET NULL, " +
                "so_luong INTEGER NOT NULL CHECK (so_luong > 0), " +
                "don_gia REAL NOT NULL CHECK (don_gia >= 0), " +
                "thanh_tien REAL NOT NULL, " +
                "ngay_ban TEXT NOT NULL, " +
                "gia_von REAL NOT NULL DEFAULT 0, " +          // giá nhập của 1 cuốn lúc bán (lãi = thành tiền - giá vốn x số lượng)
                "giam_mua_nhieu INTEGER NOT NULL DEFAULT 0)");  // % giảm thêm vì mua nhiều (đã tính vào đơn giá)

        db.execSQL("CREATE TABLE LichSu (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "nguoi_dung_id INTEGER REFERENCES NguoiDung(id) ON DELETE SET NULL, " +
                "hanh_dong TEXT NOT NULL, " +
                "chi_tiet TEXT NOT NULL, " +
                "thoi_gian TEXT NOT NULL)");

        // Nhà cung cấp: nhà bán buôn hoặc bán lẻ mà cửa hàng nhập sách về
        db.execSQL("CREATE TABLE NhaCungCap (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "ten TEXT NOT NULL, " +
                "loai TEXT NOT NULL CHECK (loai IN ('Bán buôn','Bán lẻ')), " +
                "so_dien_thoai TEXT, " +
                "dia_chi TEXT)");
        // Phiếu nhập: mỗi lần nhập 1 đầu sách từ 1 nhà cung cấp. Lưu luôn tên để sách/nhà cung cấp bị xóa vẫn còn lịch sử.
        db.execSQL("CREATE TABLE PhieuNhap (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "nha_cung_cap_id INTEGER REFERENCES NhaCungCap(id) ON DELETE SET NULL, " +
                "ten_nha_cung_cap TEXT NOT NULL, " +
                "sach_id INTEGER REFERENCES Sach(id) ON DELETE SET NULL, " +
                "ten_sach TEXT NOT NULL, " +
                "nguoi_dung_id INTEGER REFERENCES NguoiDung(id) ON DELETE SET NULL, " +
                "so_luong INTEGER NOT NULL CHECK (so_luong > 0), " +
                "gia_nhap REAL NOT NULL CHECK (gia_nhap >= 0), " +
                "thanh_tien REAL NOT NULL, " +
                "ngay_nhap TEXT NOT NULL)");

        // Giỏ hàng của khách: mỗi dòng là 1 cuốn sách khách đã bấm "Thêm vào giỏ hàng"
        db.execSQL("CREATE TABLE GioHang (" +
                "nguoi_dung_id INTEGER NOT NULL REFERENCES NguoiDung(id) ON DELETE CASCADE, " +
                "sach_id INTEGER NOT NULL REFERENCES Sach(id) ON DELETE CASCADE, " +
                "so_luong INTEGER NOT NULL DEFAULT 1 CHECK (so_luong > 0), " +
                "PRIMARY KEY (nguoi_dung_id, sach_id))");

        // Đơn giữ sách: khách đặt từ giỏ hàng, hẹn đến lấy trong 1 / 3 / 7 ngày.
        // trang_thai: DANG_GIU -> DA_BAN (chủ bán tại quầy) hoặc DA_HUY (quá hạn lấy / khách hoặc chủ hủy)
        db.execSQL("CREATE TABLE DonGiu (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "nguoi_dung_id INTEGER REFERENCES NguoiDung(id) ON DELETE SET NULL, " +
                "ho_ten TEXT NOT NULL, " +
                "so_dien_thoai TEXT NOT NULL, " +
                "email TEXT, " +
                "ghi_chu TEXT, " +
                "ngay_dat TEXT NOT NULL, " +
                "han_lay TEXT NOT NULL, " +                    // yyyy-MM-dd HH:mm:ss, quá giờ này thì tự hủy
                "so_ngay_hen INTEGER NOT NULL, " +
                "tong_tien REAL NOT NULL, " +
                "giam_mua_nhieu INTEGER NOT NULL DEFAULT 0, " +
                "trang_thai TEXT NOT NULL DEFAULT 'DANG_GIU' CHECK (trang_thai IN ('DANG_GIU','DA_BAN','DA_HUY')), " +
                "ly_do_huy TEXT, " +
                "da_bao_khach INTEGER NOT NULL DEFAULT 0)");  // 1 = đã báo khách đơn bị hủy

        db.execSQL("CREATE TABLE ChiTietDonGiu (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "don_id INTEGER NOT NULL REFERENCES DonGiu(id) ON DELETE CASCADE, " +
                "sach_id INTEGER REFERENCES Sach(id) ON DELETE SET NULL, " +
                "ten_sach TEXT NOT NULL, " +
                "so_luong INTEGER NOT NULL CHECK (so_luong > 0), " +
                "don_gia REAL NOT NULL)");
        DuLieuMau.tao(context, db);   // thêm sẵn tài khoản admin, sách mẫu... (file DuLieuMau của Linh)
    }

    // ==================== 3. NÂNG PHIÊN BẢN CSDL ====================

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Cách đơn giản: xóa hết bảng rồi tạo lại (mất dữ liệu cũ). Nếu cần giữ dữ liệu thì dùng ALTER TABLE ... ADD COLUMN.
        for (String bang : new String[]{"ChiTietDonGiu", "DonGiu", "GioHang", "PhieuNhap", "NhaCungCap", "LichSu", "BanHang", "LichSuXem", "YeuThich", "Sach", "CuaHang", "NguoiDung"}) {
            db.execSQL("DROP TABLE IF EXISTS " + bang);
        }
        onCreate(db);
    }

    // ==================== 4. ĐỌC MỘT DÒNG SÁCH TỪ CURSOR ====================
    // Đọc một dòng Sach từ Cursor theo tên cột (mọi Dao dùng chung hàm này)
    public static Sach docSach(Cursor c) {
        Sach s = new Sach();
        s.setId(c.getInt(c.getColumnIndexOrThrow("id")));
        s.setTenSach(c.getString(c.getColumnIndexOrThrow("ten_sach")));
        s.setTacGia(c.getString(c.getColumnIndexOrThrow("tac_gia")));
        s.setSdtTacGia(c.getString(c.getColumnIndexOrThrow("sdt_tac_gia")));
        s.setTheLoai(c.getString(c.getColumnIndexOrThrow("the_loai")));
        s.setNgayNhap(c.getString(c.getColumnIndexOrThrow("ngay_nhap")));
        s.setGiaTien(c.getDouble(c.getColumnIndexOrThrow("gia_tien")));
        s.setGiaNhap(c.getDouble(c.getColumnIndexOrThrow("gia_nhap")));
        String moTa = c.getString(c.getColumnIndexOrThrow("mo_ta"));
        s.setMoTa(moTa == null ? "" : moTa);
        int iNcc = c.getColumnIndex("nha_cung_cap_id");
        s.setNhaCungCapId(iNcc < 0 || c.isNull(iNcc) ? 0 : c.getInt(iNcc));
        s.setTrangThai(c.getString(c.getColumnIndexOrThrow("trang_thai")));
        s.setLuotQuanTam(c.getInt(c.getColumnIndexOrThrow("luot_quan_tam")));
        s.setAvatarPath(c.getString(c.getColumnIndexOrThrow("avatar_path")));
        s.setSoLuongTon(c.getInt(c.getColumnIndexOrThrow("so_luong_ton")));
        s.setPhanTramGiam(c.getInt(c.getColumnIndexOrThrow("phan_tram_giam")));
        return s;
    }

}
