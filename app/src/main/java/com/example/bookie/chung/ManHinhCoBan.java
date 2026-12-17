package com.example.bookie.chung;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.example.bookie.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputLayout;

// =====================================================================================================
// PHỤ TRÁCH: Lâm · Issue #3 Khung chung (skeleton)
// CHỨC NĂNG MỚI TRONG FILE: Ly · Issue #38 (chặn vào khi chưa đăng nhập)
//
// FILE NÀY LÀM GÌ?
//   Lớp cha của MỌI màn hình trong app. Viết chung 1 lần ở đây những việc màn hình nào cũng cần:
//     Mục 1: chừa khoảng trống cho thanh trạng thái, thanh điều hướng và bàn phím (Android 15 vẽ tràn màn hình).
//     Mục 2: tự xóa chữ báo lỗi đỏ dưới ô nhập khi người dùng gõ lại (sửa lỗi L-02 sau buổi kiểm thử).
//     Mục 3: gắn thanh tiêu đề có nút quay lại; datBieuTuong() đặt logo hoặc icon ở đầu thanh tiêu đề.
//     Mục 4: hiện thông báo ngắn (Toast).
//
// CÁCH DÙNG (cho cả nhóm)
//   - Activity nào cũng viết "extends ManHinhCoBan" thay cho "extends AppCompatActivity".
//   - Gọi setContentView(R.layout...) như bình thường: mục 1 và mục 2 tự chạy, không phải gọi thêm gì.
//   - Muốn có thanh tiêu đề: trong layout đặt MaterialToolbar có id "thanhTieuDe", rồi gọi datThanhTieuDe("Tên", true).
//   - Muốn báo nhanh: thongBao("Đã lưu").
//
// QUY ƯỚC LAYOUT
//   View gốc mang màu của phần đầu trang (màu đỏ mận); view con CUỐI CÙNG của view gốc là phần nội dung
//   (sẽ được đệm thêm phía dưới bằng chiều cao thanh điều hướng hoặc bàn phím, để nút Lưu luôn nằm trên bàn phím).
// =====================================================================================================
public class ManHinhCoBan extends AppCompatActivity {

    // ==================== 0. CHẶN VÀO KHI CHƯA ĐĂNG NHẬP (AN TOÀN THÔNG TIN) ====================
    // Android có thể mở lại thẳng một màn hình bên trong (ví dụ app bị tắt ngầm rồi mở từ danh sách app gần đây).
    // Khi đó phiên đăng nhập đã bị xóa -> đưa về màn Đăng nhập, không cho xem dữ liệu cửa hàng.
    // Các màn hình dùng TRƯỚC khi đăng nhập (Đăng nhập, Đăng ký, Quên mật khẩu, Hướng dẫn) ghi đè hàm này trả về false.
    protected boolean canDangNhap() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (canDangNhap() && !PhienDangNhap.daDangNhap(this)) {
            Intent it = new Intent(this, com.example.bookie.taikhoan.DangNhapActivity.class);
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(it);
            finish();
        }
    }

    // ==================== 1. CHỪA KHOẢNG TRỐNG CHO THANH TRẠNG THÁI, THANH ĐIỀU HƯỚNG, BÀN PHÍM ====================

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        ViewGroup goc = (ViewGroup) ((ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
        View cuoi = goc.getChildAt(goc.getChildCount() - 1);
        final int dem = cuoi.getPaddingBottom();   // khoảng đệm dưới gốc của layout, giữ lại để cộng thêm
        // Android báo kích thước thanh hệ thống và bàn phím qua "insets" mỗi khi chúng thay đổi (ví dụ bàn phím bật lên)
        ViewCompat.setOnApplyWindowInsetsListener(goc, (v, insets) -> {
            Insets b = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(b.left, b.top, b.right, 0);                                            // trên: thanh trạng thái
            cuoi.setPadding(cuoi.getPaddingLeft(), cuoi.getPaddingTop(), cuoi.getPaddingRight(), dem + b.bottom); // dưới
            return WindowInsetsCompat.CONSUMED;
        });
        WindowInsetsControllerCompat ctl = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        ctl.setAppearanceLightStatusBars(false);    // chữ trắng trên đầu trang màu đậm
        ctl.setAppearanceLightNavigationBars(true);

        ganXoaLoiKhiGo(goc);
    }

    // ==================== 2. TỰ XÓA CHỮ BÁO LỖI KHI NGƯỜI DÙNG GÕ LẠI ====================
    // Các form báo lỗi bằng TextInputLayout.setError("..."). Trước đây chữ đỏ còn nguyên sau khi đã sửa đúng,
    // phải bấm Lưu lần nữa mới mất. Hàm này đi qua mọi view trong layout (đệ quy), gặp ô TextInputLayout nào thì
    // gắn TextWatcher: hễ người dùng gõ là xóa lỗi của ô đó. Khi bấm Lưu, form vẫn kiểm tra lại từ đầu như cũ.
    private void ganXoaLoiKhiGo(View v) {
        if (v instanceof TextInputLayout) {
            TextInputLayout o = (TextInputLayout) v;
            EditText edt = o.getEditText();
            if (edt != null) edt.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void afterTextChanged(Editable s) {
                    if (o.getError() != null) o.setError(null);
                }
            });
        } else if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) ganXoaLoiKhiGo(g.getChildAt(i));
        }
    }

    // ==================== 3. THANH TIÊU ĐỀ VÀ NÚT QUAY LẠI ====================
    // Gắn MaterialToolbar (id thanhTieuDe) làm ActionBar để có Options Menu (menu 3 chấm) và nút quay lại.
    protected void datThanhTieuDe(String tieuDe, boolean coNutQuayLai) {
        MaterialToolbar tb = findViewById(R.id.thanhTieuDe);
        setSupportActionBar(tb);
        ActionBar ab = getSupportActionBar();
        if (ab != null) {
            ab.setTitle(tieuDe);
            ab.setDisplayHomeAsUpEnabled(coNutQuayLai);
        }
    }

    // Đặt biểu tượng nhỏ (28dp) ở đầu thanh tiêu đề, thay cho emoji: logo app (ảnh màu) hoặc icon vector tô trắng.
    // Gọi sau datThanhTieuDe(). Ví dụ: datBieuTuong(R.drawable.ic_bao_cao, true).
    protected void datBieuTuong(int resId, boolean toTrang) {
        MaterialToolbar tb = findViewById(R.id.thanhTieuDe);
        Drawable d = AppCompatResources.getDrawable(this, resId);
        if (tb == null || d == null) return;
        int px = Math.round(28 * getResources().getDisplayMetrics().density);
        if (d instanceof BitmapDrawable) {          // ảnh png lớn (logo) thì thu nhỏ về 28dp
            Bitmap nho = Bitmap.createScaledBitmap(((BitmapDrawable) d).getBitmap(), px, px, true);
            d = new BitmapDrawable(getResources(), nho);
        } else {
            d = DrawableCompat.wrap(d.mutate());
            if (toTrang) DrawableCompat.setTint(d, ContextCompat.getColor(this, R.color.trang));
        }
        // chừa 12dp giữa biểu tượng và chữ tiêu đề
        tb.setLogo(new InsetDrawable(d, 0, 0, Math.round(12 * getResources().getDisplayMetrics().density), 0));
    }

    // Bấm nút quay lại (mũi tên trên thanh tiêu đề) thì đóng màn hình hiện tại
    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    // ==================== 4. THÔNG BÁO NGẮN (TOAST) ====================

    protected void thongBao(String noiDung) {
        Toast.makeText(this, noiDung, Toast.LENGTH_SHORT).show();
    }
}
