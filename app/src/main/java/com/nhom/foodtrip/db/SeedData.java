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
    static void seedReviews(SQLiteDatabase db) {
        // TODO phần C
    }

    static void seedTours(SQLiteDatabase db) {
        // TODO phần C (gồm cả tour_stops)
    }
}
