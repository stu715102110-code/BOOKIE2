package com.example.bookie.quanly;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.bookie.R;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.LuoiKhongCuon;
import com.example.bookie.chung.ManHinhCoBan;
import com.example.bookie.chung.NhomTheLoai;
import com.example.bookie.chung.ThoiGian;
import com.example.bookie.chung.model.CuaHang;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.CuaHangActivity;
import com.example.bookie.hethong.HeThongDao;
import com.example.bookie.hethong.KhuyenMaiActivity;
import com.example.bookie.hethong.GiaHelper;
import com.example.bookie.khachhang.ChiTietSachActivity;
import com.example.bookie.khachhang.EmailKhuyenMaiActivity;
import com.example.bookie.sach.CsvHelper;
import com.example.bookie.sach.FormSachActivity;
import com.example.bookie.sach.SachAdapter;
import com.example.bookie.sach.SachDao;
import com.example.bookie.taikhoan.DangNhapActivity;
import com.example.bookie.taikhoan.DoiMatKhauActivity;
import com.example.bookie.taikhoan.HuongDanActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #9 [FR-12] Bảng điều khiển chủ cửa hàng và Options Menu
// CHỨC NĂNG MỚI TRONG FILE: Lâm · Issue #49 (menu Nhập hàng, Hướng dẫn)
// Layout: res/layout/ql_bang_dieu_khien.xml · Menu 3 chấm: res/menu/menu_bang_dieu_khien.xml
//
// MÀN HÌNH NÀY LÀM GÌ?
//   Trang chủ của chủ cửa hàng (giao diện mới của nhóm, file bookie_admin_simulator). Từ trên xuống:
//     - Ô tìm kiếm: gõ không dấu vẫn tìm được ("dac nhan" ra "Đắc nhân tâm").
//     - Thẻ "Tình hình nhanh": Hôm nay (doanh thu, số cuốn bán), Tổng tồn (số cuốn, số đầu sách), Cần nhập (sắp hết, đã hết).
//     - 4 nút nhanh: Bán sách, Nhập hàng, Khuyến mãi, Thêm sách.
//     - 5 tab có kèm số: Tất cả / Mới T12 / Xem nhiều nhất / Đã bán / Sắp hết.
//     - Thanh dưới Trang chủ | Báo cáo | Lịch sử, menu 3 chấm cho các chức năng quản lý.
//
// LUỒNG CHẠY
//   Mở từ: DangNhapActivity khi người đăng nhập là Chủ cửa hàng, hoặc tab "Trang chủ" ở thanh dưới.
//   (1) onCreate (chạy 1 lần): gắn thanh tiêu đề + thanh dưới (ThanhDuoiChu), ô tìm kiếm (TextWatcher), thẻ Tình hình nhanh, 4 nút nhanh, 5 tab.
//       Đăng nhập bằng mật khẩu mặc định 123456 -> nhacDoiMatKhau() hiện hộp thoại nhắc đổi mật khẩu.
//   (2) onResume (chạy mỗi lần quay lại, ví dụ sau khi thêm, sửa, bán sách): taiDauTrang() + veNoiDung() đọc lại SQLite,
//       nên không phải tự làm mới.
//   (3) veNoiDung(): đang gõ tìm -> danh sách kết quả (SachAdapter.getFilter()); không tìm -> vẽ theo mục đang chọn:
//       Tất cả / Sách mới = nhóm theo thể loại (NhomTheLoai), Xem nhiều nhất / Đã bán / Sắp hết = danh sách 1 cột.
//   (4) Chạm một sách -> ChiTietSachActivity (gửi EXTRA_SACH_ID). Nhấn giữ -> Context Menu: Xem / Sửa / Bán / Xóa.
//   (5) Menu 3 chấm -> onOptionsItemSelected(): bán sách, nhập hàng, khuyến mãi, email, cửa hàng, CSV, đổi mật khẩu,
//       hướng dẫn sử dụng, giới thiệu, đăng xuất.
//   (6) Xuất / Nhập CSV: mở trình chọn file của Android (startActivityForResult) -> onActivityResult() -> CsvHelper ghi / đọc file.
//
// GỌI SANG FILE CỦA NGƯỜI KHÁC (không sửa các file đó, chỉ gọi hàm)
//   SachDao, SachAdapter, FormSachActivity, CsvHelper (Linh) · BanHangDao, BanSachActivity, DoiMatKhauActivity (Ly)
//   BaoCaoDao, KhuyenMaiActivity, CuaHangActivity, HeThongDao (Duyên) · ChiTietSachActivity, EmailKhuyenMaiActivity (Hiền)
// =====================================================================================================
public class BangDieuKhienActivity extends ManHinhCoBan {
    // 5 tab (số 0 - 4 trùng thứ tự tab trên giao diện). Tab "Mới tháng này" thay cho banner cũ (giao diện mới của nhóm)
    private static final int TAB_TAT_CA = 0, MUC_SACH_MOI = 1, TAB_XEM_NHIEU = 2, TAB_DA_BAN = 3, TAB_SAP_HET = 4;

    private SachDao sachDao;
    private BaoCaoDao baoCaoDao;              // đếm sách mới, tổng tồn, số sách hết hàng (của Duyên)
    private BanHangDao banHangDao;            // số cuốn đã bán của từng sách cho tab "Đã bán" (của Ly)
    private LinearLayout lnNoiDung;           // chỗ trống để vẽ sách vào
    private TextView txtDemSach;
    private final TextView[] tab = new TextView[5];
    private int tabHienTai = TAB_TAT_CA;
    private String tuKhoa = "";
    private int lanVe = 0;                    // đếm số lần vẽ, để kết quả tìm kiếm cũ không vẽ đè lên lần mới
    private Sach sachNguCanh;                 // sách đang được nhấn giữ (Context Menu)

    // ==================== 1. KHỞI TẠO MÀN HÌNH ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ql_bang_dieu_khien);
        datThanhTieuDe("Bookie", false);
        datBieuTuong(R.drawable.logo_bookie, false);   // logo app thay cho emoji
        ThanhDuoiChu.gan(this, ThanhDuoiChu.TRANG_CHU);
        sachDao = new SachDao(this);
        baoCaoDao = new BaoCaoDao(this);
        banHangDao = new BanHangDao(this);
        lnNoiDung = findViewById(R.id.lnNoiDung);
        txtDemSach = findViewById(R.id.txtDemSach);

        // (1) Ô tìm kiếm trên đầu trang: gõ đến đâu lọc đến đó
        EditText edtTim = findViewById(R.id.edtTimKiem);
        View xoaTim = findViewById(R.id.btnXoaTim);
        edtTim.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                tuKhoa = s.toString().trim();
                xoaTim.setVisibility(tuKhoa.isEmpty() ? View.GONE : View.VISIBLE);
                veNoiDung();
            }
        });
        xoaTim.setOnClickListener(v -> edtTim.setText(""));

        // 5 tab: chạm tab nào thì vẽ lại nội dung của tab đó
        int[] idTab = {R.id.tabTatCa, R.id.tabSachMoi, R.id.tabXemNhieu, R.id.tabDaBan, R.id.tabSapHet};
        for (int i = 0; i < idTab.length; i++) {
            final int t = i;
            tab[i] = findViewById(idTab[i]);
            tab[i].setOnClickListener(v -> chonTab(t));
        }
        // Thẻ "Tình hình nhanh": Hôm nay / Tổng tồn mở Báo cáo, Cần nhập chuyển sang tab Sắp hết
        findViewById(R.id.oHomNay).setOnClickListener(v -> startActivity(new Intent(this, BaoCaoActivity.class)));
        findViewById(R.id.oTongTon).setOnClickListener(v -> startActivity(new Intent(this, BaoCaoActivity.class)));
        findViewById(R.id.oCanNhap).setOnClickListener(v -> { chonTab(TAB_SAP_HET); cuonToiNoiDung(); });
        // 4 nút nhanh (thay cho nút + nổi và bớt phải mở menu 3 chấm)
        findViewById(R.id.nutBanSach).setOnClickListener(v -> startActivity(new Intent(this, BanSachActivity.class)));
        findViewById(R.id.nutNhapHang).setOnClickListener(v -> startActivity(new Intent(this, NhapHangActivity.class)));
        findViewById(R.id.nutKhuyenMai).setOnClickListener(v -> startActivity(new Intent(this, KhuyenMaiActivity.class)));
        findViewById(R.id.nutThemSach).setOnClickListener(v -> startActivity(new Intent(this, FormSachActivity.class)));
        findViewById(R.id.nutGiuDon).setOnClickListener(v -> startActivity(new Intent(this, GiuDonActivity.class)));

        // Vừa đăng nhập bằng mật khẩu mặc định (DangNhapActivity gửi kèm cờ này) -> nhắc đổi mật khẩu.
        // savedInstanceState == null: chỉ nhắc lần đầu mở, không nhắc lại khi xoay màn hình.
        if (savedInstanceState == null && getIntent().getBooleanExtra(HangSo.EXTRA_NHAC_DOI_MAT_KHAU, false)) {
            nhacDoiMatKhau();
        }
    }

    // Tài khoản admin / 123456 được cấp sẵn cho mọi cửa hàng, nên phải nhắc chủ cửa hàng đổi sang mật khẩu riêng
    private void nhacDoiMatKhau() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Đổi mật khẩu mặc định")
                .setMessage("Bạn đang dùng mật khẩu được cấp sẵn (123456). Hãy đổi sang mật khẩu của riêng bạn "
                        + "để người khác không đăng nhập được vào cửa hàng.\n\nCó thể đổi sau ở menu 3 chấm > Đổi mật khẩu.")
                .setPositiveButton("Đổi ngay", (d, w) -> startActivity(new Intent(this, DoiMatKhauActivity.class)))
                .setNegativeButton("Để sau", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // (2) Quay lại màn hình này là đọc lại số liệu và danh sách mới nhất
        taiDauTrang();
        veNoiDung();
    }

    // ==================== 2. ĐẦU TRANG: TÊN CỬA HÀNG, BANNER, CẢNH BÁO ====================

    private void taiDauTrang() {
        // Giữ đơn: tự hủy đơn quá hạn lấy, rồi hiện số đơn khách đang chờ lấy trên nút
        com.example.bookie.khachhang.GioHangDao gioDao = new com.example.bookie.khachhang.GioHangDao(this);
        gioDao.huyQuaHan();
        int dangGiu = gioDao.demDangGiu();
        ((TextView) findViewById(R.id.txtGiuDon)).setText(dangGiu > 0 ? "Giữ đơn (" + dangGiu + ")" : "Giữ đơn");
        // Tên cửa hàng lấy từ màn hình Thiết lập cửa hàng (#26)
        CuaHang ch = new HeThongDao(this).layThongTinCuaHang();
        if (getSupportActionBar() != null) getSupportActionBar().setTitle(ch.ten);

        // Thẻ "Tình hình nhanh"
        String homNay = ThoiGian.homNay();
        ((TextView) findViewById(R.id.txtDoanhThuHomNay)).setText(GiaHelper.dinhDang(baoCaoDao.doanhThuHomNay()));
        ((TextView) findViewById(R.id.txtCuonHomNay)).setText(baoCaoDao.soCuonBanTrongKhoang(homNay, homNay) + " cuốn");
        List<Sach> tatCa = sachDao.layTatCa();
        ((TextView) findViewById(R.id.txtTongTon)).setText(String.valueOf(baoCaoDao.tongSoCuonTon()));
        ((TextView) findViewById(R.id.txtSoDauSach)).setText(tatCa.size() + " đầu sách");
        int soSapHet = sachDao.laySachSapHet().size(), soHet = baoCaoDao.demHetHang();
        TextView canNhap = findViewById(R.id.txtCanNhap);
        canNhap.setText(String.valueOf(soSapHet));
        canNhap.setTextColor(ContextCompat.getColor(this, soHet > 0 ? R.color.do_dam : soSapHet > 0 ? R.color.cam : R.color.xanh));
        ((TextView) findViewById(R.id.txtDaHet)).setText(soHet > 0 ? soHet + " đã hết" : soSapHet > 0 ? "Sắp hết" : "Ổn định");

        // Tab có kèm số lượng, ví dụ "Tất cả (21)"
        int thang = Calendar.getInstance().get(Calendar.MONTH) + 1;
        String dauThang = ThoiGian.dauThang();
        int soMoi = 0;
        for (Sach s : tatCa) if (s.getNgayNhap() != null && s.getNgayNhap().compareTo(dauThang) >= 0) soMoi++;
        tab[TAB_TAT_CA].setText("Tất cả (" + tatCa.size() + ")");
        tab[MUC_SACH_MOI].setText("Mới T" + thang + " (" + soMoi + ")");
        tab[TAB_DA_BAN].setText("Đã bán (" + banHangDao.soCuonDaBanTheoSach().size() + ")");
        tab[TAB_SAP_HET].setText("Sắp hết (" + soSapHet + ")");
    }

    // ==================== 3. TAB VÀ NỘI DUNG CHÍNH ====================

    private void chonTab(int t) {
        tabHienTai = t;
        veNoiDung();
    }

    // Cuộn trang (ScrollView svNoiDung) xuống hàng tab, ngay trên danh sách sách
    private void cuonToiNoiDung() {
        ScrollView sv = findViewById(R.id.svNoiDung);
        View hangTab = findViewById(R.id.hangTab);
        sv.post(() -> sv.smoothScrollTo(0, hangTab.getTop()));
    }

    // (3) Vẽ lại phần nội dung theo từ khóa và tab đang chọn
    private void veNoiDung() {
        lanVe++;
        // Tô màu tab: đang chọn thì đỏ đô và in đậm, giống bản anh trợ giảng
        for (int i = 0; i < tab.length; i++) {
            boolean chon = i == tabHienTai && tuKhoa.isEmpty();
            tab[i].setTextColor(ContextCompat.getColor(this, chon ? R.color.mau_chinh : R.color.chu_phu));
            tab[i].setTypeface(null, chon ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
        lnNoiDung.removeAllViews();
        // Mục "Sách mới" không có tab riêng: tô đỏ đậm dòng tiêu đề để người dùng biết đang xem sách mới
        boolean xemSachMoi = tabHienTai == MUC_SACH_MOI && tuKhoa.isEmpty();
        txtDemSach.setTextColor(ContextCompat.getColor(this, xemSachMoi ? R.color.mau_chinh : R.color.chu_phu));
        txtDemSach.setTypeface(null, xemSachMoi ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);

        // Đang gõ tìm: tìm trên toàn bộ kho, không theo tab
        if (!tuKhoa.isEmpty()) {
            veKetQuaTim();
            return;
        }

        List<Sach> ds;
        if (tabHienTai == TAB_TAT_CA) {
            // Toàn bộ kho, chia theo thể loại. Sách mới thêm đứng đầu mỗi thể loại (layTatCa xếp id giảm dần)
            ds = sachDao.layTatCa();
            txtDemSach.setText(ds.size() + " đầu sách, chia theo thể loại");
            for (GridView luoi : NhomTheLoai.ve(this, lnNoiDung, ds, this::moChiTiet)) registerForContextMenu(luoi);
        } else if (tabHienTai == MUC_SACH_MOI) {
            // Tab "Mới T12": chỉ lấy sách có ngày nhập từ ngày 1 của tháng này (ngày lưu dạng yyyy-MM-dd nên so chuỗi được)
            String dauThang = ThoiGian.dauThang();
            ds = new ArrayList<>();
            for (Sach s : sachDao.layTatCa()) if (s.getNgayNhap() != null && s.getNgayNhap().compareTo(dauThang) >= 0) ds.add(s);
            txtDemSach.setText("Sách mới tháng " + (Calendar.getInstance().get(Calendar.MONTH) + 1) + ": " + ds.size()
        + " đầu sách");
            for (GridView luoi : NhomTheLoai.ve(this, lnNoiDung, ds, this::moChiTiet)) registerForContextMenu(luoi);
        } else if (tabHienTai == TAB_XEM_NHIEU) {
            ds = sachDao.layXemNhieu();
            txtDemSach.setText("Xếp theo số lượt mở Chi tiết sách");
            veDanhSach(ds, SachAdapter.XEM_NHIEU, null);
        } else if (tabHienTai == TAB_DA_BAN) {
            // Chỉ lấy sách đã bán ít nhất 1 cuốn, bán nhiều nhất ở trên
            Map<Integer, Integer> daBan = banHangDao.soCuonDaBanTheoSach();
            ds = new ArrayList<>();
            for (Sach s : sachDao.layTatCa()) if (daBan.containsKey(s.getId())) ds.add(s);
            ds.sort((a, b) -> daBan.get(b.getId()) - daBan.get(a.getId()));
            txtDemSach.setText(ds.size() + " đầu sách đã bán, bán nhiều nhất ở trên");
            veDanhSach(ds, SachAdapter.DA_BAN, daBan);
        } else {
            ds = sachDao.laySachSapHet();
            txtDemSach.setText(ds.size() + " sách tồn từ " + HangSo.NGUONG_SAP_HET + " cuốn trở xuống");
            veDanhSach(ds, SachAdapter.KHO, null);
        }
        if (ds.isEmpty()) themChuTrong("Chưa có sách nào trong mục này");
    }

    // Tìm kiếm bằng getFilter() của SachAdapter (slide Tuần 3): gõ không dấu vẫn tìm được
    private void veKetQuaTim() {
        final int lanNay = lanVe;
        SachAdapter adapter = veDanhSach(sachDao.layTatCa(), SachAdapter.KHO, null);
        adapter.getFilter().filter(tuKhoa, soKetQua -> {
            if (lanNay != lanVe) return;     // người dùng đã gõ tiếp, bỏ kết quả cũ
            txtDemSach.setText("Kết quả cho \"" + tuKhoa + "\": " + soKetQua + " sách");
            if (soKetQua == 0) themChuTrong("Không tìm thấy sách khớp \"" + tuKhoa + "\"");
        });
    }

    // Danh sách 1 cột (LuoiKhongCuon + SachAdapter) đặt được bên trong ScrollView
    private SachAdapter veDanhSach(List<Sach> ds, int cheDo, Map<Integer, Integer> daBan) {
        LuoiKhongCuon luoi = LuoiKhongCuon.tao(this, 1);
        SachAdapter adapter = new SachAdapter(this, ds, cheDo);
        if (daBan != null) adapter.datSoDaBan(daBan);
        luoi.setAdapter(adapter);
        luoi.setOnItemClickListener((p, v, vt, id) -> moChiTiet(adapter.getItem(vt)));
        registerForContextMenu(luoi);
        // Mỗi dòng sach_item.xml đã tự cách lề 16dp, nên kéo danh sách ra sát 2 mép
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        int lech = Math.round(16 * getResources().getDisplayMetrics().density);
        lp.setMargins(-lech, 0, -lech, 0);
        lnNoiDung.addView(luoi, lp);
        return adapter;
    }

    private void themChuTrong(String noiDung) {
        TextView trong = (TextView) getLayoutInflater().inflate(R.layout.chu_trong, lnNoiDung, false);
        trong.setText(noiDung);
        lnNoiDung.addView(trong);
    }

    // (4) Mở Chi tiết sách, gửi id sách qua Intent
    private void moChiTiet(Sach s) {
        startActivity(new Intent(this, ChiTietSachActivity.class).putExtra(HangSo.EXTRA_SACH_ID, s.getId()));
    }

    // ==================== 4. MENU 3 CHẤM (OPTIONS MENU) ====================

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_bang_dieu_khien, menu);
        return true;
    }

    // (5) Chọn một mục trong menu 3 chấm
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.mnBanSach) startActivity(new Intent(this, BanSachActivity.class));
        else if (id == R.id.mnNhapHang) startActivity(new Intent(this, NhapHangActivity.class));
        else if (id == R.id.mnHuongDan) startActivity(new Intent(this, HuongDanActivity.class));
        else if (id == R.id.mnKhuyenMai) startActivity(new Intent(this, KhuyenMaiActivity.class));
        else if (id == R.id.mnEmail) startActivity(new Intent(this, EmailKhuyenMaiActivity.class));
        else if (id == R.id.mnCuaHang) startActivity(new Intent(this, CuaHangActivity.class));
        else if (id == R.id.mnNhapCsv) nhapCsv();
        else if (id == R.id.mnXuatCsv) xuatCsv();
        else if (id == R.id.mnDoiMatKhau) startActivity(new Intent(this, DoiMatKhauActivity.class));
        else if (id == R.id.mnGioiThieu) hienGioiThieu();
        else if (id == R.id.mnDangXuat) {
            new MaterialAlertDialogBuilder(this).setTitle("Đăng xuất?")
                    .setPositiveButton("Đăng xuất", (d, w) -> DangNhapActivity.dangXuat(this))
                    .setNegativeButton("Hủy", null).show();
        } else return super.onOptionsItemSelected(item);
        return true;
    }

    // Hộp thoại Giới thiệu (lấy theo bản anh trợ giảng): thông tin cửa hàng ở màn hình Thiết lập cửa hàng
    private void hienGioiThieu() {
        CuaHang ch = new HeThongDao(this).layThongTinCuaHang();
        new MaterialAlertDialogBuilder(this)
                .setTitle("Giới thiệu " + ch.ten)
                .setMessage("Ứng dụng quản lý và bán sách " + ch.ten + "\n\n"
                        + "📞 Hotline: " + ch.soDienThoai + "\n"
                        + "📍 Địa chỉ: " + ch.diaChi + "\n"
                        + "✉ Email: " + ch.email + "\n\n"
                        + "BOOKIE - đồ án môn Phần mềm trên thiết bị di động")
                .setPositiveButton("Đóng", null)
                .show();
    }

    // ==================== 5. XUẤT / NHẬP CSV QUA TRÌNH CHỌN FILE ====================
    // Lấy theo bản anh trợ giảng: người dùng tự chọn nơi lưu (ví dụ thư mục Download) và file cần nhập.
    // Code đọc, ghi CSV nằm ở sach/CsvHelper (Linh); lỗi nhập trùng sửa ở #15.

    // CSV là file bảng tính dạng chữ (mỗi dòng một sách, các cột cách nhau dấu phẩy), Excel mở được.
    // Trước khi mở trình chọn file (giao diện của Android, chữ tiếng Anh) thì giải thích bằng tiếng Việt.
    private void xuatCsv() {
        new MaterialAlertDialogBuilder(this).setTitle("Xuất danh sách sách ra file")
                .setMessage("Lưu toàn bộ " + sachDao.layTatCa().size() + " sách ra file (mở được bằng Excel) "
                        + "để sao lưu hoặc gửi cho người khác. Tên file có kèm ngày giờ xuất để dễ phân biệt.\n\n"
                        + "Bước tiếp theo: Android mở màn hình chọn nơi lưu, chọn thư mục (ví dụ Downloads) rồi bấm SAVE / Lưu.")
                .setPositiveButton("Chọn nơi lưu", (d, w) -> moChonNoiLuu(CsvHelper.tenFileXuat(), HangSo.REQ_XUAT_CSV))
                .setNegativeButton("Hủy", null).show();
    }

    // Mở màn hình "lưu file" của Android với tên file gợi ý sẵn
    private void moChonNoiLuu(String tenFile, int maYeuCau) {
        Intent it = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        it.setType("text/csv");
        it.putExtra(Intent.EXTRA_TITLE, tenFile);
        startActivityForResult(it, maYeuCau);
    }

    // Hộp giải thích có 3 nút: Chọn file (nhập) / Lấy file mẫu (chưa có file thì lấy mẫu từ app) / Hủy
    private void nhapCsv() {
        new MaterialAlertDialogBuilder(this).setTitle("Nhập nhiều sách từ file")
                .setMessage("Thêm nhiều sách cùng lúc từ file .csv thay vì nhập tay từng cuốn. "
                        + "Sách đã có (trùng tên và tác giả) sẽ được bỏ qua.\n\n"
                        + "Chưa có file? Bấm \"Lấy file mẫu\": app lưu file mẫu vào máy và gửi sang máy tính "
                        + "(Gmail, Zalo, Drive) để thêm sách bằng Excel. Sửa xong lưu kiểu CSV UTF-8, "
                        + "chép lại vào điện thoại rồi nhập.\n\n"
                        + "Bước tiếp theo: Android mở màn hình chọn file, bấm vào file .csv cần nhập.")
                .setPositiveButton("Chọn file", (d, w) -> {
                    Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    it.addCategory(Intent.CATEGORY_OPENABLE);
                    it.setType("*/*");
                    it.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"text/csv", "text/comma-separated-values", "text/plain",
                            "application/vnd.ms-excel", "application/octet-stream"});
                    startActivityForResult(it, HangSo.REQ_NHAP_CSV);
                })
                .setNeutralButton("Lấy file mẫu", (d, w) -> moChonNoiLuu(CsvHelper.TEN_FILE_MAU, HangSo.REQ_TAO_MAU_CSV))
                .setNegativeButton("Hủy", null).show();
    }

    // Xóa file CSV đã nhập khỏi máy cho gọn thư mục Download (trình chọn file cho phép app xóa file người dùng vừa chọn)
    private void xoaFile(Uri uri) {
        try {
            if (DocumentsContract.deleteDocument(getContentResolver(), uri)) thongBao("Đã xóa file khỏi máy");
            else thongBao("Không xóa được file này");
        } catch (Exception e) {
            thongBao("Không xóa được file này");
        }
    }

    // Gửi file vừa xuất qua Gmail, Zalo, Drive... để mở trên máy tính (máy ảo không có app nào mở được file .csv)
    private void guiFileCsv(Uri uri) {
        Intent it = new Intent(Intent.ACTION_SEND);
        it.setType("text/csv");
        it.putExtra(Intent.EXTRA_STREAM, uri);
        it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(it, "Gửi file CSV qua"));
    }

    // (6) Người dùng chọn xong file -> Android gọi lại hàm này, kèm địa chỉ file (Uri)
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;   // bấm Hủy
        Uri uri = data.getData();
        try {
            if (requestCode == HangSo.REQ_XUAT_CSV) {
                int soSach = CsvHelper.xuat(this, uri, sachDao.layTatCa());
                new MaterialAlertDialogBuilder(this).setTitle("Đã xuất " + soSach + " sách")
                        .setMessage("File đã lưu ở thư mục bạn vừa chọn.\n\n"
                                + "Điện thoại thường không mở được file .csv. Bấm \"Gửi file đi\" để gửi qua Gmail, Zalo hoặc Drive, "
                                + "rồi mở bằng Excel trên máy tính (đọc đúng tiếng Việt).")
                        .setPositiveButton("Gửi file đi", (d, w) -> guiFileCsv(uri))
                        .setNegativeButton("Đóng", null).show();
            } else if (requestCode == HangSo.REQ_TAO_MAU_CSV) {
                CsvHelper.taoFileMau(this, uri);
                new MaterialAlertDialogBuilder(this).setTitle("Đã tạo file mẫu")
                        .setMessage("File " + CsvHelper.TEN_FILE_MAU + " có sẵn dòng tiêu đề và 2 sách ví dụ.\n\n"
                                + "Cách dùng:\n"
                                + "1. Bấm \"Gửi sang máy tính\" (qua Gmail, Zalo hoặc Drive), mở bằng Excel.\n"
                                + "2. Thêm mỗi sách một dòng; cột Ngày nhập để trống là lấy ngày hôm nay.\n"
                                + "3. Lưu: File > Save As > CSV UTF-8 (Comma delimited).\n"
                                + "4. Chép file về điện thoại (tải từ Gmail / Zalo / Drive) rồi vào Nhập sách từ file.")
                        .setPositiveButton("Gửi sang máy tính", (d, w) -> guiFileCsv(uri))
                        .setNegativeButton("Đóng", null).show();
            } else if (requestCode == HangSo.REQ_NHAP_CSV) {
                hienKetQuaNhap(CsvHelper.nhap(this, uri), uri);
                // onResume chạy ngay sau hàm này nên trang chủ tự vẽ lại
            }
        } catch (Exception e) {
            thongBao("Lỗi CSV: " + e.getMessage());
        }
    }

    // (7) Hộp kết quả nhập: nói rõ từng trường hợp (thêm được / sách đã có / dòng lỗi ở đâu) thay vì một con số "bỏ qua" chung
    //     Nút "Xóa file khỏi máy": nhập xong thì file không cần nữa, xóa luôn cho thư mục Download gọn
    private void hienKetQuaNhap(CsvHelper.KetQuaNhap kq, Uri uri) {
        String tieuDe;
        StringBuilder nd = new StringBuilder();
        if (kq.them > 0) {
            tieuDe = "Đã thêm " + kq.them + " sách mới";
            nd.append("Vừa thêm: ").append(TextUtils.join(", ", kq.tenDaThem));
            if (kq.them > kq.tenDaThem.size()) nd.append(" và ").append(kq.them - kq.tenDaThem.size()).append(" cuốn khác");
            nd.append(".");
            if (kq.trung > 0) nd.append("\n\n").append(kq.trung).append(" sách đã có sẵn trong kho (trùng tên và tác giả) nên không thêm lại.");
        } else if (kq.trung > 0 && kq.loi == 0) {
            tieuDe = "Sách trong file đã có sẵn";
            nd.append("Cả ").append(kq.trung).append(" sách trong file đều đã có trong kho (trùng tên và tác giả), ")
              .append("nên app không thêm lại để kho không bị trùng.\n\n")
              .append("Muốn nhập sách mới: mở file bằng Excel, thêm dòng cho sách mới rồi nhập lại.");
        } else if (kq.loi > 0) {
            tieuDe = "Chưa nhập được sách nào";
            if (kq.trung > 0) nd.append(kq.trung).append(" sách đã có sẵn trong kho nên không thêm lại.");
        } else {
            tieuDe = "File không có sách nào";
            nd.append("File trống hoặc chỉ có dòng tiêu đề.");
        }
        if (kq.loi > 0) {
            if (nd.length() > 0) nd.append("\n\n");
            List<Integer> vd = kq.dongLoi.subList(0, Math.min(5, kq.dongLoi.size()));
            nd.append(kq.loi).append(" dòng chưa đúng mẫu nên chưa nhập (dòng ").append(TextUtils.join(", ", vd))
              .append(kq.dongLoi.size() > vd.size() ? "…" : "").append(").\n")
              .append("Mỗi dòng cần đủ 9 cột theo thứ tự như dòng tiêu đề; giá, số lượng và % giảm phải là số.");
        }
        new MaterialAlertDialogBuilder(this).setTitle(tieuDe).setMessage(nd.toString())
                .setPositiveButton("OK", null)
                .setNeutralButton("Xóa file khỏi máy", (d, w) -> xoaFile(uri))
                .show();
    }

    // ==================== 6. CONTEXT MENU (NHẤN GIỮ MỘT SÁCH) ====================

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        // v là lưới vừa được nhấn giữ, position là vị trí ô sách trong lưới đó
        AdapterView.AdapterContextMenuInfo info = (AdapterView.AdapterContextMenuInfo) menuInfo;
        Object o = ((AdapterView<?>) v).getItemAtPosition(info.position);
        if (!(o instanceof Sach)) return;
        sachNguCanh = (Sach) o;
        getMenuInflater().inflate(R.menu.menu_ngu_canh_sach, menu);
        menu.setHeaderTitle(sachNguCanh.getTenSach());
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        Sach s = sachNguCanh;
        if (s == null) return super.onContextItemSelected(item);
        int id = item.getItemId();
        if (id == R.id.nkXem) moChiTiet(s);
        else if (id == R.id.nkSua) startActivity(new Intent(this, FormSachActivity.class).putExtra(HangSo.EXTRA_SACH_ID, s.getId()));
        else if (id == R.id.nkBan) startActivity(new Intent(this, BanSachActivity.class).putExtra(HangSo.EXTRA_SACH_ID, s.getId()));
        else if (id == R.id.nkXoa) {
            new MaterialAlertDialogBuilder(this).setTitle("Xóa sách?")
                    .setMessage("Xóa \"" + s.getTenSach() + "\" khỏi kho. Không thể hoàn tác.")
                    .setPositiveButton("Xóa", (d, w) -> {
                        sachDao.xoa(s);
                        thongBao("Đã xóa sách");
                        taiDauTrang();
                        veNoiDung();
                    })
                    .setNegativeButton("Hủy", null).show();
        } else return super.onContextItemSelected(item);
        return true;
    }
}
