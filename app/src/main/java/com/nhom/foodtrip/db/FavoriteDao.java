package com.nhom.foodtrip.db;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/** (Phần A) Truy cập bảng favorites. KHUNG – phần A cài đặt. */
public class FavoriteDao {
    public static final String TABLE = "favorites";
    public static final String CREATE_TABLE = "CREATE TABLE " + TABLE + " ("
            + "user_id INTEGER, "
            + "restaurant_id INTEGER, "
            + "created_at INTEGER, "
            + "PRIMARY KEY(user_id, restaurant_id))";

    private final DatabaseHelper helper;

    public FavoriteDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public boolean isFavorite(long userId, long restaurantId) {
        return false; // TODO phần A
    }

    /** Đảo trạng thái yêu thích, trả về trạng thái MỚI (true = đang yêu thích). */
    public boolean toggleFavorite(long userId, long restaurantId) {
        return false; // TODO phần A
    }

    public List<Long> getFavoriteRestaurantIds(long userId) {
        return new ArrayList<>(); // TODO phần A
    }
}
