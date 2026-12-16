package com.example.bookie.taikhoan;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import com.example.bookie.R;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.LienHe;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.PhienDangNhap;
import com.example.bookie.chung.model.CuaHang;
import com.example.bookie.hethong.DaXemActivity;
import com.example.bookie.hethong.HeThongDao;
import com.example.bookie.khachhang.ThanhDuoi;
import com.example.bookie.khachhang.YeuThichActivity;
import com.example.bookie.sach.AnhHelper;

// =====================================================================================================
// PHỤ TRÁCH: Ly · Issue #12 [FR-02] Đăng ký, phân quyền và đăng xuất
// CHỨC NĂNG MỚI TRONG FILE: Hiền · Issue #45 (ảnh đại diện, dòng Hướng dẫn)
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Tab Tài khoản của khách: thông tin, đổi mật khẩu (#13), đăng xuất (#12).
//
// LUỒNG CHẠY
//   Mở từ: tab "Tài khoản" ở thanh dưới (ThanhDuoi) hoặc chạm avatar ở TrangChuActivity.
//   (1) onCreate: ThanhDuoi.gan() tô đậm tab Tài khoản; họ tên, email, vai trò đọc từ PhienDangNhap.
//   (2) Các dòng bấm được: "Sách đã xem" -> DaXemActivity, "Yêu thích" -> bấm hộ tab Yêu thích,
//       "Đổi mật khẩu" -> DoiMatKhauActivity.
//   (3) Thông tin cửa hàng lấy từ HeThongDao.layThongTinCuaHang(); nút Gọi / Email mở ứng dụng ngoài (LienHe).
//   (4) "Đăng xuất" -> hỏi lại -> DangNhapActivity.dangXuat(): xóa phiên, đóng hết màn hình, về Đăng nhập.
//   (5) Chạm ảnh đại diện -> hộp chọn: Chụp ảnh (TakePicture + FileProvider, giống ảnh bìa sách Chương 5) / Chọn ảnh có sẵn
//       (ACTION_GET_CONTENT) / Xóa ảnh -> AnhHelper lưu file vào bộ nhớ riêng -> TaiKhoanDao.datAnhDaiDien() -> AnhDaiDien.hien().
//   (6) "Hướng dẫn sử dụng" -> HuongDanActivity.
// =====================================================================================================
public class TaiKhoanActivity extends ManHinhCoBan {

    // Chụp ảnh đại diện: máy ảnh ghi ảnh vào file tạm (Uri lấy qua FileProvider), chụp xong thì thu nhỏ và lưu lại
    private File fileChupTam;
    private Uri uriChupTam;
    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), thanhCong -> {
                try {
                    if (thanhCong) luuAnh(AnhHelper.luuAnhTuUri(this, uriChupTam, "dai_dien_"));
                } catch (Exception e) {
                    thongBao("Không lưu được ảnh: " + e.getMessage());
                } finally {
                    if (fileChupTam != null) fileChupTam.delete();
                }
            });

    // ==================== 1. KHỞI TẠO: THÔNG TIN NGƯỜI DÙNG VÀ CÁC DÒNG CHỨC NĂNG ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tk_tai_khoan);
        ThanhDuoi.gan(this, ThanhDuoi.TAI_KHOAN);

        String hoTen = PhienDangNhap.layHoTen(this);
        AnhDaiDien.hien(this, findViewById(R.id.txtAvatar), findViewById(R.id.imgAvatar));
        findViewById(R.id.khungAvatar).setOnClickListener(v -> chonAnhDaiDien());
        findViewById(R.id.dongHuongDan).setOnClickListener(v -> startActivity(new Intent(this, HuongDanActivity.class)));
        ((TextView) findViewById(R.id.txtHoTen)).setText(hoTen);
        ((TextView) findViewById(R.id.txtEmail)).setText("@" + PhienDangNhap.layTenDangNhap(this) + " · " + PhienDangNhap.layEmail(this));
        ((TextView) findViewById(R.id.txtVaiTro)).setText(PhienDangNhap.laChuCuaHang(this) ? "Chủ cửa hàng" : "Khách hàng");

        findViewById(R.id.dongDaXem).setOnClickListener(v -> startActivity(new Intent(this, DaXemActivity.class)));
        findViewById(R.id.dongYeuThich).setOnClickListener(v -> findViewById(R.id.tabYeuThich).performClick());
        findViewById(R.id.dongDoiMatKhau).setOnClickListener(v -> startActivity(new Intent(this, DoiMatKhauActivity.class)));

        CuaHang ch = new HeThongDao(this).layThongTinCuaHang();
        ((TextView) findViewById(R.id.txtTenCuaHang)).setText(ch.ten);
        ((TextView) findViewById(R.id.txtDiaChi)).setText(ch.diaChi + "\nHotline: " + ch.soDienThoai + "\nEmail: " + ch.email);
        // Liên hệ CSKH: hộp chọn Gọi hotline (ACTION_DIAL) hoặc Gửi email (ACTION_SENDTO) cho cửa hàng
        findViewById(R.id.btnLienHe).setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle("Liên hệ CSKH")
                .setItems(new String[]{"Gọi hotline " + ch.soDienThoai, "Gửi email " + ch.email}, (d, chon) -> {
                    if (chon == 0) LienHe.goi(this, ch.soDienThoai);
                    else LienHe.guiEmail(this, new String[]{ch.email}, null, "Hỏi về sách tại " + ch.ten, "");
                })
                .setNegativeButton("Đóng", null)
                .show());

        findViewById(R.id.btnDangXuat).setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle("Đăng xuất?")
                .setMessage("Bạn sẽ quay về màn hình đăng nhập.")
                .setPositiveButton("Đăng xuất", (d, w) -> DangNhapActivity.dangXuat(this))
                .setNegativeButton("Hủy", null)
                .show());
    }

    // ==================== 2. ẢNH ĐẠI DIỆN: CHỤP, CHỌN, XÓA ====================

    private void chonAnhDaiDien() {
        boolean coAnh = !new TaiKhoanDao(this).layAnhDaiDien(PhienDangNhap.layId(this)).isEmpty();
        String[] muc = coAnh ? new String[]{"Chụp ảnh mới", "Chọn ảnh có sẵn", "Xóa ảnh đại diện"}
                : new String[]{"Chụp ảnh mới", "Chọn ảnh có sẵn"};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Ảnh đại diện")
                .setItems(muc, (d, chon) -> {
                    if (chon == 0) chupAnh();
                    else if (chon == 1) {
                        Intent it = new Intent(Intent.ACTION_GET_CONTENT);
                        it.setType("image/*");
                        startActivityForResult(Intent.createChooser(it, "Chọn ảnh đại diện"), HangSo.REQ_ANH_DAI_DIEN);
                    } else luuAnh(null);
                })
                .setNegativeButton("Đóng", null)
                .show();
    }

    // Xin quyền máy ảnh (lần đầu) rồi mới mở máy ảnh
    private void chupAnh() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, HangSo.REQ_QUYEN_CAMERA_DAI_DIEN);
            return;
        }
        try {
            File thuMuc = new File(getFilesDir(), "anh_chup");
            if (!thuMuc.exists()) thuMuc.mkdirs();
            fileChupTam = new File(thuMuc, "chup_" + System.currentTimeMillis() + ".jpg");
            uriChupTam = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", fileChupTam);
            takePictureLauncher.launch(uriChupTam);
        } catch (ActivityNotFoundException e) {
            thongBao("Máy không có ứng dụng máy ảnh");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != HangSo.REQ_QUYEN_CAMERA_DAI_DIEN) return;
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) chupAnh();
        else thongBao("Cần quyền máy ảnh để chụp ảnh đại diện");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != HangSo.REQ_ANH_DAI_DIEN || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        try {
            luuAnh(AnhHelper.luuAnhTuUri(this, data.getData(), "dai_dien_"));
        } catch (Exception e) {
            thongBao("Không lưu được ảnh: " + e.getMessage());
        }
    }

    // duongDan = null là xóa ảnh. Ảnh cũ (nếu có) bị xóa khỏi bộ nhớ cho đỡ tốn chỗ.
    private void luuAnh(String duongDan) {
        TaiKhoanDao dao = new TaiKhoanDao(this);
        int id = PhienDangNhap.layId(this);
        String cu = dao.layAnhDaiDien(id);
        dao.datAnhDaiDien(id, duongDan);
        if (!cu.isEmpty()) new File(cu).delete();
        new HeThongDao(this).ghiLichSu(HangSo.LS_TAI_KHOAN, duongDan == null ? "đã xóa ảnh đại diện" : "đã đổi ảnh đại diện");
        AnhDaiDien.hien(this, findViewById(R.id.txtAvatar), findViewById(R.id.imgAvatar));
        thongBao(duongDan == null ? "Đã xóa ảnh đại diện" : "Đã cập nhật ảnh đại diện");
    }
}
