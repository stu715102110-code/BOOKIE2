package com.example.bookie.chung;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #3 Dựng khung chung (skeleton) để mọi người code chức năng không đụng nhau
//
// FILE NÀY LÀM GÌ?
//   Mọi thứ về ngày giờ dùng chung cho cả app.
//   Trong CSDL luôn lưu dạng yyyy-MM-dd (ngày) và yyyy-MM-dd HH:mm:ss (thời điểm): dạng này so sánh và sắp xếp
//   như chuỗi bình thường được (năm trước, tháng sau, ngày sau cùng). Khi hiện lên màn hình mới đổi sang dd/MM/yyyy.
//     Mục 1: lấy ngày giờ để lưu (homNay, bayGio, congNgay, thoiDiem, dauThang, dauTuan).
//     Mục 2: đổi sang dạng hiển thị (hienNgay, hienThoiDiem, hienHomNayDayDu).
//     Mục 3: kiểm tra ngày (sauHomNay cho BR-03: không cho nhập ngày ở tương lai).
// =====================================================================================================
public final class ThoiGian {
    private ThoiGian() { }

    private static final String DANG_NGAY = "yyyy-MM-dd";
    private static final String DANG_DAY_DU = "yyyy-MM-dd HH:mm:ss";

    // ==================== 1. LẤY NGÀY GIỜ ĐỂ LƯU VÀO CSDL (yyyy-MM-dd) ====================

    public static String homNay() {
        return new SimpleDateFormat(DANG_NGAY, Locale.US).format(new Date());
    }

    public static String bayGio() {
        return new SimpleDateFormat(DANG_DAY_DU, Locale.US).format(new Date());
    }

    // Ngày cách hôm nay soNgay ngày (số âm là lùi về trước)
    public static String congNgay(int soNgay) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, soNgay);
        return new SimpleDateFormat(DANG_NGAY, Locale.US).format(c.getTime());
    }

    // Thời điểm cách bây giờ soNgay ngày, đặt giờ:phút cố định (dùng cho dữ liệu mẫu ở DuLieuMau).
    // Sửa lỗi L-01 sau buổi kiểm thử: nếu mở app lần đầu lúc 00:55 thì "hôm nay 08:10" là giờ TƯƠNG LAI, dòng mẫu
    // bị xếp lên trên cả thao tác vừa làm. Nên khi thời điểm rơi vào sau bây giờ, ta "co" nó lại theo tỉ lệ vào
    // khoảng từ 00:00 đến bây giờ: vẫn là hôm nay, vẫn trước bây giờ, và các dòng mẫu vẫn giữ đúng thứ tự trước sau.
    public static String thoiDiem(int soNgay, int gio, int phut) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, soNgay);
        c.set(Calendar.HOUR_OF_DAY, gio);
        c.set(Calendar.MINUTE, phut);
        c.set(Calendar.SECOND, 0);
        long bayGio = System.currentTimeMillis();
        if (c.getTimeInMillis() > bayGio) {
            Calendar dauNgay = (Calendar) c.clone();
            dauNgay.set(Calendar.HOUR_OF_DAY, 0);
            dauNgay.set(Calendar.MINUTE, 0);
            long goc = dauNgay.getTimeInMillis();
            double tiLe = (c.getTimeInMillis() - goc) / (24.0 * 60 * 60 * 1000);   // vị trí trong ngày, từ 0 đến 1
            c.setTimeInMillis(goc + (long) ((bayGio - goc) * tiLe));
        }
        return new SimpleDateFormat(DANG_DAY_DU, Locale.US).format(c.getTime());
    }

    public static String dauThang() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.DAY_OF_MONTH, 1);
        return new SimpleDateFormat(DANG_NGAY, Locale.US).format(c.getTime());
    }

    // Thứ Hai của tuần này (báo cáo "Sách thêm tuần này")
    public static String dauTuan() {
        Calendar c = Calendar.getInstance();
        int lui = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;   // Thứ Hai lùi 0 ngày, Chủ nhật lùi 6 ngày
        c.add(Calendar.DAY_OF_MONTH, -lui);
        return new SimpleDateFormat(DANG_NGAY, Locale.US).format(c.getTime());
    }

    // ==================== 2. ĐỔI SANG DẠNG HIỂN THỊ (dd/MM/yyyy) ====================
    // yyyy-MM-dd -> dd/MM/yyyy để hiển thị
    public static String hienNgay(String ngay) {
        try {
            Date d = new SimpleDateFormat(DANG_NGAY, Locale.US).parse(ngay);
            return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(d);
        } catch (ParseException | NullPointerException e) {
            return ngay == null ? "" : ngay;
        }
    }

    // yyyy-MM-dd HH:mm:ss -> "10:32 · 05/12/2026"
    public static String hienThoiDiem(String thoiDiem) {
        try {
            Date d = new SimpleDateFormat(DANG_DAY_DU, Locale.US).parse(thoiDiem);
            return new SimpleDateFormat("HH:mm · dd/MM/yyyy", Locale.US).format(d);
        } catch (ParseException | NullPointerException e) {
            return thoiDiem == null ? "" : thoiDiem;
        }
    }

    // "Thứ Bảy, 05/12/2026" cho lời chào ở bảng điều khiển
    public static String hienHomNayDayDu() {
        Calendar c = Calendar.getInstance();
        String[] thu = {"Chủ nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy"};
        return thu[c.get(Calendar.DAY_OF_WEEK) - 1] + ", " + new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(c.getTime());
    }

    // ==================== 3. KIỂM TRA NGÀY ====================
    // Kiểm tra ngày (yyyy-MM-dd) có sau hôm nay không - dùng cho BR-03
    public static boolean sauHomNay(String ngay) {
        return ngay != null && ngay.compareTo(homNay()) > 0;
    }
}
