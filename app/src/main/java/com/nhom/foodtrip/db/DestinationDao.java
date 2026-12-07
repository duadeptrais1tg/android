package com.nhom.foodtrip.db;

import android.content.Context;

import com.nhom.foodtrip.model.Destination;

import java.util.ArrayList;
import java.util.List;

/** (Phần B) Truy cập bảng destinations. KHUNG – phần B cài đặt. */
public class DestinationDao {
    public static final String TABLE = "destinations";
    public static final String CREATE_TABLE = "CREATE TABLE " + TABLE + " ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "name TEXT, "
            + "province TEXT, "
            + "description TEXT, "
            + "image TEXT)";

    private final DatabaseHelper helper;

    public DestinationDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public List<Destination> getAll() {
        return new ArrayList<>(); // TODO phần B
    }

    public Destination getById(long id) {
        return null; // TODO phần B
    }
}
