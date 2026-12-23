package com.example.bookie.chung;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.bookie.taikhoan.MatKhauHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import com.example.bookie.hethong.GiaHelper;

// =====================================================================================================
// PHỤ TRÁCH: Linh · Issue #27 Chuẩn bị dữ liệu mẫu
// CHỨC NĂNG MỚI TRONG FILE: Linh · Issue #44 (giá nhập, nhà cung cấp, phiếu nhập mẫu)
// (Trước đây là mục 5 trong DatabaseHelper của Lâm; tách ra file riêng để Linh sửa dữ liệu mà không đụng file của Lâm.)
//
// FILE NÀY LÀM GÌ?
//   Lần đầu cài app, CSDL còn trống. DatabaseHelper.onCreate() tạo bảng xong sẽ gọi DuLieuMau.tao(db)
//   để thêm sẵn: tài khoản, thông tin cửa hàng, 24 cuốn sách, vài lượt bán, lượt thích, lượt xem, lịch sử.
//   Nhờ vậy mở app lên là có ngay số liệu, báo cáo và biểu đồ không bị trống.
//
// TÀI KHOẢN CÓ SẴN (mật khẩu đều là 123456, được băm SHA-256 kèm muối, không lưu mật khẩu thật)
//   - admin  : chủ cửa hàng. Mỗi cửa hàng được cấp sẵn tài khoản này, KHÔNG đăng ký thêm tài khoản chủ.
//              Lần đầu đăng nhập, app nhắc chủ cửa hàng vào menu 3 chấm > Đổi mật khẩu để đặt mật khẩu riêng.
//   - khach1, khach2 : hai khách hàng mẫu (đã có lượt thích, lượt xem) để xem nhanh phía khách hàng.
//              Khách hàng thật tự tạo tài khoản ở màn hình Đăng ký.
//
// ẢNH BÌA SÁCH MẪU
//   24 ảnh nằm ở app/src/main/assets/bia_mau/. Lúc tạo dữ liệu, chepAnhMau() chép từng ảnh vào bộ nhớ riêng
//   của app (getFilesDir) rồi lưu đường dẫn vào cột avatar_path, giống hệt ảnh chủ cửa hàng tự chụp (#16).
//   Nguồn ảnh: ảnh bìa trên trang nhà sách Tiki, riêng Android Programming lấy từ Open Library.
//   Ảnh thuộc bản quyền nhà xuất bản, chỉ dùng cho bài tập.
//
// MUỐN ĐỔI DỮ LIỆU MẪU?
//   Sửa các mảng bên dưới, rồi trên máy ảo vào Settings > Apps > BOOKIE > Storage > Clear storage
//   (xóa CSDL cũ) và mở lại app. Dữ liệu mẫu chỉ được tạo 1 lần khi CSDL còn trống.
// =====================================================================================================
public final class DuLieuMau {
    private DuLieuMau() { }

    public static final String TEN_CHU_MAC_DINH = "admin";
    public static final String MAT_KHAU_MAC_DINH = "123456";

    public static void tao(Context context, SQLiteDatabase db) {
        taoTaiKhoan(db);
        taoCuaHang(db);
        taoSach(context, db);
        taoNhaCungCapVaPhieuNhap(db);
        taoLuotBan(db);
        taoThichVaXem(db);
        taoLichSu(db);
    }

    // ==================== 1. TÀI KHOẢN (id 1 = admin, id 2 = khach1, id 3 = khach2) ====================

    private static void taoTaiKhoan(SQLiteDatabase db) {
        themNguoiDung(db, "Chủ cửa hàng", "lienhe@bookie.example", TEN_CHU_MAC_DINH, MAT_KHAU_MAC_DINH, HangSo.VAI_TRO_CHU);
        themNguoiDung(db, "Minh An", "an@bookie.example", "khach1", MAT_KHAU_MAC_DINH, HangSo.VAI_TRO_KHACH);
        themNguoiDung(db, "Thu Bình", "binh@bookie.example", "khach2", MAT_KHAU_MAC_DINH, HangSo.VAI_TRO_KHACH);
    }

    // Băm mật khẩu kèm muối (MatKhauHelper của Ly) rồi mới lưu, giống hệt khi người dùng đăng ký
    private static void themNguoiDung(SQLiteDatabase db, String hoTen, String email, String ten, String matKhau, String vaiTro) {
        String muoi = MatKhauHelper.taoMuoi();
        ContentValues v = new ContentValues();
        v.put("ho_ten", hoTen);
        v.put("email", email);
        v.put("ten_dang_nhap", ten);
        v.put("muoi", muoi);
        v.put("mat_khau_bam", MatKhauHelper.bam(matKhau, muoi));
        v.put("vai_tro", vaiTro);
        v.put("ngay_tao", ThoiGian.bayGio());
        db.insert("NguoiDung", null, v);
    }

    // ==================== 2. THÔNG TIN CỬA HÀNG (bảng CuaHang chỉ có 1 dòng, id = 1) ====================

    private static void taoCuaHang(SQLiteDatabase db) {
        ContentValues ch = new ContentValues();
        ch.put("id", 1);
        ch.put("ten", "Nhà sách Bookie");
        ch.put("dia_chi", "123 Đường Sách, Quận 1, TP.HCM");
        ch.put("so_dien_thoai", "0900000000");
        ch.put("email", "lienhe@bookie.example");
        db.insert("CuaHang", null, ch);
    }

    // ==================== 3. 24 CUỐN SÁCH ====================
    // Mỗi dòng: {tên, tác giả, thể loại, giá gốc, số tồn, % giảm, lượt quan tâm, ngày nhập (số ngày tính từ hôm nay),
    //            tên ảnh bìa trong assets/bia_mau}
    // Ngày nhập -2 nghĩa là nhập cách đây 2 ngày. Số tồn <= 3 sẽ hiện ở tab "Sắp hết" (BR-04), 0 là hết hàng.
    private static final Object[][] SACH = {
            {"Đắc nhân tâm", "Dale Carnegie", "Kỹ năng sống", 86000, 12, 20, 34, -40, "dac_nhan_tam.jpg"},
            {"Nhà giả kim", "Paulo Coelho", "Văn học", 79000, 2, 0, 28, -30, "nha_gia_kim.jpg"},
            {"Mắt biếc", "Nguyễn Nhật Ánh", "Văn học", 95000, 8, 10, 22, -20, "mat_biec.jpg"},
            {"Android Programming", "Bill Phillips", "Công nghệ thông tin", 150000, 5, 0, 18, -2, "android.jpg"},
            {"Lập trình Java căn bản", "Phạm Văn Trung", "Công nghệ thông tin", 120000, 0, 0, 12, -12, "java.jpg"},
            {"Clean Code", "Robert C. Martin", "Công nghệ thông tin", 250000, 4, 15, 16, -5, "clean_code.jpg"},
            {"Cho tôi xin một vé đi tuổi thơ", "Nguyễn Nhật Ánh", "Văn học", 80000, 9, 0, 9, -60, "ve_tuoi_tho.jpg"},
            {"Tuổi trẻ đáng giá bao nhiêu", "Rosie Nguyễn", "Kỹ năng sống", 90000, 3, 0, 14, -8, "tuoi_tre.jpg"},
            {"Cha giàu cha nghèo", "Robert Kiyosaki", "Kinh tế", 110000, 7, 25, 20, -15, "cha_giau.jpg"},
            {"Dế mèn phiêu lưu ký", "Tô Hoài", "Thiếu nhi", 45000, 15, 0, 7, -3, "de_men.jpg"},
            {"Hoàng tử bé", "Antoine de Saint-Exupéry", "Thiếu nhi", 60000, 6, 0, 11, -1, "hoang_tu_be.jpg"},
            {"Nghĩ giàu làm giàu", "Napoleon Hill", "Kinh tế", 105000, 1, 0, 5, -25, "nghi_giau.jpg"},
            // 12 cuốn thêm sau (id 13..24): thêm vào CUỐI mảng để id 1..12 ở trên giữ nguyên, vì mảng BAN dùng các id đó
            {"Tôi thấy hoa vàng trên cỏ xanh", "Nguyễn Nhật Ánh", "Văn học", 125000, 10, 0, 19, -45, "hoa_vang.jpg"},
            {"Số đỏ", "Vũ Trọng Phụng", "Văn học", 68000, 6, 0, 8, -70, "so_do.jpg"},
            {"Rừng Na Uy", "Haruki Murakami", "Văn học", 145000, 3, 10, 13, -4, "rung_na_uy.jpg"},
            {"Đời thay đổi khi chúng ta thay đổi", "Andrew Matthews", "Kỹ năng sống", 78000, 11, 0, 10, -35, "doi_thay_doi.jpg"},
            {"Thay đổi tí hon, hiệu quả bất ngờ", "James Clear", "Kỹ năng sống", 189000, 14, 15, 25, -6, "atomic_habits.jpg"},
            {"Đừng bao giờ đi ăn một mình", "Keith Ferrazzi", "Kỹ năng sống", 135000, 5, 0, 6, -50, "di_an_mot_minh.jpg"},
            {"Nhà đầu tư thông minh", "Benjamin Graham", "Kinh tế", 245000, 4, 0, 9, -28, "nha_dau_tu.jpg"},
            {"Người giàu có nhất thành Babylon", "George S. Clason", "Kinh tế", 98000, 8, 0, 12, -22, "babylon.jpg"},
            {"Doraemon truyện ngắn", "Fujiko F. Fujio", "Thiếu nhi", 25000, 30, 0, 21, -18, "doraemon.jpg"},
            {"Harry Potter và Hòn đá Phù thủy", "J.K. Rowling", "Thiếu nhi", 150000, 7, 0, 24, -33, "harry_potter.jpg"},
            {"Giáo trình C++ và lập trình hướng đối tượng", "Phạm Văn Ất", "Công nghệ thông tin", 168000, 6, 0, 10, -40, "cpp.jpg"},
            {"Nhập môn lập trình thi đấu - Python", "Lã Dũng Quân", "Công nghệ thông tin", 189000, 9, 0, 7, -55, "python.jpg"},
    };

    // Giới thiệu của 24 cuốn (kiểu bìa sau sách), cùng thứ tự với mảng SACH ở trên. Nhóm tự viết, không chép lời giới thiệu của NXB.
    // Hiện ở mục "Giới thiệu sách" (Chi tiết sách).
    private static final String[] MO_TA = {
            // 1. Đắc nhân tâm
            "Vì sao có người chỉ nói vài câu đã khiến người khác muốn lắng nghe, còn có người càng cố thuyết phục lại càng bị xa lánh?\n\n"
                    + "Cuốn sách dẫn bạn đi qua hàng loạt câu chuyện đời thường: một người bán hàng, một ông chủ, một người cha. Ở đó, bí quyết không nằm ở lời hay ý đẹp, mà ở sự chân thành, biết lắng nghe và biết khen đúng lúc.\n\n"
                    + "Đọc xong, có thể bạn sẽ không thay đổi được cả thế giới, nhưng chắc chắn sẽ thay đổi cách thế giới đáp lại bạn.",
            // 2. Nhà giả kim
            "Santiago chỉ là một cậu bé chăn cừu bình thường, cho đến khi một giấc mơ lặp đi lặp lại nói với cậu về kho báu nằm dưới chân Kim Tự Tháp.\n\n"
                    + "Bỏ lại đàn cừu và những gì quen thuộc, cậu băng qua sa mạc, gặp người lái buôn, cô gái bên ốc đảo và nhà giả kim bí ẩn. Mỗi người dạy cậu một điều về giấc mơ, nỗi sợ và tiếng nói của trái tim.\n\n"
                    + "Và khi kho báu hiện ra, Santiago mới hiểu: điều quý giá nhất không phải thứ cậu tìm thấy, mà là con người cậu đã trở thành trên đường đi.",
            // 3. Mắt biếc
            "Ngạn lớn lên ở làng Đo Đo cùng Hà Lan, cô bạn có đôi mắt biếc mà cậu nhớ suốt cả tuổi thơ.\n\n"
                    + "Những buổi chiều thả diều, những lần đi học qua đồi sim, những lá thư không gửi... tình cảm của Ngạn cứ lặng lẽ lớn lên. Nhưng rồi Hà Lan lên thành phố, và thành phố đã đổi thay cô theo cách Ngạn không ngờ tới.\n\n"
                    + "Một câu chuyện tình đơn phương trong trẻo, dịu dàng và day dứt, khiến người đọc vừa muốn quay về tuổi mười lăm, vừa sợ phải nhớ lại.",
            // 4. Android Programming
            "Bạn muốn tự tay làm một ứng dụng chạy trên điện thoại của mình, nhưng không biết bắt đầu từ đâu?\n\n"
                    + "Cuốn sách đi từng bước: tạo Activity đầu tiên, sắp xếp giao diện, xử lý khi người dùng bấm nút, lưu dữ liệu và chuyển giữa các màn hình. Mỗi chương là một ứng dụng nhỏ để bạn gõ theo, chạy thử và sửa lỗi.\n\n"
                    + "Đến trang cuối, bạn không chỉ biết viết code Android, mà còn hiểu vì sao phải viết như vậy.",
            // 5. Lập trình Java căn bản
            "Lần đầu gặp dòng chữ \"public static void main\", rất nhiều sinh viên đã thấy hoang mang. Cuốn sách này sinh ra để xóa nỗi sợ đó.\n\n"
                    + "Từ biến, câu lệnh điều kiện, vòng lặp đến lớp và đối tượng, mọi khái niệm được giải thích bằng ví dụ gần gũi như quản lý điểm, tính tiền, quản lý sách. Cuối mỗi chương là bài tập từ dễ đến khó.\n\n"
                    + "Một người bạn đồng hành đáng tin cho học kỳ lập trình đầu tiên.",
            // 6. Clean Code
            "Code chạy được chưa phải là code tốt. Code tốt là code mà sáu tháng sau chính bạn vẫn đọc hiểu.\n\n"
                    + "Cuốn sách chỉ ra những thói quen nhỏ tạo nên khác biệt lớn: đặt tên rõ nghĩa, viết hàm ngắn, bỏ chú thích thừa, xử lý lỗi gọn gàng. Mỗi nguyên tắc đi kèm ví dụ \"trước và sau\" để bạn thấy ngay sự khác nhau.\n\n"
                    + "Dành cho những ai đã biết lập trình và muốn bước lên một nấc chuyên nghiệp hơn.",
            // 7. Cho tôi xin một vé đi tuổi thơ
            "Năm tám tuổi, cu Mùi cùng đám bạn quyết định \"nổi loạn\": đổi tên mọi thứ, chơi trò đóng làm người lớn và đặt ra những luật lệ chỉ bọn trẻ mới hiểu.\n\n"
                    + "Những trò nghịch ngợm buồn cười, những suy nghĩ ngây ngô mà thâm thúy cứ thế kéo người đọc đi từ trang này sang trang khác. Rồi đến một lúc, bạn chợt nhận ra mình đang cười vì nhớ chính tuổi thơ của mình.\n\n"
                    + "Một tấm vé trở về, dành cho tất cả những người lớn đã từng là trẻ con.",
            // 8. Tuổi trẻ đáng giá bao nhiêu
            "Bạn đang hai mươi tuổi, bối rối giữa việc học, việc làm và những câu hỏi \"mình muốn gì\"?\n\n"
                    + "Tác giả kể lại hành trình của chính mình: những lần thất bại, những chuyến đi, những cuốn sách đã thay đổi cách nhìn. Không có công thức thành công, chỉ có lời khuyên chân thành về việc học, đọc, đi và dám sống thật với mình.\n\n"
                    + "Đọc để hiểu rằng tuổi trẻ không đo bằng thành tích, mà bằng những gì bạn dám trải nghiệm.",
            // 9. Cha giàu cha nghèo
            "Robert có hai người cha. Một người học cao nhưng cả đời lo tiền. Người kia bỏ học sớm nhưng trở thành một trong những người giàu nhất vùng.\n\n"
                    + "Qua những bài học khác nhau của hai người cha, cuốn sách giải thích những điều nhà trường ít dạy: tài sản và tiêu sản khác nhau thế nào, vì sao làm việc chăm chỉ thôi chưa đủ, và làm sao để tiền làm việc cho mình.\n\n"
                    + "Một cuốn sách mở đầu dễ đọc cho bất kỳ ai muốn hiểu về tài chính cá nhân.",
            // 10. Dế mèn phiêu lưu ký
            "Dế Mèn tự hào vì đôi càng mẫm bóng và bộ cánh oai vệ. Chính sự kiêu căng ấy đã khiến cậu gây ra một lỗi lầm không thể sửa với Dế Choắt.\n\n"
                    + "Ân hận, Dế Mèn lên đường phiêu lưu: gặp bạn mới, đối mặt kẻ xấu, đi qua đồng cỏ và đầm nước. Mỗi chặng đường dạy cậu thêm về lòng dũng cảm, tình bạn và sự khiêm tốn.\n\n"
                    + "Tác phẩm thiếu nhi kinh điển mà nhiều thế hệ người Việt đã lớn lên cùng.",
            // 11. Hoàng tử bé
            "Một phi công rơi máy bay giữa sa mạc và gặp một cậu bé tóc vàng đến từ một hành tinh nhỏ chỉ có ba ngọn núi lửa và một bông hồng.\n\n"
                    + "Cậu bé kể về chuyến đi qua những hành tinh lạ: ông vua không có thần dân, người say rượu, nhà buôn đếm sao. Và về con cáo đã dạy cậu điều quan trọng nhất: chỉ có trái tim mới nhìn thấy rõ.\n\n"
                    + "Một câu chuyện ngắn dành cho trẻ em, nhưng người lớn đọc lại sẽ thấy mình trong đó.",
            // 12. Nghĩ giàu làm giàu
            "Điều gì khiến một người bình thường trở thành người thành công vượt bậc? Tác giả đã dành nhiều năm phỏng vấn những người giàu có để tìm câu trả lời.\n\n"
                    + "Kết quả là những nguyên tắc tưởng như đơn giản: khát khao cháy bỏng, niềm tin vào bản thân, kế hoạch rõ ràng và sự kiên trì không bỏ cuộc. Mỗi nguyên tắc đều có câu chuyện thật đi kèm.\n\n"
                    + "Cuốn sách dành cho người muốn bắt đầu thay đổi từ chính suy nghĩ của mình.",
            // 13. Tôi thấy hoa vàng trên cỏ xanh
            "Thiều và Tường là hai anh em ở một làng quê nghèo. Người anh hay ghen tị, người em hiền lành đến khờ khạo.\n\n"
                    + "Những trận đánh nhau, những lần ganh tị vì cô bạn Mận, những bí mật giấu dưới gốc cây... và một lần nông nổi khiến Thiều ân hận rất lâu. Giữa những ngày tháng ấy là cánh đồng hoa vàng, nơi lưu giữ cả tuổi thơ của hai anh em.\n\n"
                    + "Một câu chuyện cảm động về tình anh em, sự trưởng thành và lòng bao dung.",
            // 14. Số đỏ
            "Xuân Tóc Đỏ chỉ là một kẻ nhặt bóng quần vợt lêu lổng. Thế mà nhờ một chuỗi may mắn và sự láu cá, hắn lần lượt trở thành \"giáo sư\", \"nhà cải cách\" và cả \"anh hùng\".\n\n"
                    + "Đi theo bước chân Xuân, người đọc gặp một xã hội thành thị đầy những trò lố: mốt Âu hóa, đám ma vui vẻ, những danh hiệu rỗng tuếch.\n\n"
                    + "Một tiểu thuyết trào phúng sắc sảo, đọc để cười, rồi để ngẫm.",
            // 15. Rừng Na Uy
            "Chỉ một bài hát vang lên trên máy bay cũng đủ kéo Toru về lại Tokyo những năm sinh viên, nơi có Naoko và Midori.\n\n"
                    + "Naoko lặng lẽ, mong manh như sương sớm, mang theo nỗi đau từ quá khứ. Midori thì rực rỡ, ồn ào và sống hết mình. Giữa hai người con gái, Toru loay hoay tìm cách yêu và cách sống tiếp.\n\n"
                    + "Một câu chuyện chậm rãi về tuổi trẻ, mất mát và nỗi cô đơn rất riêng của mỗi người.",
            // 16. Đời thay đổi khi chúng ta thay đổi
            "Bạn có hay nghĩ: \"Giá mà công việc khác đi, giá mà mọi người hiểu mình hơn\"?\n\n"
                    + "Cuốn sách nhẹ nhàng gợi ý một hướng khác: thay vì chờ hoàn cảnh thay đổi, hãy thay đổi cách mình nhìn và phản ứng. Những chương ngắn, hình minh họa vui mắt, đọc vài trang mỗi tối là thấm.\n\n"
                    + "Một cuốn sách nhỏ để giữ bên mình những ngày thấy mệt.",
            // 17. Thay đổi tí hon, hiệu quả bất ngờ
            "Chỉ tốt hơn 1% mỗi ngày, sau một năm bạn sẽ tốt hơn gần 37 lần. Nghe thì đơn giản, nhưng vì sao ta vẫn bỏ cuộc sau vài ngày?\n\n"
                    + "Tác giả chỉ ra rằng vấn đề không nằm ở ý chí, mà ở cách ta xây dựng hệ thống thói quen. Bốn quy tắc dễ nhớ giúp bạn bắt đầu thói quen tốt, giữ được nó và bỏ dần thói quen xấu.\n\n"
                    + "Phù hợp cho sinh viên muốn học đều đặn hơn, hay bất kỳ ai muốn thay đổi từ những điều rất nhỏ.",
            // 18. Đừng bao giờ đi ăn một mình
            "Một bữa trưa có thể mở ra một cơ hội việc làm. Một lời hỏi thăm có thể giữ được một người bạn cả đời.\n\n"
                    + "Tác giả chia sẻ cách xây dựng các mối quan hệ một cách chân thành: chủ động làm quen, giúp người khác trước khi nhờ vả, và giữ liên lạc kể cả khi chưa cần gì.\n\n"
                    + "Dành cho những ai sắp ra trường, sắp đi làm và muốn có một mạng lưới bạn bè, đồng nghiệp vững chắc.",
            // 19. Nhà đầu tư thông minh
            "Thị trường lên thì ai cũng thấy mình giỏi, thị trường xuống mới biết ai thật sự hiểu mình đang làm gì.\n\n"
                    + "Cuốn sách phân biệt rõ đầu tư và đầu cơ, giới thiệu khái niệm \"biên an toàn\" và hình ảnh \"ngài Thị Trường\" lúc vui lúc buồn. Thông điệp xuyên suốt: hãy kỷ luật, kiên nhẫn và đừng để cảm xúc quyết định thay mình.\n\n"
                    + "Một cuốn sách nền tảng cho người muốn tìm hiểu về đầu tư một cách nghiêm túc.",
            // 20. Người giàu có nhất thành Babylon
            "Ở thành Babylon cổ đại, người thợ làm xe Bansir một ngày tự hỏi: vì sao mình làm việc cả đời mà túi vẫn rỗng?\n\n"
                    + "Anh tìm đến Arkad, người giàu nhất thành, và được nghe những bài học đơn giản: giữ lại một phần mười thu nhập, cho tiền sinh lời, tránh những khoản đầu tư hứa hẹn quá đẹp.\n\n"
                    + "Những câu chuyện ngụ ngôn ngắn mà đến hôm nay vẫn còn nguyên giá trị.",
            // 21. Doraemon truyện ngắn
            "Nobita học dở, chơi thể thao kém, lúc nào cũng bị Chaien bắt nạt. Nhưng cậu có một người bạn đặc biệt: chú mèo máy đến từ thế kỷ 22.\n\n"
                    + "Từ chiếc túi thần kỳ, Doraemon lấy ra cánh cửa thần kỳ, chong chóng tre, bánh mì trí nhớ... Mỗi bảo bối mang đến một rắc rối mới và một bài học nhỏ về tình bạn.\n\n"
                    + "Những câu chuyện vui nhộn mà trẻ em thích, người lớn đọc lại vẫn thấy ấm áp.",
            // 22. Harry Potter và Hòn đá Phù thủy
            "Harry sống trong gầm cầu thang nhà dì dượng, bị đối xử như người thừa. Cho đến ngày sinh nhật thứ mười một, một lá thư bí ẩn gửi đến và thay đổi tất cả.\n\n"
                    + "Cậu bước vào trường Phù thủy Hogwarts, có những người bạn đầu tiên là Ron và Hermione, học cưỡi chổi bay và dần phát hiện bí mật về cái chết của cha mẹ mình.\n\n"
                    + "Mở đầu cho một trong những hành trình phép thuật được yêu thích nhất thế giới.",
            // 23. Giáo trình C++
            "C++ được xem là ngôn ngữ \"khó nhưng đáng học\": hiểu được C++ thì học ngôn ngữ nào sau này cũng dễ hơn.\n\n"
                    + "Giáo trình đi từ cú pháp cơ bản, con trỏ, mảng đến lớp, kế thừa, đa hình và nạp chồng toán tử. Mỗi phần đều có ví dụ chạy được và bài tập để tự luyện.\n\n"
                    + "Tài liệu quen thuộc của sinh viên công nghệ thông tin trong các môn lập trình hướng đối tượng.",
            // 24. Nhập môn lập trình thi đấu - Python
            "Bạn đã biết Python và muốn thử sức với những bài toán khó hơn, những cuộc thi lập trình?\n\n"
                    + "Cuốn sách hướng dẫn cách đọc đề, ước lượng độ phức tạp, rồi đi qua các kỹ thuật quen thuộc: sắp xếp, tìm kiếm nhị phân, đệ quy, quy hoạch động, đồ thị. Mỗi chủ đề có bài mẫu và lời giải giải thích kỹ.\n\n"
                    + "Người bạn luyện tập tốt cho kỳ thi học sinh giỏi, Olympic tin học hay phỏng vấn kỹ thuật."
    };

    // Chép ảnh assets/bia_mau/<ten> vào bộ nhớ riêng của app, trả về đường dẫn file. Lỗi thì trả "" (bìa tô màu).
    private static String chepAnhMau(Context context, String ten) {
        File f = new File(context.getFilesDir(), "bia_mau_" + ten);
        try (InputStream vao = context.getAssets().open("bia_mau/" + ten);
             OutputStream ra = new FileOutputStream(f)) {
            byte[] dem = new byte[8192];
            int n;
            while ((n = vao.read(dem)) > 0) ra.write(dem, 0, n);
            return f.getAbsolutePath();
        } catch (Exception e) {
            return "";
        }
    }

    // Giá nhập mẫu: 70% giá gốc, làm tròn tới 1.000đ (ví dụ giá gốc 86.000đ -> giá nhập 60.000đ)
    static double giaNhapMau(int giaGoc) {
        return Math.round(giaGoc * 0.7 / 1000.0) * 1000.0;
    }

    private static void taoSach(Context context, SQLiteDatabase db) {
        for (int i = 0; i < SACH.length; i++) {
            Object[] r = SACH[i];
            ContentValues v = new ContentValues();
            v.put("mo_ta", i < MO_TA.length ? MO_TA[i] : "");
            v.put("ten_sach", (String) r[0]);
            v.put("tac_gia", (String) r[1]);
            v.put("sdt_tac_gia", "0911222333");
            v.put("the_loai", (String) r[2]);
            v.put("gia_tien", (Integer) r[3]);
            v.put("gia_nhap", giaNhapMau((Integer) r[3]));   // giá nhập mẫu = 70% giá gốc
            v.put("so_luong_ton", (Integer) r[4]);
            v.put("phan_tram_giam", (Integer) r[5]);
            v.put("luot_quan_tam", (Integer) r[6]);
            v.put("ngay_nhap", ThoiGian.congNgay((Integer) r[7]));
            v.put("trang_thai", HangSo.DANG_BAN);
            v.put("avatar_path", chepAnhMau(context, (String) r[8]));   // ảnh bìa thật; lỗi thì BiaSach tô bìa màu
            db.insert("Sach", null, v);
        }
    }

    // ==================== 4. LƯỢT BÁN RẢI TRONG 30 NGÀY QUA (để báo cáo và Lịch sử thấy rõ Hôm nay / 7 ngày / 30 ngày) ====================
    // Mỗi dòng: {id sách, số lượng, ngày bán (0 = hôm nay, -1 = hôm qua...), giờ bán}
    private static final int[][] BAN = {{1, 2, 0, 9}, {3, 1, 0, 10}, {6, 1, 0, 14}, {1, 1, -1, 16}, {9, 2, -1, 11},
            {2, 1, -2, 15}, {10, 3, -3, 9}, {1, 2, -4, 17}, {4, 1, -5, 10}, {11, 2, -6, 13}, {3, 2, -6, 18},
            {5, 1, -9, 10}, {7, 2, -12, 15}, {9, 1, -16, 11}, {2, 2, -20, 14}, {12, 1, -24, 9}, {6, 2, -28, 16},
            {8, 1, -40, 10}};   // dòng -40 ngày: quá 30 ngày nên Lịch sử không hiện

    private static void taoLuotBan(SQLiteDatabase db) {
        for (int[] b : BAN) {
            Cursor c = db.rawQuery("SELECT ten_sach, gia_tien, phan_tram_giam, gia_nhap FROM Sach WHERE id = ?", new String[]{String.valueOf(b[0])});
            if (c.moveToFirst()) {
                // Giá bán = giá gốc x (100 - % giảm) / 100, làm tròn tới 1.000đ (BR-05, giống GiaHelper)
                double donGia = Math.round(c.getDouble(1) * (100 - c.getInt(2)) / 100 / 1000) * 1000;
                ContentValues v = new ContentValues();
                v.put("sach_id", b[0]);
                v.put("ten_sach", c.getString(0));
                v.put("nguoi_dung_id", 1);                       // admin bán
                v.put("so_luong", b[1]);
                v.put("don_gia", donGia);
                v.put("thanh_tien", donGia * b[1]);
                v.put("gia_von", c.getDouble(3));                // giá nhập lúc bán, để báo cáo tính lãi
                v.put("ngay_ban", ThoiGian.thoiDiem(b[2], b[3], 15));   // giờ tương lai sẽ được ThoiGian tự lùi lại
                db.insert("BanHang", null, v);
                ghiLichSu(db, HangSo.LS_BAN, "đã bán " + b[1] + " cuốn " + c.getString(0) + " (" + GiaHelper.dinhDang(donGia * b[1]) + ")", b[2], b[3]);
            }
            c.close();
        }
    }

    // ==================== 4b. NHÀ CUNG CẤP VÀ VÀI PHIẾU NHẬP (để báo cáo "tiền ra" có số liệu) ====================
    // Phiếu nhập mẫu chỉ là lịch sử: số tồn ở bảng Sach đã tính sẵn, nên ở đây không cộng kho nữa.
    // Mỗi dòng PHIEU: {(không dùng: lấy theo sách), id sách, số lượng, ngày nhập (0 = hôm nay, -1 = hôm qua...)}
    private static final int[][] PHIEU = {{1, 1, 10, -6}, {2, 3, 5, -4}, {1, 10, 20, -3}, {3, 21, 30, -1},
            {1, 5, 15, -11}, {1, 13, 10, -19}, {1, 7, 12, -26}};

    private static void taoNhaCungCapVaPhieuNhap(SQLiteDatabase db) {
        String[][] ncc = {
                {"Công ty Phát hành sách Phương Nam", "Bán buôn", "0281234567", "Quận 3, TP.HCM"},
                {"Nhà sách Hồng Ân", "Bán lẻ", "0287654321", "Quận 1, TP.HCM"},
                {"Tổng kho sách Thiếu nhi Kim Đồng", "Bán buôn", "0243333444", "Hai Bà Trưng, Hà Nội"}};
        for (String[] n : ncc) {
            ContentValues v = new ContentValues();
            v.put("ten", n[0]);
            v.put("loai", n[1]);
            v.put("so_dien_thoai", n[2]);
            v.put("dia_chi", n[3]);
            db.insert("NhaCungCap", null, v);
        }
        // Mỗi sách mẫu gắn 1 nhà cung cấp theo thể loại: Thiếu nhi -> Kim Đồng (3), Văn học -> Hồng Ân (2), còn lại -> Phương Nam (1)
        db.execSQL("UPDATE Sach SET nha_cung_cap_id = CASE the_loai WHEN 'Thiếu nhi' THEN 3 WHEN 'Văn học' THEN 2 ELSE 1 END");
        for (int[] p : PHIEU) {
            Cursor c = db.rawQuery("SELECT ten_sach, gia_nhap, nha_cung_cap_id FROM Sach WHERE id = ?", new String[]{String.valueOf(p[1])});
            if (c.moveToFirst()) {
                ContentValues v = new ContentValues();
                int nccId = c.getInt(2);   // phiếu nhập lấy đúng nhà cung cấp của sách
                v.put("nha_cung_cap_id", nccId);
                v.put("ten_nha_cung_cap", ncc[nccId - 1][0]);
                v.put("sach_id", p[1]);
                v.put("ten_sach", c.getString(0));
                v.put("nguoi_dung_id", 1);
                v.put("so_luong", p[2]);
                v.put("gia_nhap", c.getDouble(1));
                v.put("thanh_tien", c.getDouble(1) * p[2]);
                v.put("ngay_nhap", ThoiGian.thoiDiem(p[3], 8, 30));
                db.insert("PhieuNhap", null, v);
                ghiLichSu(db, HangSo.LS_NHAP_HANG, "đã nhập " + p[2] + " cuốn " + c.getString(0) + " từ " + ncc[nccId - 1][0]
                        + " (" + GiaHelper.dinhDang(c.getDouble(1) * p[2]) + ")", p[3], 8);
            }
            c.close();
        }
    }

    // ==================== 5. KHÁCH 1 ĐÃ THÍCH 2 CUỐN VÀ ĐÃ XEM 3 CUỐN ====================

    private static void taoThichVaXem(SQLiteDatabase db) {
        for (int sachId : new int[]{3, 9}) {            // Mắt biếc, Cha giàu cha nghèo
            ContentValues v = new ContentValues();
            v.put("nguoi_dung_id", 2);
            v.put("sach_id", sachId);
            v.put("ngay_them", ThoiGian.bayGio());
            db.insert("YeuThich", null, v);
        }
        // Khách 2 cũng thích vài cuốn, để biểu đồ "Được thích nhiều nhất" có số liệu
        for (int sachId : new int[]{3, 1, 21}) {         // Mắt biếc, Đắc nhân tâm, Doraemon
            ContentValues v = new ContentValues();
            v.put("nguoi_dung_id", 3);
            v.put("sach_id", sachId);
            v.put("ngay_them", ThoiGian.bayGio());
            db.insert("YeuThich", null, v);
        }
        int phut = 0;
        for (int sachId : new int[]{2, 6, 1}) {         // Nhà giả kim, Clean Code, Đắc nhân tâm (xem sau cùng)
            ContentValues v = new ContentValues();
            v.put("nguoi_dung_id", 2);
            v.put("sach_id", sachId);
            v.put("thoi_gian", ThoiGian.thoiDiem(0, 8, phut += 10));
            db.insert("LichSuXem", null, v);
        }
    }

    // ==================== 6. VÀI DÒNG LỊCH SỬ HỆ THỐNG (#25) ====================

    private static void taoLichSu(SQLiteDatabase db) {
        // Bán hàng và nhập hàng đã tự ghi lịch sử ở mục 4, 4b. Thêm vài thao tác khác rải trong 30 ngày.
        ghiLichSu(db, HangSo.LS_THEM, "đã thêm sách Android Programming", -2, 9);
        ghiLichSu(db, HangSo.LS_KHUYEN_MAI, "đã đặt giảm 20% cho Đắc nhân tâm", -1, 8);
        ghiLichSu(db, HangSo.LS_SUA, "đã sửa giá sách Mắt biếc", -8, 14);
        ghiLichSu(db, HangSo.LS_EMAIL, "đã soạn email khuyến mãi gửi 2 khách", -13, 10);
        ghiLichSu(db, HangSo.LS_THEM, "đã thêm sách Hoàng tử bé", -17, 9);
        ghiLichSu(db, HangSo.LS_CUA_HANG, "đã cập nhật thông tin cửa hàng", -22, 8);
        ghiLichSu(db, HangSo.LS_KHUYEN_MAI, "đã đặt giảm 10% cho Số đỏ", -27, 15);
        ghiLichSu(db, HangSo.LS_THEM, "đã thêm sách Lập trình Java căn bản", -45, 9);   // quá 30 ngày: không hiện
    }

    private static void ghiLichSu(SQLiteDatabase db, String hanhDong, String chiTiet, int ngay, int gio) {
        ContentValues v = new ContentValues();
        v.put("nguoi_dung_id", 1);
        v.put("hanh_dong", hanhDong);
        v.put("chi_tiet", chiTiet);
        v.put("thoi_gian", ThoiGian.thoiDiem(ngay, gio, 5));
        db.insert("LichSu", null, v);
    }
}
