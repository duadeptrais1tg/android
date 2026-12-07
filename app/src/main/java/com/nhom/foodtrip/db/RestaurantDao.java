package com.nhom.foodtrip.db;

import android.content.Context;

import com.nhom.foodtrip.model.Restaurant;

import java.util.ArrayList;
import java.util.List;

/**
 * (Phần B) Truy cập bảng restaurants. KHUNG – phần B cài đặt.
 * Ghi chú: destination_id/created_by = 0 trong model nên lưu là NULL (khóa ngoại).
 */
public class RestaurantDao {
    public static final String TABLE = "restaurants";
    public static final String CREATE_TABLE = "CREATE TABLE " + TABLE + " ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "name TEXT NOT NULL, "
            + "address TEXT, "
            + "area TEXT, "
            + "category TEXT, "
            + "phone TEXT, "
            + "latitude REAL, "
            + "longitude REAL, "
            + "price_range TEXT, "
            + "image TEXT, "
            + "description TEXT, "
            + "destination_id INTEGER REFERENCES destinations(id), "
            + "created_by INTEGER REFERENCES users(id))";

    private final DatabaseHelper helper;

    public RestaurantDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public List<Restaurant> getAll() {
        return new ArrayList<>(); // TODO phần B
    }

    /** null nếu không tồn tại. */
    public Restaurant getById(long id) {
        return null; // TODO phần B
    }

    /**
     * Tìm kiếm + lọc. Tham số null/rỗng = bỏ qua điều kiện đó.
     * sortBy: Constants.SORT_NAME hoặc Constants.SORT_NEWEST.
     */
    public List<Restaurant> search(String keyword, String area, String category, String sortBy) {
        return new ArrayList<>(); // TODO phần B
    }

    public List<String> getAreas() {
        return new ArrayList<>(); // TODO phần B
    }

    public List<String> getCategories() {
        return new ArrayList<>(); // TODO phần B
    }

    /** Lấy danh sách quán theo danh sách id (bỏ qua id không tồn tại). */
    public List<Restaurant> getByIds(List<Long> ids) {
        return new ArrayList<>(); // TODO phần B
    }

    /** Trả về id mới, -1 nếu lỗi. */
    public long insert(Restaurant r) {
        return -1; // TODO phần B
    }

    /** Trả về số dòng bị ảnh hưởng. */
    public int update(Restaurant r) {
        return 0; // TODO phần B
    }

    public int delete(long id) {
        return 0; // TODO phần B
    }
}
