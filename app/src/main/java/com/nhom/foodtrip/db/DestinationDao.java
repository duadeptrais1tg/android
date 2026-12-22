package com.nhom.foodtrip.db;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.nhom.foodtrip.model.Destination;

import java.util.ArrayList;
import java.util.List;

/**
 * (Phần B) DAO truy cập bảng destinations (điểm đến du lịch ẩm thực).
 * Dùng SQLiteOpenHelper thuần (DatabaseHelper singleton) và tham số "?" để chống SQL Injection.
 */
public class DestinationDao {
    public static final String TABLE = "destinations";

    // Tên các cột trong bảng destinations
    public static final String COL_ID = "id";
    public static final String COL_NAME = "name";
    public static final String COL_PROVINCE = "province";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_IMAGE = "image";

    public static final String CREATE_TABLE = "CREATE TABLE " + TABLE + " ("
            + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + COL_NAME + " TEXT, "
            + COL_PROVINCE + " TEXT, "
            + COL_DESCRIPTION + " TEXT, "
            + COL_IMAGE + " TEXT)";

    private final DatabaseHelper helper;

    public DestinationDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    /**
     * Lấy toàn bộ danh sách điểm đến, sắp xếp theo id tăng dần.
     */
    public List<Destination> getAll() {
        List<Destination> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        // Dùng try-with-resources để Cursor luôn được đóng tự động, tránh rò rỉ bộ nhớ
        try (Cursor c = db.query(
                TABLE,
                null,
                null,
                null,
                null,
                null,
                COL_ID + " ASC")) {
            while (c.moveToNext()) {
                list.add(fromCursor(c));
            }
        }
        return list;
    }

    /**
     * Lấy thông tin 1 điểm đến theo khóa chính id.
     * @return đối tượng Destination hoặc null nếu không tìm thấy.
     */
    public Destination getById(long id) {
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

    /** Ánh xạ 1 dòng dữ liệu từ Cursor sang model Destination. */
    private Destination fromCursor(Cursor c) {
        Destination d = new Destination();
        d.setId(c.getLong(c.getColumnIndexOrThrow(COL_ID)));
        d.setName(c.getString(c.getColumnIndexOrThrow(COL_NAME)));
        d.setProvince(c.getString(c.getColumnIndexOrThrow(COL_PROVINCE)));
        d.setDescription(c.getString(c.getColumnIndexOrThrow(COL_DESCRIPTION)));
        d.setImage(c.getString(c.getColumnIndexOrThrow(COL_IMAGE)));
        return d;
    }
}
