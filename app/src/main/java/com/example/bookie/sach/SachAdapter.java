package com.example.bookie.sach;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.bookie.R;
import com.example.bookie.chung.BiaSach;
import com.example.bookie.chung.ChuoiHelper;
import com.example.bookie.chung.HangSo;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.GiaHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// =====================================================================================================
// PHỤ TRÁCH: Linh · Issue #14 [FR-04] Form Thêm/Sửa/Xóa sách theo Figma
//
// FILE NÀY LÀM GÌ?
//   Adapter cho ListView sách (layout sach_item.xml) - làm theo slide Tuần 3 "ListView nâng cao":
//   kế thừa ArrayAdapter, đồng thời implements Filterable để làm chức năng tìm kiếm (getFilter + publishResults).
//   Dùng chung ở Trang chủ chủ cửa hàng (KHO có tìm kiếm #9, XEM_NHIEU, DA_BAN), Khuyến mãi (KHUYEN_MAI) và Sách vừa xem (DON_GIAN).
//
// Luồng tìm kiếm: Activity gọi capNhat(ds) -> getFilter().filter(tuKhoa) -> performFiltering() lọc trên dsGoc
// (chạy ở luồng nền) -> publishResults() gán dsHienThi rồi notifyDataSetChanged() -> ListView gọi lại getView() cho từng dòng.
// =====================================================================================================
public class SachAdapter extends ArrayAdapter<Sach> implements Filterable {
    // ==================== 1. CÁC CHẾ ĐỘ HIỂN THỊ VÀ DỮ LIỆU ====================

    public static final int KHO = 0;
    public static final int KHUYEN_MAI = 1;
    public static final int DON_GIAN = 2;
    public static final int XEM_NHIEU = 3;   // nhãn "12 lượt xem" (tab Xem nhiều nhất)
    public static final int DA_BAN = 4;      // nhãn "Đã bán 5" (tab Đã bán)

    private final Context context;
    private final int layout;
    private final int cheDo;
    private List<Sach> dsGoc;     // dữ liệu ban đầu (backup)
    private List<Sach> dsHienThi; // dữ liệu sau khi lọc, đang hiện trên ListView
    private Map<Integer, Integer> soDaBan = new HashMap<>();   // chỉ dùng ở chế độ DA_BAN

    // ==================== 2. KHỞI TẠO VÀ NẠP DỮ LIỆU MỚI ====================

    public SachAdapter(@NonNull Context context, List<Sach> ds, int cheDo) {
        super(context, R.layout.sach_item);
        this.context = context;
        this.layout = R.layout.sach_item;
        this.dsGoc = ds;
        this.dsHienThi = ds;
        this.cheDo = cheDo;
    }

    // Nạp danh sách mới (sau khi thêm / sửa / xóa trong CSDL)
    public void capNhat(List<Sach> moi) {
        dsGoc = moi;
        dsHienThi = moi;
        notifyDataSetChanged();
    }

    // Chế độ DA_BAN: truyền vào số cuốn đã bán của từng sách (BanHangDao.soCuonDaBanTheoSach của Ly)
    public void datSoDaBan(Map<Integer, Integer> soDaBan) {
        this.soDaBan = soDaBan;
    }

    // Thiếu hàm này thì ListView trống
    @Override public int getCount() { return dsHienThi.size(); }
    @Override public Sach getItem(int i) { return dsHienThi.get(i); }
    @Override public long getItemId(int i) { return dsHienThi.get(i).getId(); }

    // ==================== 3. VẼ MỘT DÒNG SÁCH (getView) ====================

    @NonNull
    @Override
    public View getView(int vt, View v, @NonNull ViewGroup cha) {
        if (v == null) v = LayoutInflater.from(context).inflate(layout, cha, false);
        // Ánh xạ giao diện của một dòng
        TextView ten = v.findViewById(R.id.txtTen);
        TextView phu = v.findViewById(R.id.txtPhu);
        TextView giaMoi = v.findViewById(R.id.txtGiaMoi);
        TextView giaGoc = v.findViewById(R.id.txtGiaGoc);
        TextView nhanTon = v.findViewById(R.id.txtTon);

        Sach s = getItem(vt);
        BiaSach.hien(v, s);
        ten.setText(s.getTenSach());
        phu.setText(s.getTacGia() + " · " + s.getTheLoai());
        GiaHelper.hienGia(giaMoi, giaGoc, s);

        if (cheDo == KHO) {
            ganNhanTon(nhanTon, s);
        } else if (cheDo == XEM_NHIEU) {
            nhan(nhanTon, s.getLuotQuanTam() + " lượt xem", R.color.mau_chinh, R.color.mau_chinh_nhat);
        } else if (cheDo == DA_BAN) {
            Integer sl = soDaBan.get(s.getId());
            nhan(nhanTon, "Đã bán " + (sl == null ? 0 : sl), R.color.xanh, R.color.xanh_nhat);
        } else if (cheDo == KHUYEN_MAI) {
            if (s.dangGiam()) nhan(nhanTon, "-" + s.getPhanTramGiam() + "%", R.color.trang, R.color.mau_chinh);
            else nhan(nhanTon, "Chưa giảm", R.color.chu_phu, R.color.xam_nhat);
        } else {
            nhanTon.setVisibility(View.GONE);
        }
        return v;
    }

    // ==================== 4. BỘ LỌC TÌM KIẾM (getFilter) ====================
    // Bộ lọc tìm kiếm: so khớp tên sách hoặc tác giả, gõ có dấu hay không dấu đều được
    @NonNull
    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence tuKhoa) {
                String tk = tuKhoa == null ? "" : tuKhoa.toString().trim();
                List<Sach> kq = new ArrayList<>();
                if (tk.isEmpty()) {
                    kq.addAll(dsGoc);
                } else {
                    for (Sach s : dsGoc) {
                        if (ChuoiHelper.chua(s.getTenSach(), tk) || ChuoiHelper.chua(s.getTacGia(), tk)) kq.add(s);
                    }
                }
                FilterResults fr = new FilterResults();
                fr.values = kq;
                fr.count = kq.size();
                return fr;
            }

            @SuppressWarnings("unchecked")
            @Override
            protected void publishResults(CharSequence tuKhoa, FilterResults fr) {
                dsHienThi = (List<Sach>) fr.values; // cập nhật lại ListView
                notifyDataSetChanged();
            }
        };
    }

    // ==================== 5. NHÃN MÀU (TỒN KHO, GIẢM GIÁ...) ====================
    // Nhãn tồn kho: ngừng bán (xám), hết hàng (đỏ), sắp hết (cam), còn hàng (xanh)
    public static void ganNhanTon(TextView t, Sach s) {
        if (!HangSo.DANG_BAN.equals(s.getTrangThai())) nhan(t, "Ngừng bán", R.color.chu_phu, R.color.xam_nhat);
        else if (s.hetHang()) nhan(t, "Hết hàng", R.color.do_dam, R.color.do_nhat);
        else if (s.sapHet()) nhan(t, "Còn " + s.getSoLuongTon(), R.color.cam, R.color.cam_nhat);
        else nhan(t, "Tồn " + s.getSoLuongTon(), R.color.xanh, R.color.xanh_nhat);
    }

    public static void nhan(TextView t, String chu, int mauChu, int mauNen) {
        Context c = t.getContext();
        t.setVisibility(View.VISIBLE);
        t.setText(chu);
        t.setTextColor(ContextCompat.getColor(c, mauChu));
        t.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(c, mauNen)));
    }
}
