package com.example.bookie.sach;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.net.Uri;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.bookie.R;
import com.example.bookie.chung.BiaSach;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.ThoiGian;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.GiaHelper;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.util.Arrays;
import java.util.Calendar;

// =====================================================================================================
// PHỤ TRÁCH: Linh · Issue #14 [FR-04] Form Thêm/Sửa/Xóa sách theo Figma
// CHỨC NĂNG MỚI TRONG FILE: Duyên · Issue #41 (ô giá nhập, ô giới thiệu sách, mỗi sách gắn 1 nhà cung cấp, khóa ô tồn khi sửa, lịch sử nhập của sách)
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Form Thêm / Sửa / Xóa sách. Ảnh bìa: #16 (Linh). Số lượng tồn: #17 (Linh).
//   Mở không kèm EXTRA_SACH_ID là thêm mới; kèm id là sửa (hiện thêm nút Xóa).
//
// LUỒNG CHẠY
//   Mở từ: nút + ở BangDieuKhienActivity (Thêm); Context Menu "Sửa" hoặc nút "Sửa" ở ChiTietSachActivity (Sửa).
//   (1) onCreate: có EXTRA_SACH_ID -> dao.layTheoId() đổ dữ liệu vào form, hiện nút Xóa;
//       không có -> form trống, ngày nhập là hôm nay.
//   (2) Chạm ô ngày nhập -> chonNgay(): DatePickerDialog, không cho chọn ngày tương lai (BR-03).
//   (3) Ảnh bìa:
//       Chụp ảnh -> có quyền CAMERA thì moCamera(); chưa có thì xin quyền -> onRequestPermissionsResult() -> moCamera()
//       -> takePictureLauncher mở máy ảnh -> chụp xong chạy callback ở đầu class: AnhHelper lưu ảnh -> capNhatBia().
//       Chọn từ thư viện -> Intent ACTION_GET_CONTENT -> onActivityResult() -> AnhHelper.luuAnhTuUri() -> capNhatBia().
//   (4) Gõ giá gốc hoặc % giảm -> capNhatGiaThucTe() hiện ngay "Giá bán thực tế" (lấy theo bản anh trợ giảng).
//       Bấm "Lưu sách" / "Lưu thay đổi" (thanh cố định ở đáy, luôn nằm trên bàn phím) -> luu(): kiểm tra từng ô -> dao.them() hoặc dao.sua() (Dao tự ghi lịch sử) -> finish().
//   (5) Bấm "Xóa" -> hỏi lại -> dao.xoa() -> finish().
//   Đóng form thì màn hình trước chạy lại onResume() nên danh sách ở đó tự cập nhật.
// =====================================================================================================
public class FormSachActivity extends ManHinhCoBan {
    private SachDao dao;
    private Sach dangSua;          // null nếu đang thêm mới
    private String anhMoi;         // đường dẫn ảnh vừa chụp/chọn, null nếu chưa đổi ảnh
    private String ngayNhap;       // yyyy-MM-dd

    private TextInputLayout oTen, oTacGia, oSdt, oNgay, oGia, oTon, oGiam, oGiaNhap;
    private EditText edtTen, edtTacGia, edtSdt, edtNgay, edtGia, edtTon, edtGiam, edtGiaNhap, edtMoTa;
    private TextView txtGiaThucTe;
    private Spinner spnTheLoai, spnTrangThai, spnNhaCungCap;
    private java.util.List<com.example.bookie.chung.model.NhaCungCap> dsNhaCungCap;   // cho lần nhập đầu khi Thêm sách

    // ==================== 1. CHỤP ẢNH BÌA BẰNG MÁY ẢNH (CALLBACK NHẬN KẾT QUẢ) ====================
    // #16 Chụp ảnh theo slide Chương 5: tạo file ảnh tạm -> lấy Uri qua FileProvider -> takePictureLauncher mở máy ảnh.
    // Máy ảnh ghi ảnh đủ nét vào file đó; chụp xong (thanhCong = true) thì thu nhỏ và lưu làm ảnh bìa.
    private File fileChupTam;
    private Uri uriChupTam;
    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), thanhCong -> {
                try {
                    if (thanhCong) {
                        anhMoi = AnhHelper.luuAnhTuUri(this, uriChupTam);
                        capNhatBia();
                    }
                } catch (Exception e) {
                    thongBao("Không lưu được ảnh: " + e.getMessage());
                } finally {
                    if (fileChupTam != null) fileChupTam.delete(); // xóa file tạm
                }
            });

    // ==================== 2. KHỞI TẠO: ĐỔ DỮ LIỆU VÀO FORM, GẮN SỰ KIỆN ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.sach_form);
        dao = new SachDao(this);
        // (1) Có id sách gửi kèm là Sửa, không có là Thêm
        int id = getIntent().getIntExtra(HangSo.EXTRA_SACH_ID, -1);
        if (id > 0) dangSua = dao.layTheoId(id);
        datThanhTieuDe(dangSua == null ? "Thêm sách" : "Sửa sách", true);

        oTen = findViewById(R.id.oTenSach);
        oTacGia = findViewById(R.id.oTacGia);
        oSdt = findViewById(R.id.oSdtTacGia);
        oNgay = findViewById(R.id.oNgayNhap);
        oGia = findViewById(R.id.oGiaTien);
        oTon = findViewById(R.id.oSoLuongTon);
        edtTen = findViewById(R.id.edtTenSach);
        edtTacGia = findViewById(R.id.edtTacGia);
        edtSdt = findViewById(R.id.edtSdtTacGia);
        edtNgay = findViewById(R.id.edtNgayNhap);
        edtGia = findViewById(R.id.edtGiaTien);
        edtTon = findViewById(R.id.edtSoLuongTon);
        oGiam = findViewById(R.id.oGiamGia);
        edtGiam = findViewById(R.id.edtGiamGia);
        oGiaNhap = findViewById(R.id.oGiaNhap);
        edtGiaNhap = findViewById(R.id.edtGiaNhap);
        edtMoTa = findViewById(R.id.edtMoTa);
        txtGiaThucTe = findViewById(R.id.txtGiaThucTe);
        spnTheLoai = findViewById(R.id.spnTheLoai);
        spnTrangThai = findViewById(R.id.spnTrangThai);

        spnTheLoai.setAdapter(taoAdapter(HangSo.THE_LOAI));
        spnTrangThai.setAdapter(taoAdapter(HangSo.TRANG_THAI));
        if (dangSua == null) {   // Thêm sách: bỏ ô Trạng thái, sách mới mặc định Đang bán
            findViewById(R.id.chuTrangThai).setVisibility(View.GONE);
            spnTrangThai.setVisibility(View.GONE);
        }
        // Nhà cung cấp: mỗi sách gắn đúng 1 nhà cung cấp (Thêm và Sửa đều chọn được). Nhập hàng sẽ tự dùng nhà cung cấp này
        spnNhaCungCap = findViewById(R.id.spnNhaCungCap);
        dsNhaCungCap = new com.example.bookie.quanly.NhapHangDao(this).layNhaCungCap();
        String[] tenNcc = new String[dsNhaCungCap.size()];
        for (int i = 0; i < tenNcc.length; i++) tenNcc[i] = dsNhaCungCap.get(i).ten + " · " + dsNhaCungCap.get(i).loai;
        spnNhaCungCap.setAdapter(taoAdapter(tenNcc.length == 0 ? new String[]{"Chưa có nhà cung cấp, thêm ở Nhập hàng"} : tenNcc));

        if (dangSua != null) {
            edtTen.setText(dangSua.getTenSach());
            edtTacGia.setText(dangSua.getTacGia());
            edtSdt.setText(dangSua.getSdtTacGia());
            ngayNhap = dangSua.getNgayNhap();
            edtGia.setText(String.valueOf((long) dangSua.getGiaTien()));
            edtTon.setText(String.valueOf(dangSua.getSoLuongTon()));
            edtGiam.setText(String.valueOf(dangSua.getPhanTramGiam()));
            edtGiaNhap.setText(String.valueOf((long) dangSua.getGiaNhap()));
            edtMoTa.setText(dangSua.getMoTa());
            spnTheLoai.setSelection(Math.max(0, Arrays.asList(HangSo.THE_LOAI).indexOf(dangSua.getTheLoai())));
            spnTrangThai.setSelection(Math.max(0, Arrays.asList(HangSo.TRANG_THAI).indexOf(dangSua.getTrangThai())));
            for (int i = 0; i < dsNhaCungCap.size(); i++) if (dsNhaCungCap.get(i).id == dangSua.getNhaCungCapId()) spnNhaCungCap.setSelection(i);
            findViewById(R.id.btnXoa).setVisibility(View.VISIBLE);
            // Tồn kho không sửa tay: chỉ đổi qua Nhập hàng (cộng) và Bán sách / Bán đơn giữ (trừ), để không lệch với phiếu nhập
            edtTon.setEnabled(false);
            oTon.setHint("Tồn kho");
            oTon.setHelperText("Đổi qua Nhập hàng");
            hienLichSuNhap(dangSua.getId());
            ((TextView) findViewById(R.id.btnLuu)).setText("Lưu thay đổi");   // nói rõ là đang sửa sách có sẵn
        } else {
            ngayNhap = ThoiGian.homNay();
            // Thêm sách: số lượng ban đầu = lần nhập đầu từ 1 nhà cung cấp (ghi phiếu nhập)
            oTon.setHint("Số lượng nhập");
        }
        edtNgay.setText(ThoiGian.hienNgay(ngayNhap));
        edtNgay.setOnClickListener(v -> chonNgay());
        oNgay.setStartIconOnClickListener(v -> chonNgay());

        // Gõ giá gốc hoặc % giảm thì tính lại "Giá bán thực tế" ngay (lấy theo bản anh trợ giảng)
        TextWatcher tinhGia = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { capNhatGiaThucTe(); }
        };
        edtGia.addTextChangedListener(tinhGia);
        edtGiam.addTextChangedListener(tinhGia);
        edtGiaNhap.addTextChangedListener(tinhGia);
        capNhatGiaThucTe();

        edtTen.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { capNhatBia(); }
        });
        capNhatBia();

        // (3) Hai nút ảnh bìa: chụp bằng máy ảnh, hoặc chọn ảnh có sẵn
        findViewById(R.id.btnChupAnh).setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                moCamera();
            } else {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, HangSo.REQ_QUYEN_CAMERA);
            }
        });
        findViewById(R.id.btnChonAnh).setOnClickListener(v -> {
            Intent it = new Intent(Intent.ACTION_GET_CONTENT);
            it.setType("image/*");
            startActivityForResult(Intent.createChooser(it, "Chọn ảnh bìa"), HangSo.REQ_CHON_ANH);
        });
        findViewById(R.id.btnLuu).setOnClickListener(v -> luu());
        findViewById(R.id.btnXoa).setOnClickListener(v -> xoa());
    }

    // ==================== 3. SPINNER, CHỌN NGÀY, CẬP NHẬT BÌA ====================

    private ArrayAdapter<String> taoAdapter(String[] mang) {
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, mang);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return a;
    }

    // (2) Chọn ngày nhập
    private void chonNgay() {
        String[] p = ngayNhap.split("-");
        DatePickerDialog d = new DatePickerDialog(this, (picker, nam, thang, ngay) -> {
            ngayNhap = String.format(java.util.Locale.US, "%04d-%02d-%02d", nam, thang + 1, ngay);
            edtNgay.setText(ThoiGian.hienNgay(ngayNhap));
        }, Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
        d.getDatePicker().setMaxDate(Calendar.getInstance().getTimeInMillis()); // không cho chọn ngày tương lai
        d.show();
    }

    private void capNhatBia() {
        Sach tam = new Sach();
        tam.setId(dangSua == null ? 0 : dangSua.getId());
        String ten = edtTen.getText().toString().trim();
        tam.setTenSach(ten.isEmpty() ? "Tên sách" : ten);
        tam.setAvatarPath(anhMoi != null ? anhMoi : (dangSua == null ? "" : dangSua.getAvatarPath()));
        BiaSach.hien(findViewById(R.id.bia), tam);
    }

    // ==================== 4. ẢNH BÌA: XIN QUYỀN, MỞ MÁY ẢNH, CHỌN TỪ THƯ VIỆN ====================
    // Tạo file ảnh tạm và bật máy ảnh
    private void moCamera() {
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
        if (requestCode != HangSo.REQ_QUYEN_CAMERA) return;
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) moCamera();
        else thongBao("Cần quyền máy ảnh để chụp ảnh bìa");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        try {
            // Ảnh chọn từ thư viện (Intent ngầm định ACTION_GET_CONTENT, slide Tuần 4)
            if (requestCode == HangSo.REQ_CHON_ANH && data.getData() != null) {
                anhMoi = AnhHelper.luuAnhTuUri(this, data.getData());
            }
            capNhatBia();
        } catch (Exception e) {
            thongBao("Không lưu được ảnh: " + e.getMessage());
        }
    }

    // ==================== 5. GIÁ BÁN THỰC TẾ (LẤY THEO BẢN ANH TRỢ GIẢNG) ====================
    // Giá bán = giá gốc trừ % giảm, làm tròn tới 1.000đ (BR-05, GiaHelper của Duyên)
    private void capNhatGiaThucTe() {
        double gia = GiaHelper.docSoTien(edtGia.getText().toString());
        int giam = docPhanTram();
        if (gia <= 0) {
            txtGiaThucTe.setText("Giá bán thực tế: nhập giá gốc trước");
        } else if (giam < 0 || giam > 90) {
            txtGiaThucTe.setText("Giá bán thực tế: % giảm phải từ 0 đến 90");
        } else {
            double giaBan = GiaHelper.giaSauGiam(gia, giam);
            String chu = "Giá bán thực tế: " + GiaHelper.dinhDang(giaBan) + (giam > 0 ? "  (giảm " + giam + "%)" : "");
            // Có giá nhập thì báo luôn lãi (hoặc lỗ) mỗi cuốn, để chủ cửa hàng thấy ngay khi đặt giảm giá quá tay
            double giaNhap = GiaHelper.docSoTien(edtGiaNhap.getText().toString());
            if (giaNhap > 0) {
                double lai = giaBan - giaNhap;
                chu += "\n" + (lai >= 0 ? "Lãi mỗi cuốn: " + GiaHelper.dinhDang(lai) : "Lỗ mỗi cuốn: " + GiaHelper.dinhDang(-lai));
            }
            txtGiaThucTe.setText(chu);
        }
    }

    // Ô % để trống thì coi như 0; gõ sai thì trả -1
    private int docPhanTram() {
        String chu = edtGiam.getText().toString().trim();
        if (chu.isEmpty()) return 0;
        try { return Integer.parseInt(chu); } catch (NumberFormatException e) { return -1; }
    }

    // ==================== 6. LƯU VÀ XÓA SÁCH ====================
    // (4) BR-03: kiểm tra dữ liệu trước khi lưu
    private void luu() {
        for (TextInputLayout o : new TextInputLayout[]{oTen, oTacGia, oSdt, oGia, oTon, oGiam, oGiaNhap}) o.setError(null);
        String ten = edtTen.getText().toString().trim();
        String tacGia = edtTacGia.getText().toString().trim();
        String sdt = edtSdt.getText().toString().trim();
        double gia = GiaHelper.docSoTien(edtGia.getText().toString());
        int ton;
        if (dangSua != null) ton = 0;   // sửa sách: không đọc ô tồn (đã khóa)
        else try { ton = Integer.parseInt(edtTon.getText().toString().trim()); } catch (NumberFormatException e) { ton = -1; }

        boolean ok = true;
        if (ten.isEmpty()) { oTen.setError("Nhập tên sách"); ok = false; }
        if (tacGia.isEmpty()) { oTacGia.setError("Nhập tác giả"); ok = false; }
        if (!sdt.matches("0\\d{9}")) { oSdt.setError("Gồm 10 số, bắt đầu bằng 0"); ok = false; }
        if (gia <= 0) { oGia.setError("Giá phải lớn hơn 0"); ok = false; }
        if (ton < 0) { oTon.setError("Nhập số từ 0 trở lên"); ok = false; }
        if (dsNhaCungCap.isEmpty()) { thongBao("Chưa có nhà cung cấp, hãy thêm ở màn Nhập hàng trước"); ok = false; }
        int giam = docPhanTram();
        if (giam < 0 || giam > 90) { oGiam.setError("Từ 0 đến 90"); ok = false; }
        // Ô giá nhập để trống thì coi như 0 (chưa biết giá vốn)
        String chuGiaNhap = edtGiaNhap.getText().toString().trim();
        double giaNhap = chuGiaNhap.isEmpty() ? 0 : GiaHelper.docSoTien(chuGiaNhap);
        if (giaNhap < 0) { oGiaNhap.setError("Nhập số tiền từ 0 trở lên"); ok = false; }
        boolean doiTen = dangSua == null || !ten.equalsIgnoreCase(dangSua.getTenSach()) || !tacGia.equalsIgnoreCase(dangSua.getTacGia());
        if (ok && doiTen && dao.daCo(ten, tacGia)) { oTen.setError("Sách này của tác giả này đã có trong kho"); ok = false; }
        if (!ok) return;

        Sach s = dangSua != null ? dangSua : new Sach();
        s.setTenSach(ten);
        s.setTacGia(tacGia);
        s.setSdtTacGia(sdt);
        s.setTheLoai(HangSo.THE_LOAI[spnTheLoai.getSelectedItemPosition()]);
        s.setTrangThai(HangSo.TRANG_THAI[spnTrangThai.getSelectedItemPosition()]);
        s.setNgayNhap(ngayNhap);
        s.setGiaTien(gia);
        // Thêm: tồn bắt đầu từ 0, phiếu nhập đầu tiên sẽ cộng vào. Sửa: giữ đúng số tồn hiện tại trong kho
        if (dangSua == null) s.setSoLuongTon(0);
        else { Sach moiNhat = dao.layTheoId(dangSua.getId()); s.setSoLuongTon(moiNhat == null ? dangSua.getSoLuongTon() : moiNhat.getSoLuongTon()); }
        s.setPhanTramGiam(giam);
        s.setGiaNhap(giaNhap);
        s.setMoTa(edtMoTa.getText().toString().trim());
        if (!dsNhaCungCap.isEmpty()) s.setNhaCungCapId(dsNhaCungCap.get(spnNhaCungCap.getSelectedItemPosition()).id);
        if (anhMoi != null) s.setAvatarPath(anhMoi);

        if (dangSua == null) {
            long idMoi = dao.them(s);
            if (idMoi > 0 && ton > 0) {
                String loi = new com.example.bookie.quanly.NhapHangDao(this).nhapHang(
                        dsNhaCungCap.get(spnNhaCungCap.getSelectedItemPosition()), (int) idMoi, ton, giaNhap);
                thongBao(loi == null ? "Đã thêm sách " + ten + ", nhập " + ton + " cuốn" : loi);
            } else thongBao("Đã thêm sách " + ten);
        } else {
            dao.sua(s);
            thongBao("Đã lưu thay đổi");
        }
        finish();
    }

    // Lịch sử nhập của sách đang sửa: nhà cung cấp, số cuốn, giá nhập, ngày (chỉ xem)
    private void hienLichSuNhap(int sachId) {
        java.util.List<String[]> ds = new com.example.bookie.quanly.NhapHangDao(this).layPhieuTheoSach(sachId);
        StringBuilder sb = new StringBuilder();
        int tong = 0;
        for (String[] d : ds) {
            int sl = Integer.parseInt(d[1]);
            tong += sl;
            sb.append("• ").append(d[0]).append(" · ").append(sl).append(" cuốn · ")
                    .append(GiaHelper.dinhDang(Double.parseDouble(d[2]))).append(" · ").append(ThoiGian.hienNgay(d[3].substring(0, 10))).append("\n");
        }
        sb.append(ds.isEmpty() ? "Chưa có phiếu nhập nào (sách mẫu có sẵn từ đầu)." : "Tổng đã nhập: " + tong + " cuốn qua " + ds.size() + " lần");
        ((TextView) findViewById(R.id.txtLichSuNhap)).setText(sb.toString());
        findViewById(R.id.khungLichSuNhap).setVisibility(View.VISIBLE);
    }

    // (5) Xóa sách đang sửa
    private void xoa() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xóa sách?")
                .setMessage("Xóa \"" + dangSua.getTenSach() + "\" khỏi kho. Không thể hoàn tác.")
                .setPositiveButton("Xóa", (d, w) -> {
                    dao.xoa(dangSua);
                    thongBao("Đã xóa sách");
                    finish();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}
