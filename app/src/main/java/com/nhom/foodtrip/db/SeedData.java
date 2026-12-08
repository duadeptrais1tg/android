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
    static void seedUsers(SQLiteDatabase db) {
        // TODO phần A
    }

    static void seedFavorites(SQLiteDatabase db) {
        // TODO phần A
    }

    // ===== Phần B =====
    static void seedDestinations(SQLiteDatabase db) {
        String sql = "INSERT INTO " + DestinationDao.TABLE
                + " (name, province, description, image) VALUES (?, ?, ?, ?)";
        db.execSQL(sql, new Object[]{
                "Hà Nội",
                "Thủ đô Hà Nội",
                "Kinh đô ẩm thực ngàn năm văn hiến với những gánh hàng rong phố cổ, tô phở bò nóng hổi sáng sớm, bún chả thơm khói than hoa và ly cà phê trứng béo ngậy bên Hồ Gươm.",
                "img_dest_1"
        });
        db.execSQL(sql, new Object[]{
                "Huế",
                "Thừa Thiên Huế",
                "Cố đô mộng mơ bên dòng sông Hương, nơi giao thoa giữa mỹ vị cung đình tinh tế và ẩm thực dân gian đậm đà hương sả ớt của miền Trung.",
                "img_dest_2"
        });
        db.execSQL(sql, new Object[]{
                "Đà Nẵng",
                "TP. Đà Nẵng",
                "Thành phố biển năng động nổi tiếng với nguồn hải sản tươi sống đánh bắt trong ngày, tô mì Quảng dân dã, bún chả cá ngọt thanh và những quán cà phê ngắm cầu Rồng.",
                "img_dest_3"
        });
        db.execSQL(sql, new Object[]{
                "Hội An",
                "Quảng Nam",
                "Thương cảng cổ kính rực rỡ ánh đèn lồng với nền ẩm thực giao thoa độc đáo: cao lầu sợi dai, cơm gà phố Hội vàng ươm, bánh mì giòn rụm và các quán chay thanh tịnh.",
                "img_dest_4"
        });
    }

    static void seedRestaurants(SQLiteDatabase db) {
        // Lưu created_by = null để không vi phạm khóa ngoại khi chạy độc lập trên nhánh B
        String sql = "INSERT INTO " + RestaurantDao.TABLE
                + " (name, address, area, category, phone, latitude, longitude, price_range, image, description, destination_id, created_by)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        // --- Điểm đến 1: Hà Nội (3 quán) ---
        db.execSQL(sql, new Object[]{
                "Phở Gia Truyền Bát Đàn",
                "49 Bát Đàn, Quận Hoàn Kiếm, Hà Nội",
                "Hà Nội", "Phở", "02438286278",
                21.0338, 105.8456, "45.000đ - 70.000đ", "img_rest_1",
                "Quán phở bò gia truyền hơn nửa thế kỷ giữa lòng phố cổ Hà Nội, nổi tiếng với nước dùng ninh xương trong vắt, ngọt tự nhiên và thịt bò tái chín thái tay mềm ngọt.",
                1L, null
        });
        db.execSQL(sql, new Object[]{
                "Bún Chả Hương Liên",
                "24 Lê Văn Hưu, Quận Hai Bà Trưng, Hà Nội",
                "Hà Nội", "Bún", "02439434106",
                21.0183, 105.8536, "50.000đ - 85.000đ", "img_rest_2",
                "Bún chả truyền thống nướng than hoa thơm lừng, ăn kèm nem hải sản giòn rụm, đu đủ xanh muối chua ngọt và rau sống tươi mát.",
                1L, null
        });
        db.execSQL(sql, new Object[]{
                "Cà Phê Giảng Phố Cổ",
                "39 Nguyễn Hữu Huân, Quận Hoàn Kiếm, Hà Nội",
                "Hà Nội", "Cà phê", "0989892298",
                21.0334, 105.8544, "35.000đ - 55.000đ", "img_rest_3",
                "Cái nôi của món cà phê trứng trứ danh Hà Nội từ năm 1946 với lớp kem trứng đánh bông mịn màng, thơm béo hòa quyện vị đắng dịu của cà phê phin.",
                1L, null
        });

        // --- Điểm đến 2: Huế (3 quán) ---
        db.execSQL(sql, new Object[]{
                "Bún Bò Huế Mệ Kéo",
                "20 Bạch Đằng, Phường Phú Cát, TP. Huế",
                "Huế", "Bún", "02343521482",
                16.4764, 107.5892, "35.000đ - 55.000đ", "img_rest_4",
                "Gánh bún bò lâu đời bên cầu Gia Hội với nồi nước lèo dậy mùi mắm ruốc Huế, sả tươi, giò heo mềm, chả cua và huyết heo đậm vị.",
                2L, null
        });
        db.execSQL(sql, new Object[]{
                "Nhà Hàng Chay Liên Hoa",
                "03 Lê Quý Đôn, Phường Phú Nhuận, TP. Huế",
                "Huế", "Chay", "0935262168",
                16.4632, 107.5934, "30.000đ - 80.000đ", "img_rest_5",
                "Không gian sân vườn tĩnh lặng mang đậm nét kiến trúc cố đô, phục vụ hơn 50 món chay Huế thanh đạm như bánh bèo chay, bún nghệ, lẩu nấm sen.",
                2L, null
        });
        db.execSQL(sql, new Object[]{
                "Chè Hẻm Hùng Vương",
                "Kiệt 29 Hùng Vương, Phường Phú Hội, TP. Huế",
                "Huế", "Ăn vặt", "0905123789",
                16.4648, 107.5951, "15.000đ - 30.000đ", "img_rest_6",
                "Thiên đường chè cung đình và dân gian xứ Huế với hơn 20 loại chè: chè bột lọc heo quay độc lạ, chè hạt sen long nhãn, chè bắp Cồn Hến.",
                2L, null
        });

        // --- Điểm đến 3: Đà Nẵng (3 quán) ---
        db.execSQL(sql, new Object[]{
                "Hải Sản Bé Mặn Mỹ Khê",
                "Lô 8 Võ Nguyên Giáp, Quận Sơn Trà, Đà Nẵng",
                "Đà Nẵng", "Hải sản", "0905207848",
                16.0681, 108.2465, "150.000đ - 450.000đ", "img_rest_7",
                "Quán hải sản sát bờ biển Mỹ Khê cho khách tự tay chọn tôm hùm, cua gạch, mực nháy, ốc hương còn bơi trong bể và chế biến nóng tại chỗ.",
                3L, null
        });
        db.execSQL(sql, new Object[]{
                "Phở Hồng Hải Châu",
                "10 Lý Tự Trọng, Quận Hải Châu, Đà Nẵng",
                "Đà Nẵng", "Phở", "02363827512",
                16.0762, 108.2205, "40.000đ - 65.000đ", "img_rest_8",
                "Quán phở nổi tiếng trung tâm Hải Châu kết hợp hài hòa vị ngọt xương ống truyền thống cùng đĩa rau thơm miền Trung phong phú.",
                3L, null
        });
        db.execSQL(sql, new Object[]{
                "Cà Phê Muối Sông Hàn",
                "128 Bạch Đằng, Quận Hải Châu, Đà Nẵng",
                "Đà Nẵng", "Cà phê", "0935778910",
                16.0678, 108.2244, "25.000đ - 50.000đ", "img_rest_9",
                "Quán cà phê thoáng mát nhìn thẳng ra sông Hàn và Cầu Rồng, nổi bật với món cà phê kem muối mặn ngọt hài hòa và trà trái cây nhiệt đới.",
                3L, null
        });

        // --- Điểm đến 4: Hội An (3 quán) ---
        db.execSQL(sql, new Object[]{
                "Hải Sản A Rồi Cửa Đại",
                "Đường Âu Cơ, Biển Cửa Đại, TP. Hội An",
                "Hội An", "Hải sản", "0914087654",
                15.8992, 108.3685, "120.000đ - 380.000đ", "img_rest_10",
                "Nhà hàng hải sản ven biển Cửa Đại chuyên các món cá đuối nướng sả nghệ, chip chip hấp sả, mực cơm hấp gừng tươi ngọt.",
                4L, null
        });
        db.execSQL(sql, new Object[]{
                "Bánh Mì Phượng Hội An",
                "2B Phan Chu Trinh, Phường Minh An, TP. Hội An",
                "Hội An", "Ăn vặt", "0905743773",
                15.8794, 108.3315, "25.000đ - 40.000đ", "img_rest_11",
                "Tiệm bánh mì trứ danh phố Hội từng được đầu bếp quốc tế khen ngợi nhờ vỏ bánh nướng giòn rụm, pate gan nhà làm và nước sốt gia truyền.",
                4L, null
        });
        db.execSQL(sql, new Object[]{
                "Quán Chay Minh Hiển",
                "26/16 Thái Phiên, Phường Minh An, TP. Hội An",
                "Hội An", "Chay", "0905668432",
                15.8812, 108.3248, "30.000đ - 75.000đ", "img_rest_12",
                "Quán chay ấm cúng trong con hẻm nhỏ phố cổ, biến tấu trọn vẹn cao lầu chay, hoành thánh chiên chay và cơm gà chay từ nguyên liệu rau củ sạch Trà Quế.",
                4L, null
        });
    }

    static void seedDishes(SQLiteDatabase db) {
        String sql = "INSERT INTO " + DishDao.TABLE
                + " (destination_id, name, description, image, price_hint) VALUES (?, ?, ?, ?, ?)";

        // Hà Nội (destination_id = 1)
        db.execSQL(sql, new Object[]{
                1L, "Phở bò Hà Nội",
                "Bánh phở mềm mỏng chan nước dùng ninh xương bò cùng thảo quả, quế hồi thơm dịu, ăn kèm thịt bò tái lăn hoặc nạm gầu giòn sần sật.",
                "img_dish_1", "45.000đ - 70.000đ"
        });
        db.execSQL(sql, new Object[]{
                1L, "Bún chả than hoa",
                "Chả viên và thịt ba chỉ ướp mắm ngon nướng xém cạnh trên bếp than hồng, chấm nước mắm chua ngọt pha đu đủ xanh và tỏi ớt.",
                "img_dish_2", "50.000đ - 80.000đ"
        });
        db.execSQL(sql, new Object[]{
                1L, "Cà phê trứng phố cổ",
                "Thức uống biểu tượng của Hà Nội với lớp lòng đỏ trứng gà đánh bông mịn như kem tiramisu phủ trên nền cà phê phin đậm đặc giữ ấm trong chén nước nóng.",
                "img_dish_3", "35.000đ - 55.000đ"
        });

        // Huế (destination_id = 2)
        db.execSQL(sql, new Object[]{
                2L, "Bún bò Huế",
                "Đặc sản trứ danh cố đô với sợi bún trắng mềm, nước dùng đỏ cam dậy hương sả và mắm ruốc, ăn kèm bắp bò, giò heo, chả cua và rau chuối bào.",
                "img_dish_4", "35.000đ - 55.000đ"
        });
        db.execSQL(sql, new Object[]{
                2L, "Cơm hến Cồn Hến",
                "Món ăn dân dã hội tụ đủ vị cay, mặn, ngọt, bùi từ cơm nguội trộn hến xào, tóp mỡ, đậu phộng rang, dọc mùng, mắm ruốc và bát nước hến nóng hổi.",
                "img_dish_5", "20.000đ - 35.000đ"
        });
        db.execSQL(sql, new Object[]{
                2L, "Bánh bèo - Nậm - Lọc",
                "Bộ ba bánh truyền thống xứ Huế gói ghém tinh hoa bột gạo, tôm thịt rim đỏ au, tôm cháy mịn và chén nước mắm ớt xanh ngọt dịu.",
                "img_dish_6", "25.000đ - 45.000đ"
        });

        // Đà Nẵng (destination_id = 3)
        db.execSQL(sql, new Object[]{
                3L, "Mì Quảng xứ Quảng",
                "Sợi mì nghệ vàng óng chan xâm xấp nước nhân tôm thịt trứng cút đậm đà, ăn kèm bánh tráng mè nướng giòn, đậu phộng rang và rau sống chín vị.",
                "img_dish_7", "35.000đ - 55.000đ"
        });
        db.execSQL(sql, new Object[]{
                3L, "Bánh tráng cuốn thịt heo",
                "Thịt heo hai đầu da luộc vừa chín tới cuốn cùng bánh tráng phơi sương, bánh ướt mềm và rau rừng tươi, chấm mắm nêm dứa cay nồng.",
                "img_dish_8", "70.000đ - 120.000đ"
        });
        db.execSQL(sql, new Object[]{
                3L, "Gỏi cá Nam Ô",
                "Đặc sản làng chài Nam Ô chế biến từ cá trích tươi ướp gừng, riềng, tỏi ớt và thính gạo rang thơm, cuốn lá đinh lăng chấm nước lèo đậu phộng.",
                "img_dish_9", "90.000đ - 150.000đ"
        });

        // Hội An (destination_id = 4)
        db.execSQL(sql, new Object[]{
                4L, "Cao lầu Hội An",
                "Món mì độc nhất vô nhị với sợi mì vàng dai nhào cùng tro củi tràm Cù Lao Chàm, ăn với thịt xá xíu rim mềm, tóp mỡ giòn và rau thơm Trà Quế.",
                "img_dish_10", "40.000đ - 60.000đ"
        });
        db.execSQL(sql, new Object[]{
                4L, "Cơm gà phố Hội",
                "Hạt cơm nấu bằng nước luộc gà và lá dứa dẻo thơm sắc vàng nghệ, trộn cùng thịt gà ta xé phay, hành tây, rau răm và chén súp lòng gà đậm vị.",
                "img_dish_11", "45.000đ - 65.000đ"
        });
        db.execSQL(sql, new Object[]{
                4L, "Bánh mì Hội An",
                "Ổ bánh mì hai đầu nhọn vỏ mỏng giòn tan kẹp đầy đặn pate gan béo bùi, chả lụa, thịt xíu, dưa góp và nước sốt bơ trứng đặc trưng phố cổ.",
                "img_dish_12", "25.000đ - 40.000đ"
        });
    }

    // ===== Phần C =====
    static void seedReviews(SQLiteDatabase db) {
        // TODO phần C
    }

    static void seedTours(SQLiteDatabase db) {
        // TODO phần C (gồm cả tour_stops)
    }
}
