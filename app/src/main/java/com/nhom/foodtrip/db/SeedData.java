package com.nhom.foodtrip.db;

import android.database.sqlite.SQLiteDatabase;

/**
 * Dữ liệu mẫu nạp 1 lần khi tạo CSDL (gọi từ DatabaseHelper.onCreate).
 * MỖI PHẦN CHỈ SỬA HÀM SEED CỦA BẢNG MÌNH:
 *  - A: seedUsers, seedFavorites
 *  - B: seedDestinations, seedRestaurants, seedDishes
 *  - C: seedReviews, seedTours
 * Thứ tự gọi quan trọng vì có khóa ngoại (bảng cha nạp trước).
 */
final class SeedData {
    private SeedData() {
    }

    static void seedAll(SQLiteDatabase db) {
        seedUsers(db);
        seedDestinations(db);
        seedRestaurants(db);
        seedDishes(db);
        seedReviews(db);
        seedFavorites(db);
        seedTours(db);
    }

    // ===== Phần A =====
    /**
     * Tài khoản mẫu (B, C dùng id này khi seed review/tour):
     *  id 1: admin     / admin123  (quản trị viên)
     *  id 2: nguyenvana / 123456   (người dùng)
     *  id 3: tranthib   / 123456   (người dùng)
     * Mật khẩu được băm bằng PasswordUtils ngay lúc seed, không lưu dạng gốc.
     */
    static void seedUsers(SQLiteDatabase db) {
        // Dùng tên đầy đủ (kèm package) thay vì import để không sửa khối import chung -> tránh xung đột khi merge
        insertUser(db, "admin", "admin123", "Quản trị viên",
                "admin@foodtrip.vn", "0901000001", com.nhom.foodtrip.model.User.ROLE_ADMIN);
        insertUser(db, "nguyenvana", "123456", "Nguyễn Văn A",
                "vana@gmail.com", "0901000002", com.nhom.foodtrip.model.User.ROLE_USER);
        insertUser(db, "tranthib", "123456", "Trần Thị B",
                "thib@gmail.com", "0901000003", com.nhom.foodtrip.model.User.ROLE_USER);
    }

    private static void insertUser(SQLiteDatabase db, String username, String password,
                                   String fullName, String email, String phone, String role) {
        com.nhom.foodtrip.model.User u = new com.nhom.foodtrip.model.User();
        u.setUsername(username);
        u.setPasswordHash(com.nhom.foodtrip.util.PasswordUtils.hash(password));
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPhone(phone);
        u.setRole(role);
        db.insert(UserDao.TABLE, null, UserDao.toContentValues(u));
    }

    /**
     * Quán yêu thích mẫu (id quán theo dữ liệu mẫu của phần B):
     *  - nguyenvana (id 2): quán 1, 3, 5
     *  - tranthib   (id 3): quán 2, 4
     * created_at lùi dần từng giờ để danh sách có thứ tự "mới thích nhất" rõ ràng.
     * Bảng favorites không có khóa ngoại nên dù quán chưa tồn tại cũng không lỗi
     * (RestaurantDao.getByIds tự bỏ qua id không có).
     */
    static void seedFavorites(SQLiteDatabase db) {
        long now = System.currentTimeMillis();
        long hour = 60L * 60 * 1000;
        FavoriteDao.insert(db, 2, 1, now - hour);
        FavoriteDao.insert(db, 2, 3, now - 2 * hour);
        FavoriteDao.insert(db, 2, 5, now - 3 * hour);
        FavoriteDao.insert(db, 3, 2, now - hour);
        FavoriteDao.insert(db, 3, 4, now - 2 * hour);
    }

    // ===== Phần B =====
    static void seedDestinations(SQLiteDatabase db) {
        String sql = "INSERT INTO " + DestinationDao.TABLE
                + " (name, province, description, image) VALUES (?, ?, ?, ?)";
        // 6 điểm tham quan lớn tại TP.HCM (chợ, phố đi bộ, bảo tàng, công viên, chợ đêm, phố ẩm thực)
        db.execSQL(sql, new Object[]{
                "Chợ Bến Thành",
                "Quận 1, TP.HCM",
                "Ngôi chợ biểu tượng hơn 110 năm tuổi giữa trung tâm Sài Gòn với tháp đồng hồ cửa Nam đặc trưng. Khu ẩm thực trong lòng chợ và các con đường lân cận quy tụ hàng chục sạp bún mắm, bánh mì, gỏi cuốn, chè truyền thống bình dân.",
                "img_dest_1"
        });
        db.execSQL(sql, new Object[]{
                "Phố đi bộ Nguyễn Huệ",
                "Quận 1, TP.HCM",
                "Quảng trường đi bộ sầm uất bậc nhất TP.HCM nối từ Trụ sở UBND Thành phố ra sông Sài Gòn, nổi bật với chung cư cà phê 42 Nguyễn Huệ, đài nhạc nước và thiên đường ăn vặt chiều tối quanh các trục đường nhánh.",
                "img_dest_2"
        });
        db.execSQL(sql, new Object[]{
                "Bảo tàng Chứng tích Chiến tranh",
                "Quận 3, TP.HCM",
                "Một trong những bảo tàng thu hút đông du khách nhất Việt Nam tại 28 Võ Văn Tần. Khu vực Quận 3 quanh bảo tàng lưu giữ nhiều tiệm phở gia truyền, bánh mì chảo lâu đời và các quán chay thanh tịnh dưới tán cây cổ thụ.",
                "img_dest_3"
        });
        db.execSQL(sql, new Object[]{
                "Công viên Bến Bạch Đằng",
                "Quận 1, TP.HCM",
                "Không gian công viên mở ven sông Sài Gòn ngắm trọn cầu Ba Son và bến buýt đường sông Waterbus, điểm hóng gió chiều lý tưởng và dễ dàng kết nối sang các tọa độ ăn vặt, cơm tấm, cà phê vợt nổi tiếng.",
                "img_dest_4"
        });
        db.execSQL(sql, new Object[]{
                "Chợ đêm ẩm thực Hồ Thị Kỷ",
                "Quận 10, TP.HCM",
                "Thiên đường ẩm thực đường phố ngon - bổ - rẻ nằm xen giữa chợ hoa tươi lớn nhất Sài Gòn, nhộn nhịp từ chiều đến khuya với hàng trăm quầy súp cua, bún Campuchia, thịt xiên nướng và chè Thái.",
                "img_dest_5"
        });
        db.execSQL(sql, new Object[]{
                "Khu Phố Hoa – Chợ Lớn",
                "Quận 5, TP.HCM",
                "Khu phố di sản hàng trăm năm của cộng đồng người Hoa quanh Chợ Bình Tây và Chùa Bà Thiên Hậu, trứ danh khắp Sài Gòn với hủ tiếu mì kéo tay, điểm tâm dimsum, mì vịt tiềm thuốc bắc và các hiệu chè Hoa gia truyền.",
                "img_dest_6"
        });
    }

    static void seedRestaurants(SQLiteDatabase db) {
        // Lưu created_by = null để không vi phạm khóa ngoại khi chạy độc lập trên nhánh B
        String sql = "INSERT INTO " + RestaurantDao.TABLE
                + " (name, address, area, category, phone, latitude, longitude, price_range, image, description, destination_id, created_by)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        // --- Điểm đến 1: Chợ Bến Thành - Quận 1 (3 quán) ---
        db.execSQL(sql, new Object[]{
                "Bún Mắm Cửa Đông Chợ Bến Thành",
                "Sạp 1068 Cửa Đông Chợ Bến Thành, Phường Bến Thành, Quận 1, TP.HCM",
                "Quận 1", "Bún", "02838299274",
                10.7725, 106.6980, "55.000đ - 75.000đ", "img_rest_1",
                "Sạp bún mắm lâu đời ngay khu ẩm thực Chợ Bến Thành với nước lèo mắm cá linh đậm đà, đầy ắp tôm tươi, mực ống, heo quay giòn bì và cà tím. Giờ mở cửa: 07:00 - 17:30.",
                1L, null
        });
        db.execSQL(sql, new Object[]{
                "Bánh Mì Huỳnh Hoa",
                "26 Lê Thị Riêng, Phường Bến Thành, Quận 1, TP.HCM",
                "Quận 1", "Bánh mì", "0962455517",
                10.7712, 106.6928, "65.000đ - 70.000đ", "img_rest_2",
                "Tiệm bánh mì nổi tiếng bậc nhất Sài Gòn gần ngã sáu Phù Đổng, ổ bánh đặc ruột nặng tay với pate gan béo mịn, bơ tươi và 6 loại chả lụa, thịt nguội, chà bông nhà làm. Giờ mở cửa: 06:00 - 22:00.",
                1L, null
        });
        db.execSQL(sql, new Object[]{
                "Chè Bé Chợ Bến Thành",
                "Sạp 1154 Khu Ẩm Thực Chợ Bến Thành, Phường Bến Thành, Quận 1, TP.HCM",
                "Quận 1", "Ăn vặt", "0903712654",
                10.7723, 106.6982, "20.000đ - 35.000đ", "img_rest_3",
                "Quầy chè truyền thống Nam Bộ hơn 50 năm tuổi trong lòng Chợ Bến Thành, đắt khách với chè thưng, chè đậu xanh đánh, sương sa hạt lựu và bánh chuối hấp cốt dừa. Giờ mở cửa: 07:30 - 16:30.",
                1L, null
        });

        // --- Điểm đến 2: Phố đi bộ Nguyễn Huệ - Quận 1 (3 quán) ---
        db.execSQL(sql, new Object[]{
                "Cơm Tấm Mộc – Lý Tự Trọng",
                "85 Lý Tự Trọng, Phường Bến Thành, Quận 1, TP.HCM",
                "Quận 1", "Cơm tấm", "02838246835",
                10.7739, 106.6975, "45.000đ - 75.000đ", "img_rest_4",
                "Quán cơm tấm sạch sẽ cách Phố đi bộ Nguyễn Huệ vài phút tản bộ, nổi bật với sườn nướng mật ong mềm mọng, bì thính, chả trứng hấp và tóp mỡ rim mắm. Giờ mở cửa: 07:00 - 21:30.",
                2L, null
        });
        db.execSQL(sql, new Object[]{
                "The Letter Coffee – Chung cư 42 Nguyễn Huệ",
                "Lầu 6, 42 Nguyễn Huệ, Phường Bến Nghé, Quận 1, TP.HCM",
                "Quận 1", "Cà phê", "0938365142",
                10.7738, 106.7034, "35.000đ - 65.000đ", "img_rest_5",
                "Quán cà phê ban công nằm trong chung cư cổ 42 Nguyễn Huệ nhìn trọn toàn cảnh phố đi bộ nhộn nhịp, phục vụ cà phê sữa đá Sài Gòn, trà trái cây và bánh ngọt. Giờ mở cửa: 08:30 - 22:30.",
                2L, null
        });
        db.execSQL(sql, new Object[]{
                "Bánh Tráng Nướng & Ăn Vặt Hồ Tùng Mậu",
                "61 Hồ Tùng Mậu, Phường Bến Nghé, Quận 1, TP.HCM",
                "Quận 1", "Ăn vặt", "0909451823",
                10.7718, 106.7036, "15.000đ - 35.000đ", "img_rest_6",
                "Tọa độ ăn vặt giá sinh viên sát bên Phố đi bộ Nguyễn Huệ với bánh tráng nướng Đà Lạt giòn rụm, bánh tráng trộn bò khô xoài xanh và trà tắc mát lạnh. Giờ mở cửa: 16:00 - 22:30.",
                2L, null
        });

        // --- Điểm đến 3: Bảo tàng Chứng tích Chiến tranh - Quận 3 (3 quán) ---
        db.execSQL(sql, new Object[]{
                "Phở Hòa Pasteur",
                "260C Pasteur, Phường Võ Thị Sáu, Quận 3, TP.HCM",
                "Quận 3", "Phở", "02838297943",
                10.7865, 106.6884, "65.000đ - 90.000đ", "img_rest_7",
                "Quán phở gia truyền danh tiếng Sài Gòn (Michelin Bib Gourmand) với nước dùng ninh xương bò ngọt thanh, thịt bò tái nạm gầu mềm và rổ rau thơm kiểu Nam đầy đặn. Giờ mở cửa: 06:00 - 22:30.",
                3L, null
        });
        db.execSQL(sql, new Object[]{
                "Bánh Mì Chảo Hòa Mã",
                "53 Cao Thắng, Phường 3, Quận 3, TP.HCM",
                "Quận 3", "Bánh mì", "02838394085",
                10.7715, 106.6808, "50.000đ - 65.000đ", "img_rest_8",
                "Một trong những tiệm bánh mì thịt nguội đầu tiên tại Sài Gòn từ năm 1958, phục vụ chảo gang nóng xèo xèo gồm trứng ốp la lòng đào, chả lụa, jambon, pate và đồ chua. Giờ mở cửa: 06:00 - 11:00.",
                3L, null
        });
        db.execSQL(sql, new Object[]{
                "Tiệm Chay Bà Xã – Trương Định",
                "107K Trương Định, Phường Võ Thị Sáu, Quận 3, TP.HCM",
                "Quận 3", "Chay", "0899183107",
                10.7782, 106.6904, "35.000đ - 65.000đ", "img_rest_9",
                "Quán chay ấm cúng cách Bảo tàng Chứng tích Chiến tranh chỉ 300m, nổi tiếng với bún riêu chay, hủ tiếu Nam Vang chay và gỏi nấm tuyết thanh mát. Giờ mở cửa: 07:00 - 21:30.",
                3L, null
        });

        // --- Điểm đến 4: Công viên Bến Bạch Đằng & lân cận (3 quán) ---
        db.execSQL(sql, new Object[]{
                "Phá Lấu Bò Cô Thảo – Tôn Đản",
                "243/29G Tôn Đản, Phường 15, Quận 4, TP.HCM",
                "Quận 4", "Ăn vặt", "0908543219",
                10.7582, 106.7068, "25.000đ - 35.000đ", "img_rest_10",
                "Quán phá lấu bò trứ danh con hẻm Tôn Đản ngay bên kia cầu Khánh Hội từ Bến Bạch Đằng, nước cốt dừa nấu ngũ vị béo thơm chấm bánh mì nóng giòn và mắm tắc cay. Giờ mở cửa: 11:00 - 21:00.",
                4L, null
        });
        db.execSQL(sql, new Object[]{
                "Cơm Tấm Ba Ghiền",
                "84 Đặng Văn Ngữ, Phường 10, Quận Phú Nhuận, TP.HCM",
                "Phú Nhuận", "Cơm tấm", "02838461073",
                10.7931, 106.6708, "75.000đ - 115.000đ", "img_rest_11",
                "Tiệm cơm tấm lâu đời từ năm 1995 đạt giải Michelin Bib Gourmand tại TP.HCM, nổi tiếng với miếng sườn cốt lết khổng lồ ướp đậm đà nướng than hồng vàng ươm. Giờ mở cửa: 07:30 - 20:30.",
                4L, null
        });
        db.execSQL(sql, new Object[]{
                "Cà Phê Vợt Phan Đình Phùng",
                "330/2 Phan Đình Phùng, Phường 1, Quận Phú Nhuận, TP.HCM",
                "Phú Nhuận", "Cà phê", "0903628194",
                10.7966, 106.6828, "18.000đ - 30.000đ", "img_rest_12",
                "Quán cà phê vợt hơn 60 năm tuổi trong con hẻm nhỏ Sài Gòn, giữ trọn cách pha cà phê bằng vợt vải nhúng siêu đất nung dậy mùi thơm mộc mạc với giá cực bình dân. Giờ mở cửa: 06:00 - 22:00.",
                4L, null
        });

        // --- Điểm đến 5: Chợ đêm ẩm thực Hồ Thị Kỷ (3 quán) ---
        db.execSQL(sql, new Object[]{
                "Súp Cua Thảo – Chợ Hồ Thị Kỷ",
                "68/4 Hồ Thị Kỷ, Phường 1, Quận 10, TP.HCM",
                "Quận 10", "Ăn vặt", "0902678451",
                10.7652, 106.6752, "25.000đ - 38.000đ", "img_rest_13",
                "Quầy súp cua luôn đông nghịt khách đầu chợ Hồ Thị Kỷ với chén súp sánh nóng đầy thịt cua gỡ tươi, trứng cút, nấm tuyết, óc heo và trứng bắc thảo béo bùi. Giờ mở cửa: 14:30 - 22:30.",
                5L, null
        });
        db.execSQL(sql, new Object[]{
                "Bún Num Bò Chóc Tư Xê",
                "57/27 Hồ Thị Kỷ, Phường 1, Quận 10, TP.HCM",
                "Quận 10", "Bún", "0908312764",
                10.7649, 106.6749, "40.000đ - 55.000đ", "img_rest_14",
                "Gánh bún cá Campuchia đặc sản khu chợ Hồ Thị Kỷ, nước lèo vàng óng thơm ngải bún và nghệ tươi, ăn kèm cá lóc đồng, bông điên điển và đậu đũa giòn. Giờ mở cửa: 07:00 - 20:00.",
                5L, null
        });
        db.execSQL(sql, new Object[]{
                "Ốc Thảo – Phố Ẩm Thực Vạn Kiếp",
                "237 Vạn Kiếp, Phường 3, Quận Bình Thạnh, TP.HCM",
                "Bình Thạnh", "Hải sản", "0932158740",
                10.7995, 106.6938, "45.000đ - 85.000đ", "img_rest_15",
                "Quán ốc bình dân sầm uất trên phố ẩm thực Vạn Kiếp với hơn 30 món ốc hương xào bơ tỏi, sò điệp nướng mỡ hành, nghêu hấp sả Thái tươi ngọt giá hợp túi tiền sinh viên. Giờ mở cửa: 15:30 - 23:30.",
                5L, null
        });

        // --- Điểm đến 6: Khu Phố Hoa – Chợ Lớn Quận 5 (3 quán) ---
        db.execSQL(sql, new Object[]{
                "Điểm Tâm & Hủ Tiếu Mì Tiến Phát",
                "18 Ký Hòa, Phường 11, Quận 5, TP.HCM",
                "Quận 5", "Hủ tiếu", "02838536217",
                10.7556, 106.6625, "45.000đ - 78.000đ", "img_rest_16",
                "Tiệm điểm tâm và hủ tiếu mì người Hoa lâu năm tại Chợ Lớn với sợi mì trứng tươi dai giòn, hoành thánh tôm tươi, há cảo và xíu mại hấp xửng tre nóng hổi. Giờ mở cửa: 06:00 - 12:30.",
                6L, null
        });
        db.execSQL(sql, new Object[]{
                "Chè Người Hoa Hà Ký",
                "138 Châu Văn Liêm, Phường 11, Quận 5, TP.HCM",
                "Quận 5", "Ăn vặt", "02838567039",
                10.7531, 106.6601, "25.000đ - 38.000đ", "img_rest_17",
                "Hiệu chè người Hoa gia truyền hơn 40 năm ở Quận 5 nổi tiếng với chè mè đen xay mịn, đậu hũ hạnh nhân mát lạnh, quy linh cao mật ong và chè hột gà trà bổ dưỡng. Giờ mở cửa: 10:00 - 22:30.",
                6L, null
        });
        db.execSQL(sql, new Object[]{
                "Mì Vịt Tiềm Thiêm Huy",
                "455 Nguyễn Trãi, Phường 7, Quận 5, TP.HCM",
                "Quận 5", "Hủ tiếu", "02839239168",
                10.7552, 106.6716, "90.000đ - 135.000đ", "img_rest_18",
                "Quán mì vịt tiềm trứ danh phố người Hoa Nguyễn Trãi với chiếc đùi vịt lớn chiên vàng da rồi tiềm thuốc bắc mềm rục, nấm đông cô dày thịt và nước dùng thảo mộc thanh ngọt. Giờ mở cửa: 16:00 - 23:30.",
                6L, null
        });
    }

    static void seedDishes(SQLiteDatabase db) {
        String sql = "INSERT INTO " + DishDao.TABLE
                + " (destination_id, name, description, image, price_hint) VALUES (?, ?, ?, ?, ?)";

        // 1. Chợ Bến Thành (destination_id = 1)
        db.execSQL(sql, new Object[]{
                1L, "Bún mắm Sài Gòn",
                "Tô bún nóng hổi dậy mùi mắm cá linh, cá sặc miền Tây kết hợp phong cách Sài Gòn đầy ắp tôm, mực, chả cá thác lác, heo quay và rau đắng, bông súng.",
                "img_dish_1", "50.000đ - 75.000đ"
        });
        db.execSQL(sql, new Object[]{
                1L, "Bánh mì thịt nguội Sài Gòn",
                "Ổ bánh mì vỏ mỏng giòn rụm phết đẫm bơ trứng, pate gan béo ngậy cùng chả lụa, thịt xíu, jambon, dưa leo, đồ chua và ngò ớt cay nồng.",
                "img_dish_2", "35.000đ - 70.000đ"
        });
        db.execSQL(sql, new Object[]{
                1L, "Gỏi cuốn tôm thịt tương đậu",
                "Bánh tráng dẻo cuốn chặt tôm luộc đỏ tươi, thịt ba chỉ, bún tươi và hẹ xanh, chấm sốt tương đen xay đậu phộng rang béo bùi.",
                "img_dish_3", "15.000đ - 30.000đ"
        });

        // 2. Phố đi bộ Nguyễn Huệ (destination_id = 2)
        db.execSQL(sql, new Object[]{
                2L, "Cơm tấm sườn bì chả",
                "Món ăn linh hồn của ẩm thực Sài Gòn với hạt tấm tơi dẻo, sườn cốt lết nướng mật ong thơm khói than, bì thính, chả trứng hấp, mỡ hành và nước mắm kẹo chua ngọt.",
                "img_dish_4", "45.000đ - 75.000đ"
        });
        db.execSQL(sql, new Object[]{
                2L, "Bánh tráng nướng Sài Gòn",
                "Món ăn vặt quốc dân quanh phố đi bộ với bánh tráng nướng than hồng phủ trứng cút, hành lá, tép khô, xúc xích, phô mai và tương ớt sốt mayonnaise.",
                "img_dish_5", "15.000đ - 30.000đ"
        });
        db.execSQL(sql, new Object[]{
                2L, "Cà phê sữa đá Sài Gòn",
                "Ly cà phê phin đậm đà khuấy quyện sữa đặc ngọt béo và đá viên mát lạnh, thức uống quen thuộc trên mọi góc phố và chung cư cà phê Sài Gòn.",
                "img_dish_6", "25.000đ - 55.000đ"
        });

        // 3. Bảo tàng Chứng tích Chiến tranh - Quận 3 (destination_id = 3)
        db.execSQL(sql, new Object[]{
                3L, "Phở bò kiểu Nam",
                "Phở Sài Gòn có nước lèo ninh xương bò đậm vị ngọt thanh, thịt bò tái nạm bò viên đầy đặn, ăn kèm giá trụng, ngò gai, húng quế, tương đen và tương đỏ.",
                "img_dish_7", "55.000đ - 90.000đ"
        });
        db.execSQL(sql, new Object[]{
                3L, "Bánh mì chảo ốp la",
                "Bữa sáng kinh điển của người Sài Gòn với chảo gang nóng hổi gồm hai trứng gà ốp la lòng đào, thịt nguội, chả lụa, pate, xúc xích chấm bánh mì giòn.",
                "img_dish_8", "45.000đ - 65.000đ"
        });
        db.execSQL(sql, new Object[]{
                3L, "Hủ tiếu Nam Vang chay",
                "Sợi hủ tiếu dai mềm chan nước dùng ngọt tự nhiên từ củ cải, bắp ngọt và nấm đông cô, ăn kèm đậu hũ non, nấm đùi gà và cần tây thơm dịu.",
                "img_dish_9", "35.000đ - 60.000đ"
        });

        // 4. Công viên Bến Bạch Đằng & lân cận (destination_id = 4)
        db.execSQL(sql, new Object[]{
                4L, "Phá lấu bò bánh mì",
                "Món ăn xế trứ danh Sài Gòn nấu từ lòng bò làm sạch khử mùi với ngũ vị hương và nước cốt dừa béo ngậy, chấm bánh mì giòn và nước mắm tắc ớt.",
                "img_dish_10", "25.000đ - 38.000đ"
        });
        db.execSQL(sql, new Object[]{
                4L, "Bột chiên trứng giòn Sài Gòn",
                "Những miếng bột gạo hấp cắt vuông chiên xém giòn trên chảo gang lớn cùng trứng gà và hành lá, ăn kèm đu đủ bào sợi và nước tương pha giấm ngọt.",
                "img_dish_11", "25.000đ - 40.000đ"
        });
        db.execSQL(sql, new Object[]{
                4L, "Cà phê vợt truyền thống",
                "Nét văn hóa cà phê hơn nửa thế kỷ của Sài Gòn xưa: bột cà phê rang bơ ủ trong vợt vải nhúng nồi đất nung sôi liu riu cho hương thơm trầm ấm.",
                "img_dish_12", "18.000đ - 30.000đ"
        });

        // 5. Chợ đêm ẩm thực Hồ Thị Kỷ (destination_id = 5)
        db.execSQL(sql, new Object[]{
                5L, "Súp cua trứng bắc thảo",
                "Chén súp nóng sánh đặc thịt cua biển xé, trứng cút, nấm tuyết, bắp mỹ và nửa quả trứng bắc thảo béo bùi thêm chút dầu mè, ngò rí và ớt sa tế.",
                "img_dish_13", "25.000đ - 38.000đ"
        });
        db.execSQL(sql, new Object[]{
                5L, "Bún Num Bò Chóc Campuchia",
                "Đặc sản trứ danh chợ Hồ Thị Kỷ với nồi nước lèo cá lóc nấu ngải bún, trái chúc và nghệ tươi thơm lừng, ăn kèm bông súng, bông điên điển.",
                "img_dish_14", "40.000đ - 55.000đ"
        });
        db.execSQL(sql, new Object[]{
                5L, "Ốc hương xào bơ tỏi",
                "Đĩa ốc hương tươi giòn xào đẫm sốt bơ tỏi vàng óng thơm nức mũi, món nhâm nhi buổi tối dùng kèm bánh mì chấm sốt không thể bỏ lỡ tại Sài Gòn.",
                "img_dish_15", "45.000đ - 85.000đ"
        });

        // 6. Khu Phố Hoa – Chợ Lớn (destination_id = 6)
        db.execSQL(sql, new Object[]{
                6L, "Hủ tiếu mì hoành thánh Chợ Lớn",
                "Sự kết hợp độc đáo giữa sợi hủ tiếu mềm và mì trứng tươi dai giòn cùng những viên hoành thánh nhân tôm thịt căng mọng trong nước dùng xương heo trong vắt.",
                "img_dish_16", "45.000đ - 75.000đ"
        });
        db.execSQL(sql, new Object[]{
                6L, "Mì vịt tiềm thuốc bắc",
                "Đùi vịt chiên vàng lớp da rồi hầm mềm cùng kỷ tử, táo tàu, quế hồi, nấm đông cô và cải ngọt, tạo nên tô mì đậm đà tinh hoa ẩm thực Chợ Lớn.",
                "img_dish_17", "85.000đ - 135.000đ"
        });
        db.execSQL(sql, new Object[]{
                6L, "Chè mè đen & Đậu hũ hạnh nhân",
                "Các món tráng miệng thanh nhiệt truyền thống người Hoa Quận 5 với chè mè đen rang xay sánh mịn thơm bùi và thạch đậu hũ hạnh nhân mát lạnh.",
                "img_dish_18", "25.000đ - 40.000đ"
        });
    }

    // ===== Phần C =====
    /**
     * Dữ liệu mẫu đánh giá. id người dùng/quán do phần A, B nạp nên KHÔNG đoán cứng id:
     * đọc id thực tế đang có rồi mới chèn (tránh vi phạm khóa ngoại khi A/B chưa nạp xong).
     */
    static void seedReviews(SQLiteDatabase db) {
        long[] users = firstIds(db, "users", 3);
        long[] restaurants = firstIds(db, "restaurants", 4);
        if (users.length == 0 || restaurants.length == 0) return;

        String[] comments = {
                "Món ăn rất ngon, nước dùng đậm đà, nhân viên phục vụ nhiệt tình.",
                "Quán đông nên phải chờ hơi lâu, nhưng đồ ăn xứng đáng với thời gian chờ.",
                "Giá hợp lý, phần ăn nhiều, sẽ quay lại cùng bạn bè vào cuối tuần.",
                "Không gian sạch sẽ, thoáng mát, phù hợp đi cùng gia đình.",
                "Vị hơi nhạt so với mong đợi, hy vọng quán cải thiện thêm."
        };
        float[] ratings = {5f, 4f, 4.5f, 5f, 3f};
        long now = System.currentTimeMillis();
        long day = 24L * 60 * 60 * 1000;

        int n = 0;
        for (long restaurantId : restaurants) {
            for (long userId : users) {
                if (n >= comments.length) return;
                android.content.ContentValues v = new android.content.ContentValues();
                v.put("user_id", userId);
                v.put("restaurant_id", restaurantId);
                v.put("rating", ratings[n]);
                v.put("comment", comments[n]);
                v.put("created_at", now - (n + 1) * day);
                db.insert(ReviewDao.TABLE, null, v);
                n++;
                break; // mỗi quán chỉ 1 review mẫu / user đầu tiên -> trải đều ra nhiều quán
            }
        }
        // Thêm review của user thứ 2 cho quán đầu để biểu đồ thanh có nhiều mức sao
        if (users.length > 1) {
            android.content.ContentValues v = new android.content.ContentValues();
            v.put("user_id", users[1]);
            v.put("restaurant_id", restaurants[0]);
            v.put("rating", 4f);
            v.put("comment", "Lần đầu thử và khá hài lòng, món đặc trưng rất đáng thử.");
            v.put("created_at", now - 6 * day);
            db.insert(ReviewDao.TABLE, null, v);
        }
    }

    /** Dữ liệu mẫu lịch trình: 1 chuyến cho user đầu tiên, kèm vài điểm dừng (tour_stops). */
    static void seedTours(SQLiteDatabase db) {
        long[] users = firstIds(db, "users", 1);
        long[] restaurants = firstIds(db, "restaurants", 3);
        if (users.length == 0) return;

        long dayMillis = 24L * 60 * 60 * 1000;
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        long tomorrow = cal.getTimeInMillis() + dayMillis;

        android.content.ContentValues tour = new android.content.ContentValues();
        tour.put("user_id", users[0]);
        tour.put("name", "Food tour cuối tuần");
        tour.put("tour_date", tomorrow);
        long tourId = db.insert(TourDao.TABLE, null, tour);
        if (tourId == -1) return;

        long[] hours = {8, 12, 18}; // 08:00, 12:00, 18:00
        String[] notes = {"Ăn sáng", "Ăn trưa", "Ăn tối"};
        for (int i = 0; i < restaurants.length; i++) {
            android.content.ContentValues stop = new android.content.ContentValues();
            stop.put("tour_id", tourId);
            stop.put("restaurant_id", restaurants[i]);
            stop.put("visit_time", tomorrow + hours[i] * 60 * 60 * 1000);
            stop.put("note", notes[i]);
            db.insert(TourDao.TABLE_STOPS, null, stop);
        }
    }

    /** Lấy tối đa limit id đầu tiên của 1 bảng (dùng để seed an toàn với khóa ngoại). */
    private static long[] firstIds(SQLiteDatabase db, String table, int limit) {
        try (android.database.Cursor c = db.rawQuery(
                "SELECT id FROM " + table + " ORDER BY id LIMIT " + limit, null)) {
            long[] ids = new long[c.getCount()];
            int i = 0;
            while (c.moveToNext()) {
                ids[i++] = c.getLong(0);
            }
            return ids;
        }
    }
}
