package com.nhom.foodtrip.db;

import android.content.Context;

import com.nhom.foodtrip.model.Dish;

import java.util.ArrayList;
import java.util.List;

/** (Phần B) Truy cập bảng dishes. KHUNG – phần B cài đặt. */
public class DishDao {
    public static final String TABLE = "dishes";
    public static final String CREATE_TABLE = "CREATE TABLE " + TABLE + " ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "destination_id INTEGER REFERENCES destinations(id), "
            + "name TEXT, "
            + "description TEXT, "
            + "image TEXT, "
            + "price_hint TEXT)";

    private final DatabaseHelper helper;

    public DishDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public List<Dish> getByDestination(long destinationId) {
        return new ArrayList<>(); // TODO phần B
    }
}
