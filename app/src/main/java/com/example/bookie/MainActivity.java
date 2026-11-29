package com.example.bookie;

import android.Manifest;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    // Khai báo các biến điều khiển giao diện
    private EditText etTenSach, etTacGia, etSdtTacGia, etGiaTien, etNgayNhap, etTimKiem;
    private Spinner spTheLoai, spTrangThai;
    private ImageView imgAvatar;
    private Button btnChupAnh, btnGoiTacGia, btnThem, btnSua, btnXoa, btnLamMoi;
    private Button btnLichSu, btnBaoCao, btnExport, btnImport, btnTimKiem;
    private ListView lvSach;

    // Khai báo đối tượng quản lý CSDL, danh sách sách và Adapter
    private DatabaseHelper dbHelper;
    private ArrayList<Sach> listSach;
    private SachAdapter sachAdapter;

    // Biến lưu cuốn sách đang được người dùng bấm chọn trên ListView (null nếu chưa chọn)
    private Sach sachDangChon = null;
    // Biến lưu đường dẫn file ảnh avatar vừa chụp
    private String duongDanAnhHienTai = "";
    // Hằng số mã yêu cầu chụp ảnh dùng cho startActivityForResult
    private static final int REQUEST_CODE_CAMERA = 100;

    // Mảng dữ liệu cố định cho 2 Spinner (Combobox)
    private String[] mangTheLoai = {"Công nghệ thông tin", "Văn học", "Kinh tế", "Kỹ năng sống", "Thiếu nhi"};
    private String[] mangTrangThai = {"Còn hàng", "Đã bán"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Nạp giao diện từ file activity_main.xml lên màn hình
        setContentView(R.layout.activity_main);

        // Khởi tạo đối tượng DatabaseHelper để kết nối SQLite
        dbHelper = new DatabaseHelper(this);

        // Ánh xạ toàn bộ View từ XML sang biến Java
        anhXaView();
        // Thiết lập dữ liệu cho 2 Spinner và ngày mặc định hôm nay
        caiDatSpinnerVaNgay();
        // Tải danh sách sách từ SQLite lên ListView
        taiLaiDanhSach();
        // Gán sự kiện bấm nút cho tất cả các chức năng
        xuLySuKien();
    }

    // Hàm ánh xạ từng thành phần giao diện theo đúng id đã đặt trong XML
    private void anhXaView() {
        etTenSach = findViewById(R.id.etTenSach);
        etTacGia = findViewById(R.id.etTacGia);
        etSdtTacGia = findViewById(R.id.etSdtTacGia);
        etGiaTien = findViewById(R.id.etGiaTien);
        etNgayNhap = findViewById(R.id.etNgayNhap);
        etTimKiem = findViewById(R.id.etTimKiem);

        spTheLoai = findViewById(R.id.spTheLoai);
        spTrangThai = findViewById(R.id.spTrangThai);
        imgAvatar = findViewById(R.id.imgAvatar);

        btnChupAnh = findViewById(R.id.btnChupAnh);
        btnGoiTacGia = findViewById(R.id.btnGoiTacGia);
        btnThem = findViewById(R.id.btnThem);
        btnSua = findViewById(R.id.btnSua);
        btnXoa = findViewById(R.id.btnXoa);
        btnLamMoi = findViewById(R.id.btnLamMoi);

        btnLichSu = findViewById(R.id.btnLichSu);
        btnBaoCao = findViewById(R.id.btnBaoCao);
        btnExport = findViewById(R.id.btnExport);
        btnImport = findViewById(R.id.btnImport);
        btnTimKiem = findViewById(R.id.btnTimKiem);

        lvSach = findViewById(R.id.lvSach);
    }

    // Hàm đổ dữ liệu vào 2 Spinner và đặt ngày nhập mặc định là ngày hiện tại
    private void caiDatSpinnerVaNgay() {
        // Dùng ArrayAdapter có sẵn của Android để nạp mảng chuỗi vào Spinner Thể loại
        ArrayAdapter<String> adapterLoai = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, mangTheLoai);
        adapterLoai.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTheLoai.setAdapter(adapterLoai);

        // Nạp mảng trạng thái vào Spinner Trạng thái
        ArrayAdapter<String> adapterTrangThai = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, mangTrangThai);
        adapterTrangThai.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTrangThai.setAdapter(adapterTrangThai);

        // Lấy ngày hôm nay định dạng yyyy-MM-dd điền sẵn vào ô Ngày nhập
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        etNgayNhap.setText(sdf.format(new Date()));
    }

    // Hàm đọc lại toàn bộ dữ liệu từ SQLite và cập nhật lên ListView
    private void taiLaiDanhSach() {
        listSach = dbHelper.layTatCaSach();
        sachAdapter = new SachAdapter(this, listSach);
        lvSach.setAdapter(sachAdapter);
    }

    // Hàm gán sự kiện xử lý cho toàn bộ nút bấm và danh sách
    private void xuLySuKien() {
        // 1. Sự kiện bấm vào ô Ngày nhập -> Mở hộp thoại lịch DatePickerDialog
        etNgayNhap.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar cal = Calendar.getInstance();
                int nam = cal.get(Calendar.YEAR);
                int thang = cal.get(Calendar.MONTH);
                int ngay = cal.get(Calendar.DAY_OF_MONTH);

                // Tạo DatePickerDialog để người dùng chọn ngày trực quan, tránh nhập sai định dạng
                DatePickerDialog dialog = new DatePickerDialog(MainActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        // Cộng thêm 1 vào month vì trong Java tháng bắt đầu từ 0 (tháng 1 là 0)
                        String ngayChon = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                        etNgayNhap.setText(ngayChon);
                    }
                }, nam, thang, ngay);
                dialog.show();
            }
        });

        // 2. Sự kiện bấm nút Chụp Avatar -> Kiểm tra quyền và mở Camera hệ thống
        btnChupAnh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Kiểm tra xem người dùng đã cấp quyền CAMERA chưa để tránh ứng dụng bị lỗi trên Android mới
                if (ContextCompat.checkSelfPermission(MainActivity.this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(MainActivity.this, new String[]{Manifest.permission.CAMERA}, REQUEST_CODE_CAMERA);
                } else {
                    // Dùng Intent ngầm định ACTION_IMAGE_CAPTURE để gọi ứng dụng Camera của máy
                    Intent intentCamera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                    startActivityForResult(intentCamera, REQUEST_CODE_CAMERA);
                }
            }
        });

        // 3. Sự kiện bấm nút Gọi tác giả -> Mở trình quay số điện thoại
        btnGoiTacGia.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String sdt = etSdtTacGia.getText().toString().trim();
                if (sdt.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Chưa có số điện thoại tác giả!", Toast.LENGTH_SHORT).show();
                    return;
                }
                // Dùng ACTION_DIAL kèm Uri "tel:" để chuyển số sang trình gọi điện an toàn mà không bị lỗi thiếu quyền
                Intent intentCall = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + sdt));
                startActivity(intentCall);
            }
        });

        // 4. Sự kiện bấm nút THÊM SÁCH
        btnThem.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String ten = etTenSach.getText().toString().trim();
                String tacGia = etTacGia.getText().toString().trim();
                // Kiểm tra dữ liệu bắt buộc trước khi lưu để đảm bảo tính toàn vẹn dữ liệu
                if (ten.isEmpty() || tacGia.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Vui lòng nhập đủ Tên sách và Tác giả!", Toast.LENGTH_SHORT).show();
                    return;
                }

                String sdt = etSdtTacGia.getText().toString().trim();
                String ngay = etNgayNhap.getText().toString().trim();
                String giaStr = etGiaTien.getText().toString().trim();
                double gia = giaStr.isEmpty() ? 0 : Double.parseDouble(giaStr);
                String theLoai = spTheLoai.getSelectedItem().toString();
                String trangThai = spTrangThai.getSelectedItem().toString();

                // Đóng gói thông tin thành đối tượng Sach mới
                Sach sachMoi = new Sach(0, ten, tacGia, sdt, theLoai, ngay, gia, trangThai, 0, duongDanAnhHienTai);
                long kq = dbHelper.themSach(sachMoi);
                if (kq != -1) {
                    Toast.makeText(MainActivity.this, "Thêm sách thành công!", Toast.LENGTH_SHORT).show();
                    lamMoiForm();
                    taiLaiDanhSach();
                }
            }
        });

        // 5. Sự kiện bấm vào 1 dòng sách trên ListView -> Đổ dữ liệu lên form để xem/sửa và tăng lượt quan tâm
        lvSach.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                sachDangChon = listSach.get(position);
                // Tăng lượt quan tâm của cuốn sách lên 1 trong SQLite
                dbHelper.tangLuotQuanTam(sachDangChon.getId());
                sachDangChon.setLuotQuanTam(sachDangChon.getLuotQuanTam() + 1);
                sachAdapter.notifyDataSetChanged();

                // Đổ dữ liệu cuốn sách đang chọn lên các ô nhập liệu
                etTenSach.setText(sachDangChon.getTenSach());
                etTacGia.setText(sachDangChon.getTacGia());
                etSdtTacGia.setText(sachDangChon.getSdtTacGia());
                etGiaTien.setText(String.valueOf((long) sachDangChon.getGiaTien()));
                etNgayNhap.setText(sachDangChon.getNgayNhap());
                duongDanAnhHienTai = sachDangChon.getAvatarPath();

                // Chọn đúng vị trí Thể loại trên Spinner
                for (int i = 0; i < mangTheLoai.length; i++) {
                    if (mangTheLoai[i].equals(sachDangChon.getTheLoai())) {
                        spTheLoai.setSelection(i);
                        break;
                    }
                }
                // Chọn đúng vị trí Trạng thái trên Spinner
                for (int i = 0; i < mangTrangThai.length; i++) {
                    if (mangTrangThai[i].equals(sachDangChon.getTrangThai())) {
                        spTrangThai.setSelection(i);
                        break;
                    }
                }
                // Hiển thị ảnh avatar nếu có
                if (duongDanAnhHienTai != null && !duongDanAnhHienTai.isEmpty()) {
                    File f = new File(duongDanAnhHienTai);
                    if (f.exists()) {
                        imgAvatar.setImageBitmap(BitmapFactory.decodeFile(f.getAbsolutePath()));
                    }
                } else {
                    imgAvatar.setImageResource(android.R.drawable.ic_menu_camera);
                }
            }
        });

        // 6. Sự kiện bấm nút SỬA SÁCH
        btnSua.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (sachDangChon == null) {
                    Toast.makeText(MainActivity.this, "Hãy bấm chọn 1 cuốn sách trong danh sách để sửa!", Toast.LENGTH_SHORT).show();
                    return;
                }
                sachDangChon.setTenSach(etTenSach.getText().toString().trim());
                sachDangChon.setTacGia(etTacGia.getText().toString().trim());
                sachDangChon.setSdtTacGia(etSdtTacGia.getText().toString().trim());
                String giaStr = etGiaTien.getText().toString().trim();
                sachDangChon.setGiaTien(giaStr.isEmpty() ? 0 : Double.parseDouble(giaStr));
                sachDangChon.setNgayNhap(etNgayNhap.getText().toString().trim());
                sachDangChon.setTheLoai(spTheLoai.getSelectedItem().toString());
                sachDangChon.setTrangThai(spTrangThai.getSelectedItem().toString());
                sachDangChon.setAvatarPath(duongDanAnhHienTai);

                dbHelper.suaSach(sachDangChon);
                Toast.makeText(MainActivity.this, "Đã cập nhật thông tin sách!", Toast.LENGTH_SHORT).show();
                lamMoiForm();
                taiLaiDanhSach();
            }
        });

        // 7. Sự kiện bấm nút XOÁ SÁCH -> Hiện hộp thoại AlertDialog xác nhận trước khi xoá
        btnXoa.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (sachDangChon == null) {
                    Toast.makeText(MainActivity.this, "Hãy chọn 1 cuốn sách cần xoá!", Toast.LENGTH_SHORT).show();
                    return;
                }
                // Dùng AlertDialog hỏi xác nhận để tránh người dùng bấm nhầm làm mất dữ liệu
                AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);
                builder.setTitle("Xác nhận xoá");
                builder.setMessage("Bạn có chắc muốn xoá sách '" + sachDangChon.getTenSach() + "' không?");
                builder.setPositiveButton("Xoá", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dbHelper.xoaSach(sachDangChon);
                        Toast.makeText(MainActivity.this, "Đã xoá sách!", Toast.LENGTH_SHORT).show();
                        lamMoiForm();
                        taiLaiDanhSach();
                    }
                });
                builder.setNegativeButton("Huỷ", null);
                builder.show();
            }
        });

        // 8. Sự kiện bấm nút LÀM MỚI
        btnLamMoi.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                lamMoiForm();
                taiLaiDanhSach();
            }
        });

        // 9. Sự kiện bấm nút TÌM KIẾM
        btnTimKiem.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String tuKhoa = etTimKiem.getText().toString().trim();
                listSach = dbHelper.timKiemSach(tuKhoa);
                sachAdapter = new SachAdapter(MainActivity.this, listSach);
                lvSach.setAdapter(sachAdapter);
            }
        });

        // 10. Chuyển sang màn hình Lịch sử hệ thống
        btnLichSu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
                startActivity(intent);
            }
        });

        // 11. Chuyển sang màn hình Thống kê báo cáo
        btnBaoCao.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, ReportActivity.class);
                startActivity(intent);
            }
        });

        // 12. Xuất dữ liệu ra file CSV (Export)
        btnExport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                xuatDuLieuCSV();
            }
        });

        // 13. Nhập dữ liệu từ file CSV (Import)
        btnImport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                nhapDuLieuCSV();
            }
        });
    }

    // Hàm nhận kết quả ảnh chụp trả về từ Camera
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_CAMERA && resultCode == RESULT_OK && data != null) {
            // Lấy tấm ảnh thu nhỏ (Bitmap) từ dữ liệu trả về của Camera
            Bitmap bitmap = (Bitmap) data.getExtras().get("data");
            if (bitmap != null) {
                imgAvatar.setImageBitmap(bitmap);
                // Lưu tấm ảnh thành file .png vào thư mục riêng của ứng dụng (getFilesDir)
                try {
                    String tenFile = "avatar_" + System.currentTimeMillis() + ".png";
                    File fileAnh = new File(getFilesDir(), tenFile);
                    FileOutputStream fos = new FileOutputStream(fileAnh);
                    // Nén ảnh định dạng PNG chất lượng 100% ghi xuống file
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
                    fos.close();
                    // Lưu lại đường dẫn tuyệt đối của file ảnh để ghi vào SQLite
                    duongDanAnhHienTai = fileAnh.getAbsolutePath();
                    Toast.makeText(this, "Đã lưu ảnh avatar!", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Lỗi lưu ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    // Hàm xuất toàn bộ danh sách sách ra file CSV chuẩn UTF-8
    private void xuatDuLieuCSV() {
        try {
            // Lưu file tại getExternalFilesDir(null) để hoạt động ổn định trên mọi đời Android mà không lỗi quyền
            File fileCSV = new File(getExternalFilesDir(null), "danh_sach_sach.csv");
            FileOutputStream fos = new FileOutputStream(fileCSV);
            // Ghi 3 byte BOM UTF-8 để khi mở file CSV bằng Microsoft Excel không bị lỗi font tiếng Việt
            fos.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            OutputStreamWriter writer = new OutputStreamWriter(fos, StandardCharsets.UTF_8);

            // Ghi dòng tiêu đề cột
            writer.write("TenSach,TacGia,SdtTacGia,TheLoai,NgayNhap,GiaTien,TrangThai,LuotQuanTam\n");
            // Duyệt từng cuốn sách ghi thành từng dòng cách nhau bởi dấu phẩy
            for (Sach s : listSach) {
                String dong = s.getTenSach() + "," + s.getTacGia() + "," + s.getSdtTacGia() + "," +
                        s.getTheLoai() + "," + s.getNgayNhap() + "," + s.getGiaTien() + "," +
                        s.getTrangThai() + "," + s.getLuotQuanTam() + "\n";
                writer.write(dong);
            }
            writer.close();
            fos.close();

            dbHelper.ghiLichSu("EXPORT DỮ LIỆU", "Xuất " + listSach.size() + " sách ra file danh_sach_sach.csv");
            Toast.makeText(this, "Đã xuất file tại: " + fileCSV.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Lỗi Export: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // Hàm đọc dữ liệu từ file danh_sach_sach.csv nạp vào SQLite
    private void nhapDuLieuCSV() {
        try {
            File fileCSV = new File(getExternalFilesDir(null), "danh_sach_sach.csv");
            if (!fileCSV.exists()) {
                Toast.makeText(this, "Chưa có file danh_sach_sach.csv! Hãy bấm Export trước.", Toast.LENGTH_SHORT).show();
                return;
            }
            FileInputStream fis = new FileInputStream(fileCSV);
            BufferedReader reader = new BufferedReader(new InputStreamReader(fis, StandardCharsets.UTF_8));
            // Bỏ qua dòng đầu tiên vì là dòng tiêu đề cột
            reader.readLine();

            String line;
            int dem = 0;
            // Đọc từng dòng trong file cho đến hết (line == null)
            while ((line = reader.readLine()) != null) {
                // Tách các cột bằng dấu phẩy
                String[] cot = line.split(",");
                if (cot.length >= 8) {
                    Sach s = new Sach(0, cot[0], cot[1], cot[2], cot[3], cot[4],
                            Double.parseDouble(cot[5]), cot[6], Integer.parseInt(cot[7]), "");
                    dbHelper.themSach(s);
                    dem++;
                }
            }
            reader.close();
            fis.close();

            dbHelper.ghiLichSu("IMPORT DỮ LIỆU", "Đã nhập " + dem + " cuốn sách từ file CSV");
            taiLaiDanhSach();
            Toast.makeText(this, "Import thành công " + dem + " cuốn sách!", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Lỗi Import: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // Hàm xóa trắng các ô nhập liệu để chuẩn bị thêm sách mới
    private void lamMoiForm() {
        sachDangChon = null;
        duongDanAnhHienTai = "";
        etTenSach.setText("");
        etTacGia.setText("");
        etSdtTacGia.setText("");
        etGiaTien.setText("");
        etTimKiem.setText("");
        imgAvatar.setImageResource(android.R.drawable.ic_menu_camera);
        caiDatSpinnerVaNgay();
    }
}