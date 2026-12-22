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
        // TODO phần B
    }

    static void seedRestaurants(SQLiteDatabase db) {
        // TODO phần B
    }

    static void seedDishes(SQLiteDatabase db) {
        // TODO phần B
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
