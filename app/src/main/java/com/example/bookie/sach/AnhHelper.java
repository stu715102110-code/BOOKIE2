package com.example.bookie.sach;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.LruCache;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

// =====================================================================================================
// PHỤ TRÁCH: Linh · Issue #16 [FR-05] Ảnh bìa: chụp ảnh và chọn từ thư viện
// CHỨC NĂNG MỚI TRONG FILE: Hiền · Issue #45 (lưu ảnh đại diện)
//
// FILE NÀY LÀM GÌ?
//   Chép ảnh chụp (qua FileProvider) hoặc ảnh chọn từ thư viện vào bộ nhớ riêng của app (getFilesDir),
//   trả về đường dẫn để lưu vào cột avatar_path. Ảnh được thu nhỏ để app không tốn bộ nhớ.
//
// Ai gọi: FormSachActivity (luuAnhTuUri sau khi chụp hoặc chọn ảnh), BiaSach (docAnh khi hiện bìa).
// =====================================================================================================
public final class AnhHelper {
    private AnhHelper() { }

    private static final int CANH_TOI_DA = 900;
    private static final LruCache<String, Bitmap> boNhoDem = new LruCache<>(30);

    // ==================== 1. LƯU ẢNH BÌA VÀO BỘ NHỚ RIÊNG CỦA APP ====================
    // Ảnh chọn từ thư viện (Intent ACTION_GET_CONTENT trả về Uri)
    public static String luuAnhTuUri(Context context, Uri uri) throws Exception {
        return luuAnhTuUri(context, uri, "bia_");
    }

    // tienTo: "bia_" cho ảnh bìa sách, "dai_dien_" cho ảnh đại diện người dùng
    public static String luuAnhTuUri(Context context, Uri uri, String tienTo) throws Exception {
        BitmapFactory.Options kichThuoc = new BitmapFactory.Options();
        kichThuoc.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, kichThuoc);
        }
        BitmapFactory.Options doc = new BitmapFactory.Options();
        doc.inSampleSize = tinhTiLe(kichThuoc.outWidth, kichThuoc.outHeight, CANH_TOI_DA);
        Bitmap bm;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            bm = BitmapFactory.decodeStream(in, null, doc);
        }
        if (bm == null) throw new Exception("Không đọc được ảnh");
        return luuBitmap(context, bm, tienTo);
    }

    // Ghi Bitmap ra file JPG trong bộ nhớ riêng của app
    private static String luuBitmap(Context context, Bitmap bm, String tienTo) throws Exception {
        File f = new File(context.getFilesDir(), tienTo + System.currentTimeMillis() + ".jpg");
        try (FileOutputStream out = new FileOutputStream(f)) {
            bm.compress(Bitmap.CompressFormat.JPEG, 90, out);
        }
        return f.getAbsolutePath();
    }

    // ==================== 2. ĐỌC ẢNH ĐÃ THU NHỎ ĐỂ HIỂN THỊ ====================
    // Đọc ảnh đã lưu để hiển thị; không có ảnh thì trả null
    public static Bitmap docAnh(String duongDan, int canhToiDa) {
        if (duongDan == null || duongDan.isEmpty()) return null;
        String khoa = duongDan + "@" + canhToiDa;
        Bitmap daCo = boNhoDem.get(khoa);
        if (daCo != null) return daCo;
        File f = new File(duongDan);
        if (!f.exists()) return null;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(duongDan, o);
        BitmapFactory.Options doc = new BitmapFactory.Options();
        doc.inSampleSize = tinhTiLe(o.outWidth, o.outHeight, canhToiDa);
        Bitmap bm = BitmapFactory.decodeFile(duongDan, doc);
        if (bm != null) boNhoDem.put(khoa, bm);
        return bm;
    }

    private static int tinhTiLe(int rong, int cao, int canhToiDa) {
        int tiLe = 1;
        while (rong / (tiLe * 2) >= canhToiDa || cao / (tiLe * 2) >= canhToiDa) tiLe *= 2;
        return tiLe;
    }
}
