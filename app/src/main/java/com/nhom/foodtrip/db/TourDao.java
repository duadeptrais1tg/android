package com.nhom.foodtrip.db;

import android.content.Context;

import com.nhom.foodtrip.model.Tour;

import java.util.ArrayList;
import java.util.List;

/** (Phần C) Truy cập bảng tours và tour_stops. KHUNG – phần C cài đặt. */
public class TourDao {
    public static final String TABLE = "tours";
    public static final String TABLE_STOPS = "tour_stops";

    public static final String CREATE_TABLE = "CREATE TABLE " + TABLE + " ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "user_id INTEGER REFERENCES users(id), "
            + "name TEXT, "
            + "tour_date INTEGER)";

    public static final String CREATE_TABLE_STOPS = "CREATE TABLE " + TABLE_STOPS + " ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "tour_id INTEGER REFERENCES tours(id) ON DELETE CASCADE, "
            + "restaurant_id INTEGER REFERENCES restaurants(id), "
            + "visit_time INTEGER, "
            + "note TEXT)";

    private final DatabaseHelper helper;

    public TourDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public List<Tour> getByUser(long userId) {
        return new ArrayList<>(); // TODO phần C
    }
}
