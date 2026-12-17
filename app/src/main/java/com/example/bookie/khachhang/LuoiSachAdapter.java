package com.example.bookie.khachhang;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.bookie.R;
import com.example.bookie.chung.BiaSach;
import com.example.bookie.chung.ChuoiHelper;
import com.example.bookie.chung.model.Sach;
import com.example.bookie.hethong.GiaHelper;

import java.util.ArrayList;
import java.util.List;

// =====================================================================================================
// PHỤ TRÁCH: Hiền · Issue #20 [FR-08] Trang chủ khách hàng và tìm kiếm
// CHỨC NĂNG MỚI TRONG FILE: Lâm · Issue #47 (ô tích chọn giữ sách)
//
// FILE NÀY LÀM GÌ?
//   Adapter cho GridView sách phía khách (layout kh_item_luoi.xml).
//   Làm giống SachAdapter theo slide Tuần 3: kế thừa ArrayAdapter + Filterable để tìm kiếm không dấu (#20).
//
// Luồng tìm kiếm giống SachAdapter: capNhat(ds) -> getFilter().filter(tuKhoa) -> performFiltering() -> publishResults()
// -> notifyDataSetChanged() -> GridView gọi lại getView() cho từng ô.
// =====================================================================================================
public class LuoiSachAdapter extends ArrayAdapter<Sach> implements Filterable {
    private final Context context;
    private List<Sach> dsGoc;
    private List<Sach> dsHienThi;
    private boolean hienTheLoai = false;   // true: ghi thể loại dưới tên sách (tab Giảm giá)

    // ==================== 1. KHỞI TẠO VÀ NẠP DỮ LIỆU MỚI ====================

    public LuoiSachAdapter(@NonNull Context context, List<Sach> ds) {
        super(context, R.layout.kh_item_luoi);
        this.context = context;
        this.dsGoc = ds;
        this.dsHienThi = ds;
    }

    public void capNhat(List<Sach> moi) {
        dsGoc = moi;
        dsHienThi = moi;
        notifyDataSetChanged();
    }

    // Gọi từ GiamGiaActivity: lưới không chia nhóm nên cần ghi thể loại lên từng ô
    public void datHienTheLoai(boolean co) {
        hienTheLoai = co;
        notifyDataSetChanged();
    }

    @Override public int getCount() { return dsHienThi.size(); }
    @Override public Sach getItem(int i) { return dsHienThi.get(i); }
    @Override public long getItemId(int i) { return dsHienThi.get(i).getId(); }

    // ==================== 2. VẼ MỘT Ô SÁCH (getView) ====================

    @NonNull
    @Override
    public View getView(int vt, View v, @NonNull ViewGroup cha) {
        if (v == null) v = LayoutInflater.from(context).inflate(R.layout.kh_item_luoi, cha, false);
        Sach s = getItem(vt);
        BiaSach.hien(v, s);
        ((TextView) v.findViewById(R.id.txtTen)).setText(s.getTenSach());
        TextView theLoai = v.findViewById(R.id.txtTheLoai);
        theLoai.setText(s.getTheLoai());
        theLoai.setVisibility(hienTheLoai ? View.VISIBLE : View.GONE);
        ((TextView) v.findViewById(R.id.txtTacGia)).setText(s.getTacGia());
        GiaHelper.hienGia(v.findViewById(R.id.txtGiaMoi), v.findViewById(R.id.txtGiaGoc), s);
        // Không giảm giá thì giữ chỗ dòng giá gạch (INVISIBLE thay vì GONE): mọi ô cao bằng nhau,
        // vì lưới (GridView) đo chiều cao theo ô đầu tiên, ô cao hơn ở hàng cuối sẽ bị cắt chữ
        View giaGoc = v.findViewById(R.id.txtGiaGoc);
        if (giaGoc.getVisibility() == View.GONE) giaGoc.setVisibility(View.INVISIBLE);
        TextView nhan = v.findViewById(R.id.txtNhanGiam);
        if (s.hetHang()) {
            nhan.setText("Hết hàng");
            nhan.setVisibility(View.VISIBLE);
        } else if (s.dangGiam()) {
            nhan.setText("-" + s.getPhanTramGiam() + "%");
            nhan.setVisibility(View.VISIBLE);
        } else {
            nhan.setVisibility(View.GONE);
        }
        return v;
    }

    // ==================== 3. BỘ LỌC TÌM KIẾM KHÔNG DẤU ====================

    @NonNull
    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence tuKhoa) {
                String tk = tuKhoa == null ? "" : tuKhoa.toString().trim();
                List<Sach> kq = new ArrayList<>();
                for (Sach s : dsGoc) {
                    if (tk.isEmpty() || ChuoiHelper.chua(s.getTenSach(), tk) || ChuoiHelper.chua(s.getTacGia(), tk)) kq.add(s);
                }
                FilterResults fr = new FilterResults();
                fr.values = kq;
                fr.count = kq.size();
                return fr;
            }

            @SuppressWarnings("unchecked")
            @Override
            protected void publishResults(CharSequence tuKhoa, FilterResults fr) {
                dsHienThi = (List<Sach>) fr.values;
                notifyDataSetChanged();
            }
        };
    }
}
