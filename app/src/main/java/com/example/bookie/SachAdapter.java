package com.example.bookie;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;

public class SachAdapter extends BaseAdapter {
    private Context context;
    private ArrayList<Sach> listSach;

    public SachAdapter(Context context, ArrayList<Sach> listSach) {
        this.context = context;
        this.listSach = listSach;
    }

    @Override
    public int getCount() {
        return listSach.size();
    }

    @Override
    public Object getItem(int position) {
        return listSach.get(position);
    }

    @Override
    public long getItemId(int position) {
        return listSach.get(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            LayoutInflater inflater = LayoutInflater.from(context);
            convertView = inflater.inflate(R.layout.item_sach, parent, false);
        }

        ImageView imgAvatar = convertView.findViewById(R.id.imgItemAvatar);
        TextView tvTenSach = convertView.findViewById(R.id.tvItemTenSach);
        TextView tvTacGia = convertView.findViewById(R.id.tvItemTacGia);
        TextView tvChiTiet = convertView.findViewById(R.id.tvItemChiTiet);

        Sach sach = listSach.get(position);

        tvTenSach.setText(sach.getTenSach());
        tvTacGia.setText("Tác giả: " + sach.getTacGia() + " | Loại: " + sach.getTheLoai());
        tvChiTiet.setText("Giá: " + (long) sach.getGiaTien() + "đ | " + sach.getTrangThai() + " | Quan tâm: " + sach.getLuotQuanTam());

        if (sach.getAvatarPath() != null && !sach.getAvatarPath().isEmpty()) {
            File imgFile = new File(sach.getAvatarPath());
            if (imgFile.exists()) {
                Bitmap bitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
                imgAvatar.setImageBitmap(bitmap);
            } else {
                imgAvatar.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            imgAvatar.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        return convertView;
    }
}