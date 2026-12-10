package com.nhom.foodtrip.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * (Phần A) Truy cập bảng favorites (quán yêu thích của từng người dùng).
 * Khóa chính ghép (user_id, restaurant_id) -> 1 người không thể thích 1 quán 2 lần.
 *
 * Hàm HỢP ĐỒNG (B dùng cho nút ♥ ở Trang chủ / Chi tiết quán):
 *   isFavorite, toggleFavorite, getFavoriteRestaurantIds
 */
public class FavoriteDao {
    public static final String TABLE = "favorites";
    public static final String CREATE_TABLE = "CREATE TABLE " + TABLE + " ("
            + "user_id INTEGER, "
            + "restaurant_id INTEGER, "
            + "created_at INTEGER, "
            + "PRIMARY KEY(user_id, restaurant_id))";

    static final String COL_USER_ID = "user_id";
    static final String COL_RESTAURANT_ID = "restaurant_id";
    static final String COL_CREATED_AT = "created_at";

    /** Điều kiện WHERE dùng chung: đúng người + đúng quán. */
    private static final String WHERE_PAIR = COL_USER_ID + " = ? AND " + COL_RESTAURANT_ID + " = ?";

    private final DatabaseHelper helper;

    public FavoriteDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    /** true nếu người dùng đã thích quán này. */
    public boolean isFavorite(long userId, long restaurantId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT 1 FROM " + TABLE + " WHERE " + WHERE_PAIR + " LIMIT 1",
                pair(userId, restaurantId))) {
            return c.moveToFirst();
        }
    }

    /**
     * Đảo trạng thái yêu thích: đang thích -> bỏ, chưa thích -> thêm.
     * @return trạng thái MỚI (true = đang yêu thích).
     */
    public boolean toggleFavorite(long userId, long restaurantId) {
        if (isFavorite(userId, restaurantId)) {
            remove(userId, restaurantId);
            return false;
        }
        add(userId, restaurantId, System.currentTimeMillis());
        return true;
    }

    /** Danh sách id quán đã thích, MỚI THÍCH NHẤT lên đầu. */
    public List<Long> getFavoriteRestaurantIds(long userId) {
        List<Long> ids = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(TABLE,
                new String[]{COL_RESTAURANT_ID},
                COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null, null,
                COL_CREATED_AT + " DESC")) {
            while (c.moveToNext()) {
                ids.add(c.getLong(0));
            }
        }
        return ids;
    }

    /**
     * Thêm 1 quán yêu thích với thời điểm cho trước
     * (dùng khi "Hoàn tác" để quán trở về đúng vị trí cũ trong danh sách).
     * CONFLICT_IGNORE: nếu đã có thì bỏ qua, không báo lỗi trùng khóa chính.
     */
    public boolean add(long userId, long restaurantId, long createdAt) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_USER_ID, userId);
        cv.put(COL_RESTAURANT_ID, restaurantId);
        cv.put(COL_CREATED_AT, createdAt);
        return db.insertWithOnConflict(TABLE, null, cv, SQLiteDatabase.CONFLICT_IGNORE) != -1;
    }

    /** Bỏ 1 quán khỏi yêu thích. true nếu có dòng bị xóa. */
    public boolean remove(long userId, long restaurantId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.delete(TABLE, WHERE_PAIR, pair(userId, restaurantId)) > 0;
    }

    /** Thời điểm đã thích quán (millis), -1 nếu chưa thích. */
    public long getCreatedAt(long userId, long restaurantId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT " + COL_CREATED_AT + " FROM " + TABLE + " WHERE " + WHERE_PAIR,
                pair(userId, restaurantId))) {
            return c.moveToFirst() ? c.getLong(0) : -1;
        }
    }

    /** Dùng cho SeedData (cùng package db) – thêm trực tiếp trên db đang tạo. */
    static void insert(SQLiteDatabase db, long userId, long restaurantId, long createdAt) {
        ContentValues cv = new ContentValues();
        cv.put(COL_USER_ID, userId);
        cv.put(COL_RESTAURANT_ID, restaurantId);
        cv.put(COL_CREATED_AT, createdAt);
        db.insertWithOnConflict(TABLE, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private static String[] pair(long userId, long restaurantId) {
        return new String[]{String.valueOf(userId), String.valueOf(restaurantId)};
    }
}
