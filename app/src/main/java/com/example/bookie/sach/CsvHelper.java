package com.example.bookie.sach;

import android.content.Context;
import android.net.Uri;

import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.ThoiGian;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.HeThongDao;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Linh · Issue #15 Sửa 4 lỗi làm văng app trong code cũ
// CHỨC NĂNG MỚI TRONG FILE: Lâm · Issue #49 (sửa ký tự BOM)
//
// FILE NÀY LÀM GÌ?
//   Có từ app cũ (đề 14), khung chuyển vào gói sach (#3); menu Xuất / Nhập ở #9; nhập không bị trùng (#15).
//   Xuất và nhập danh sách sách bằng file CSV (UTF-8 có BOM để Excel đọc đúng tiếng Việt).
//   Lấy theo bản anh trợ giảng: không ghi cố định vào 1 file nữa mà ghi / đọc qua Uri do trình chọn file của Android trả về,
//   nên người dùng tự chọn được nơi lưu (ví dụ thư mục Download) và file cần nhập.
//
// Ai gọi: BangDieuKhienActivity.onActivityResult(), sau khi chọn "Xuất danh sách CSV" (xuat) hoặc "Nhập sách từ CSV" (nhap).
//
// LUỒNG CHẠY
//   Xuất: mở luồng ghi theo Uri -> ghi 3 byte BOM -> dòng tiêu đề -> mỗi sách một dòng -> ghi lịch sử -> trả về số sách.
//   Nhập: mở luồng đọc theo Uri -> bỏ dòng tiêu đề -> tách từng dòng (hiểu dấu nháy kép) -> bỏ qua sách đã có (#15) -> thêm vào CSDL.
// =====================================================================================================
public final class CsvHelper {
    private CsvHelper() { }

    public static final String TEN_FILE = "danh_sach_sach.csv";
    public static final String TEN_FILE_MAU = "mau_nhap_sach.csv";

    // Tên file xuất kèm ngày giờ (danh_sach_sach_08-12-2026_1126.csv) để không ra hàng loạt file "(1)", "(2)", "(3)"
    public static String tenFileXuat() {
        return "danh_sach_sach_" + new java.text.SimpleDateFormat("dd-MM-yyyy_HHmm", java.util.Locale.US).format(new java.util.Date()) + ".csv";
    }
    // 9 cột. Cột cuối PhanTramGiam mới thêm sau buổi kiểm thử (lỗi L-03: trước đây xuất ra mất khuyến mãi).
    // File cũ chỉ có 8 cột vẫn nhập được: thiếu cột cuối thì coi như không giảm giá.
    private static final String TIEU_DE = "TenSach,TacGia,SdtTacGia,TheLoai,NgayNhap,GiaTien,TrangThai,SoLuongTon,PhanTramGiam";

    // ==================== 1. XUẤT CSV ====================
    // Trả về số sách đã ghi
    public static int xuat(Context context, Uri uri, List<Sach> ds) throws Exception {
        try (OutputStream fos = context.getContentResolver().openOutputStream(uri)) {
            if (fos == null) throw new Exception("Không mở được file để ghi");
            fos.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            OutputStreamWriter w = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
            w.write(TIEU_DE + "\n");
            for (Sach s : ds) {
                w.write(o(s.getTenSach()) + "," + o(s.getTacGia()) + "," + o(s.getSdtTacGia()) + "," + o(s.getTheLoai()) + ","
                        + o(s.getNgayNhap()) + "," + (long) s.getGiaTien() + "," + o(s.getTrangThai()) + "," + s.getSoLuongTon() + "," + s.getPhanTramGiam() + "\n");
            }
            w.flush();
        }
        new HeThongDao(context).ghiLichSu(HangSo.LS_CSV, "đã xuất " + ds.size() + " sách ra file CSV");
        return ds.size();
    }

    // ==================== 1b. TẠO FILE MẪU ====================
    // File mẫu đúng 9 cột + 2 dòng ví dụ. Ngày nhập để trống: lúc nhập app tự lấy ngày hôm nay
    // (tránh lỗi Excel tự đổi dạng ngày khi lưu).
    public static void taoFileMau(Context context, Uri uri) throws Exception {
        try (OutputStream fos = context.getContentResolver().openOutputStream(uri)) {
            if (fos == null) throw new Exception("Không mở được file để ghi");
            fos.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            OutputStreamWriter w = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
            w.write(TIEU_DE + "\n");
            w.write("Chí Phèo,Nam Cao,0911222333,Văn học,,75000,Đang bán,10,0\n");
            w.write("Lược sử thời gian,Stephen Hawking,0911222333,Kỹ năng sống,,145000,Đang bán,5,10\n");
            w.flush();
        }
    }

    // ==================== 2. NHẬP CSV ====================
    // Kết quả nhập, tách riêng từng loại để hộp thông báo nói rõ cho chủ cửa hàng:
    //   them  : số sách thêm mới            tenDaThem : tên vài cuốn vừa thêm (để hiện ví dụ)
    //   trung : số sách đã có trong kho (trùng tên và tác giả) nên không thêm lại
    //   loi   : số dòng sai định dạng        dongLoi   : số thứ tự các dòng lỗi trong file (dòng tiêu đề là dòng 1)
    public static class KetQuaNhap {
        public int them, trung, loi;
        public final List<String> tenDaThem = new ArrayList<>();
        public final List<Integer> dongLoi = new ArrayList<>();
    }

    public static KetQuaNhap nhap(Context context, Uri uri) throws Exception {
        SachDao dao = new SachDao(context);
        KetQuaNhap kq = new KetQuaNhap();
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) throw new Exception("Không mở được file đã chọn");
            BufferedReader r = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            String dong;
            int soDong = 0;
            while ((dong = r.readLine()) != null) {
                soDong++;
                dong = dong.replace("\uFEFF", "").trim();          // bỏ BOM ở đầu file
                if (dong.isEmpty() || dong.startsWith("TenSach")) continue;   // bỏ dòng trống và dòng tiêu đề
                List<String> cot = tach(dong);
                if (cot.size() < 8) { kq.loi++; kq.dongLoi.add(soDong); continue; }
                try {
                    Sach s = new Sach();
                    s.setTenSach(cot.get(0));
                    s.setTacGia(cot.get(1));
                    // Excel coi số điện thoại là số nên làm mất số 0 đầu (0911222333 -> 911222333): thêm lại cho đủ 10 số
                    String sdt = cot.get(2).replaceAll("[^0-9+]", "");
                    if (sdt.matches("[1-9]\\d{8}")) sdt = "0" + sdt;
                    s.setSdtTacGia(sdt);
                    s.setTheLoai(cot.get(3));
                    s.setNgayNhap(cot.get(4).isEmpty() ? ThoiGian.homNay() : cot.get(4));
                    s.setGiaTien(Double.parseDouble(cot.get(5)));
                    s.setTrangThai(cot.get(6));
                    s.setSoLuongTon(Integer.parseInt(cot.get(7)));
                    // Cột 9 (phần trăm giảm) có thể không có ở file cũ. Giữ trong khoảng 0 - 90 theo BR-05.
                    int giam = cot.size() >= 9 && !cot.get(8).isEmpty() ? Integer.parseInt(cot.get(8)) : 0;
                    s.setPhanTramGiam(Math.max(0, Math.min(90, giam)));
                    if (s.getTenSach().isEmpty()) { kq.loi++; kq.dongLoi.add(soDong); continue; }
                    if (dao.daCo(s.getTenSach(), s.getTacGia())) { kq.trung++; continue; }
                    dao.them(s);
                    kq.them++;
                    if (kq.tenDaThem.size() < 5) kq.tenDaThem.add(s.getTenSach());
                } catch (NumberFormatException e) {
                    kq.loi++;                                   // giá, số lượng hoặc % giảm không phải số
                    kq.dongLoi.add(soDong);
                }
            }
        }
        new HeThongDao(context).ghiLichSu(HangSo.LS_CSV, "đã nhập " + kq.them + " sách từ file CSV");
        return kq;
    }

    // ==================== 3. HÀM PHỤ: BỌC VÀ TÁCH Ô CSV ====================
    // Bọc ô trong dấu nháy kép nếu có dấu phẩy hoặc nháy kép
    private static String o(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"")) return "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }

    // Tách một dòng CSV, hiểu được ô có dấu nháy kép
    private static List<String> tach(String dong) {
        List<String> kq = new ArrayList<>();
        StringBuilder o = new StringBuilder();
        boolean trongNhay = false;
        for (int i = 0; i < dong.length(); i++) {
            char ch = dong.charAt(i);
            if (trongNhay) {
                if (ch == '"' && i + 1 < dong.length() && dong.charAt(i + 1) == '"') { o.append('"'); i++; }
                else if (ch == '"') trongNhay = false;
                else o.append(ch);
            } else if (ch == '"') trongNhay = true;
            else if (ch == ',') { kq.add(o.toString().trim()); o.setLength(0); }
            else o.append(ch);
        }
        kq.add(o.toString().trim());
        return kq;
    }
}
