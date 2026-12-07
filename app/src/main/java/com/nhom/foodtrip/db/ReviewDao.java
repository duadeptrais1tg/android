package com.nhom.foodtrip.db;

import android.content.Context;

import com.nhom.foodtrip.model.Review;

import java.util.ArrayList;
import java.util.List;

/** (Phần C) Truy cập bảng reviews. KHUNG – phần C cài đặt. */
public class ReviewDao {
    public static final String TABLE = "reviews";
    public static final String CREATE_TABLE = "CREATE TABLE " + TABLE + " ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "user_id INTEGER REFERENCES users(id), "
            + "restaurant_id INTEGER REFERENCES restaurants(id) ON DELETE CASCADE, "
            + "rating REAL NOT NULL, "
            + "comment TEXT, "
            + "image TEXT, "
            + "created_at INTEGER)";

    private final DatabaseHelper helper;

    public ReviewDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public List<Review> getByRestaurant(long restaurantId) {
        return new ArrayList<>(); // TODO phần C
    }

    public List<Review> getByUser(long userId) {
        return new ArrayList<>(); // TODO phần C
    }

    /** 0 nếu chưa có đánh giá. */
    public double getAverageRating(long restaurantId) {
        return 0; // TODO phần C
    }

    public int countByRestaurant(long restaurantId) {
        return 0; // TODO phần C
    }
}
