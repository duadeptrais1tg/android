package com.nhom.foodtrip.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.nhom.foodtrip.model.Review;

import java.util.ArrayList;
import java.util.List;

/**
 * (Phần C) Truy cập bảng reviews.
 * Kiến thức SQLite thể hiện ở file này: AVG(), COUNT(), GROUP BY, ContentValues, Cursor.
 */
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

    /**
     * Quy đổi số sao (bước 0.5) về mức nguyên 1..5 để thống kê/lọc.
     * Math.round(4.5f) = 5, khớp với ROUND() của SQLite (làm tròn nửa lên với số dương).
     */
    public static int starBucket(float rating) {
        return Math.min(5, Math.max(1, Math.round(rating)));
    }

    /** Các review của 1 quán, mới nhất trước. */
    public List<Review> getByRestaurant(long restaurantId) {
        return query("restaurant_id = ?", new String[]{String.valueOf(restaurantId)});
    }

    /** Các review do 1 người dùng viết, mới nhất trước. */
    public List<Review> getByUser(long userId) {
        return query("user_id = ?", new String[]{String.valueOf(userId)});
    }

    /** null nếu không có. */
    public Review getById(long id) {
        List<Review> list = query("id = ?", new String[]{String.valueOf(id)});
        return list.isEmpty() ? null : list.get(0);
    }

    /** Mỗi user chỉ có 1 review cho 1 quán -> dùng để kiểm tra "đã đánh giá chưa". */
    public Review getByUserAndRestaurant(long userId, long restaurantId) {
        List<Review> list = query("user_id = ? AND restaurant_id = ?",
                new String[]{String.valueOf(userId), String.valueOf(restaurantId)});
        return list.isEmpty() ? null : list.get(0);
    }

    /** Điểm trung bình dùng hàm gộp AVG(). 0 nếu chưa có đánh giá. */
    public double getAverageRating(long restaurantId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT AVG(rating) FROM " + TABLE + " WHERE restaurant_id = ?",
                new String[]{String.valueOf(restaurantId)})) {
            // AVG của tập rỗng trả về NULL -> phải kiểm tra isNull
            if (c.moveToFirst() && !c.isNull(0)) {
                return c.getDouble(0);
            }
        }
        return 0;
    }

    /** Tổng số đánh giá dùng COUNT(*). */
    public int countByRestaurant(long restaurantId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE + " WHERE restaurant_id = ?",
                new String[]{String.valueOf(restaurantId)})) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    /**
     * Thống kê số lượng review theo từng mức sao bằng GROUP BY.
     * @return mảng 6 phần tử, chỉ số 1..5 là số review của mức sao đó (chỉ số 0 không dùng).
     */
    public int[] getStarCounts(long restaurantId) {
        int[] counts = new int[6];
        SQLiteDatabase db = helper.getReadableDatabase();
        // rating có bước 0.5 nên làm tròn về số nguyên 1..5 rồi nhóm theo mức đó
        String sql = "SELECT MIN(5, MAX(1, CAST(ROUND(rating) AS INTEGER))) AS star, COUNT(*) AS cnt "
                + "FROM " + TABLE + " WHERE restaurant_id = ? GROUP BY star";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(restaurantId)})) {
            while (c.moveToNext()) {
                int star = c.getInt(0);
                if (star >= 1 && star <= 5) {
                    counts[star] = c.getInt(1);
                }
            }
        }
        return counts;
    }

    /** Thêm review mới (createdAt = giờ hiện tại). Trả về id mới, -1 nếu lỗi. */
    public long insert(Review r) {
        ContentValues v = toValues(r);
        v.put("created_at", System.currentTimeMillis());
        return helper.getWritableDatabase().insert(TABLE, null, v);
    }

    /** Sửa rating/comment/image của review (giữ nguyên người viết, quán và ngày tạo). */
    public int update(Review r) {
        ContentValues v = new ContentValues();
        v.put("rating", r.getRating());
        v.put("comment", r.getComment());
        v.put("image", r.getImage());
        return helper.getWritableDatabase().update(TABLE, v, "id = ?",
                new String[]{String.valueOf(r.getId())});
    }

    public int delete(long id) {
        return helper.getWritableDatabase().delete(TABLE, "id = ?", new String[]{String.valueOf(id)});
    }

    // ===== Hàm nội bộ =====

    private List<Review> query(String where, String[] args) {
        List<Review> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(TABLE, null, where, args, null, null, "created_at DESC")) {
            while (c.moveToNext()) {
                list.add(fromCursor(c));
            }
        }
        return list;
    }

    private static Review fromCursor(Cursor c) {
        Review r = new Review();
        r.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        r.setUserId(c.getLong(c.getColumnIndexOrThrow("user_id")));
        r.setRestaurantId(c.getLong(c.getColumnIndexOrThrow("restaurant_id")));
        r.setRating(c.getFloat(c.getColumnIndexOrThrow("rating")));
        r.setComment(c.getString(c.getColumnIndexOrThrow("comment")));
        r.setImage(c.getString(c.getColumnIndexOrThrow("image")));
        r.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
        return r;
    }

    private static ContentValues toValues(Review r) {
        ContentValues v = new ContentValues();
        v.put("user_id", r.getUserId());
        v.put("restaurant_id", r.getRestaurantId());
        v.put("rating", r.getRating());
        v.put("comment", r.getComment());
        v.put("image", r.getImage());
        return v;
    }
}
