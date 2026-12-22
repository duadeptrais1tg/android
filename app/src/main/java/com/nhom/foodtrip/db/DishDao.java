package com.nhom.foodtrip.db;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.nhom.foodtrip.model.Dish;

import java.util.ArrayList;
import java.util.List;

/**
 * (Phần B) DAO truy cập bảng dishes (các món đặc sản gắn với từng điểm đến).
 */
public class DishDao {
    public static final String TABLE = "dishes";

    // Tên các cột trong bảng dishes
    public static final String COL_ID = "id";
    public static final String COL_DESTINATION_ID = "destination_id";
    public static final String COL_NAME = "name";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_IMAGE = "image";
    public static final String COL_PRICE_HINT = "price_hint";

    public static final String CREATE_TABLE = "CREATE TABLE " + TABLE + " ("
            + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + COL_DESTINATION_ID + " INTEGER REFERENCES destinations(id), "
            + COL_NAME + " TEXT, "
            + COL_DESCRIPTION + " TEXT, "
            + COL_IMAGE + " TEXT, "
            + COL_PRICE_HINT + " TEXT)";

    private final DatabaseHelper helper;

    public DishDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    /** Lấy toàn bộ món đặc sản trong CSDL. */
    public List<Dish> getAll() {
        List<Dish> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(TABLE, null, null, null, null, null, COL_ID + " ASC")) {
            while (c.moveToNext()) {
                list.add(fromCursor(c));
            }
        }
        return list;
    }

    /** Lấy chi tiết 1 món đặc sản theo id (trả về null nếu không tồn tại). */
    public Dish getById(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(
                TABLE,
                null,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null)) {
            if (c.moveToFirst()) {
                return fromCursor(c);
            }
        }
        return null;
    }

    /**
     * Lấy danh sách món đặc sản thuộc một điểm đến cụ thể.
     * Dùng trong màn hình DestinationDetailActivity (hiển thị lên GridView).
     */
    public List<Dish> getByDestination(long destinationId) {
        List<Dish> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(
                TABLE,
                null,
                COL_DESTINATION_ID + " = ?",
                new String[]{String.valueOf(destinationId)},
                null,
                null,
                COL_ID + " ASC")) {
            while (c.moveToNext()) {
                list.add(fromCursor(c));
            }
        }
        return list;
    }

    /** Ánh xạ 1 dòng Cursor sang đối tượng Dish. */
    private Dish fromCursor(Cursor c) {
        Dish dish = new Dish();
        dish.setId(c.getLong(c.getColumnIndexOrThrow(COL_ID)));
        int destIdx = c.getColumnIndexOrThrow(COL_DESTINATION_ID);
        dish.setDestinationId(c.isNull(destIdx) ? 0L : c.getLong(destIdx));
        dish.setName(c.getString(c.getColumnIndexOrThrow(COL_NAME)));
        dish.setDescription(c.getString(c.getColumnIndexOrThrow(COL_DESCRIPTION)));
        dish.setImage(c.getString(c.getColumnIndexOrThrow(COL_IMAGE)));
        dish.setPriceHint(c.getString(c.getColumnIndexOrThrow(COL_PRICE_HINT)));
        return dish;
    }
}
